package com.dyslexiaapp.ui

import android.content.Intent
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.material3.ExperimentalMaterial3Api
import com.dyslexiaapp.ui.theme.DyslexiaAppTheme
import com.dyslexiaapp.tracing.TracingActivity
import com.dyslexiaapp.ui.SettingsActivity

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            DyslexiaAppTheme {
                MainMenuScreen(
                    onLettersClick = { startTracingActivity("letters") },
                    onNumbersClick = { startTracingActivity("numbers") },
                    onWordsClick = { startTracingActivity("words") },
                    onSettingsClick = { startSettingsActivity() }
                )
            }
        }
    }

    private fun startTracingActivity(category: String) {
        val intent = Intent(this, TracingActivity::class.java)
        intent.putExtra("category", category)
        startActivity(intent)
    }

    private fun startSettingsActivity() {
        val intent = Intent(this, SettingsActivity::class.java)
        startActivity(intent)
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun MainMenuScreen(
    onLettersClick: () -> Unit,
    onNumbersClick: () -> Unit,
    onWordsClick: () -> Unit,
    onSettingsClick: () -> Unit
) {
    Scaffold(
        modifier = Modifier.fillMaxSize(),
        topBar = {
            TopAppBar(
                title = {
                    Text(
                        text = "LittlRun",
                        fontSize = 24.sp,
                        fontWeight = FontWeight.Bold,
                        color = Color.White
                    )
                },
                actions = {
                    IconButton(onClick = onSettingsClick) {
                        Text("⚙️", fontSize = 24.sp)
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
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center
        ) {
            // Welcome message
            Text(
                text = "Welcome to LittlRun! 😊",
                fontSize = 28.sp,
                fontWeight = FontWeight.Bold,
                textAlign = TextAlign.Center,
                color = Color(0xFF2196F3),
                modifier = Modifier.padding(bottom = 48.dp)
            )

            // Main menu buttons
            MenuButton(
                text = "🔤 Letters",
                description = "Learn to trace letters A-Z",
                onClick = onLettersClick,
                modifier = Modifier.padding(bottom = 24.dp)
            )

            MenuButton(
                text = "🔢 Numbers",
                description = "Learn to trace numbers 0-9",
                onClick = onNumbersClick,
                modifier = Modifier.padding(bottom = 24.dp)
            )

            MenuButton(
                text = "📝 Words",
                description = "Learn to trace common words",
                onClick = onWordsClick,
                modifier = Modifier.padding(bottom = 48.dp)
            )

            // Progress indicator
            Card(
                modifier = Modifier.fillMaxWidth(),
                colors = CardDefaults.cardColors(containerColor = Color(0xFFE3F2FD))
            ) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Text(
                        text = "Your Progress",
                        fontSize = 18.sp,
                        fontWeight = FontWeight.Bold,
                        color = Color(0xFF1976D2)
                    )
                    Text(
                        text = "Complete activities to unlock achievements! 🏆",
                        fontSize = 14.sp,
                        textAlign = TextAlign.Center,
                        color = Color(0xFF424242),
                        modifier = Modifier.padding(top = 8.dp)
                    )
                }
            }
        }
    }
}

@Composable
fun MenuButton(
    text: String,
    description: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Card(
        modifier = modifier.fillMaxWidth(),
        onClick = onClick,
        colors = CardDefaults.cardColors(containerColor = Color(0xFF4CAF50)),
        elevation = CardDefaults.cardElevation(defaultElevation = 8.dp),
        shape = RoundedCornerShape(16.dp)
    ) {
        Column(
            modifier = Modifier.padding(24.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Text(
                text = text,
                fontSize = 24.sp,
                fontWeight = FontWeight.Bold,
                color = Color.White,
                textAlign = TextAlign.Center
            )
            Text(
                text = description,
                fontSize = 14.sp,
                color = Color.White,
                textAlign = TextAlign.Center,
                modifier = Modifier.padding(top = 8.dp)
            )
        }
    }
}

@Preview(showBackground = true)
@Composable
fun MainMenuScreenPreview() {
    DyslexiaAppTheme {
        MainMenuScreen(
            onLettersClick = {},
            onNumbersClick = {},
            onWordsClick = {},
            onSettingsClick = {}
        )
    }
}