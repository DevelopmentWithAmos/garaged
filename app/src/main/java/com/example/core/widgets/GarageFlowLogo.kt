package com.example.core.widgets

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.ui.theme.ElectricBlue
import com.example.ui.theme.LightBlue
import com.example.ui.theme.PrimaryNavy
import com.example.ui.theme.PrimaryNavyDark
import com.example.ui.theme.SecondaryText

enum class GarageFlowLogoVariant {
    MARK_ONLY,
    HORIZONTAL,
    VERTICAL_SPLASH
}

@Composable
fun GarageFlowLogo(
    modifier: Modifier = Modifier,
    variant: GarageFlowLogoVariant = GarageFlowLogoVariant.HORIZONTAL,
    markSize: Dp = if (variant == GarageFlowLogoVariant.VERTICAL_SPLASH) 88.dp else 38.dp,
    showTagline: Boolean = variant == GarageFlowLogoVariant.VERTICAL_SPLASH
) {
    val description = "GarageFlow logo"
    when (variant) {
        GarageFlowLogoVariant.MARK_ONLY -> {
            GarageFlowMark(
                size = markSize,
                modifier = modifier.semantics { contentDescription = description }
            )
        }

        GarageFlowLogoVariant.HORIZONTAL -> {
            Row(
                modifier = modifier.semantics { contentDescription = description },
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                GarageFlowMark(size = markSize)
                Column {
                    Text(
                        text = buildAnnotatedString {
                            withStyle(SpanStyle(color = PrimaryNavy, fontWeight = FontWeight.Bold)) {
                                append("Garage")
                            }
                            withStyle(SpanStyle(color = ElectricBlue, fontWeight = FontWeight.Bold)) {
                                append("Flow")
                            }
                        },
                        style = MaterialTheme.typography.titleLarge.copy(
                            fontSize = 20.sp,
                            letterSpacing = (-0.5).sp
                        )
                    )
                    if (showTagline) {
                        Text(
                            text = "Smart Garage. Smarter Management.",
                            style = MaterialTheme.typography.bodySmall,
                            color = SecondaryText
                        )
                    }
                }
            }
        }

        GarageFlowLogoVariant.VERTICAL_SPLASH -> {
            Column(
                modifier = modifier.semantics { contentDescription = description },
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                GarageFlowMark(size = markSize, elevated = true)
                Spacer(modifier = Modifier.height(22.dp))
                Text(
                    text = buildAnnotatedString {
                        withStyle(SpanStyle(color = PrimaryNavy, fontWeight = FontWeight.ExtraBold)) {
                            append("Garage")
                        }
                        withStyle(SpanStyle(color = ElectricBlue, fontWeight = FontWeight.ExtraBold)) {
                            append("Flow")
                        }
                    },
                    style = MaterialTheme.typography.displayLarge.copy(
                        fontSize = 36.sp,
                        letterSpacing = (-1.0).sp
                    )
                )
                if (showTagline) {
                    Spacer(modifier = Modifier.height(8.dp))
                    Text(
                        text = "Smart Garage. Smarter Management.",
                        style = MaterialTheme.typography.bodyLarge.copy(
                            fontWeight = FontWeight.Medium,
                            letterSpacing = 0.1.sp
                        ),
                        color = SecondaryText
                    )
                }
            }
        }
    }
}

@Composable
private fun GarageFlowMark(
    size: Dp,
    elevated: Boolean = false,
    modifier: Modifier = Modifier
) {
    val cornerRadius = size * 0.27f
    val shape = RoundedCornerShape(cornerRadius)
    Box(
        modifier = modifier
            .size(size)
            .then(
                if (elevated) {
                    Modifier.shadow(
                        elevation = 24.dp,
                        shape = shape,
                        ambientColor = ElectricBlue.copy(alpha = 0.35f),
                        spotColor = ElectricBlue.copy(alpha = 0.40f)
                    )
                } else {
                    Modifier.shadow(
                        elevation = 6.dp,
                        shape = shape,
                        ambientColor = PrimaryNavy.copy(alpha = 0.18f),
                        spotColor = ElectricBlue.copy(alpha = 0.20f)
                    )
                }
            )
            .clip(shape)
            .background(
                brush = Brush.linearGradient(
                    colors = listOf(PrimaryNavy, PrimaryNavyDark)
                )
            ),
        contentAlignment = Alignment.Center
    ) {
        Canvas(modifier = Modifier.size(size * 0.70f)) {
            val w = this.size.width
            val h = this.size.height

            // Subtle electric radial accent inside emblem
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(ElectricBlue.copy(alpha = 0.32f), Color.Transparent),
                    center = Offset(w * 0.78f, h * 0.24f),
                    radius = w * 0.65f
                ),
                radius = w * 0.65f,
                center = Offset(w * 0.78f, h * 0.24f)
            )

            // Outer shield-G geometric silhouette
            val shieldPath = Path().apply {
                moveTo(w * 0.80f, h * 0.24f)
                cubicTo(w * 0.65f, h * 0.11f, w * 0.35f, h * 0.11f, w * 0.20f, h * 0.22f)
                lineTo(w * 0.20f, h * 0.56f)
                cubicTo(w * 0.20f, h * 0.76f, w * 0.38f, h * 0.86f, w * 0.50f, h * 0.91f)
                cubicTo(w * 0.66f, h * 0.85f, w * 0.80f, h * 0.72f, w * 0.80f, h * 0.52f)
            }
            drawPath(
                path = shieldPath,
                color = Color.White,
                style = Stroke(
                    width = w * 0.135f,
                    cap = StrokeCap.Round,
                    join = StrokeJoin.Round
                )
            )

            // Upper dynamic white airflow ribbon forming the G crossbar
            val whiteWave = Path().apply {
                moveTo(w * 0.36f, h * 0.74f)
                cubicTo(w * 0.44f, h * 0.52f, w * 0.62f, h * 0.46f, w * 0.89f, h * 0.42f)
            }
            drawPath(
                path = whiteWave,
                color = Color.White,
                style = Stroke(width = w * 0.09f, cap = StrokeCap.Round)
            )

            // Electric blue core flow stroke
            val blueWave = Path().apply {
                moveTo(w * 0.42f, h * 0.80f)
                cubicTo(w * 0.50f, h * 0.60f, w * 0.66f, h * 0.54f, w * 0.87f, h * 0.51f)
            }
            drawPath(
                path = blueWave,
                brush = Brush.linearGradient(listOf(ElectricBlue, LightBlue)),
                style = Stroke(width = w * 0.085f, cap = StrokeCap.Round)
            )
        }
    }
}
