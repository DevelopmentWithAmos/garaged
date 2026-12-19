package com.example.features.foundation

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.CloudOff
import androidx.compose.material.icons.outlined.ContentCopy
import androidx.compose.material.icons.outlined.Storage
import androidx.compose.material.icons.outlined.Terminal
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.core.constants.AppConstants
import com.example.core.widgets.BadgeTone
import com.example.core.widgets.GlassCard
import com.example.core.widgets.PrimaryButton
import com.example.core.widgets.SectionHeader
import com.example.core.widgets.StatusBadge
import com.example.ui.theme.ElectricBlue
import com.example.ui.theme.ElectricBlueSoft
import com.example.ui.theme.GarageFlowRadius
import com.example.ui.theme.GarageFlowSpacing
import com.example.ui.theme.HairlineBorder
import com.example.ui.theme.MainText
import com.example.ui.theme.PrimaryNavy
import com.example.ui.theme.SecondaryText
import com.example.ui.theme.StatusWarning
import com.example.ui.theme.StatusWarningBg
import com.example.ui.theme.StatusWarningBorder
import com.example.ui.theme.SurfaceMuted

@Composable
fun FirebaseTab(
    uiState: FoundationUiState,
    onTestConnection: () -> Unit,
    onCopied: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current

    LazyColumn(
        modifier = modifier.fillMaxSize(),
        contentPadding = PaddingValues(
            start = GarageFlowSpacing.screenHorizontal,
            end = GarageFlowSpacing.screenHorizontal,
            top = GarageFlowSpacing.md,
            bottom = GarageFlowSpacing.bottomNavClearance
        ),
        verticalArrangement = Arrangement.spacedBy(GarageFlowSpacing.md)
    ) {
        // Honest Firebase Connection Status Card
        item {
            GlassCard(
                modifier = Modifier.fillMaxWidth(),
                highlightBlueGlow = true
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .size(48.dp)
                            .clip(RoundedCornerShape(14.dp))
                            .background(com.example.ui.theme.StatusSuccessBg)
                            .border(1.dp, com.example.ui.theme.StatusSuccessBorder, RoundedCornerShape(14.dp)),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.Storage,
                            contentDescription = "Firebase connected",
                            tint = com.example.ui.theme.StatusSuccess,
                            modifier = Modifier.size(24.dp)
                        )
                    }
                    Column(modifier = Modifier.weight(1f)) {
                        StatusBadge(
                            label = "Auth & Firestore Live",
                            tone = BadgeTone.SUCCESS
                        )
                        Spacer(modifier = Modifier.height(6.dp))
                        Text(
                            text = "Firebase Connected",
                            style = MaterialTheme.typography.titleLarge,
                            color = PrimaryNavy
                        )
                    }
                }
                Spacer(modifier = Modifier.height(10.dp))
                Text(
                    text = "Google Sign-In and Cloud Firestore Enterprise are live with verified security rules. Storage, FCM, Cloud Functions, and Email/Password auth require manual Console setup.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = SecondaryText
                )
                if (!uiState.lastConnectionMessage.isNullOrBlank()) {
                    Spacer(modifier = Modifier.height(10.dp))
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(GarageFlowRadius.sm))
                            .background(StatusWarningBg)
                            .border(1.dp, StatusWarningBorder, RoundedCornerShape(GarageFlowRadius.sm))
                            .padding(horizontal = 12.dp, vertical = 10.dp)
                    ) {
                        Text(
                            text = uiState.lastConnectionMessage,
                            style = MaterialTheme.typography.bodySmall,
                            color = MainText
                        )
                    }
                }
                Spacer(modifier = Modifier.height(14.dp))
                PrimaryButton(
                    text = "Test Repository Contract",
                    isLoading = uiState.isTestingConnection,
                    onClick = onTestConnection,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("test_firebase_contract_button")
                )
            }
        }

        // 5 Prepared Firebase Services
        item {
            SectionHeader(
                eyebrow = "Service Contracts",
                title = stringResource(R.string.section_firebase_services),
                subtitle = "FlutterFire-aligned service interfaces wired via ServiceRegistry."
            )
        }

        items(AppConstants.firebaseServices) { service ->
            GlassCard(
                modifier = Modifier.fillMaxWidth(),
                contentPadding = 16.dp
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = service.name,
                            style = MaterialTheme.typography.titleMedium,
                            color = MainText
                        )
                        Text(
                            text = service.packageHint,
                            style = MaterialTheme.typography.labelSmall,
                            color = ElectricBlue
                        )
                    }
                    StatusBadge(
                        label = service.status.label,
                        tone = if (service.status == com.example.data.models.FirebaseConfigState.CONFIGURED) {
                            BadgeTone.SUCCESS
                        } else {
                            BadgeTone.WARNING
                        }
                    )
                }
                Spacer(modifier = Modifier.height(8.dp))
                Text(
                    text = service.purpose,
                    style = MaterialTheme.typography.bodyMedium,
                    color = SecondaryText
                )
            }
        }

        // FlutterFire & Firebase CLI Setup Guide
        item {
            Spacer(modifier = Modifier.height(4.dp))
            SectionHeader(
                eyebrow = "CLI Configuration",
                title = stringResource(R.string.section_firebase_setup),
                subtitle = "Required steps to connect a real Firebase project."
            )
        }

        items(AppConstants.setupSteps) { step ->
            GlassCard(
                modifier = Modifier.fillMaxWidth(),
                contentPadding = 16.dp
            ) {
                Row(
                    verticalAlignment = Alignment.Top,
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .size(30.dp)
                            .clip(RoundedCornerShape(10.dp))
                            .background(ElectricBlueSoft),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = step.stepNumber.toString(),
                            style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                            color = ElectricBlue
                        )
                    }
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = step.title,
                            style = MaterialTheme.typography.titleMedium,
                            color = MainText
                        )
                        Spacer(modifier = Modifier.height(3.dp))
                        Text(
                            text = step.description,
                            style = MaterialTheme.typography.bodyMedium,
                            color = SecondaryText
                        )
                        if (!step.command.isNullOrBlank()) {
                            Spacer(modifier = Modifier.height(8.dp))
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(GarageFlowRadius.sm))
                                    .background(PrimaryNavy)
                                    .padding(start = 12.dp, top = 4.dp, bottom = 4.dp, end = 4.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                                    modifier = Modifier.weight(1f)
                                ) {
                                    Icon(
                                        imageVector = Icons.Outlined.Terminal,
                                        contentDescription = null,
                                        tint = ElectricBlueSoft,
                                        modifier = Modifier.size(16.dp)
                                    )
                                    Text(
                                        text = step.command,
                                        style = MaterialTheme.typography.labelSmall,
                                        color = ElectricBlueSoft,
                                        modifier = Modifier.weight(1f)
                                    )
                                }
                                IconButton(
                                    onClick = {
                                        val clipboard = context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
                                        clipboard.setPrimaryClip(ClipData.newPlainText("GarageFlow CLI", step.command))
                                        onCopied("Copied command to clipboard")
                                    },
                                    modifier = Modifier.testTag("copy_step_${step.stepNumber}")
                                ) {
                                    Icon(
                                        imageVector = Icons.Outlined.ContentCopy,
                                        contentDescription = stringResource(R.string.action_copy_cmd),
                                        tint = ElectricBlueSoft,
                                        modifier = Modifier.size(18.dp)
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }

        // Firestore Collection Schema
        item {
            Spacer(modifier = Modifier.height(4.dp))
            SectionHeader(
                eyebrow = "Multi-Tenant Data",
                title = stringResource(R.string.section_collections),
                subtitle = "Tenant-scoped paths isolated by garageId."
            )
            Spacer(modifier = Modifier.height(10.dp))
            GlassCard(modifier = Modifier.fillMaxWidth()) {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    AppConstants.firestoreCollections.forEach { path ->
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(GarageFlowRadius.xs))
                                .background(SurfaceMuted)
                                .border(1.dp, HairlineBorder, RoundedCornerShape(GarageFlowRadius.xs))
                                .padding(horizontal = 12.dp, vertical = 9.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Outlined.Storage,
                                contentDescription = null,
                                tint = ElectricBlue,
                                modifier = Modifier.size(16.dp)
                            )
                            Text(
                                text = path,
                                style = MaterialTheme.typography.labelSmall,
                                color = MainText
                            )
                        }
                    }
                }
            }
        }
    }
}
