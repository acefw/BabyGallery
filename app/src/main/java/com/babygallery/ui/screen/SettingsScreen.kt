package com.babygallery.ui.screen

import android.content.Intent
import android.net.Uri
import android.widget.Toast
import androidx.appcompat.app.AppCompatDelegate
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.ChevronRight
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.Language
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.Policy
import androidx.compose.material.icons.filled.Slideshow
import androidx.compose.material.icons.filled.Source
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.core.os.LocaleListCompat
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.babygallery.BuildConfig
import com.babygallery.R
import com.babygallery.data.MediaPreferences
import com.babygallery.viewmodel.GalleryViewModel

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SettingsScreen(
    viewModel: GalleryViewModel,
    onBack: () -> Unit,
    onNavigateToAppInfo: () -> Unit,
    onNavigateToOssLicenses: () -> Unit
) {
    val context = LocalContext.current
    val currentPin by viewModel.getPin().collectAsStateWithLifecycle(initialValue = MediaPreferences.DEFAULT_PIN)
    val currentLanguage by viewModel.getLanguage().collectAsStateWithLifecycle(initialValue = MediaPreferences.LANGUAGE_SYSTEM)
    val slideshowEnabled by viewModel.getSlideshowEnabled().collectAsStateWithLifecycle(initialValue = false)
    val slideshowInterval by viewModel.getSlideshowInterval().collectAsStateWithLifecycle(initialValue = MediaPreferences.DEFAULT_SLIDESHOW_INTERVAL)

    var showPinDialog by remember { mutableStateOf(false) }
    var showLanguageDialog by remember { mutableStateOf(false) }
    var showSlideshowDialog by remember { mutableStateOf(false) }

    val pinChangedText = stringResource(R.string.pin_changed)

    if (showPinDialog) {
        ChangePinDialog(
            currentPin = currentPin,
            onDismiss = { showPinDialog = false },
            onConfirm = { newPin ->
                viewModel.savePin(newPin)
                showPinDialog = false
                Toast.makeText(context, pinChangedText, Toast.LENGTH_SHORT).show()
            }
        )
    }

    if (showLanguageDialog) {
        LanguageDialog(
            currentLanguage = currentLanguage,
            onDismiss = { showLanguageDialog = false },
            onConfirm = { language ->
                viewModel.saveLanguage(language)
                showLanguageDialog = false
                // Apply language immediately
                val localeList = if (language == MediaPreferences.LANGUAGE_SYSTEM) {
                    LocaleListCompat.getEmptyLocaleList()
                } else {
                    LocaleListCompat.forLanguageTags(language)
                }
                AppCompatDelegate.setApplicationLocales(localeList)
            }
        )
    }

    if (showSlideshowDialog) {
        SlideshowDialog(
            enabled = slideshowEnabled,
            interval = slideshowInterval,
            onDismiss = { showSlideshowDialog = false },
            onConfirm = { enabled, interval ->
                viewModel.saveSlideshowEnabled(enabled)
                viewModel.saveSlideshowInterval(interval)
                showSlideshowDialog = false
            }
        )
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text(stringResource(R.string.settings)) },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = stringResource(R.string.back))
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = MaterialTheme.colorScheme.primaryContainer,
                    titleContentColor = MaterialTheme.colorScheme.onPrimaryContainer
                )
            )
        }
    ) { paddingValues ->
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .padding(paddingValues)
        ) {
            // --- General Section ---
            item {
                SectionHeader(stringResource(R.string.settings_general))
            }
            item {
                SettingsItem(
                    icon = Icons.Default.Lock,
                    title = stringResource(R.string.change_pin),
                    onClick = { showPinDialog = true }
                )
            }
            item {
                val languageLabel = when (currentLanguage) {
                    "ko" -> stringResource(R.string.language_korean)
                    "en" -> stringResource(R.string.language_english)
                    else -> stringResource(R.string.language_system)
                }
                SettingsItem(
                    icon = Icons.Default.Language,
                    title = stringResource(R.string.language),
                    subtitle = stringResource(R.string.language_current, languageLabel),
                    onClick = { showLanguageDialog = true }
                )
            }
            item {
                val slideshowStatus = if (slideshowEnabled) {
                    stringResource(R.string.slideshow_on, slideshowInterval)
                } else {
                    stringResource(R.string.slideshow_off)
                }
                SettingsItem(
                    icon = Icons.Default.Slideshow,
                    title = stringResource(R.string.slideshow),
                    subtitle = slideshowStatus,
                    onClick = { showSlideshowDialog = true }
                )
            }

            // --- Info Section ---
            item {
                HorizontalDivider(modifier = Modifier.padding(vertical = 8.dp))
                SectionHeader(stringResource(R.string.settings_info))
            }
            item {
                SettingsItem(
                    icon = Icons.Default.Info,
                    title = stringResource(R.string.app_info),
                    subtitle = stringResource(R.string.app_info_description),
                    showChevron = true,
                    onClick = onNavigateToAppInfo
                )
            }
            item {
                SettingsItem(
                    icon = Icons.Default.Source,
                    title = stringResource(R.string.oss_licenses),
                    subtitle = stringResource(R.string.oss_licenses_description),
                    showChevron = true,
                    onClick = onNavigateToOssLicenses
                )
            }
            item {
                SettingsItem(
                    icon = Icons.Default.Policy,
                    title = stringResource(R.string.privacy_policy),
                    subtitle = stringResource(R.string.privacy_policy_description),
                    showChevron = true,
                    onClick = {
                        val intent = Intent(Intent.ACTION_VIEW, Uri.parse("https://acefw.github.io/BabyGallery/privacy-policy.html"))
                        context.startActivity(intent)
                    }
                )
            }

            // --- Version ---
            item {
                HorizontalDivider(modifier = Modifier.padding(vertical = 8.dp))
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 16.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = stringResource(R.string.app_version),
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.6f)
                    )
                    Spacer(modifier = Modifier.weight(1f))
                    Text(
                        text = "v${BuildConfig.VERSION_NAME}",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.6f)
                    )
                }
            }
        }
    }
}

@Composable
private fun SectionHeader(title: String) {
    Text(
        text = title,
        style = MaterialTheme.typography.labelLarge,
        color = MaterialTheme.colorScheme.primary,
        fontWeight = FontWeight.Bold,
        modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp)
    )
}

@Composable
private fun SettingsItem(
    icon: ImageVector,
    title: String,
    subtitle: String? = null,
    showChevron: Boolean = false,
    onClick: () -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
            .padding(horizontal = 16.dp, vertical = 14.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Icon(
            imageVector = icon,
            contentDescription = null,
            modifier = Modifier.size(24.dp),
            tint = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.7f)
        )
        Spacer(modifier = Modifier.width(16.dp))
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = title,
                style = MaterialTheme.typography.bodyLarge
            )
            if (subtitle != null) {
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.6f)
                )
            }
        }
        if (showChevron) {
            Icon(
                imageVector = Icons.Default.ChevronRight,
                contentDescription = null,
                modifier = Modifier.size(20.dp),
                tint = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.4f)
            )
        }
    }
}

// ──────────────────────────────────────────
// Dialogs
// ──────────────────────────────────────────

@Composable
private fun LanguageDialog(
    currentLanguage: String,
    onDismiss: () -> Unit,
    onConfirm: (String) -> Unit
) {
    var selected by remember { mutableStateOf(currentLanguage) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(stringResource(R.string.language)) },
        text = {
            Column {
                LanguageOption(
                    label = stringResource(R.string.language_system),
                    value = "system",
                    selected = selected,
                    onSelect = { selected = it }
                )
                LanguageOption(
                    label = "한국어",
                    value = "ko",
                    selected = selected,
                    onSelect = { selected = it }
                )
                LanguageOption(
                    label = "English",
                    value = "en",
                    selected = selected,
                    onSelect = { selected = it }
                )
            }
        },
        confirmButton = {
            TextButton(onClick = { onConfirm(selected) }) {
                Text(stringResource(R.string.ok))
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text(stringResource(R.string.cancel))
            }
        }
    )
}

@Composable
private fun LanguageOption(
    label: String,
    value: String,
    selected: String,
    onSelect: (String) -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable { onSelect(value) }
            .padding(vertical = 4.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        RadioButton(
            selected = selected == value,
            onClick = { onSelect(value) }
        )
        Spacer(modifier = Modifier.width(8.dp))
        Text(text = label, style = MaterialTheme.typography.bodyLarge)
    }
}

@Composable
private fun SlideshowDialog(
    enabled: Boolean,
    interval: Int,
    onDismiss: () -> Unit,
    onConfirm: (Boolean, Int) -> Unit
) {
    var isEnabled by remember { mutableStateOf(enabled) }
    var selectedInterval by remember { mutableStateOf(interval) }
    val intervals = listOf(3, 5, 10, 15, 30)

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(stringResource(R.string.slideshow)) },
        text = {
            Column {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = stringResource(R.string.slideshow),
                        style = MaterialTheme.typography.bodyLarge,
                        modifier = Modifier.weight(1f)
                    )
                    Switch(
                        checked = isEnabled,
                        onCheckedChange = { isEnabled = it }
                    )
                }

                if (isEnabled) {
                    Spacer(modifier = Modifier.height(12.dp))
                    Text(
                        text = stringResource(R.string.slideshow_interval),
                        style = MaterialTheme.typography.labelLarge,
                        color = MaterialTheme.colorScheme.primary
                    )
                    Spacer(modifier = Modifier.height(4.dp))
                    intervals.forEach { sec ->
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable { selectedInterval = sec }
                                .padding(vertical = 4.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            RadioButton(
                                selected = selectedInterval == sec,
                                onClick = { selectedInterval = sec }
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(
                                text = stringResource(R.string.slideshow_seconds, sec),
                                style = MaterialTheme.typography.bodyLarge
                            )
                        }
                    }
                }
            }
        },
        confirmButton = {
            TextButton(onClick = { onConfirm(isEnabled, selectedInterval) }) {
                Text(stringResource(R.string.ok))
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text(stringResource(R.string.cancel))
            }
        }
    )
}

@Composable
private fun ChangePinDialog(
    currentPin: String,
    onDismiss: () -> Unit,
    onConfirm: (String) -> Unit
) {
    var step by remember { mutableStateOf(0) }
    var inputPin by remember { mutableStateOf("") }
    var newPin by remember { mutableStateOf("") }
    var errorMessage by remember { mutableStateOf("") }

    val title = when (step) {
        0 -> stringResource(R.string.enter_current_pin)
        1 -> stringResource(R.string.enter_new_pin)
        else -> stringResource(R.string.confirm_new_pin)
    }

    val currentPinMismatch = stringResource(R.string.current_pin_mismatch)
    val enterFourDigits = stringResource(R.string.enter_four_digits)
    val pinMismatch = stringResource(R.string.pin_mismatch)

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(title) },
        text = {
            Column {
                OutlinedTextField(
                    value = inputPin,
                    onValueChange = {
                        if (it.length <= 4 && it.all { c -> c.isDigit() }) {
                            inputPin = it
                            errorMessage = ""
                        }
                    },
                    label = { Text(stringResource(R.string.four_digit_number)) },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.NumberPassword),
                    singleLine = true,
                    isError = errorMessage.isNotEmpty(),
                    modifier = Modifier.fillMaxWidth()
                )
                if (errorMessage.isNotEmpty()) {
                    Text(
                        text = errorMessage,
                        color = MaterialTheme.colorScheme.error,
                        style = MaterialTheme.typography.bodySmall,
                        modifier = Modifier.padding(top = 4.dp)
                    )
                }
            }
        },
        confirmButton = {
            TextButton(
                onClick = {
                    when (step) {
                        0 -> {
                            if (inputPin == currentPin) {
                                step = 1
                                inputPin = ""
                            } else {
                                errorMessage = currentPinMismatch
                            }
                        }
                        1 -> {
                            if (inputPin.length == 4) {
                                newPin = inputPin
                                step = 2
                                inputPin = ""
                            } else {
                                errorMessage = enterFourDigits
                            }
                        }
                        2 -> {
                            if (inputPin == newPin) {
                                onConfirm(newPin)
                            } else {
                                errorMessage = pinMismatch
                            }
                        }
                    }
                },
                enabled = inputPin.isNotEmpty()
            ) {
                Text(stringResource(if (step == 2) R.string.change else R.string.next))
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text(stringResource(R.string.cancel))
            }
        }
    )
}
