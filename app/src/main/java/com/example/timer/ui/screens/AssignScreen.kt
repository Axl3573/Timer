package com.example.timer.ui.screens

import android.app.DatePickerDialog
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.timer.Medication
import com.example.timer.MedicationDatabase
import com.example.timer.scheduleMedication
import com.example.timer.ui.components.AssignmentScaffold
import java.util.Calendar

@Composable
fun AssignScreen(
    database: MedicationDatabase,
    onAccepted: () -> Unit,
    onBack: () -> Unit
) {
    val context = LocalContext.current
    val accent = MaterialTheme.colorScheme.primary
    var name by remember { mutableStateOf("") }
    var dose by remember { mutableStateOf("") }
    var daily by remember { mutableStateOf(false) }
    var selectedDateMillis by remember { mutableStateOf<Long?>(null) }
    var timeText by remember { mutableStateOf("") }
    var frequencyText by remember { mutableStateOf("") }
    var errorText by remember { mutableStateOf("") }

    AssignmentScaffold(onBack = onBack) {
        Card(
            modifier = Modifier
                .fillMaxSize()
                .padding(16.dp)
                .shadow(
                    12.dp,
                    RoundedCornerShape(24.dp),
                    ambientColor = accent.copy(alpha = 0.35f),
                    spotColor = accent.copy(alpha = 0.35f)
                ),
            shape = RoundedCornerShape(24.dp),
            colors = CardDefaults.cardColors(containerColor = Color.White)
        ) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .verticalScroll(rememberScrollState())
                    .padding(24.dp),
                verticalArrangement = Arrangement.spacedBy(16.dp)
            ) {
                OutlinedTextField(
                    value = name,
                    onValueChange = { name = it },
                    label = { Text("Nombre del medicamento", fontSize = 20.sp) },
                    modifier = Modifier.fillMaxWidth(),
                    textStyle = TextStyle(fontSize = 20.sp)
                )
                OutlinedTextField(
                    value = dose,
                    onValueChange = { dose = it },
                    label = { Text("Dosis", fontSize = 20.sp) },
                    modifier = Modifier.fillMaxWidth(),
                    textStyle = TextStyle(fontSize = 20.sp)
                )

                Row(verticalAlignment = Alignment.CenterVertically) {
                    Checkbox(
                        checked = daily,
                        onCheckedChange = { daily = it }
                    )
                    Text("Medicamento diario", fontSize = 20.sp)
                }

                if (daily) {
                    Button(
                        onClick = {
                            val calendar = Calendar.getInstance()
                            selectedDateMillis?.let { calendar.timeInMillis = it }
                            DatePickerDialog(
                                context,
                                { _, year, month, day ->
                                    val selected = Calendar.getInstance().apply {
                                        set(year, month, day, 0, 0, 0)
                                        set(Calendar.MILLISECOND, 0)
                                    }
                                    selectedDateMillis = selected.timeInMillis
                                },
                                calendar.get(Calendar.YEAR),
                                calendar.get(Calendar.MONTH),
                                calendar.get(Calendar.DAY_OF_MONTH)
                            ).show()
                        },
                        modifier = Modifier
                            .fillMaxWidth()
                            .shadow(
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
                        val dateText = selectedDateMillis?.let {
                            val c = Calendar.getInstance().apply { timeInMillis = it }
                            "${c.get(Calendar.DAY_OF_MONTH)}/${c.get(Calendar.MONTH) + 1}/${c.get(Calendar.YEAR)}"
                        } ?: "Seleccionar día"
                        Text(dateText, fontSize = 20.sp)
                    }

                    OutlinedTextField(
                        value = timeText,
                        onValueChange = { timeText = it },
                        label = { Text("Hora (HH:mm)", fontSize = 20.sp) },
                        modifier = Modifier
                            .fillMaxWidth()
                            .shadow(
                                8.dp,
                                RoundedCornerShape(18.dp),
                                ambientColor = accent.copy(alpha = 0.4f),
                                spotColor = accent.copy(alpha = 0.4f)
                            ),
                        textStyle = TextStyle(fontSize = 20.sp)
                    )
                } else {
                    OutlinedTextField(
                        value = frequencyText,
                        onValueChange = { frequencyText = it },
                        label = { Text("Frecuencia de uso (horas)", fontSize = 20.sp) },
                        modifier = Modifier.fillMaxWidth(),
                        textStyle = TextStyle(fontSize = 20.sp)
                    )
                }

                if (errorText.isNotEmpty()) {
                    Text(errorText, color = Color(0xFFB00020), fontSize = 20.sp)
                }

                Button(
                    onClick = {
                        val timeParts = timeText.split(":")
                        val hour =
                            if (daily && timeParts.size == 2) timeParts[0].toIntOrNull() else null
                        val minute =
                            if (daily && timeParts.size == 2) timeParts[1].toIntOrNull() else null
                        val valid24HourTime =
                            timeText.matches(Regex("(?:[01]\\d|2[0-3]):[0-5]\\d"))
                        val frequency = frequencyText.toIntOrNull()

                        if (name.isBlank() || dose.isBlank()) {
                            errorText = "Complete el nombre y la dosis."
                        } else if (daily && (
                                selectedDateMillis == null ||
                                    !valid24HourTime ||
                                    hour == null ||
                                    minute == null ||
                                    hour !in 0..23 ||
                                    minute !in 0..59
                                )
                        ) {
                            errorText = "Seleccione el día y una hora válida (HH:mm)."
                        } else if (!daily && (frequency == null || frequency <= 0)) {
                            errorText = "Ingrese una frecuencia válida en horas."
                        } else {
                            val nextMillis = if (daily) {
                                val trigger = Calendar.getInstance().apply {
                                    val date = Calendar.getInstance().apply {
                                        timeInMillis = selectedDateMillis!!
                                    }
                                    set(Calendar.YEAR, date.get(Calendar.YEAR))
                                    set(Calendar.MONTH, date.get(Calendar.MONTH))
                                    set(Calendar.DAY_OF_MONTH, date.get(Calendar.DAY_OF_MONTH))
                                    set(Calendar.HOUR_OF_DAY, hour!!)
                                    set(Calendar.MINUTE, minute!!)
                                    set(Calendar.SECOND, 0)
                                    set(Calendar.MILLISECOND, 0)
                                }
                                if (trigger.timeInMillis <= System.currentTimeMillis()) {
                                    trigger.add(Calendar.DAY_OF_YEAR, 1)
                                }
                                trigger.timeInMillis
                            } else {
                                System.currentTimeMillis() + frequency!! * 60 * 60 * 1000L
                            }

                            val medication = Medication(
                                name = name.trim(),
                                dose = dose.trim(),
                                daily = daily,
                                dateMillis = if (daily) selectedDateMillis else null,
                                timeText = if (daily) timeText else null,
                                frequencyHours = if (daily) null else frequency,
                                nextMillis = nextMillis
                            )
                            val id = database.insert(medication)
                            if (id < 0L) {
                                errorText = "No se pudo guardar el medicamento."
                            } else {
                                scheduleMedication(context, medication.copy(id = id))
                                onAccepted()
                            }
                        }
                    },
                    modifier = Modifier
                        .fillMaxWidth()
                        .shadow(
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
                    Text("Aceptar", fontSize = 20.sp)
                }
            }
        }
    }
}
