package dev.martinvergara.shoebox.ai

import com.anthropic.client.AnthropicClient
import com.anthropic.client.okhttp.AnthropicOkHttpClient
import com.anthropic.core.JsonValue
import com.anthropic.errors.AnthropicIoException
import com.anthropic.errors.AnthropicServiceException
import com.anthropic.models.messages.Base64ImageSource
import com.anthropic.models.messages.ContentBlockParam
import com.anthropic.models.messages.ImageBlockParam
import com.anthropic.models.messages.JsonOutputFormat
import com.anthropic.models.messages.Message
import com.anthropic.models.messages.MessageCreateParams
import com.anthropic.models.messages.OutputConfig
import com.anthropic.models.messages.StopReason
import com.anthropic.models.messages.batches.BatchCreateParams
import com.anthropic.models.messages.batches.MessageBatch
import java.time.Duration
import java.util.Base64

class Trouble(val problem: Problem) : Exception(problem.name)

/** The calls to Claude, and nothing else. Every method blocks. */
class Claude(key: String, server: String? = null) : AutoCloseable {
    private val client: AnthropicClient = AnthropicOkHttpClient.builder().apiKey(key).timeout(Duration.ofSeconds(90))
        .apply { if (server != null) baseUrl(server) }.build()

    class Answer(val text: String?, val problem: Problem?, val input: Long, val output: Long)

    override fun close() = client.close()

    /** Free: only asks whether the key can use the model. */
    fun check() {
        guarded { client.models().retrieve(MODEL) }
    }

    fun ask(task: Task, jpeg: ByteArray? = null): Answer {
        val params = MessageCreateParams.builder().model(MODEL).maxTokens(task.maxTokens).system(task.system).outputConfig(output(task))
        if (jpeg == null) params.addUserMessage(task.user) else params.addUserMessageOfContentBlockParams(
            listOf(
                ContentBlockParam.ofImage(
                    ImageBlockParam.builder().source(
                        Base64ImageSource.builder().mediaType(Base64ImageSource.MediaType.IMAGE_JPEG).data(Base64.getEncoder().encodeToString(jpeg)).build(),
                    ).build(),
                ),
                ContentBlockParam.ofText(task.user),
            ),
        )
        return answer(guarded { client.messages().create(params.build()) })
    }

    fun startBatch(tasks: Map<String, Task>): String {
        val params = BatchCreateParams.builder()
        tasks.forEach { (id, task) ->
            params.addRequest(
                BatchCreateParams.Request.builder().customId(id).params(
                    BatchCreateParams.Request.Params.builder().model(MODEL).maxTokens(task.maxTokens).system(task.system)
                        .outputConfig(output(task)).addUserMessage(task.user).build(),
                ).build(),
            )
        }
        return guarded { client.messages().batches().create(params.build()) }.id()
    }

    /** Null while there are answers missing. */
    fun batch(id: String): Map<String, Answer?>? = guarded {
        if (client.messages().batches().retrieve(id).processingStatus() != MessageBatch.ProcessingStatus.ENDED) return@guarded null
        val out = HashMap<String, Answer?>()
        client.messages().batches().resultsStreaming(id).use { results ->
            results.stream().forEach { r -> out[r.customId()] = r.result().succeeded().map { answer(it.message()) }.orElse(null) }
        }
        out
    }

    private fun output(task: Task): OutputConfig {
        val schema = JsonOutputFormat.Schema.builder().apply { task.schema.forEach { (k, v) -> putAdditionalProperty(k, JsonValue.from(v)) } }.build()
        // Reading, not reasoning: the least effort is enough
        return OutputConfig.builder().effort(OutputConfig.Effort.LOW).format(JsonOutputFormat.builder().schema(schema).build()).build()
    }

    private fun answer(message: Message): Answer {
        val usage = message.usage()
        val input = usage.inputTokens() + usage.cacheCreationInputTokens().orElse(0) + usage.cacheReadInputTokens().orElse(0)
        val problem = when (message.stopReason().orElse(null)) {
            StopReason.END_TURN -> null
            StopReason.REFUSAL -> Problem.Refused
            else -> Problem.Unreadable
        }
        val text = message.content().mapNotNull { it.text().orElse(null)?.text() }.joinToString("")
        return Answer(text.takeIf { problem == null }, problem, input, usage.outputTokens())
    }

    private fun <T> guarded(call: () -> T): T = try {
        call()
    } catch (e: AnthropicServiceException) {
        val said = e.message.orEmpty()
        throw Trouble(
            when {
                e.statusCode() == 402 || "credit balance" in said -> Problem.Credit
                // A key for the whole organization needs a workspace in every request: this app asks for one of a single workspace
                e.statusCode() == 401 || e.statusCode() == 403 || "not scoped to a workspace" in said -> Problem.BadKey
                e.statusCode() == 429 || e.statusCode() >= 500 -> Problem.Busy
                else -> Problem.Failed
            },
        )
    } catch (_: AnthropicIoException) {
        throw Trouble(Problem.Offline)
    }

    companion object {
        const val MODEL = "claude-haiku-5-5"
    }
}
