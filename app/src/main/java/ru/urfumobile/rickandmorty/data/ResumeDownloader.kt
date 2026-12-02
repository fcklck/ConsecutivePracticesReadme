package ru.urfumobile.rickandmorty.data

import android.app.DownloadManager
import android.content.Context
import android.net.Uri
import android.os.Environment
import android.os.ParcelFileDescriptor
import java.io.DataInputStream
import java.io.IOException
import java.util.UUID
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.withContext
import ru.urfumobile.rickandmorty.R

internal class ResumeDownloader(private val context: Context) {
    suspend fun download(url: String): String = withContext(Dispatchers.IO) {
        val source = Uri.parse(url)
        require(source.scheme == "https" && !source.host.isNullOrBlank())
        val manager = context.getSystemService(DownloadManager::class.java)
        val id = manager.enqueue(
            DownloadManager.Request(source)
                .setTitle(context.getString(R.string.resume_download_title))
                .setMimeType("application/pdf")
                .setNotificationVisibility(DownloadManager.Request.VISIBILITY_VISIBLE_NOTIFY_COMPLETED)
                .setDestinationInExternalPublicDir(Environment.DIRECTORY_DOWNLOADS, "resume_${UUID.randomUUID()}.pdf"),
        )
        val query = DownloadManager.Query().setFilterById(id)
        var finished = false
        while (!finished) {
            finished = manager.query(query).use { cursor ->
                if (!cursor.moveToFirst()) throw IOException("Download was removed")
                when (cursor.getInt(cursor.getColumnIndexOrThrow(DownloadManager.COLUMN_STATUS))) {
                    DownloadManager.STATUS_FAILED -> throw IOException("Download failed")
                    DownloadManager.STATUS_SUCCESSFUL -> true
                    else -> false
                }
            }
            if (!finished) delay(500)
        }

        try {
            val header = ByteArray(5)
            val stream = ParcelFileDescriptor.AutoCloseInputStream(manager.openDownloadedFile(id))
            DataInputStream(stream).use { input ->
                input.readFully(header)
            }
            if (!header.contentEquals("%PDF-".encodeToByteArray())) throw IOException("Expected a PDF")
            manager.getUriForDownloadedFile(id)?.toString() ?: throw IOException("Missing download URI")
        } catch (error: IOException) {
            manager.remove(id)
            throw error
        }
    }
}
