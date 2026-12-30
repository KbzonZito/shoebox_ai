package dev.martinvergara.shoebox.ai

import android.content.ContentProvider
import android.content.ContentValues
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Binder
import android.os.Bundle
import android.os.ParcelFileDescriptor
import android.os.Process
import java.io.File
import kotlinx.serialization.json.Json

/** The door for Shoebox, and for nobody else: the caller must be signed with this app's own key. */
class AiProvider : ContentProvider() {
    private val json = Json { ignoreUnknownKeys = true }
    private val service by lazy { Service(Store.get(context!!)) }

    override fun onCreate() = true

    override fun call(method: String, arg: String?, extras: Bundle?): Bundle {
        val context = context!!
        if (context.packageManager.checkSignatures(Binder.getCallingUid(), Process.myUid()) != PackageManager.SIGNATURE_MATCH) throw SecurityException("Only for Shoebox")
        @Suppress("DEPRECATION") // the typed overload needs Android 13
        fun read(name: String) = extras?.getParcelable<ParcelFileDescriptor>(name)?.let { ParcelFileDescriptor.AutoCloseInputStream(it).use { s -> s.readBytes() } }
        val request = read(Call.BODY)?.let { json.decodeFromString<Request>(it.decodeToString()) }
        val answer = when (method) {
            Call.STATUS -> json.encodeToString(service.status())
            Call.RUN -> json.encodeToString(service.run(request!!, read(Call.IMAGE)))
            Call.ESTIMATE -> json.encodeToString(service.estimate(request!!))
            Call.BATCH_START -> json.encodeToString(service.startBatch(request!!))
            Call.BATCH_RESULTS -> json.encodeToString(service.batchResults())
            else -> json.encodeToString(Reply(problem = Problem.Unreadable.name))
        }
        val file = File.createTempFile("reply", null, context.cacheDir)
        try {
            file.writeText(answer)
            return Bundle().apply { putParcelable(Call.BODY, ParcelFileDescriptor.open(file, ParcelFileDescriptor.MODE_READ_ONLY)) }
        } finally {
            // What is open can still be read, and nothing stays behind
            file.delete()
        }
    }

    override fun query(uri: Uri, projection: Array<out String>?, selection: String?, selectionArgs: Array<out String>?, sortOrder: String?) = null
    override fun getType(uri: Uri): String? = null
    override fun insert(uri: Uri, values: ContentValues?): Uri? = null
    override fun delete(uri: Uri, selection: String?, selectionArgs: Array<out String>?) = 0
    override fun update(uri: Uri, values: ContentValues?, selection: String?, selectionArgs: Array<out String>?) = 0
}
