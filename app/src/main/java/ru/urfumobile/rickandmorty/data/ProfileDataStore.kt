package ru.urfumobile.rickandmorty.data

import android.content.Context
import androidx.datastore.core.CorruptionException
import androidx.datastore.core.Serializer
import androidx.datastore.dataStore
import androidx.datastore.migrations.SharedPreferencesMigration
import java.io.InputStream
import java.io.OutputStream
import kotlinx.serialization.SerializationException
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json
import ru.urfumobile.rickandmorty.model.UserProfile

private object ProfileSerializer : Serializer<UserProfile> {
    private val json = Json { ignoreUnknownKeys = true }
    override val defaultValue = UserProfile()

    override suspend fun readFrom(input: InputStream): UserProfile =
        try {
            json.decodeFromString(input.readBytes().decodeToString())
        } catch (error: SerializationException) {
            throw CorruptionException("Cannot read profile", error)
        }

    override suspend fun writeTo(t: UserProfile, output: OutputStream) {
        output.write(json.encodeToString(t).encodeToByteArray())
    }
}

internal val Context.profileDataStore by dataStore(
    fileName = "profile.json",
    serializer = ProfileSerializer,
    produceMigrations = { context ->
        listOf(
            SharedPreferencesMigration(context, "profile", setOf("name", "photo", "resume", "lesson_time")) { old, current ->
                current.copy(
                    fullName = old.getString("name", current.fullName).orEmpty(),
                    photoUri = old.getString("photo", current.photoUri).orEmpty(),
                    resumeUrl = old.getString("resume", current.resumeUrl).orEmpty(),
                    lessonTime = old.getString("lesson_time", current.lessonTime).orEmpty(),
                )
            },
        )
    },
)
