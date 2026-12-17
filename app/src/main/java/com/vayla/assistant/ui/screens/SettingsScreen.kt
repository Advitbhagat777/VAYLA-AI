package com.vayla.assistant.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Slider
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.unit.dp
import com.vayla.assistant.BuildConfig
import com.vayla.assistant.data.AiConfig
import com.vayla.assistant.data.AppLanguage
import com.vayla.assistant.data.ThemeMode
import com.vayla.assistant.data.VoiceSettings

@Composable
fun SettingsScreen(
    language: AppLanguage,
    themeMode: ThemeMode,
    voiceSettings: VoiceSettings,
    aiConfig: AiConfig,
    onSelectLanguage: (AppLanguage) -> Unit,
    onSelectTheme: (ThemeMode) -> Unit,
    onUpdateVoice: (VoiceSettings) -> Unit,
    onTestVoice: () -> Unit,
    onSaveAiConfig: (AiConfig) -> Unit,
    onClearHistory: () -> Unit
) {
    var proxyUrl by remember(aiConfig.backendProxyUrl) { mutableStateOf(aiConfig.backendProxyUrl) }
    var apiKey by remember(aiConfig.personalApiKey) { mutableStateOf(aiConfig.personalApiKey) }
    var modelName by remember(aiConfig.defaultModel) { mutableStateOf(aiConfig.defaultModel) }
    var savedBanner by remember { mutableStateOf(false) }

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        item {
            Text(
                text = "Settings",
                style = MaterialTheme.typography.headlineMedium,
                color = MaterialTheme.colorScheme.onBackground
            )
        }

        // AI Configuration
        item {
            Card(
                shape = RoundedCornerShape(20.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
            ) {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text("AI Configuration", style = MaterialTheme.typography.titleMedium)
                    Text(
                        text = "No secret API keys are embedded inside this APK. Connect your VAYLA Companion Server URL (recommended) or enter a personal Gemini API key stored privately on your phone.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    OutlinedTextField(
                        value = proxyUrl,
                        onValueChange = { proxyUrl = it; savedBanner = false },
                        label = { Text("VAYLA Server URL (optional)") },
                        placeholder = { Text("https://your-vayla-server.run.app") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    OutlinedTextField(
                        value = apiKey,
                        onValueChange = { apiKey = it; savedBanner = false },
                        label = { Text("Personal Gemini API Key (stored locally)") },
                        visualTransformation = PasswordVisualTransformation(),
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    OutlinedTextField(
                        value = modelName,
                        onValueChange = { modelName = it; savedBanner = false },
                        label = { Text("Model ID") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    Button(
                        onClick = {
                            onSaveAiConfig(
                                aiConfig.copy(
                                    backendProxyUrl = proxyUrl.trim(),
                                    personalApiKey = apiKey.trim(),
                                    defaultModel = modelName.trim().ifBlank { "gemini-2.5-flash" }
                                )
                            )
                            savedBanner = true
                        },
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text(if (savedBanner) "Saved" else "Save AI Configuration")
                    }
                }
            }
        }

        // Language Selection
        item {
            Card(
                shape = RoundedCornerShape(20.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
            ) {
                Column(modifier = Modifier.padding(16.dp)) {
                    Text("Language", style = MaterialTheme.typography.titleMedium)
                    Spacer(modifier = Modifier.height(6.dp))
                    AppLanguage.entries.forEach { lang ->
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable { onSelectLanguage(lang) }
                                .padding(vertical = 4.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            RadioButton(
                                selected = lang == language,
                                onClick = { onSelectLanguage(lang) }
                            )
                            Text("${lang.displayName} · ${lang.nativeName}")
                        }
                    }
                }
            }
        }

        // Theme Selection
        item {
            Card(
                shape = RoundedCornerShape(20.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
            ) {
                Column(modifier = Modifier.padding(16.dp)) {
                    Text("Appearance", style = MaterialTheme.typography.titleMedium)
                    Spacer(modifier = Modifier.height(6.dp))
                    ThemeMode.entries.forEach { mode ->
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable { onSelectTheme(mode) }
                                .padding(vertical = 4.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            RadioButton(
                                selected = mode == themeMode,
                                onClick = { onSelectTheme(mode) }
                            )
                            Text(mode.label)
                        }
                    }
                }
            }
        }

        // Voice Settings
        item {
            Card(
                shape = RoundedCornerShape(20.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
            ) {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("Voice Assistant", style = MaterialTheme.typography.titleMedium)
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text("Auto-speak AI replies")
                        Switch(
                            checked = voiceSettings.autoSpeakResponses,
                            onCheckedChange = {
                                onUpdateVoice(voiceSettings.copy(autoSpeakResponses = it))
                            }
                        )
                    }
                    Text("Speech speed: ${String.format("%.2f", voiceSettings.speechRate)}x")
                    Slider(
                        value = voiceSettings.speechRate,
                        onValueChange = { onUpdateVoice(voiceSettings.copy(speechRate = it)) },
                        valueRange = 0.6f..1.6f
                    )
                    Text("Voice pitch: ${String.format("%.2f", voiceSettings.pitch)}")
                    Slider(
                        value = voiceSettings.pitch,
                        onValueChange = { onUpdateVoice(voiceSettings.copy(pitch = it)) },
                        valueRange = 0.7f..1.4f
                    )
                    OutlinedButton(onClick = onTestVoice, modifier = Modifier.fillMaxWidth()) {
                        Text("Test Voice Output")
                    }
                }
            }
        }

        // Offline vs Online Breakdown & Privacy
        item {
            Card(
                shape = RoundedCornerShape(20.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
            ) {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text("Feature Readiness & Privacy", style = MaterialTheme.typography.titleMedium)
                    Text(
                        text = "Ready Immediately Offline: Home, Settings, Local Chat History, All 4 Games (Tic-Tac-Toe, Snake, Block Puzzle, Car Racer), Android Speech/TTS (with downloaded device voice packs), and BLE Robot Interface.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Text(
                        text = "Requires Internet: Generative AI answers, coding assistant responses, and photo understanding (free Gemini tier).",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Text(
                        text = "Requires Future Hardware: Physical movement, battery, camera, and sensor telemetry from your ESP32 robot.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Spacer(modifier = Modifier.height(6.dp))
                    Button(
                        onClick = onClearHistory,
                        colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.error),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text("Clear All Local Chat History")
                    }
                }
            }
        }

        item {
            Card(
                shape = RoundedCornerShape(20.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
            ) {
                Column(modifier = Modifier.padding(16.dp)) {
                    Text("About VAYLA", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)
                    Spacer(modifier = Modifier.height(4.dp))
                    Text("Version ${BuildConfig.VERSION_NAME} · Native Kotlin & Jetpack Compose")
                    Text(
                        text = "Created with love by Advit Bhagat",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.primary,
                        fontWeight = FontWeight.Medium
                    )
                    Spacer(modifier = Modifier.height(2.dp))
                    Text(
                        text = "All chat history and settings remain stored locally on your device.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        }
    }
}
