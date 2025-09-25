package com.dyslexiaapp.ui

import android.content.Context
import android.content.SharedPreferences
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.material3.ExperimentalMaterial3Api
import com.dyslexiaapp.ui.theme.DyslexiaAppTheme

class SettingsActivity : ComponentActivity() {
    
    private lateinit var sharedPreferences: SharedPreferences

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        
        sharedPreferences = getSharedPreferences("dyslexia_app_settings", Context.MODE_PRIVATE)
        
        setContent {
            DyslexiaAppTheme {
                SettingsScreen(
                    onBackClick = { finish() },
                    sharedPreferences = sharedPreferences
                )
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SettingsScreen(
    onBackClick: () -> Unit,
    sharedPreferences: SharedPreferences
) {
    var soundEnabled by remember { 
        mutableStateOf(sharedPreferences.getBoolean("sound_enabled", true)) 
    }
    var musicEnabled by remember { 
        mutableStateOf(sharedPreferences.getBoolean("music_enabled", true)) 
    }
    var fontSize by remember { 
        mutableStateOf(sharedPreferences.getInt("font_size", 2)) 
    }
    var highContrast by remember { 
        mutableStateOf(sharedPreferences.getBoolean("high_contrast", true)) 
    }

    Scaffold(
        modifier = Modifier.fillMaxSize(),
        topBar = {
            TopAppBar(
                title = {
                    Text(
                        text = "Settings",
                        fontSize = 24.sp,
                        fontWeight = FontWeight.Bold,
                        color = Color.White
                    )
                },
                navigationIcon = {
                    TextButton(onClick = onBackClick) {
                        Text("← Back", color = Color.White)
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = Color(0xFF2196F3)
                )
            )
        }
    ) { paddingValues ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(paddingValues)
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            // Audio Settings
            Card(
                modifier = Modifier.fillMaxWidth(),
                colors = CardDefaults.cardColors(containerColor = Color(0xFFE3F2FD))
            ) {
                Column(
                    modifier = Modifier.padding(16.dp)
                ) {
                    Text(
                        text = "🔊 Audio Settings",
                        fontSize = 20.sp,
                        fontWeight = FontWeight.Bold,
                        color = Color(0xFF1976D2),
                        modifier = Modifier.padding(bottom = 16.dp)
                    )
                    
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "Sound Effects",
                            fontSize = 16.sp,
                            color = Color(0xFF424242)
                        )
                        Switch(
                            checked = soundEnabled,
                            onCheckedChange = { enabled ->
                                soundEnabled = enabled
                                sharedPreferences.edit()
                                    .putBoolean("sound_enabled", enabled)
                                    .apply()
                            }
                        )
                    }
                    
                    Spacer(modifier = Modifier.height(8.dp))
                    
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "Background Music",
                            fontSize = 16.sp,
                            color = Color(0xFF424242)
                        )
                        Switch(
                            checked = musicEnabled,
                            onCheckedChange = { enabled ->
                                musicEnabled = enabled
                                sharedPreferences.edit()
                                    .putBoolean("music_enabled", enabled)
                                    .apply()
                            }
                        )
                    }
                }
            }

            // Visual Settings
            Card(
                modifier = Modifier.fillMaxWidth(),
                colors = CardDefaults.cardColors(containerColor = Color(0xFFE8F5E8))
            ) {
                Column(
                    modifier = Modifier.padding(16.dp)
                ) {
                    Text(
                        text = "👁️ Visual Settings",
                        fontSize = 20.sp,
                        fontWeight = FontWeight.Bold,
                        color = Color(0xFF388E3C),
                        modifier = Modifier.padding(bottom = 16.dp)
                    )
                    
                    Text(
                        text = "Font Size",
                        fontSize = 16.sp,
                        color = Color(0xFF424242),
                        modifier = Modifier.padding(bottom = 8.dp)
                    )
                    
                    val fontSizes = listOf("Small", "Medium", "Large", "Extra Large")
                    Column(
                        modifier = Modifier.selectableGroup()
                    ) {
                        fontSizes.forEachIndexed { index, size ->
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .selectable(
                                        selected = fontSize == index,
                                        onClick = {
                                            fontSize = index
                                            sharedPreferences.edit()
                                                .putInt("font_size", index)
                                                .apply()
                                        },
                                        role = Role.RadioButton
                                    )
                                    .padding(vertical = 4.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                RadioButton(
                                    selected = fontSize == index,
                                    onClick = null
                                )
                                Text(
                                    text = size,
                                    fontSize = 16.sp,
                                    color = Color(0xFF424242),
                                    modifier = Modifier.padding(start = 8.dp)
                                )
                            }
                        }
                    }
                    
                    Spacer(modifier = Modifier.height(16.dp))
                    
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "High Contrast Mode",
                            fontSize = 16.sp,
                            color = Color(0xFF424242)
                        )
                        Switch(
                            checked = highContrast,
                            onCheckedChange = { enabled ->
                                highContrast = enabled
                                sharedPreferences.edit()
                                    .putBoolean("high_contrast", enabled)
                                    .apply()
                            }
                        )
                    }
                }
            }

            // Accessibility Settings
            Card(
                modifier = Modifier.fillMaxWidth(),
                colors = CardDefaults.cardColors(containerColor = Color(0xFFFFF3E0))
            ) {
                Column(
                    modifier = Modifier.padding(16.dp)
                ) {
                    Text(
                        text = "♿ Accessibility",
                        fontSize = 20.sp,
                        fontWeight = FontWeight.Bold,
                        color = Color(0xFFF57C00),
                        modifier = Modifier.padding(bottom = 16.dp)
                    )
                    
                    Text(
                        text = "This app is designed with dyslexia-friendly features:",
                        fontSize = 14.sp,
                        color = Color(0xFF424242),
                        modifier = Modifier.padding(bottom = 8.dp)
                    )
                    
                    val features = listOf(
                        "• High contrast colors for better visibility",
                        "• Large, clear fonts for easier reading",
                        "• Generous touch tolerance for easier tracing",
                        "• Audio feedback for pronunciation",
                        "• Simple, uncluttered interface"
                    )
                    
                    features.forEach { feature ->
                        Text(
                            text = feature,
                            fontSize = 14.sp,
                            color = Color(0xFF424242),
                            modifier = Modifier.padding(vertical = 2.dp)
                        )
                    }
                }
            }

            // Reset Settings
            Card(
                modifier = Modifier.fillMaxWidth(),
                colors = CardDefaults.cardColors(containerColor = Color(0xFFFFEBEE))
            ) {
                Column(
                    modifier = Modifier.padding(16.dp)
                ) {
                    Text(
                        text = "🔄 Reset Settings",
                        fontSize = 20.sp,
                        fontWeight = FontWeight.Bold,
                        color = Color(0xFFD32F2F),
                        modifier = Modifier.padding(bottom = 16.dp)
                    )
                    
                    Button(
                        onClick = {
                            // Reset all settings to defaults
                            sharedPreferences.edit().clear().apply()
                            soundEnabled = true
                            musicEnabled = true
                            fontSize = 2
                            highContrast = true
                        },
                        colors = ButtonDefaults.buttonColors(
                            containerColor = Color(0xFFD32F2F)
                        )
                    ) {
                        Text(
                            text = "Reset to Defaults",
                            color = Color.White
                        )
                    }
                }
            }
        }
    }
}
