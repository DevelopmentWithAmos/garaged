package com.example.core.widgets

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.ui.theme.CardSurface
import com.example.ui.theme.ElectricBlue
import com.example.ui.theme.GarageFlowGradients
import com.example.ui.theme.GarageFlowRadius
import com.example.ui.theme.HairlineBorder
import com.example.ui.theme.PrimaryNavy

@Composable
fun PrimaryButton(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    isLoading: Boolean = false,
    leadingIcon: ImageVector? = null
) {
    Button(
        onClick = onClick,
        enabled = enabled && !isLoading,
        modifier = modifier.heightIn(min = 50.dp),
        shape = RoundedCornerShape(GarageFlowRadius.sm),
        colors = ButtonDefaults.buttonColors(
            containerColor = PrimaryNavy,
            contentColor = Color.White,
            disabledContainerColor = PrimaryNavy.copy(alpha = 0.45f),
            disabledContentColor = Color.White.copy(alpha = 0.85f)
        ),
        elevation = ButtonDefaults.buttonElevation(
            defaultElevation = 2.dp,
            pressedElevation = 0.dp
        ),
        contentPadding = PaddingValues(horizontal = 20.dp, vertical = 12.dp)
    ) {
        ButtonContent(
            text = text,
            tint = Color.White,
            isLoading = isLoading,
            leadingIcon = leadingIcon
        )
    }
}

@Composable
fun SecondaryButton(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    leadingIcon: ImageVector? = null
) {
    OutlinedButton(
        onClick = onClick,
        enabled = enabled,
        modifier = modifier.heightIn(min = 50.dp),
        shape = RoundedCornerShape(GarageFlowRadius.sm),
        border = BorderStroke(1.dp, if (enabled) HairlineBorder else HairlineBorder.copy(alpha = 0.6f)),
        colors = ButtonDefaults.outlinedButtonColors(
            containerColor = CardSurface.copy(alpha = 0.90f),
            contentColor = PrimaryNavy
        ),
        contentPadding = PaddingValues(horizontal = 18.dp, vertical = 12.dp)
    ) {
        ButtonContent(
            text = text,
            tint = if (enabled) PrimaryNavy else PrimaryNavy.copy(alpha = 0.5f),
            isLoading = false,
            leadingIcon = leadingIcon
        )
    }
}

@Composable
fun GradientButton(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    isLoading: Boolean = false,
    leadingIcon: ImageVector? = null,
    brush: Brush = GarageFlowGradients.BrandPrimary
) {
    val shape = RoundedCornerShape(GarageFlowRadius.sm)
    val effectiveAlpha = if (enabled && !isLoading) 1f else 0.55f

    Box(
        modifier = modifier
            .heightIn(min = 52.dp)
            .shadow(
                elevation = if (enabled) 10.dp else 0.dp,
                shape = shape,
                ambientColor = ElectricBlue.copy(alpha = 0.30f),
                spotColor = ElectricBlue.copy(alpha = 0.34f)
            )
            .clip(shape)
            .background(brush = brush, alpha = effectiveAlpha)
            .clickable(enabled = enabled && !isLoading, onClick = onClick)
            .padding(horizontal = 22.dp, vertical = 14.dp),
        contentAlignment = Alignment.Center
    ) {
        Row(
            horizontalArrangement = Arrangement.Center,
            verticalAlignment = Alignment.CenterVertically
        ) {
            ButtonContent(
                text = text,
                tint = Color.White,
                isLoading = isLoading,
                leadingIcon = leadingIcon
            )
        }
    }
}

@Composable
private fun ButtonContent(
    text: String,
    tint: Color,
    isLoading: Boolean,
    leadingIcon: ImageVector?
) {
    if (isLoading) {
        CircularProgressIndicator(
            modifier = Modifier.size(18.dp),
            strokeWidth = 2.dp,
            color = tint
        )
        Spacer(modifier = Modifier.width(8.dp))
    } else if (leadingIcon != null) {
        Icon(
            imageVector = leadingIcon,
            contentDescription = null,
            modifier = Modifier.size(18.dp),
            tint = tint
        )
        Spacer(modifier = Modifier.width(8.dp))
    }
    Text(
        text = text,
        style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.SemiBold),
        color = tint,
        maxLines = 1
    )
}
