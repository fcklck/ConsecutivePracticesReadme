package ru.urfumobile.profile

import android.content.ActivityNotFoundException
import android.content.Context
import android.content.Intent
import android.net.Uri
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.createSavedStateHandle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import okhttp3.OkHttpClient
import ru.urfumobile.rickandmorty.data.ProfileRepositoryImpl
import ru.urfumobile.rickandmorty.notifications.LessonReminderScheduler
import ru.urfumobile.rickandmorty.ui.EditProfileScreen
import ru.urfumobile.rickandmorty.ui.EditProfileViewModel
import ru.urfumobile.rickandmorty.ui.ProfileScreen
import ru.urfumobile.rickandmorty.ui.ProfileViewModel

class ProfileFeature(context: Context, httpClient: OkHttpClient) {
    private val repository = ProfileRepositoryImpl(context.applicationContext, httpClient)
    private val reminders = LessonReminderScheduler(context.applicationContext)

    @Composable
    fun Screen(onEdit: () -> Unit, modifier: Modifier = Modifier) {
        val viewModel: ProfileViewModel = viewModel(factory = viewModelFactory {
            initializer { ProfileViewModel(repository) }
        })
        val profile by viewModel.profile.collectAsStateWithLifecycle()
        val resume by viewModel.resume.collectAsStateWithLifecycle()
        val context = LocalContext.current

        LaunchedEffect(resume.fileUri) {
            resume.fileUri?.let { uri ->
                viewModel.clearResult()
                try {
                    context.startActivity(
                        Intent(Intent.ACTION_VIEW).setDataAndType(Uri.parse(uri), "application/pdf")
                            .addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION),
                    )
                } catch (error: ActivityNotFoundException) {
                    viewModel.viewerUnavailable()
                }
            }
        }
        ProfileScreen(profile, resume, onEdit, viewModel::downloadResume, modifier)
    }

    @Composable
    fun EditScreen(onBack: () -> Unit) {
        val viewModel: EditProfileViewModel = viewModel(factory = viewModelFactory {
            initializer { EditProfileViewModel(repository, createSavedStateHandle(), reminders) }
        })
        EditProfileScreen(viewModel, onBack)
    }
}
