@file:OptIn(androidx.compose.material3.ExperimentalMaterial3Api::class)

package ru.urfumobile.rickandmorty.ui

import android.Manifest
import android.content.ActivityNotFoundException
import android.content.Context
import android.content.pm.PackageManager
import android.net.Uri
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.ListItem
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import androidx.lifecycle.compose.collectAsStateWithLifecycle

@Composable
internal fun EditProfileScreen(viewModel: EditProfileViewModel, onBack: () -> Unit) {
    val context = LocalContext.current
    val state by viewModel.state.collectAsStateWithLifecycle()
    var photoDialog by rememberSaveable { mutableStateOf(false) }
    var pendingCameraUri by rememberSaveable { mutableStateOf<String?>(null) }
    val gallery = rememberLauncherForActivityResult(ActivityResultContracts.GetContent()) { uri ->
        uri?.let { viewModel.importPhoto(it.toString()) }
    }
    val camera = rememberLauncherForActivityResult(ActivityResultContracts.TakePicture()) { success ->
        if (success) pendingCameraUri?.let(viewModel::importPhoto)
        pendingCameraUri = null
    }
    val cameraAccess = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { granted ->
        if (granted) viewModel.prepareCamera()
        else viewModel.showError("Для съёмки разрешите доступ к камере.")
    }
    LaunchedEffect(state.saved) { if (state.saved) onBack() }
    LaunchedEffect(state.cameraUri) {
        state.cameraUri?.let { uri ->
            pendingCameraUri = uri
            viewModel.cameraOpened()
            try {
                camera.launch(Uri.parse(uri))
            } catch (error: ActivityNotFoundException) {
                pendingCameraUri = null
                viewModel.showError("На устройстве нет приложения камеры.")
            }
        }
    }
    BackHandler(enabled = state.busy) { }

    Scaffold(topBar = {
        TopAppBar(
            title = { Text("Редактирование профиля") },
            navigationIcon = {
                IconButton(onClick = onBack, enabled = !state.busy) {
                    Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Назад")
                }
            },
        )
    }) { padding ->
        if (state.loading) {
            Box(Modifier.fillMaxSize().padding(padding), contentAlignment = Alignment.Center) {
                CircularProgressIndicator()
            }
        } else {
            Column(
                Modifier.padding(padding).imePadding().verticalScroll(rememberScrollState()).padding(24.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(20.dp),
            ) {
                ProfilePhoto(
                    state.draft.photoUri,
                    Modifier.clickable(enabled = !state.busy) { photoDialog = true }
                        .semantics { contentDescription = "Изменить фото" },
                )
                Text("Нажмите на фото, чтобы заменить его", color = MaterialTheme.colorScheme.onSurfaceVariant)
                OutlinedTextField(
                    value = state.draft.fullName,
                    onValueChange = { viewModel.edit(state.draft.copy(fullName = it)) },
                    label = { Text("ФИО") },
                    singleLine = true,
                    enabled = !state.busy,
                    modifier = Modifier.fillMaxWidth(),
                )
                OutlinedTextField(
                    value = state.draft.resumeUrl,
                    onValueChange = { viewModel.edit(state.draft.copy(resumeUrl = it)) },
                    label = { Text("Ссылка на резюме (PDF)") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Uri),
                    singleLine = true,
                    enabled = !state.busy,
                    modifier = Modifier.fillMaxWidth(),
                )
                LessonTimeField(
                    value = state.draft.lessonTime,
                    error = state.draft.lessonTimeError(),
                    enabled = !state.busy,
                    onChange = { viewModel.edit(state.draft.copy(lessonTime = it)) },
                )
                state.error?.let { Text(it, color = MaterialTheme.colorScheme.error) }
                if (state.busy) CircularProgressIndicator()
                ReminderSaveButton(
                    enabled = !state.busy && state.draft.lessonTimeError() == null,
                    onSave = viewModel::save,
                    onError = viewModel::showError,
                )
            }
        }
    }
    if (photoDialog) {
        AlertDialog(
            onDismissRequest = { photoDialog = false },
            title = { Text("Новое фото") },
            text = {
                Column {
                    ListItem(
                        headlineContent = { Text("Галерея") },
                        modifier = Modifier.clickable(role = Role.Button) {
                            photoDialog = false
                            gallery.launch("image/*")
                        },
                    )
                    ListItem(
                        headlineContent = { Text("Камера") },
                        modifier = Modifier.clickable(role = Role.Button) {
                            photoDialog = false
                            if (context.hasPermission(Manifest.permission.CAMERA)) viewModel.prepareCamera()
                            else cameraAccess.launch(Manifest.permission.CAMERA)
                        },
                    )
                }
            },
            confirmButton = { TextButton(onClick = { photoDialog = false }) { Text("Отмена") } },
        )
    }
}

private fun Context.hasPermission(permission: String) =
    ContextCompat.checkSelfPermission(this, permission) == PackageManager.PERMISSION_GRANTED
