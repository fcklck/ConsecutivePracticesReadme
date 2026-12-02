package ru.urfumobile.rickandmorty.data

import android.content.Context
import android.graphics.BitmapFactory
import android.net.Uri
import android.webkit.MimeTypeMap
import androidx.core.content.FileProvider
import java.io.File
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import ru.urfumobile.rickandmorty.domain.ProfileRepository
import ru.urfumobile.rickandmorty.model.UserProfile

internal class ProfileRepositoryImpl(
    private val context: Context,
) : ProfileRepository {
    private val storage = context.profileDataStore
    private val downloads = ResumeDownloader(context)
    private val profileWrite = Mutex()
    override val profile = storage.data

    override suspend fun save(profile: UserProfile) {
        profileWrite.withLock {
            storage.updateData { profile }
            withContext(Dispatchers.IO) {
                val avatarName = Uri.parse(profile.photoUri).lastPathSegment
                File(context.filesDir, "avatars").listFiles()
                    ?.filter { it.name != avatarName }
                    ?.forEach { it.delete() }
            }
        }
    }

    override suspend fun importPhoto(uri: String): String = withContext(Dispatchers.IO) {
        val source = Uri.parse(uri)
        val extension = MimeTypeMap.getSingleton()
            .getExtensionFromMimeType(context.contentResolver.getType(source)) ?: "jpg"
        val directory = File(context.filesDir, "avatars").apply { mkdirs() }
        val file = File.createTempFile("avatar_", ".$extension", directory)
        try {
            requireNotNull(context.contentResolver.openInputStream(source)).use { input ->
                file.outputStream().use { input.copyTo(it) }
            }
            val options = BitmapFactory.Options().apply { inJustDecodeBounds = true }
            BitmapFactory.decodeFile(file.path, options)
            require(options.outWidth > 0 && options.outHeight > 0)
            fileUri(file)
        } catch (error: Exception) {
            file.delete()
            throw error
        }
    }

    override suspend fun createCameraPhoto(): String = withContext(Dispatchers.IO) {
        val directory = File(context.cacheDir, "camera").apply { mkdirs() }
        fileUri(File(directory, "photo.jpg").apply { writeBytes(byteArrayOf()) })
    }

    override suspend fun downloadResume(url: String): String = downloads.download(url)

    private fun fileUri(file: File) =
        FileProvider.getUriForFile(context, "${context.packageName}.files", file).toString()
}
