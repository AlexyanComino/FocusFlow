package com.example.focusflow.ui.profile

import androidx.compose.runtime.saveable.rememberSaveable
import android.content.Intent
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.material3.TextButton
import androidx.compose.material3.AlertDialog
import android.content.Context
import android.graphics.ImageDecoder
import android.net.Uri
import android.os.Build
import android.provider.MediaStore
import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Email
import androidx.compose.material.icons.filled.Face
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.Star
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.Button
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.focusflow.R
import com.example.focusflow.ui.components.UiStateContent
import com.example.focusflow.ui.theme.FocusFlowTheme
import com.example.focusflow.ui.theme.glass

const val BIO_MAX_LENGTH = 120

val AVATAR_ICONS = listOf(
    Icons.Default.Person,
    Icons.Default.Face,
    Icons.Default.Star,
    Icons.Default.Favorite,
)

@Composable
fun rememberUriImageBitmap(uriString: String?, context: Context): ImageBitmap? {
    return remember(uriString) {
        if (uriString.isNullOrEmpty()) null
        else {
            try {
                val uri = Uri.parse(uriString)
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
                    val source = ImageDecoder.createSource(context.contentResolver, uri)
                    ImageDecoder.decodeBitmap(source).asImageBitmap()
                } else {
                    @Suppress("DEPRECATION")
                    MediaStore.Images.Media.getBitmap(context.contentResolver, uri).asImageBitmap()
                }
            } catch (e: Exception) {
                null
            }
        }
    }
}

@Composable
fun ProfileEditScreen(
    onNavigateBack: () -> Unit,
    modifier: Modifier = Modifier,
    viewModel: ProfileViewModel = hiltViewModel(),
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()

    UiStateContent(uiState, onRetry = viewModel::loadProfile, modifier = modifier) { data ->
        ProfileEditContent(
            profileData = data,
            onSave = { name, goal, bio, avatarIndex, imageUri, onResult ->
                viewModel.updateProfileDetails(name, goal, bio, avatarIndex, imageUri) { result ->
                    onResult(result.isSuccess)
                    if (result.isSuccess) onNavigateBack()
                }
            },
            onNavigateBack = onNavigateBack,
            onChangePassword = viewModel::changePassword,
            modifier = modifier,
        )
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun ProfileEditContent(
    profileData: ProfileData,
    onSave: (String, Int, String, Int, String?, (Boolean) -> Unit) -> Unit,
    onNavigateBack: () -> Unit,
    onChangePassword: (String, (Result<Unit>) -> Unit) -> Unit,
    modifier: Modifier = Modifier,
) {
    val context = LocalContext.current
    var name by rememberSaveable { mutableStateOf(profileData.name) }
    val email = profileData.email
    var goalHours by rememberSaveable { mutableStateOf((profileData.weeklyGoalMinutes / 60).toString()) }
    var bio by rememberSaveable { mutableStateOf(profileData.bio) }
    var selectedAvatarIndex by rememberSaveable { mutableIntStateOf(profileData.avatarIndex) }
    var selectedImageUri by rememberSaveable { mutableStateOf(profileData.profileImageUri) }

    val photoPickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia(),
        onResult = { uri ->
            if (uri != null) {
                // Without this the app loses access to the photo when it restarts.
                runCatching {
                    context.contentResolver.takePersistableUriPermission(uri, Intent.FLAG_GRANT_READ_URI_PERMISSION)
                }
                selectedImageUri = uri.toString()
            }
        },
    )

    Scaffold(
        modifier = modifier.fillMaxSize(),
        containerColor = Color.Transparent,
        topBar = {
            TopAppBar(
                title = { Text(stringResource(R.string.profile_edit_screen_title)) },
                colors = TopAppBarDefaults.topAppBarColors(containerColor = Color.Transparent),
                navigationIcon = {
                    IconButton(onClick = onNavigateBack) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                            contentDescription = stringResource(R.string.profile_action_back),
                        )
                    }
                },
            )
        },
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .verticalScroll(rememberScrollState())
                .padding(24.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(20.dp),
        ) {
            // --- Avatar Selection ---
            AvatarSelector(
                selectedIndex = selectedAvatarIndex,
                customImageUri = selectedImageUri,
                onSelectIndex = { index ->
                    selectedAvatarIndex = index
                    selectedImageUri = null
                },
                onPickGalleryImage = {
                    photoPickerLauncher.launch(
                        PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly),
                    )
                },
            )

            // --- Form Inputs ---
            OutlinedTextField(
                value = name,
                onValueChange = { name = it },
                label = { Text(stringResource(R.string.profile_label_name)) },
                leadingIcon = { Icon(Icons.Default.Person, contentDescription = null) },
                singleLine = true,
                modifier = Modifier.fillMaxWidth(),
            )

            OutlinedTextField(
                value = email,
                onValueChange = {},
                readOnly = true,
                label = { Text(stringResource(R.string.profile_label_email)) },
                leadingIcon = { Icon(Icons.Default.Email, contentDescription = null) },
                singleLine = true,
                modifier = Modifier.fillMaxWidth(),
            )

            OutlinedTextField(
                value = goalHours,
                onValueChange = { v -> if (v.length <= 3 && v.all(Char::isDigit)) goalHours = v },
                label = { Text(stringResource(R.string.profile_label_weekly_goal)) },
                singleLine = true,
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                modifier = Modifier.fillMaxWidth(),
            )

            OutlinedTextField(
                value = bio,
                onValueChange = { newBio ->
                    if (newBio.length <= BIO_MAX_LENGTH) {
                        bio = newBio
                    }
                },
                label = { Text(stringResource(R.string.profile_label_bio)) },
                leadingIcon = { Icon(Icons.Default.Info, contentDescription = null) },
                supportingText = {
                    Text(
                        text = "${bio.length} / $BIO_MAX_LENGTH",
                        modifier = Modifier.fillMaxWidth(),
                        textAlign = TextAlign.End,
                        style = MaterialTheme.typography.bodySmall,
                        color = if (bio.length == BIO_MAX_LENGTH) MaterialTheme.colorScheme.error
                        else MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                },
                maxLines = 3,
                modifier = Modifier.fillMaxWidth(),
            )

            // --- Account & Security Section ---
            var changingPassword by rememberSaveable { mutableStateOf(false) }
            val profileSavedToastText = stringResource(R.string.profile_saved_toast)
            val profileSaveFailedToastText = stringResource(R.string.profile_save_failed_toast)

            AccountSecurityCard(onChangePassword = { changingPassword = true })
            if (changingPassword) {
                ChangePasswordDialog(onDismiss = { changingPassword = false }, onSubmit = onChangePassword)
            }

            Spacer(modifier = Modifier.height(16.dp))

            // --- Save Button ---
            Button(
                onClick = {
                    onSave(
                        name,
                        goalHours.toInt() * 60,
                        bio,
                        selectedAvatarIndex,
                        selectedImageUri,
                    ) { ok ->
                        Toast.makeText(
                            context,
                            if (ok) profileSavedToastText else profileSaveFailedToastText,
                            Toast.LENGTH_SHORT,
                        ).show()
                    }
                },
                enabled = name.isNotBlank() && goalHours.isNotEmpty(),
                modifier = Modifier.fillMaxWidth(),
            ) {
                Text(text = stringResource(R.string.profile_action_save))
            }
        }
    }
}

@Composable
private fun AvatarSelector(
    selectedIndex: Int,
    customImageUri: String?,
    onSelectIndex: (Int) -> Unit,
    onPickGalleryImage: () -> Unit,
) {
    val context = LocalContext.current
    val customBitmap = rememberUriImageBitmap(customImageUri, context)
    val currentIcon = AVATAR_ICONS.getOrElse(selectedIndex) { Icons.Default.Person }

    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Box(
            modifier = Modifier
                .size(100.dp)
                .clip(CircleShape)
                .background(MaterialTheme.colorScheme.primaryContainer)
                .clickable(onClick = onPickGalleryImage),
            contentAlignment = Alignment.Center,
        ) {
            if (customBitmap != null) {
                Image(
                    bitmap = customBitmap,
                    contentDescription = null,
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.fillMaxSize(),
                )
            } else {
                Icon(
                    imageVector = currentIcon,
                    contentDescription = null,
                    modifier = Modifier.size(60.dp),
                    tint = MaterialTheme.colorScheme.onPrimaryContainer,
                )
            }
        }

        OutlinedButton(onClick = onPickGalleryImage) {
            Icon(
                imageVector = Icons.Default.Edit,
                contentDescription = null,
                modifier = Modifier.size(18.dp),
            )
            Spacer(modifier = Modifier.width(8.dp))
            Text(text = stringResource(R.string.profile_edit_pick_device_photo))
        }

        Row(
            horizontalArrangement = Arrangement.spacedBy(12.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            AVATAR_ICONS.forEachIndexed { index, icon ->
                val isSelected = (customImageUri == null && index == selectedIndex)
                Box(
                    modifier = Modifier
                        .size(44.dp)
                        .clip(CircleShape)
                        .background(
                            if (isSelected) MaterialTheme.colorScheme.primary
                            else MaterialTheme.colorScheme.surfaceContainerHigh,
                        )
                        .border(
                            width = if (isSelected) 2.dp else 0.dp,
                            color = MaterialTheme.colorScheme.primary,
                            shape = CircleShape,
                        )
                        .clickable { onSelectIndex(index) },
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(
                        imageVector = icon,
                        contentDescription = null,
                        tint = if (isSelected) MaterialTheme.colorScheme.onPrimary
                        else MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.size(24.dp),
                    )
                }
            }
        }
    }
}

@Composable
private fun AccountSecurityCard(onChangePassword: () -> Unit) {
    Surface(
        modifier = Modifier.fillMaxWidth().glass(RoundedCornerShape(16.dp)),
        shape = RoundedCornerShape(16.dp),
        color = Color.Transparent,
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(
                    imageVector = Icons.Default.Lock,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary,
                )
                Spacer(modifier = Modifier.width(12.dp))
                Text(
                    text = stringResource(R.string.profile_edit_security_section),
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.SemiBold,
                )
            }

            OutlinedButton(
                onClick = onChangePassword,
                modifier = Modifier.fillMaxWidth(),
            ) {
                Text(text = stringResource(R.string.profile_edit_change_password))
            }
        }
    }
}

@Composable
private fun ChangePasswordDialog(onDismiss: () -> Unit, onSubmit: (String, (Result<Unit>) -> Unit) -> Unit) {
    val context = LocalContext.current
    val changedText = stringResource(R.string.password_changed_toast)
    var password by remember { mutableStateOf("") }
    var confirm by remember { mutableStateOf("") }
    var error by remember { mutableStateOf<String?>(null) }
    var saving by remember { mutableStateOf(false) }

    @Composable
    fun field(value: String, label: Int, onChange: (String) -> Unit) = OutlinedTextField(
        value = value,
        onValueChange = { onChange(it); error = null },
        label = { Text(stringResource(label)) },
        singleLine = true,
        visualTransformation = PasswordVisualTransformation(),
        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Password),
    )

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(stringResource(R.string.profile_edit_change_password)) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                field(password, R.string.password_new) { password = it }
                field(confirm, R.string.auth_label_confirm_password) { confirm = it }
                val hint = error ?: stringResource(R.string.auth_error_password)
                Text(
                    hint,
                    style = MaterialTheme.typography.bodySmall,
                    color = if (error != null) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        },
        confirmButton = {
            val mismatch = stringResource(R.string.auth_error_confirm_password)
            TextButton(
                enabled = !saving && password.length >= 6 && confirm.isNotEmpty(),
                onClick = {
                    if (password != confirm) {
                        error = mismatch
                    } else {
                        saving = true
                        onSubmit(password) { result ->
                            saving = false
                            result.onSuccess {
                                Toast.makeText(context, changedText, Toast.LENGTH_SHORT).show()
                                onDismiss()
                            }.onFailure { error = it.message }
                        }
                    }
                },
            ) { Text(stringResource(R.string.profile_action_save)) }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text(stringResource(R.string.profile_action_cancel)) }
        },
    )
}

@Preview(showBackground = true)
@Composable
private fun ProfileEditScreenPreview() {
    FocusFlowTheme {
        ProfileEditContent(
            profileData = ProfileData(),
            onSave = { _, _, _, _, _, _ -> },
            onNavigateBack = {},
            onChangePassword = { _, _ -> },
        )
    }
}
