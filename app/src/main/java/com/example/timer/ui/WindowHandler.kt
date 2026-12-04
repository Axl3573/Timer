package com.example.timer.ui

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import com.example.timer.MedicationDatabase
import com.example.timer.ui.screens.AssignScreen
import com.example.timer.ui.screens.HomeScreen
import com.example.timer.ui.screens.MedicationListScreen
import com.example.timer.ui.screens.PreferencesScreen

private val DefaultAccent = Color(0xFF6A1B9A)

private enum class Window {
    WELCOME,
    HOME,
    ASSIGN,
    LIST,
    SETTINGS
}

@Composable
fun WindowHandler(database: MedicationDatabase) {
    val storedPreferences = remember { database.getPreferences() }
    var userPreferences by remember { mutableStateOf(storedPreferences) }
    var window by remember {
        mutableStateOf(if (storedPreferences == null) Window.WELCOME else Window.HOME)
    }
    var medicationRevision by remember { mutableStateOf(0) }

    BackHandler(
        enabled = window == Window.SETTINGS || window == Window.ASSIGN || window == Window.LIST
    ) {
        window = Window.HOME
    }

    val accent = userPreferences?.favoriteColor
        ?.let { Color(android.graphics.Color.parseColor(it)) }
        ?: DefaultAccent

    MaterialTheme(
        colorScheme = MaterialTheme.colorScheme.copy(
            primary = accent,
            onPrimary = Color.White,
            secondary = accent,
            onSecondary = Color.White,
            background = Color.White,
            onBackground = Color.Black,
            surface = Color.White,
            onSurface = Color.Black
        )
    ) {
        Surface(modifier = Modifier.fillMaxSize(), color = Color.White) {
            when (window) {
                Window.WELCOME, Window.SETTINGS -> PreferencesScreen(
                    initialPreferences = userPreferences,
                    isFirstRun = window == Window.WELCOME,
                    onBack = { window = Window.HOME },
                    onSave = { updatedPreferences ->
                        if (database.savePreferences(updatedPreferences)) {
                            userPreferences = updatedPreferences
                            window = Window.HOME
                            true
                        } else {
                            false
                        }
                    }
                )

                Window.HOME -> HomeScreen(
                    userName = userPreferences?.name.orEmpty(),
                    onAssign = { window = Window.ASSIGN },
                    onList = { window = Window.LIST },
                    onSettings = { window = Window.SETTINGS }
                )

                Window.ASSIGN -> AssignScreen(
                    database = database,
                    onAccepted = {
                        medicationRevision++
                        window = Window.LIST
                    },
                    onBack = { window = Window.HOME }
                )

                Window.LIST -> MedicationListScreen(
                    database = database,
                    revision = medicationRevision,
                    onBack = { window = Window.HOME }
                )
            }
        }
    }
}
