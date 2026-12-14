package com.example.focusflow.ui.profile

import androidx.compose.ui.semantics.semantics
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.lifecycle.compose.LifecycleEventEffect
import androidx.lifecycle.Lifecycle
import android.Manifest
import android.os.Build
import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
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
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ExitToApp
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Notifications
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.Star
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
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
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.focusflow.R
import com.example.focusflow.data.Appearance
import com.example.focusflow.data.labelRes
import com.example.focusflow.ui.components.UiStateContent
import com.example.focusflow.ui.tasks.formatDuration
import com.example.focusflow.ui.theme.FocusFlowTheme
import com.example.focusflow.ui.theme.glass

@Composable
fun ProfileScreen(
    onNavigateToEditProfile: () -> Unit,
    modifier: Modifier = Modifier,
    viewModel: ProfileViewModel = hiltViewModel(),
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    LifecycleEventEffect(Lifecycle.Event.ON_RESUME) { viewModel.loadProfile() }

    // Android 13+: reminders need the notification permission; asked when the toggle is turned on.
    val notificationPermission = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) {}

    UiStateContent(uiState, onRetry = viewModel::loadProfile, modifier = modifier) { data ->
        ProfileContent(
            profileData = data,
            onNavigateToEditProfile = onNavigateToEditProfile,
            onToggleNotifications = { enabled ->
                viewModel.setNotificationsEnabled(enabled)
                if (enabled && Build.VERSION.SDK_INT >= 33) notificationPermission.launch(Manifest.permission.POST_NOTIFICATIONS)
            },
            onSelectGoal = { minutes -> viewModel.setFocusMinutes(minutes) },
            onSelectAppearance = { mode -> viewModel.setAppearance(mode) },
            onLogout = { viewModel.logout() },
            modifier = modifier,
        )
    }
}

@Composable
private fun ProfileContent(
    profileData: ProfileData,
    onNavigateToEditProfile: () -> Unit,
    onToggleNotifications: (Boolean) -> Unit,
    onSelectGoal: (Int) -> Unit,
    onSelectAppearance: (Appearance) -> Unit,
    onLogout: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val context = LocalContext.current
    var showGoalDialog by rememberSaveable { mutableStateOf(false) }
    var showThemeDialog by rememberSaveable { mutableStateOf(false) }
    var showLogoutDialog by rememberSaveable { mutableStateOf(false) }

    Column(
        modifier = modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(24.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(24.dp),
    ) {
        // --- Profile Header ---
        ProfileHeader(
            name = profileData.name,
            email = profileData.email,
            bio = profileData.bio,
            avatarIndex = profileData.avatarIndex,
            profileImageUri = profileData.profileImageUri,
            onEditProfileClick = onNavigateToEditProfile,
        )

        // --- Stats Summary Card ---
        ProfileStatsCard(
            streakDays = profileData.streakDays,
            totalFocusMinutes = profileData.totalFocusMinutes,
            completedTasks = profileData.completedTasks,
        )

        // --- Settings Section ---
        ProfileSettingsSection(
            notificationsEnabled = profileData.notificationsEnabled,
            focusMinutes = profileData.focusMinutes,
            appearance = profileData.appearance,
            onNotificationsChanged = onToggleNotifications,
            onGoalClick = { showGoalDialog = true },
            onThemeClick = { showThemeDialog = true },
        )

        Spacer(modifier = Modifier.weight(1f, fill = false))

        // --- Logout Button ---
        OutlinedButton(
            onClick = { showLogoutDialog = true },
            modifier = Modifier.fillMaxWidth(),
        ) {
            Icon(
                imageVector = Icons.AutoMirrored.Filled.ExitToApp,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.error,
            )
            Spacer(modifier = Modifier.width(8.dp))
            Text(
                text = stringResource(R.string.profile_logout),
                color = MaterialTheme.colorScheme.error,
            )
        }
    }

    // --- Dialogs ---
    if (showGoalDialog) {
        FocusGoalDialog(
            currentGoal = profileData.focusMinutes,
            onDismiss = { showGoalDialog = false },
            onSelect = { minutes ->
                onSelectGoal(minutes)
                showGoalDialog = false
            },
        )
    }

    if (showThemeDialog) {
        AppearanceDialog(
            currentMode = profileData.appearance,
            onDismiss = { showThemeDialog = false },
            onSelect = { mode ->
                onSelectAppearance(mode)
                showThemeDialog = false
            },
        )
    }

    if (showLogoutDialog) {
        val logoutToastText = stringResource(R.string.profile_logged_out_toast)
        AlertDialog(
            onDismissRequest = { showLogoutDialog = false },
            title = { Text(stringResource(R.string.profile_logout_confirm_title)) },
            text = { Text(stringResource(R.string.profile_logout_confirm_message)) },
            confirmButton = {
                TextButton(
                    onClick = {
                        showLogoutDialog = false
                        Toast.makeText(
                            context,
                            logoutToastText,
                            Toast.LENGTH_SHORT,
                        ).show()
                        onLogout()
                    },
                ) {
                    Text(
                        stringResource(R.string.profile_logout),
                        color = MaterialTheme.colorScheme.error,
                    )
                }
            },
            dismissButton = {
                TextButton(onClick = { showLogoutDialog = false }) {
                    Text(stringResource(R.string.profile_action_cancel))
                }
            },
        )
    }
}

@Composable
private fun ProfileHeader(
    name: String,
    email: String,
    bio: String,
    avatarIndex: Int,
    profileImageUri: String?,
    onEditProfileClick: () -> Unit,
) {
    val context = LocalContext.current
    val customBitmap = rememberUriImageBitmap(profileImageUri, context)
    val avatarIcon = AVATAR_ICONS.getOrElse(avatarIndex) { Icons.Default.Person }

    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        Box(
            modifier = Modifier
                .size(96.dp)
                .clip(CircleShape)
                .background(MaterialTheme.colorScheme.primaryContainer),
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
                    imageVector = avatarIcon,
                    contentDescription = null,
                    modifier = Modifier.size(56.dp),
                    tint = MaterialTheme.colorScheme.onPrimaryContainer,
                )
            }
        }

        Text(
            text = name,
            style = MaterialTheme.typography.headlineSmall,
            fontWeight = FontWeight.Bold,
        )

        Text(
            text = email,
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )

        if (bio.isNotBlank()) {
            Text(
                text = bio,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.outline,
            )
        }

        Spacer(modifier = Modifier.height(4.dp))

        OutlinedButton(onClick = onEditProfileClick) {
            Icon(
                imageVector = Icons.Default.Edit,
                contentDescription = null,
                modifier = Modifier.size(18.dp),
            )
            Spacer(modifier = Modifier.width(8.dp))
            Text(text = stringResource(R.string.profile_edit))
        }
    }
}

@Composable
private fun ProfileStatsCard(
    streakDays: Int,
    totalFocusMinutes: Int,
    completedTasks: Int,
) {
    Card(
        modifier = Modifier.fillMaxWidth().glass(RoundedCornerShape(16.dp)),
        colors = CardDefaults.cardColors(containerColor = Color.Transparent),
        elevation = CardDefaults.cardElevation(defaultElevation = 0.dp),
        shape = RoundedCornerShape(16.dp),
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            horizontalArrangement = Arrangement.SpaceAround,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            StatItem(
                icon = Icons.Default.Star,
                value = "$streakDays d",
                label = stringResource(R.string.profile_stat_streak),
            )
            StatItem(
                icon = Icons.Default.PlayArrow,
                value = formatDuration(totalFocusMinutes),
                label = stringResource(R.string.profile_stat_focus),
            )
            StatItem(
                icon = Icons.Default.CheckCircle,
                value = completedTasks.toString(),
                label = stringResource(R.string.profile_stat_tasks),
            )
        }
    }
}

@Composable
private fun StatItem(
    icon: ImageVector,
    value: String,
    label: String,
) {
    Column(Modifier.semantics(mergeDescendants = true) {}, horizontalAlignment = Alignment.CenterHorizontally) {
        Icon(icon, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
        Text(
            text = value,
            style = MaterialTheme.typography.titleMedium,
            fontWeight = FontWeight.Bold,
        )
        Text(
            text = label,
            style = MaterialTheme.typography.labelMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
    }
}

@Composable
private fun ProfileSettingsSection(
    notificationsEnabled: Boolean,
    focusMinutes: Int,
    appearance: Appearance,
    onNotificationsChanged: (Boolean) -> Unit,
    onGoalClick: () -> Unit,
    onThemeClick: () -> Unit,
) {
    Column(
        modifier = Modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        Text(
            text = stringResource(R.string.profile_section_settings),
            style = MaterialTheme.typography.titleMedium,
            fontWeight = FontWeight.SemiBold,
            color = MaterialTheme.colorScheme.primary,
        )

        Surface(
            modifier = Modifier.fillMaxWidth().glass(RoundedCornerShape(16.dp)),
            shape = RoundedCornerShape(16.dp),
            color = Color.Transparent,
        ) {
            Column {
                SettingsSwitchRow(
                    icon = Icons.Default.Notifications,
                    title = stringResource(R.string.profile_option_notifications),
                    checked = notificationsEnabled,
                    onCheckedChange = onNotificationsChanged,
                )
                HorizontalDivider(modifier = Modifier.padding(horizontal = 16.dp))

                SettingsClickableRow(
                    icon = Icons.Default.Star,
                    title = stringResource(R.string.profile_option_goals),
                    subtitle = stringResource(R.string.profile_focus_length_value, focusMinutes),
                    onClick = onGoalClick,
                )
                HorizontalDivider(modifier = Modifier.padding(horizontal = 16.dp))

                SettingsClickableRow(
                    icon = Icons.Default.Settings,
                    title = stringResource(R.string.profile_option_theme),
                    subtitle = stringResource(appearance.labelRes),
                    onClick = onThemeClick,
                )
            }
        }
    }
}

@Composable
private fun SettingsSwitchRow(
    icon: ImageVector,
    title: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Icon(
            imageVector = icon,
            contentDescription = null,
            tint = MaterialTheme.colorScheme.primary,
        )
        Spacer(modifier = Modifier.width(16.dp))
        Text(
            text = title,
            style = MaterialTheme.typography.bodyLarge,
            modifier = Modifier.weight(1f),
        )
        Switch(
            checked = checked,
            onCheckedChange = onCheckedChange,
        )
    }
}

@Composable
private fun SettingsClickableRow(
    icon: ImageVector,
    title: String,
    subtitle: String? = null,
    onClick: () -> Unit,
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
            .padding(horizontal = 16.dp, vertical = 14.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Icon(
            imageVector = icon,
            contentDescription = null,
            tint = MaterialTheme.colorScheme.primary,
        )
        Spacer(modifier = Modifier.width(16.dp))
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = title,
                style = MaterialTheme.typography.bodyLarge,
            )
            if (subtitle != null) {
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }
    }
}

@Composable
private fun FocusGoalDialog(
    currentGoal: Int,
    onDismiss: () -> Unit,
    onSelect: (Int) -> Unit,
) {
    val presets = listOf(15, 25, 45, 60)
    val isPreset = presets.contains(currentGoal)
    var selectedOption by rememberSaveable { mutableIntStateOf(if (isPreset) currentGoal else -1) }
    var customText by rememberSaveable { mutableStateOf(if (!isPreset) currentGoal.toString() else "") }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(stringResource(R.string.profile_goals_dialog_title)) },
        text = {
            Column(
                modifier = Modifier.selectableGroup(),
                verticalArrangement = Arrangement.spacedBy(4.dp),
            ) {
                presets.forEach { minutes ->
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(44.dp)
                            .selectable(
                                selected = (selectedOption == minutes),
                                onClick = { selectedOption = minutes },
                                role = Role.RadioButton,
                            )
                            .padding(horizontal = 8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        RadioButton(
                            selected = (selectedOption == minutes),
                            onClick = null,
                        )
                        Spacer(modifier = Modifier.width(12.dp))
                        Text(text = stringResource(R.string.profile_focus_length_value, minutes))
                    }
                }

                // --- Custom Option ---
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(44.dp)
                        .selectable(
                            selected = (selectedOption == -1),
                            onClick = { selectedOption = -1 },
                            role = Role.RadioButton,
                        )
                        .padding(horizontal = 8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    RadioButton(
                        selected = (selectedOption == -1),
                        onClick = null,
                    )
                    Spacer(modifier = Modifier.width(12.dp))
                    Text(text = stringResource(R.string.profile_goals_custom))
                }

                if (selectedOption == -1) {
                    OutlinedTextField(
                        value = customText,
                        onValueChange = { customText = it.filter { char -> char.isDigit() } },
                        label = { Text(stringResource(R.string.profile_goals_custom_placeholder)) },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        singleLine = true,
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 8.dp, vertical = 4.dp),
                    )
                }
            }
        },
        confirmButton = {
            TextButton(
                onClick = {
                    val finalMinutes = if (selectedOption == -1) {
                        customText.toIntOrNull() ?: currentGoal
                    } else {
                        selectedOption
                    }
                    onSelect(finalMinutes)
                },
                enabled = selectedOption != -1 || (customText.toIntOrNull()?.let { it > 0 } == true),
            ) {
                Text(stringResource(R.string.profile_action_save))
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text(stringResource(R.string.profile_action_cancel))
            }
        },
    )
}

@Composable
private fun AppearanceDialog(
    currentMode: Appearance,
    onDismiss: () -> Unit,
    onSelect: (Appearance) -> Unit,
) {
    val modes = Appearance.entries

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(stringResource(R.string.profile_theme_dialog_title)) },
        text = {
            Column(modifier = Modifier.selectableGroup()) {
                modes.forEach { mode ->
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(48.dp)
                            .selectable(
                                selected = (mode == currentMode),
                                onClick = { onSelect(mode) },
                                role = Role.RadioButton,
                            )
                            .padding(horizontal = 16.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        RadioButton(
                            selected = (mode == currentMode),
                            onClick = null,
                        )
                        Spacer(modifier = Modifier.width(16.dp))
                        Text(text = stringResource(mode.labelRes))
                    }
                }
            }
        },
        confirmButton = {
            TextButton(onClick = onDismiss) {
                Text(stringResource(R.string.profile_action_cancel))
            }
        },
    )
}

@Preview(showBackground = true)
@Composable
private fun ProfileScreenPreview() {
    FocusFlowTheme {
        ProfileContent(
            profileData = ProfileData(),
            onNavigateToEditProfile = {},
            onToggleNotifications = {},
            onSelectGoal = {},
            onSelectAppearance = {},
            onLogout = {},
        )
    }
}
