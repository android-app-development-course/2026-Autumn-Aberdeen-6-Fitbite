package com.group6.fitbite.ui

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color

val Canvas = Color(0xFFF5F2E9)
val Paper = Color(0xFFFFFEF9)
val Ink = Color(0xFF18221D)
val Forest = Color(0xFF133E32)
val Leaf = Color(0xFFD7F36A)
val Coral = Color(0xFFF1785C)
val Lilac = Color(0xFFBFC3FF)
val Muted = Color(0xFF778078)
val Line = Color(0xFFE8E4D8)
val PaleGreen = Color(0xFFE6EDDF)
val PaleCoral = Color(0xFFFFE6DC)

@Composable
fun FitBiteTheme(content: @Composable () -> Unit) {
    MaterialTheme(
        colorScheme = lightColorScheme(
            primary = Forest,
            onPrimary = Color.White,
            secondary = Coral,
            onSecondary = Ink,
            background = Canvas,
            surface = Paper,
            onSurface = Ink,
            error = Coral
        ),
        content = content
    )
}
