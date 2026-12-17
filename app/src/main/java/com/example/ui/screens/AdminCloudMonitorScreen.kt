package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Tune
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.model.CloudTelemetryStats
import java.util.Locale

@Composable
fun AdminCloudMonitorScreen(
    stats: CloudTelemetryStats,
    onBack: () -> Unit,
    onOpenCloudApiSettings: () -> Unit,
    onReIndexMcqBank: () -> Unit,
    onCleanOldChatLogs: () -> Unit,
    onForceR2MediaPurge: () -> Unit
) {
    var confirmR2PurgeDialog by remember { mutableStateOf(false) }

    val formattedTotalMcqs = remember(stats.totalMcqs) {
        formatIndianNumber(stats.totalMcqs)
    }
    val formattedPurged = remember(stats.mediaPurged90sCount) {
        String.format(Locale.US, "%,d", stats.mediaPurged90sCount)
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(
                Brush.verticalGradient(
                    listOf(Color(0xFF070B14), Color(0xFF0B1120), Color(0xFF070B14))
                )
            )
            .padding(horizontal = 16.dp, vertical = 14.dp)
            .verticalScroll(rememberScrollState()),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        // Top Action Bar: Back + Settings • API & Cloud
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Surface(
                shape = RoundedCornerShape(10.dp),
                color = Color(0xFF131B2E),
                border = BorderStroke(1.dp, Color(0xFF1E293B)),
                modifier = Modifier.clickable { onBack() }
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 7.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(5.dp)
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                        contentDescription = "Back to Admin Command Center",
                        tint = Color(0xFFCBD5E1),
                        modifier = Modifier.size(16.dp)
                    )
                    Text(
                        text = "Hub",
                        color = Color(0xFFCBD5E1),
                        fontSize = 12.sp,
                        fontWeight = FontWeight.SemiBold
                    )
                }
            }

            GlowingSettingsApiCloudPill(onClick = onOpenCloudApiSettings)
        }

        // Screen Title & Subtitle
        Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
            Text(
                text = "Hybrid Cloud & 2L MCQ Monitor",
                color = Color(0xFFF8FAFC),
                fontSize = 23.sp,
                fontWeight = FontWeight.ExtraBold
            )
            Text(
                text = "Supabase + Cloudflare R2/D1 Live Telemetry",
                color = Color(0xFF94A3B8),
                fontSize = 14.sp,
                fontWeight = FontWeight.Medium
            )
        }

        // Card 1: Active Cloud Storage (MCQs & Media)
        Surface(
            shape = RoundedCornerShape(18.dp),
            color = Color(0xFF111827),
            border = BorderStroke(1.dp, Color(0xFF1E293B)),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(
                modifier = Modifier.padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "Active Cloud Storage (MCQs & Media)",
                        color = Color(0xFFF8FAFC),
                        fontSize = 15.sp,
                        fontWeight = FontWeight.Bold
                    )
                    Surface(
                        shape = RoundedCornerShape(50),
                        color = Color(0xFF062E24),
                        border = BorderStroke(1.dp, Color(0xFF10B981))
                    ) {
                        Text(
                            text = "${stats.activeCloudStoragePercent}%",
                            color = Color(0xFF34D399),
                            fontSize = 11.sp,
                            fontWeight = FontWeight.ExtraBold,
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 3.dp)
                        )
                    }
                }

                CloudStorageBarRow(
                    label = "Supabase Postgres (MCQs & Users)",
                    valueLabel = "${stats.supabasePostgresUsedMb} MB / ${stats.supabasePostgresLimitMb} MB",
                    progress = (stats.supabasePostgresUsedMb.toFloat() / stats.supabasePostgresLimitMb.coerceAtLeast(1)).coerceIn(0.05f, 1f),
                    barColor = Color(0xFF10B981)
                )

                CloudStorageBarRow(
                    label = "Cloudflare R2 (PDFs, 3D & Media)",
                    valueLabel = String.format(Locale.US, "%.1f GB / %.0f GB", stats.cloudflareR2UsedGb, stats.cloudflareR2LimitGb),
                    progress = (stats.cloudflareR2UsedGb / stats.cloudflareR2LimitGb.coerceAtLeast(1f)).coerceIn(0.05f, 1f),
                    barColor = Color(0xFF06B6D4)
                )

                CloudStorageBarRow(
                    label = "Cloudflare D1 (Edge Cache)",
                    valueLabel = String.format(Locale.US, "%.1f GB / %.0f GB", stats.cloudflareD1UsedGb, stats.cloudflareD1LimitGb),
                    progress = (stats.cloudflareD1UsedGb / stats.cloudflareD1LimitGb.coerceAtLeast(1f)).coerceIn(0.05f, 1f),
                    barColor = Color(0xFF7C3AED)
                )
            }
        }

        // Card 2: 2 Lakh MCQ Bank Health
        Surface(
            shape = RoundedCornerShape(18.dp),
            color = Color(0xFF111827),
            border = BorderStroke(1.dp, Color(0xFF1E293B)),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(
                modifier = Modifier.padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "2 Lakh MCQ Bank Health",
                        color = Color(0xFFF8FAFC),
                        fontSize = 15.sp,
                        fontWeight = FontWeight.Bold
                    )
                    Surface(
                        shape = RoundedCornerShape(50),
                        color = Color(0xFF062E24),
                        border = BorderStroke(1.dp, Color(0xFF10B981))
                    ) {
                        Text(
                            text = "Online",
                            color = Color(0xFF34D399),
                            fontSize = 11.sp,
                            fontWeight = FontWeight.ExtraBold,
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 3.dp)
                        )
                    }
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    McqHealthMetricTile(
                        title = "Total MCQs",
                        value = formattedTotalMcqs,
                        modifier = Modifier.weight(1f)
                    )
                    McqHealthMetricTile(
                        title = "Search Indexed",
                        value = "${stats.searchIndexedPercent}%",
                        modifier = Modifier.weight(1f)
                    )
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    McqHealthMetricTile(
                        title = "Duplicate MCQs",
                        value = "${stats.duplicateMcqs}",
                        modifier = Modifier.weight(1f)
                    )
                    McqHealthMetricTile(
                        title = "90s Media Purged",
                        value = formattedPurged,
                        modifier = Modifier.weight(1f)
                    )
                }
            }
        }

        // Card 3: Maintenance Action Buttons
        Surface(
            shape = RoundedCornerShape(18.dp),
            color = Color(0xFF111827),
            border = BorderStroke(1.dp, Color(0xFF1E293B)),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(
                modifier = Modifier.padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Button(
                        onClick = onReIndexMcqBank,
                        colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF7C3AED)),
                        shape = RoundedCornerShape(12.dp),
                        contentPadding = PaddingValues(horizontal = 10.dp, vertical = 12.dp),
                        modifier = Modifier
                            .weight(1f)
                            .height(46.dp)
                    ) {
                        Text(
                            text = "Re-Index MCQ Bank",
                            color = Color.White,
                            fontSize = 13.sp,
                            fontWeight = FontWeight.Bold
                        )
                    }

                    OutlinedButton(
                        onClick = onCleanOldChatLogs,
                        border = BorderStroke(1.dp, Color(0xFF334155)),
                        colors = ButtonDefaults.outlinedButtonColors(
                            containerColor = Color(0xFF1E293B),
                            contentColor = Color(0xFFE2E8F0)
                        ),
                        shape = RoundedCornerShape(12.dp),
                        contentPadding = PaddingValues(horizontal = 10.dp, vertical = 12.dp),
                        modifier = Modifier
                            .weight(1f)
                            .height(46.dp)
                    ) {
                        Text(
                            text = "Clean Old Chat Logs",
                            fontSize = 13.sp,
                            fontWeight = FontWeight.Bold
                        )
                    }
                }

                OutlinedButton(
                    onClick = { confirmR2PurgeDialog = true },
                    border = BorderStroke(1.dp, Color(0xFF991B1B)),
                    colors = ButtonDefaults.outlinedButtonColors(
                        containerColor = Color(0xFF2B1218),
                        contentColor = Color(0xFFF87171)
                    ),
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(46.dp)
                ) {
                    Text(
                        text = "Force R2 Media Purge",
                        fontSize = 13.sp,
                        fontWeight = FontWeight.ExtraBold
                    )
                }
            }
        }

        Spacer(modifier = Modifier.height(56.dp))
    }

    if (confirmR2PurgeDialog) {
        AlertDialog(
            onDismissRequest = { confirmR2PurgeDialog = false },
            containerColor = Color(0xFF0F172A),
            titleContentColor = Color(0xFFF8FAFC),
            textContentColor = Color(0xFFCBD5E1),
            title = {
                Text("Force R2 Ephemeral Media Purge?", fontWeight = FontWeight.ExtraBold)
            },
            text = {
                Text("This immediately sweeps all expired 90-second ephemeral media blobs from Cloudflare R2 bucket 'dinu-neet-media' while keeping student phone vault archives intact.")
            },
            confirmButton = {
                Button(
                    onClick = {
                        confirmR2PurgeDialog = false
                        onForceR2MediaPurge()
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = Color(0xFFDC2626))
                ) {
                    Text("Purge R2 Now", color = Color.White, fontWeight = FontWeight.Bold)
                }
            },
            dismissButton = {
                TextButton(onClick = { confirmR2PurgeDialog = false }) {
                    Text("Cancel", color = Color(0xFF94A3B8))
                }
            }
        )
    }
}

@Composable
fun GlowingSettingsApiCloudPill(
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Surface(
        shape = RoundedCornerShape(12.dp),
        color = Color.Transparent,
        border = BorderStroke(1.dp, Color(0xFFA78BFA)),
        modifier = modifier.clickable { onClick() }
    ) {
        Row(
            modifier = Modifier
                .background(
                    Brush.horizontalGradient(
                        listOf(Color(0xFF6D28D9), Color(0xFF7C3AED), Color(0xFF8B5CF6))
                    )
                )
                .padding(horizontal = 12.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Icon(
                imageVector = Icons.Default.Tune,
                contentDescription = "Settings API & Cloud",
                tint = Color.White,
                modifier = Modifier.size(16.dp)
            )
            Text(
                text = "Settings • API & Cloud",
                color = Color.White,
                fontSize = 12.sp,
                fontWeight = FontWeight.ExtraBold
            )
        }
    }
}

@Composable
private fun CloudStorageBarRow(
    label: String,
    valueLabel: String,
    progress: Float,
    barColor: Color
) {
    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = label,
                color = Color(0xFF94A3B8),
                fontSize = 12.sp,
                fontWeight = FontWeight.Medium
            )
            Text(
                text = valueLabel,
                color = Color(0xFFF8FAFC),
                fontSize = 12.sp,
                fontWeight = FontWeight.Bold
            )
        }
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(8.dp)
                .clip(RoundedCornerShape(50))
                .background(Color(0xFF1E293B))
        ) {
            Box(
                modifier = Modifier
                    .fillMaxWidth(progress)
                    .fillMaxHeight()
                    .clip(RoundedCornerShape(50))
                    .background(barColor)
            )
        }
    }
}

@Composable
private fun McqHealthMetricTile(
    title: String,
    value: String,
    modifier: Modifier = Modifier
) {
    Surface(
        shape = RoundedCornerShape(14.dp),
        color = Color(0xFF0A0F1D),
        border = BorderStroke(1.dp, Color(0xFF1E293B)),
        modifier = modifier
    ) {
        Column(
            modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp),
            verticalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            Text(
                text = title,
                color = Color(0xFF94A3B8),
                fontSize = 12.sp,
                fontWeight = FontWeight.Medium
            )
            Text(
                text = value,
                color = Color(0xFFF8FAFC),
                fontSize = 21.sp,
                fontWeight = FontWeight.ExtraBold
            )
        }
    }
}

private fun formatIndianNumber(n: Int): String {
    if (n < 1000) return n.toString()
    val str = n.toString()
    val lastThree = str.takeLast(3)
    val rest = str.dropLast(3)
    val grouped = rest.reversed().chunked(2).joinToString(",").reversed()
    return "$grouped,$lastThree"
}
