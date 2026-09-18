package com.kaushalvasava.apps.documind.ui.screen

import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.util.Log
import android.widget.Toast
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ArrowBack
import androidx.compose.material.icons.outlined.Folder
import androidx.compose.material.icons.outlined.HelpOutline
import androidx.compose.material.icons.outlined.Info
import androidx.compose.material.icons.outlined.Palette
import androidx.compose.material.icons.outlined.Shield
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.edit
import com.kaushalvasava.apps.documind.R
import com.kaushalvasava.apps.documind.ui.components.SettingGroupCard
import com.kaushalvasava.apps.documind.ui.components.SettingItemRow
import com.kaushalvasava.apps.documind.ui.components.SettingSectionHeader
import com.kaushalvasava.apps.documind.ui.components.SettingSwitchItemRow
import androidx.appcompat.app.AppCompatDelegate
import androidx.core.os.LocaleListCompat
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.TextButton
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.outlined.Language
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.width
import androidx.compose.material3.RadioButton
import androidx.compose.ui.semantics.Role

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SettingsScreen(
    onNavigateBack: () -> Unit = {},
    isDynamicColor: Boolean? = null,
    onDynamicColorToggle: ((Boolean) -> Unit)? = null
) {
    val context = LocalContext.current
    val prefs = remember { context.getSharedPreferences("app_settings", Context.MODE_PRIVATE) }

    var isDynamicColorState by remember {
        mutableStateOf(isDynamicColor ?: prefs.getBoolean("dynamic_color", false))
    }

    val activeDynamicColor = isDynamicColor ?: isDynamicColorState

    val handleDynamicColorChange: (Boolean) -> Unit = { enabled ->
        isDynamicColorState = enabled
        prefs.edit { putBoolean("dynamic_color", enabled) }
        onDynamicColorToggle?.invoke(enabled)
    }

    var showLanguageDialog by remember { mutableStateOf(false) }

    Scaffold(
        containerColor = MaterialTheme.colorScheme.background,
        topBar = {
            TopAppBar(
                title = {
                    Text(
                        text = stringResource(R.string.settings),
                        style = MaterialTheme.typography.titleLarge.copy(
                            fontWeight = FontWeight.Bold,
                            fontSize = 20.sp
                        ),
                        color = MaterialTheme.colorScheme.onSurface
                    )
                },
                navigationIcon = {
                    IconButton(onClick = onNavigateBack) {
                        Icon(
                            imageVector = Icons.Default.ArrowBack,
                            contentDescription = stringResource(R.string.back),
                            tint = MaterialTheme.colorScheme.onSurface
                        )
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = MaterialTheme.colorScheme.background
                )
            )
        }
    ) { paddingValues ->
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .padding(paddingValues),
            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 12.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {

            // 2. Section: APPEARANCE (Dynamic Color Theme Switch)
            item {
                Column {
                    SettingSectionHeader(title = stringResource(R.string.appearance))
                    Spacer(modifier = Modifier.height(6.dp))
                    SettingGroupCard {
                        SettingSwitchItemRow(
                            title = stringResource(R.string.dynamic_colors),
                            subtitle = if (activeDynamicColor) stringResource(R.string.using_system_dynamic_colors) else stringResource(R.string.using_default_app_theme),
                            icon = Icons.Outlined.Palette,
                            checked = activeDynamicColor,
                            onCheckedChange = handleDynamicColorChange,
                            showDivider = true
                        )

                        val currentLocale = AppCompatDelegate.getApplicationLocales().getFirstMatch(
                            arrayOf("en", "hi", "gu", "mr", "te", "ta", "bn")
                        )
                        
                        val languageName = when (currentLocale?.language) {
                            "hi" -> stringResource(R.string.hindi)
                            "gu" -> stringResource(R.string.gujarati)
                            "mr" -> stringResource(R.string.marathi)
                            "te" -> stringResource(R.string.telugu)
                            "ta" -> stringResource(R.string.tamil)
                            "bn" -> stringResource(R.string.bengali)
                            else -> stringResource(R.string.english)
                        }

                        SettingItemRow(
                            title = stringResource(R.string.language),
                            subtitle = languageName,
                            icon = Icons.Outlined.Language,
                            showDivider = false,
                            onClick = {
                                showLanguageDialog = true
                            }
                        )
                    }
                }
            }

            // 4. Section: DOCUMENTS
            item {
                Column {
                    SettingSectionHeader(title = stringResource(R.string.documents))
                    Spacer(modifier = Modifier.height(6.dp))
                    SettingGroupCard {
                        SettingItemRow(
                            title = stringResource(R.string.default_location),
                            subtitle = stringResource(R.string.default_location_sub),
                            icon = Icons.Outlined.Folder,
                            showDivider = true,
                            onClick = {
                                Toast.makeText(context, context.getString(R.string.default_location_settings_toast), Toast.LENGTH_SHORT).show()
                            }
                        )
                    }
                }
            }

            // 5. Section: ACCOUNT & SUPPORT
            item {
                Column {
                    SettingSectionHeader(title = stringResource(R.string.account_and_support))
                    Spacer(modifier = Modifier.height(6.dp))
                    SettingGroupCard {

                        SettingItemRow(
                            title = stringResource(R.string.help_and_feedback),
                            subtitle = stringResource(R.string.help_sub),
                            icon = Icons.Outlined.HelpOutline,
                            showDivider = true,
                            onClick = {
                                Toast.makeText(context, context.getString(R.string.help_and_feedback), Toast.LENGTH_SHORT).show()
                            }
                        )

                        SettingItemRow(
                            title = stringResource(R.string.privacy_and_security),
                            subtitle = stringResource(R.string.privacy_sub),
                            icon = Icons.Outlined.Shield,
                            showDivider = true,
                            onClick = {
                                Toast.makeText(context, context.getString(R.string.privacy_and_security), Toast.LENGTH_SHORT).show()
                            }
                        )

                        SettingItemRow(
                            title = stringResource(R.string.about_documind),
                            subtitle = stringResource(R.string.about_sub),
                            icon = Icons.Outlined.Info,
                            onClick = {
                                Toast.makeText(context, context.getString(R.string.documind_version_toast), Toast.LENGTH_SHORT).show()
                            }
                        )
                    }
                }
            }

            // 6. Footer Text
            item {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = 12.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {

                    Text(
                        text = stringResource(R.string.documind_ai_scanner),
                        style = MaterialTheme.typography.bodyMedium.copy(
                            fontSize = 13.sp,
                            fontWeight = FontWeight.Medium
                        ),
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Spacer(modifier = Modifier.height(2.dp))
                    Text(
                        text = stringResource(R.string.device_id),
                        style = MaterialTheme.typography.bodySmall.copy(
                            fontSize = 12.sp
                        ),
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        }
    }

    if (showLanguageDialog) {
        LanguageSelectionDialog(
            onDismiss = { showLanguageDialog = false },
            onLanguageSelected = { localeCode ->
                AppCompatDelegate.setApplicationLocales(
                    LocaleListCompat.forLanguageTags(localeCode)
                )
                showLanguageDialog = false
            }
        )
    }
}

fun openUPI (context: Context) {

    val uri = Uri.Builder()
        .scheme("upi")
        .authority("pay")
        .appendQueryParameter("pa", "vasavakaushal333@ybl")
        .appendQueryParameter("pn", "Kaushal")
        .appendQueryParameter("am", "100.00")
        .appendQueryParameter("cu", "INR")
        .build()

    val intent = Intent(Intent.ACTION_VIEW, uri)

    context.startActivity(Intent.createChooser(intent, "Pay with UPI"))
}
@Composable
fun LanguageSelectionDialog(
    onDismiss: () -> Unit,
    onLanguageSelected: (String) -> Unit
) {
    val languages = listOf(
        "en" to stringResource(R.string.english),
        "hi" to stringResource(R.string.hindi),
        "gu" to stringResource(R.string.gujarati),
        "mr" to stringResource(R.string.marathi),
        "te" to stringResource(R.string.telugu),
        "ta" to stringResource(R.string.tamil),
        "bn" to stringResource(R.string.bengali)
    )

    val currentLocale = AppCompatDelegate.getApplicationLocales().getFirstMatch(
        arrayOf("en", "hi", "gu", "mr", "te", "ta", "bn")
    )?.language ?: "en"

    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Text(
                text = stringResource(R.string.select_language),
                style = MaterialTheme.typography.titleLarge
            )
        },
        text = {
            LazyColumn {
                items(languages) { language ->
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .selectable(
                                selected = (language.first == currentLocale),
                                onClick = { onLanguageSelected(language.first) },
                                role = Role.RadioButton
                            )
                            .padding(vertical = 12.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        RadioButton(
                            selected = (language.first == currentLocale),
                            onClick = null
                        )
                        Spacer(modifier = Modifier.width(12.dp))
                        Text(
                            text = language.second,
                            style = MaterialTheme.typography.bodyLarge
                        )
                    }
                }
            }
        },
        confirmButton = {
            TextButton(onClick = onDismiss) {
                Text(stringResource(R.string.cancel))
            }
        }
    )
}
