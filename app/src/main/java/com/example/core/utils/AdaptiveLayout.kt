package com.example.core.utils

import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp

enum class WindowWidthClass {
    Compact,
    Medium,
    Expanded
}

fun calculateWindowWidthClass(maxWidth: Dp): WindowWidthClass = when {
    maxWidth < 600.dp -> WindowWidthClass.Compact
    maxWidth < 840.dp -> WindowWidthClass.Medium
    else -> WindowWidthClass.Expanded
}

fun contentMaxWidth(widthClass: WindowWidthClass): Dp = when (widthClass) {
    WindowWidthClass.Compact -> 600.dp
    WindowWidthClass.Medium -> 760.dp
    WindowWidthClass.Expanded -> 1040.dp
}
