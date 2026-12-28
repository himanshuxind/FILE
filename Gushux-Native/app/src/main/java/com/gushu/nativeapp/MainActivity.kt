package com.gushu.nativeapp

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContent { GushuxNativeApp() }
    }
}

@Composable
private fun GushuxNativeApp() {
    MaterialTheme(colorScheme = darkColorScheme(
        background = Color(0xFF08090B),
        surface = Color(0xFF111318),
        primary = Color(0xFFB8F36B),
        onBackground = Color(0xFFF4F5F2),
        onSurface = Color(0xFFF4F5F2)
    )) {
        Surface(modifier = Modifier.fillMaxSize(), color = MaterialTheme.colorScheme.background) {
            Column(
                modifier = Modifier.fillMaxSize().padding(24.dp),
                verticalArrangement = Arrangement.Center,
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Text("Gushux", fontSize = 34.sp, fontWeight = FontWeight.SemiBold)
                Text(
                    "Native Android foundation",
                    modifier = Modifier.padding(top = 8.dp),
                    color = Color(0xFF9A9DA5)
                )
                Text(
                    "Feature parity implementation is in progress.",
                    modifier = Modifier.padding(top = 20.dp),
                    color = Color(0xFFB8F36B)
                )
            }
        }
    }
}
