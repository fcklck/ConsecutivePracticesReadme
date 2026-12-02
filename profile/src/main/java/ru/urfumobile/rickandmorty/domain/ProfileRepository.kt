package ru.urfumobile.rickandmorty.domain

import kotlinx.coroutines.flow.Flow
import ru.urfumobile.rickandmorty.model.UserProfile

internal interface ProfileRepository {
    val profile: Flow<UserProfile>
    suspend fun save(profile: UserProfile)
    suspend fun importPhoto(uri: String): String
    suspend fun createCameraPhoto(): String
    suspend fun downloadResume(url: String): String
}
