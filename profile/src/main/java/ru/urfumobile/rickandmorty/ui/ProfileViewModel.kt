package ru.urfumobile.rickandmorty.ui

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import java.io.IOException
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import ru.urfumobile.rickandmorty.domain.ProfileRepository
import ru.urfumobile.rickandmorty.model.UserProfile

internal data class ResumeState(
    val downloading: Boolean = false,
    val fileUri: String? = null,
    val error: String? = null,
)

internal class ProfileViewModel(private val repository: ProfileRepository) : ViewModel() {
    private val mutableState = MutableStateFlow(ResumeState())
    val resume = mutableState.asStateFlow()
    val profile = repository.profile
        .catch { error ->
            if (error !is IOException) throw error
            mutableState.value = ResumeState(error = "Не удалось загрузить профиль.")
        }
        .stateIn(viewModelScope, SharingStarted.Eagerly, UserProfile())

    fun downloadResume() {
        val url = profile.value.resumeUrl
        if (mutableState.value.downloading || url.isBlank()) return
        mutableState.value = ResumeState(downloading = true)
        viewModelScope.launch {
            try {
                mutableState.value = ResumeState(fileUri = repository.downloadResume(url))
            } catch (error: CancellationException) {
                throw error
            } catch (error: Exception) {
                mutableState.value = ResumeState(error = "Не удалось скачать PDF. Проверьте ссылку и интернет.")
            }
        }
    }

    fun clearResult() { mutableState.value = ResumeState() }
    fun viewerUnavailable() { mutableState.value = ResumeState(error = "Нет приложения для просмотра PDF.") }
}
