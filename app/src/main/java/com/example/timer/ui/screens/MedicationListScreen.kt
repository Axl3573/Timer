package com.example.timer.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.statusBarsPadding
import com.example.timer.MedicationDatabase
import com.example.timer.cancelMedication
import com.example.timer.ui.components.AppText
import com.example.timer.ui.components.BackButtonBar
import com.example.timer.ui.components.ScreenHeader
import kotlinx.coroutines.delay

@Composable
fun MedicationListScreen(
    database: MedicationDatabase,
    revision: Int,
    onBack: () -> Unit
) {
    val context = LocalContext.current
    val accent = MaterialTheme.colorScheme.primary
    var medications by remember(revision) { mutableStateOf(database.getAll()) }
    var selectedId by remember { mutableStateOf<Long?>(null) }
    var nowMillis by remember { mutableStateOf(System.currentTimeMillis()) }
    var errorMessage by remember { mutableStateOf("") }

    LaunchedEffect(Unit) {
        var lastDatabaseRefresh = System.currentTimeMillis()
        while (true) {
            nowMillis = System.currentTimeMillis()
            if (nowMillis - lastDatabaseRefresh >= 10_000L) {
                medications = database.getAll()
                lastDatabaseRefresh = nowMillis
            }
            delay(1_000L)
        }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .statusBarsPadding()
            .navigationBarsPadding()
    ) {
        ScreenHeader(title = "Medicamentos")
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .weight(1f)
        ) {
            if (medications.isEmpty()) {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(16.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Card(
                        modifier = Modifier
                            .fillMaxWidth()
                            .shadow(
                                10.dp,
                                RoundedCornerShape(20.dp),
                                ambientColor = accent.copy(alpha = 0.35f),
                                spotColor = accent.copy(alpha = 0.35f)
                            ),
                        shape = RoundedCornerShape(20.dp),
                        colors = CardDefaults.cardColors(containerColor = Color.White)
                    ) {
                        AppText(
                            "No hay medicamentos registrados.",
                            fontSize = 20,
                            textAlign = TextAlign.Center,
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(24.dp)
                        )
                    }
                }
            } else {
                LazyColumn(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(16.dp),
                    contentPadding = PaddingValues(bottom = 16.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    items(medications, key = { it.id }) { medication ->
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .shadow(
                                    10.dp,
                                    RoundedCornerShape(20.dp),
                                    ambientColor = accent.copy(alpha = 0.35f),
                                    spotColor = accent.copy(alpha = 0.35f)
                                )
                                .clip(RoundedCornerShape(20.dp))
                                .background(accent.copy(alpha = 0.1f))
                                .clickable {
                                    selectedId =
                                        if (selectedId == medication.id) null else medication.id
                                }
                                .padding(16.dp)
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        medication.name,
                                        fontSize = 20.sp,
                                        fontWeight = FontWeight.Bold
                                    )
                                    Text("Dosis: ${medication.dose}", fontSize = 20.sp)
                                    Text(
                                        if (medication.daily) {
                                            "Diario a las ${medication.timeText}"
                                        } else {
                                            "Cada ${medication.frequencyHours} horas"
                                        },
                                        fontSize = 20.sp
                                    )
                                    val remainingMillis =
                                        (medication.nextMillis - nowMillis).coerceAtLeast(0L)
                                    val totalSeconds = remainingMillis / 1_000L
                                    val days = totalSeconds / 86_400L
                                    val hours = (totalSeconds / 3_600L) % 24
                                    val minutes = (totalSeconds / 60L) % 60
                                    val seconds = totalSeconds % 60
                                    val countdown = if (days > 0) {
                                        "%d d %02d:%02d:%02d".format(
                                            days,
                                            hours,
                                            minutes,
                                            seconds
                                        )
                                    } else {
                                        "%02d:%02d:%02d".format(hours, minutes, seconds)
                                    }
                                    Text(
                                        "Próxima notificación en: $countdown",
                                        fontSize = 20.sp,
                                        color = accent
                                    )
                                }

                                if (selectedId == medication.id) {
                                    Button(
                                        onClick = {
                                            if (database.delete(medication.id)) {
                                                cancelMedication(context, medication.id)
                                                medications = database.getAll()
                                                selectedId = null
                                                errorMessage = ""
                                            } else {
                                                errorMessage =
                                                    "No se pudo eliminar el medicamento."
                                            }
                                        },
                                        modifier = Modifier.shadow(
                                            8.dp,
                                            RoundedCornerShape(18.dp),
                                            ambientColor = accent.copy(alpha = 0.4f),
                                            spotColor = accent.copy(alpha = 0.4f)
                                        ),
                                        shape = RoundedCornerShape(18.dp),
                                        colors = ButtonDefaults.buttonColors(
                                            containerColor = accent,
                                            contentColor = Color.White
                                        )
                                    ) {
                                        Text("X", fontSize = 20.sp)
                                    }
                                }
                            }
                        }
                    }
                    if (errorMessage.isNotEmpty()) {
                        item {
                            Text(errorMessage, color = Color(0xFFB00020), fontSize = 20.sp)
                        }
                    }
                }
            }
        }
        BackButtonBar(onBack = onBack)
    }
}
