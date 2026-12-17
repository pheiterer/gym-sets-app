package com.example.wearostrainingmanagement.presentation.theme

import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.wear.compose.material3.ColorScheme
import androidx.wear.compose.material3.MaterialTheme

private val Lilac = Color(0xFFAFA9EC)
private val LilacDark = Color(0xFF26215C)
private val LilacContainer = Color(0xFF3C3489)
private val LilacOnContainer = Color(0xFFCECBF6)

/** Accent used during the last seconds of rest. */
val WarningAmber = Color(0xFFEF9F27)
val OnWarningAmber = Color(0xFF412402)

/** Recency colors for muscle groups: fresh, due, overdue. */
val RecencyFresh = Color(0xFF97C459)
val RecencyDue = Color(0xFFEF9F27)
val RecencyOverdue = Color(0xFFE24B4A)

private val GymSetsColorScheme = ColorScheme(
    primary = Lilac,
    primaryDim = Color(0xFF7F77DD),
    primaryContainer = LilacContainer,
    onPrimary = LilacDark,
    onPrimaryContainer = LilacOnContainer,
)

@Composable
fun GymSetsTheme(content: @Composable () -> Unit) {
    MaterialTheme(colorScheme = GymSetsColorScheme, content = content)
}
