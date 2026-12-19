package com.example.features.services

import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.AcUnit
import androidx.compose.material.icons.outlined.BatteryChargingFull
import androidx.compose.material.icons.outlined.Bolt
import androidx.compose.material.icons.outlined.Build
import androidx.compose.material.icons.outlined.CarRepair
import androidx.compose.material.icons.outlined.DirectionsCar
import androidx.compose.material.icons.outlined.Engineering
import androidx.compose.material.icons.outlined.FormatPaint
import androidx.compose.material.icons.outlined.LocalCarWash
import androidx.compose.material.icons.outlined.MiscellaneousServices
import androidx.compose.material.icons.outlined.OilBarrel
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material.icons.outlined.TireRepair
import androidx.compose.material.icons.outlined.Tune
import androidx.compose.material.icons.outlined.TwoWheeler
import androidx.compose.ui.graphics.vector.ImageVector
import java.text.NumberFormat
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

fun serviceIconForKey(key: String): ImageVector = when (key.lowercase(Locale.US)) {
    "engineering" -> Icons.Outlined.Engineering
    "oil" -> Icons.Outlined.OilBarrel
    "brake" -> Icons.Outlined.CarRepair
    "settings" -> Icons.Outlined.Settings
    "ac" -> Icons.Outlined.AcUnit
    "battery" -> Icons.Outlined.BatteryChargingFull
    "electrical" -> Icons.Outlined.Bolt
    "wheel" -> Icons.Outlined.Tune
    "suspension" -> Icons.Outlined.Tune
    "wash" -> Icons.Outlined.LocalCarWash
    "paint" -> Icons.Outlined.FormatPaint
    "tyre" -> Icons.Outlined.TireRepair
    "bike" -> Icons.Outlined.TwoWheeler
    "car" -> Icons.Outlined.DirectionsCar
    "misc" -> Icons.Outlined.MiscellaneousServices
    else -> Icons.Outlined.Build
}

fun formatServiceMoney(amount: Double): String {
    val nf = NumberFormat.getCurrencyInstance(Locale("en", "IN"))
    nf.maximumFractionDigits = if (amount % 1.0 == 0.0) 0 else 2
    return nf.format(amount)
}

fun formatServiceDate(ms: Long): String {
    if (ms <= 0L) return "Not set"
    return SimpleDateFormat("dd MMM yyyy", Locale.US).format(Date(ms))
}
