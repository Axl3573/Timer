package com.example.timer.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.timer.UserPreferences
import com.example.timer.ui.components.AppText
import com.example.timer.ui.components.BackButtonBar
import com.example.timer.ui.components.PrimaryButton

private val FavoriteColorOptions = listOf(
    "Morado" to "#6A1B9A",
    "Azul" to "#1565C0",
    "Turquesa" to "#00897B",
    "Verde" to "#2E7D32",
    "Naranja" to "#EF6C00",
    "Rojo" to "#C62828",
    "Rosa" to "#AD1457",
    "Índigo" to "#283593"
)

@Composable
fun PreferencesScreen(
    initialPreferences: UserPreferences?,
    isFirstRun: Boolean,
    onBack: () -> Unit,
    onSave: (UserPreferences) -> Boolean
) {
    var name by remember(initialPreferences) {
        mutableStateOf(initialPreferences?.name.orEmpty())
    }
    var favoriteColor by remember(initialPreferences) {
        mutableStateOf(initialPreferences?.favoriteColor ?: FavoriteColorOptions.first().second)
    }
    var errorMessage by remember { mutableStateOf("") }
    val accent = Color(android.graphics.Color.parseColor(favoriteColor))

    Column(
        modifier = Modifier
            .fillMaxSize()
            .statusBarsPadding()
            .navigationBarsPadding()
    ) {
        Column(
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(24.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center
        ) {
            Card(
                modifier = Modifier
                    .fillMaxWidth()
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
                    modifier = Modifier.padding(24.dp),
                    verticalArrangement = Arrangement.spacedBy(20.dp)
                ) {
                    AppText(
                        text = if (isFirstRun) "¡Te damos la bienvenida!" else "Opciones",
                        fontSize = 20,
                        fontWeight = FontWeight.Bold,
                        textAlign = TextAlign.Center,
                        modifier = Modifier.fillMaxWidth()
                    )
                    OutlinedTextField(
                        value = name,
                        onValueChange = { name = it },
                        label = { Text("¿Cómo te llamas?", fontSize = 20.sp) },
                        modifier = Modifier
                            .fillMaxWidth()
                            .shadow(
                                8.dp,
                                RoundedCornerShape(18.dp),
                                ambientColor = accent.copy(alpha = 0.4f),
                                spotColor = accent.copy(alpha = 0.4f)
                            ),
                        textStyle = TextStyle(fontSize = 20.sp),
                        singleLine = true
                    )
                    AppText(
                        text = "Elige tu color favorito",
                        fontSize = 20,
                        fontWeight = FontWeight.Medium
                    )
                    FavoriteColorOptions.chunked(4).forEach { colorRow ->
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceEvenly
                        ) {
                            colorRow.forEach { (label, hex) ->
                                val swatch = Color(
                                    android.graphics.Color.parseColor(hex)
                                )
                                Column(
                                    horizontalAlignment = Alignment.CenterHorizontally,
                                    modifier = Modifier
                                        .clickable { favoriteColor = hex }
                                        .padding(4.dp)
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .size(44.dp)
                                            .clip(CircleShape)
                                            .background(swatch)
                                            .border(
                                                width = if (favoriteColor == hex) 4.dp else 1.dp,
                                                color = if (favoriteColor == hex) Color.Black else Color.LightGray,
                                                shape = CircleShape
                                            )
                                    )
                                    Text(label, fontSize = 20.sp)
                                }
                            }
                        }
                    }
                    if (errorMessage.isNotEmpty()) {
                        Text(errorMessage, color = Color(0xFFB00020), fontSize = 20.sp)
                    }
                    PrimaryButton(
                        label = "Guardar",
                        onClick = {
                            if (name.isBlank()) {
                                errorMessage = "Introduce tu nombre para continuar."
                            } else {
                                val saved = onSave(
                                    UserPreferences(
                                        name = name.trim(),
                                        favoriteColor = favoriteColor
                                    )
                                )
                                if (!saved) {
                                    errorMessage = "No se pudieron guardar tus preferencias."
                                }
                            }
                        },
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            }
        }
        if (!isFirstRun) {
            BackButtonBar(onBack = onBack)
        }
    }
}
