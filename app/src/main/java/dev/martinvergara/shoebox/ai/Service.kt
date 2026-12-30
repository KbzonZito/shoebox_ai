package dev.martinvergara.shoebox.ai

/** What Shoebox can ask for. Checks that it is turned on and paid for before anything leaves. */
class Service(private val store: Store) {
    private var client: Pair<String, Claude>? = null

    @Synchronized
    private fun claude(): Claude {
        val key = store.key() ?: throw Trouble(Problem.NoKey)
        val id = key + store.testServer
        client?.let { if (it.first == id) return it.second else runCatching { it.second.close() } }
        return Claude(key, store.testServer).also { client = id to it }
    }

    fun status(): Status {
        store.refresh()
        val s = store.state.value
        return Status(ready = s.hasKey, on = s.on.map { it.name }, spent = s.spent, cap = s.cap, waiting = s.batchCount)
    }

    fun run(r: Request, jpeg: ByteArray?): Reply = safely {
        val function = Function.entries.firstOrNull { it.name == r.function } ?: throw Trouble(Problem.Unreadable)
        if (r.items.isEmpty()) throw Trouble(Problem.Unreadable)
        val on = store.state.value.on
        // Reading asks for several things at once: only those turned on
        if (function == Function.Titles) {
            val item = allowed(r.items.first(), on) ?: throw Trouble(Problem.Off)
            val task = Prompts.read(r, item)
            return@safely Reply(reads = listOf(Prompts.parseRead(ask(task), item, r.categories)))
        }
        if (function !in on) throw Trouble(Problem.Off)
        val item = r.items.first()
        when (function) {
            Function.Describe -> Reply(reads = listOf(Prompts.parseRead(ask(Prompts.describe(r, item), jpeg ?: throw Trouble(Problem.Unreadable)), item, emptyList())))
            Function.Ask -> Prompts.parseAnswer(ask(Prompts.ask(r)), r.items).let { (text, sources) -> Reply(text = text, sources = sources) }
            Function.Format -> Reply(text = Prompts.parseText(ask(Prompts.format(r, item))))
            Function.Translate -> Reply(text = Prompts.parseText(ask(Prompts.translate(r, item))))
            Function.Collections -> Reply(groups = Prompts.parseGroups(ask(Prompts.collections(r)), r.items))
            else -> throw Trouble(Problem.Off)
        }
    }

    /** What is wanted from a screenshot, less what is turned off. */
    private fun allowed(item: Item, on: Set<Function>): Item? = item.copy(want = item.want.filter { w -> on.any { it.name == w } }).takeIf { it.want.isNotEmpty() }

    private fun ask(task: Task, jpeg: ByteArray? = null): String {
        val claude = claude()
        val most = Price.most(task, jpeg != null)
        if (!store.reserve(most)) throw Trouble(Problem.Cap)
        var cost = 0L
        var problem: Problem? = null
        try {
            val answer = claude.ask(task, jpeg)
            cost = Price.of(answer.input, answer.output)
            problem = answer.problem
            return answer.text ?: throw Trouble(answer.problem ?: Problem.Unreadable)
        } catch (e: Trouble) {
            problem = e.problem
            throw e
        } finally {
            store.settle(most, cost)
            store.log(LogEntry(System.currentTimeMillis(), task.function.name, task.user, if (jpeg != null) 1 else 0, cost, problem?.name))
        }
    }

    // --- Old screenshots, together

    private fun tasks(r: Request): Map<String, Task> {
        val on = store.state.value.on
        return r.items.mapNotNull { allowed(it, on) }.associate { "s${it.id}" to Prompts.read(r, it) }
    }

    fun estimate(r: Request): Reply = safely { Reply(cost = tasks(r).values.sumOf { Price.usual(it, batch = true) }) }

    fun startBatch(r: Request): Reply = safely {
        if (store.state.value.batch != null) throw Trouble(Problem.Busy)
        val tasks = tasks(r)
        if (tasks.isEmpty()) throw Trouble(Problem.Off)
        val cost = tasks.values.sumOf { Price.usual(it, batch = true) }
        val claude = claude()
        if (!store.reserve(cost)) throw Trouble(Problem.Cap)
        try {
            store.batchStarted(claude.startBatch(tasks), tasks.size, cost)
            store.log(LogEntry(System.currentTimeMillis(), Function.Titles.name, tasks.values.joinToString("\n\n") { it.user }.take(200_000), cost = cost, count = tasks.size))
        } finally {
            store.settle(cost, 0)
        }
        Reply(cost = cost, batch = "waiting")
    }

    fun batchResults(): Reply = safely {
        val id = store.state.value.batch ?: return@safely Reply(batch = "none")
        val answers = claude().batch(id) ?: return@safely Reply(batch = "waiting")
        store.batchEnded(answers.values.filterNotNull().sumOf { Price.of(it.input, it.output, batch = true) })
        val reads = answers.mapNotNull { (key, a) ->
            val shot = key.removePrefix("s").toLongOrNull() ?: return@mapNotNull null
            // Shoebox checks the category against its own: here only its own keys are known
            a?.text?.let { text -> runCatching { Prompts.parseRead(text, Item(shot, at = ""), emptyList()).copy(category = Prompts.category(text)) }.getOrNull() }
        }
        Reply(reads = reads, batch = "done")
    }

    private fun safely(work: () -> Reply): Reply = try {
        store.refresh()
        work()
    } catch (e: Trouble) {
        Reply(problem = e.problem.name)
    } catch (e: Exception) {
        // Never in a published build: the message can quote a screenshot
        if (BuildConfig.TESTABLE) android.util.Log.w("ShoeboxAi", e)
        Reply(problem = Problem.Unreadable.name)
    }
}
