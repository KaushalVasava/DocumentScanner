package com.kaushalvasava.apps.documind.ui.screen

import android.content.Context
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
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.edit
import com.kaushalvasava.apps.documind.ui.components.SettingGroupCard
import com.kaushalvasava.apps.documind.ui.components.SettingItemRow
import com.kaushalvasava.apps.documind.ui.components.SettingSectionHeader
import com.kaushalvasava.apps.documind.ui.components.SettingSwitchItemRow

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

    Scaffold(
        containerColor = MaterialTheme.colorScheme.background,
        topBar = {
            TopAppBar(
                title = {
                    Text(
                        text = "Settings",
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
                            contentDescription = "Back",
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
                    SettingSectionHeader(title = "Appearance")
                    Spacer(modifier = Modifier.height(6.dp))
                    SettingGroupCard {
                        SettingSwitchItemRow(
                            title = "Dynamic Color",
                            subtitle = if (activeDynamicColor) "Using system dynamic colors" else "Using default app theme",
                            icon = Icons.Outlined.Palette,
                            checked = activeDynamicColor,
                            onCheckedChange = handleDynamicColorChange
                        )
                    }
                }
            }

            // 4. Section: DOCUMENTS
            item {
                Column {
                    SettingSectionHeader(title = "Documents")
                    Spacer(modifier = Modifier.height(6.dp))
                    SettingGroupCard {
                        SettingItemRow(
                            title = "Default location",
                            subtitle = "Internal Storage / DocuMind",
                            icon = Icons.Outlined.Folder,
                            showDivider = true,
                            onClick = {
                                Toast.makeText(context, "Default location settings", Toast.LENGTH_SHORT).show()
                            }
                        )
                    }
                }
            }

            // 5. Section: ACCOUNT & SUPPORT
            item {
                Column {
                    SettingSectionHeader(title = "Account & Support")
                    Spacer(modifier = Modifier.height(6.dp))
                    SettingGroupCard {

                        SettingItemRow(
                            title = "Help & Feedback",
                            subtitle = "FAQs, contact support, report issue",
                            icon = Icons.Outlined.HelpOutline,
                            showDivider = true,
                            onClick = {
                                Toast.makeText(context, "Help & Feedback", Toast.LENGTH_SHORT).show()
                            }
                        )

                        SettingItemRow(
                            title = "Privacy & Security",
                            subtitle = "App lock, biometric, data encryption",
                            icon = Icons.Outlined.Shield,
                            showDivider = true,
                            onClick = {
                                Toast.makeText(context, "Privacy & Security", Toast.LENGTH_SHORT).show()
                            }
                        )

                        SettingItemRow(
                            title = "About DocuMind",
                            subtitle = "v2.4.1 Expressive • Terms & Licenses",
                            icon = Icons.Outlined.Info,
                            onClick = {
                                Toast.makeText(context, "DocuMind v2.4.1 Expressive", Toast.LENGTH_SHORT).show()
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
                        text = "DocuMind Intelligent Scanner AI",
                        style = MaterialTheme.typography.bodyMedium.copy(
                            fontSize = 13.sp,
                            fontWeight = FontWeight.Medium
                        ),
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Spacer(modifier = Modifier.height(2.dp))
                    Text(
                        text = "Device ID: DM-8849-PX",
                        style = MaterialTheme.typography.bodySmall.copy(
                            fontSize = 12.sp
                        ),
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        }
    }
}
