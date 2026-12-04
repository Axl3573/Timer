package com.example.timer.ui.screens

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.timer.ui.components.AppText
import com.example.timer.ui.components.PrimaryButton

@Composable
fun HomeScreen(
    userName: String,
    onAssign: () -> Unit,
    onList: () -> Unit,
    onSettings: () -> Unit
) {
    val accent = MaterialTheme.colorScheme.primary
    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(24.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.End
        ) {
            IconButton(onClick = onSettings) {
                Text("⚙", fontSize = 20.sp, color = accent)
            }
        }

        Card(
            modifier = Modifier
                .fillMaxWidth()
                .weight(1f)
                .padding(vertical = 12.dp)
                .shadow(
                    14.dp,
                    RoundedCornerShape(24.dp),
                    ambientColor = accent.copy(alpha = 0.45f),
                    spotColor = accent.copy(alpha = 0.45f)
                ),
            shape = RoundedCornerShape(24.dp),
            colors = CardDefaults.cardColors(containerColor = Color.White)
        ) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(24.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.Center
            ) {
                AppText(
                    text = if (userName.isBlank()) "Bienvenido" else "Bienvenido, $userName",
                    fontSize = 20,
                    fontWeight = FontWeight.Bold,
                    textAlign = TextAlign.Center,
                    modifier = Modifier.padding(bottom = 32.dp)
                )
                PrimaryButton(
                    label = "Asignar medicamentos",
                    onClick = onAssign,
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(bottom = 16.dp)
                )
                PrimaryButton(
                    label = "Ver medicamentos",
                    onClick = onList,
                    modifier = Modifier.fillMaxWidth()
                )
            }
        }
    }
}
