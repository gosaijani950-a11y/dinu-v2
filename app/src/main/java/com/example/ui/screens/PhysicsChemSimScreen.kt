package com.example.ui.screens

import android.annotation.SuppressLint
import android.net.Uri
import android.provider.OpenableColumns
import android.view.MotionEvent
import android.webkit.WebChromeClient
import android.webkit.WebView
import android.webkit.WebViewClient
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.Code
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Public
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Save
import androidx.compose.material.icons.filled.Science
import androidx.compose.material.icons.filled.UploadFile
import androidx.compose.material.icons.filled.VisibilityOff
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Slider
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.example.data.model.NeetSubject
import com.example.data.model.PhysicsChemSimItem
import com.example.data.model.PhysicsChemSimSourceType
import com.example.ui.theme.ChemistryAmber
import com.example.ui.theme.CobaltAccent
import com.example.ui.theme.CyanSpark
import com.example.ui.theme.DinuCrimson
import com.example.ui.theme.EmeraldRank
import com.example.ui.theme.GoldShield
import com.example.ui.theme.PhysicsBlue
import com.example.ui.theme.VioletAi
import kotlinx.coroutines.delay
import java.util.Locale
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.log10
import kotlin.math.sin
import kotlin.math.sqrt

@Composable
fun PhysicsChemSimScreen(
    onAskAiConcept: (String) -> Unit,
    onLaunchDrill: (NeetSubject, String) -> Unit,
    onBack: () -> Unit,
    isAdmin: Boolean = false,
    customSims: List<PhysicsChemSimItem> = emptyList(),
    onGenerateAiSim: (String, String, String, (Result<PhysicsChemSimItem>) -> Unit) -> Unit = { _, _, _, _ -> },
    onCompileCodeSim: (String, String, String, String, (Result<PhysicsChemSimItem>) -> Unit) -> Unit = { _, _, _, _, _ -> },
    onPublishSim: (PhysicsChemSimItem) -> Unit = {},
    onTogglePublishSim: (PhysicsChemSimItem) -> Unit = {},
    onDeleteSim: (String) -> Unit = {},
    onShowToast: (String) -> Unit = {}
) {
    val visibleCustomSims = remember(customSims, isAdmin) {
        if (isAdmin) customSims else customSims.filter { it.isPublished }
    }

    var activeLab by remember { mutableIntStateOf(0) }
    val builtInLabs = listOf(
        "Projectile Motion",
        "SHM & Pendulum",
        "YDSE Wave Optics",
        "Titration pH Curve"
    )
    val totalTabs = builtInLabs.size + visibleCustomSims.size
    LaunchedEffect(totalTabs) {
        if (activeLab >= totalTabs) activeLab = 0
    }

    var showAiStudioDialog by remember { mutableStateOf(false) }
    var showCodeUploadDialog by remember { mutableStateOf(false) }
    var editingSim by remember { mutableStateOf<PhysicsChemSimItem?>(null) }

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .padding(horizontal = 16.dp, vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
        contentPadding = PaddingValues(bottom = 96.dp)
    ) {
        item {
            Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.fillMaxWidth()) {
                IconButton(onClick = onBack) {
                    Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back")
                }
                Column(modifier = Modifier.weight(1f)) {
                    Text("⚡ Interactive Physics & Chem Sim Lab", style = MaterialTheme.typography.titleLarge)
                    Text(
                        "Live 3D/2D Simulators, Real-Time Canvas & NCERT Derivations",
                        style = MaterialTheme.typography.labelSmall,
                        color = CyanSpark
                    )
                }
            }
        }

        if (isAdmin) {
            item {
                Card(
                    shape = RoundedCornerShape(16.dp),
                    colors = CardDefaults.cardColors(containerColor = VioletAi.copy(alpha = 0.12f)),
                    modifier = Modifier
                        .fillMaxWidth()
                        .border(1.dp, VioletAi.copy(alpha = 0.45f), RoundedCornerShape(16.dp))
                ) {
                    Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                "🛠️ Admin Lab Studio (AI + Live Code Preview)",
                                style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                                color = VioletAi
                            )
                            Surface(
                                shape = RoundedCornerShape(8.dp),
                                color = EmeraldRank.copy(alpha = 0.16f)
                            ) {
                                Text(
                                    "${visibleCustomSims.count { it.isPublished }} Live / ${visibleCustomSims.size} Total",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = EmeraldRank,
                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                                )
                            }
                        }
                        Text(
                            "AI prompt se 3D simulator generate karein ya code file upload/paste karke turant live preview dekh kar students ke liye publish karein.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Button(
                                onClick = { showAiStudioDialog = true },
                                colors = ButtonDefaults.buttonColors(containerColor = VioletAi),
                                modifier = Modifier
                                    .weight(1f)
                                    .height(48.dp)
                                    .testTag("admin_ai_sim_btn")
                            ) {
                                Icon(Icons.Filled.AutoAwesome, contentDescription = null, modifier = Modifier.size(16.dp))
                                Spacer(Modifier.width(4.dp))
                                Text("AI 3D Prompt", maxLines = 1, overflow = TextOverflow.Ellipsis)
                            }
                            Button(
                                onClick = { showCodeUploadDialog = true },
                                colors = ButtonDefaults.buttonColors(containerColor = CobaltAccent),
                                modifier = Modifier
                                    .weight(1f)
                                    .height(48.dp)
                                    .testTag("admin_code_sim_btn")
                            ) {
                                Icon(Icons.Filled.UploadFile, contentDescription = null, modifier = Modifier.size(16.dp))
                                Spacer(Modifier.width(4.dp))
                                Text("Upload Code", maxLines = 1, overflow = TextOverflow.Ellipsis)
                            }
                        }
                    }
                }
            }
        }

        item {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                builtInLabs.forEachIndexed { idx, name ->
                    FilterChip(
                        selected = activeLab == idx,
                        onClick = { activeLab = idx },
                        label = { Text(name) },
                        modifier = Modifier.testTag("sim_tab_$idx")
                    )
                }
                visibleCustomSims.forEachIndexed { cIdx, sim ->
                    val tabIndex = builtInLabs.size + cIdx
                    val prefix = if (!sim.isPublished) "📝 " else if (sim.sourceType == PhysicsChemSimSourceType.UPLOADED_CODE_FILE) "💻 " else "✨ "
                    FilterChip(
                        selected = activeLab == tabIndex,
                        onClick = { activeLab = tabIndex },
                        label = { Text("$prefix${sim.title}", maxLines = 1, overflow = TextOverflow.Ellipsis) },
                        modifier = Modifier.testTag("sim_tab_$tabIndex")
                    )
                }
            }
        }

        item {
            if (activeLab < builtInLabs.size) {
                when (activeLab) {
                    0 -> ProjectileLabCard(onAskAiConcept, onLaunchDrill)
                    1 -> ShmPendulumLabCard(onAskAiConcept, onLaunchDrill)
                    2 -> YdseOpticsLabCard(onAskAiConcept, onLaunchDrill)
                    else -> TitrationCurveLabCard(onAskAiConcept, onLaunchDrill)
                }
            } else {
                val sim = visibleCustomSims.getOrNull(activeLab - builtInLabs.size)
                if (sim != null) {
                    CustomInteractiveSimCard(
                        sim = sim,
                        isAdmin = isAdmin,
                        onAskAiConcept = onAskAiConcept,
                        onLaunchDrill = onLaunchDrill,
                        onTogglePublish = { onTogglePublishSim(sim) },
                        onEdit = { editingSim = sim },
                        onDelete = {
                            onDeleteSim(sim.id)
                            activeLab = 0
                        }
                    )
                }
            }
        }
    }

    if (showAiStudioDialog) {
        AiSimGeneratorDialog(
            onDismiss = { showAiStudioDialog = false },
            onGenerate = onGenerateAiSim,
            onSaveOrPublish = { sim ->
                onPublishSim(sim)
                showAiStudioDialog = false
                activeLab = builtInLabs.size
            },
            onShowToast = onShowToast
        )
    }

    if (showCodeUploadDialog || editingSim != null) {
        UploadCodeSimPreviewDialog(
            initialSim = editingSim,
            onDismiss = {
                showCodeUploadDialog = false
                editingSim = null
            },
            onCompileCode = onCompileCodeSim,
            onSaveOrPublish = { sim ->
                onPublishSim(sim)
                showCodeUploadDialog = false
                editingSim = null
                activeLab = builtInLabs.size
            },
            onShowToast = onShowToast
        )
    }
}

@Composable
private fun ProjectileLabCard(
    onAskAiConcept: (String) -> Unit,
    onLaunchDrill: (NeetSubject, String) -> Unit
) {
    var velocity by remember { mutableFloatStateOf(30f) } // m/s
    var angleDeg by remember { mutableFloatStateOf(45f) } // deg
    var gravity by remember { mutableFloatStateOf(9.8f) } // m/s^2
    var playing by remember { mutableStateOf(true) }
    var simTime by remember { mutableFloatStateOf(0f) }

    val rad = angleDeg * (PI / 180.0)
    val vx = (velocity * cos(rad)).toFloat()
    val vy0 = (velocity * sin(rad)).toFloat()
    val timeOfFlight = (2f * vy0 / gravity).coerceAtLeast(0.1f)
    val maxHeight = (vy0 * vy0) / (2f * gravity)
    val range = vx * timeOfFlight

    LaunchedEffect(playing, timeOfFlight) {
        while (playing) {
            delay(30L)
            simTime = (simTime + 0.045f)
            if (simTime > timeOfFlight) simTime = 0f
        }
    }

    Card(
        shape = RoundedCornerShape(18.dp),
        modifier = Modifier
            .fillMaxWidth()
            .border(1.dp, PhysicsBlue.copy(alpha = 0.45f), RoundedCornerShape(18.dp))
    ) {
        Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                Text("🚀 Projectile Trajectory (R = u²sin2θ / g)", style = MaterialTheme.typography.titleSmall, color = PhysicsBlue)
                Row {
                    IconButton(onClick = { playing = !playing }, modifier = Modifier.size(32.dp)) {
                        Icon(if (playing) Icons.Filled.Pause else Icons.Filled.PlayArrow, contentDescription = "Toggle")
                    }
                    IconButton(onClick = { simTime = 0f }, modifier = Modifier.size(32.dp)) {
                        Icon(Icons.Filled.Refresh, contentDescription = "Reset")
                    }
                }
            }

            Canvas(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(200.dp)
                    .clip(RoundedCornerShape(14.dp))
                    .background(Color(0xFF070B14))
            ) {
                val pad = 28f
                val groundY = size.height - pad
                val maxWorldX = 220f
                val maxWorldY = 120f
                val scaleX = (size.width - pad * 2) / maxWorldX
                val scaleY = (size.height - pad * 2) / maxWorldY

                // Ground
                drawLine(Color(0xFF334155), Offset(pad, groundY), Offset(size.width - pad, groundY), strokeWidth = 3f)

                // Full Parabolic Path
                val path = Path()
                val steps = 50
                for (i in 0..steps) {
                    val t = timeOfFlight * (i.toFloat() / steps)
                    val wx = vx * t
                    val wy = vy0 * t - 0.5f * gravity * t * t
                    val sx = pad + wx * scaleX
                    val sy = groundY - wy * scaleY
                    if (i == 0) path.moveTo(sx, sy) else path.lineTo(sx, sy)
                }
                drawPath(path, color = Color(0xFF38BDF8), style = Stroke(width = 4f, cap = StrokeCap.Round))

                // Current Ball + Velocity Vector
                val curT = simTime.coerceIn(0f, timeOfFlight)
                val cx = pad + (vx * curT) * scaleX
                val cy = groundY - (vy0 * curT - 0.5f * gravity * curT * curT) * scaleY
                drawCircle(Color(0xFFF59E0B), radius = 10f, center = Offset(cx, cy))
                val curVy = vy0 - gravity * curT
                drawLine(Color(0xFF10B981), Offset(cx, cy), Offset(cx + vx * 1.1f, cy - curVy * 1.1f), strokeWidth = 3f)
            }

            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                Text("Range: ${String.format(Locale.US, "%.1f", range)} m", style = MaterialTheme.typography.labelMedium, color = EmeraldRank)
                Text("Hmax: ${String.format(Locale.US, "%.1f", maxHeight)} m", style = MaterialTheme.typography.labelMedium, color = GoldShield)
                Text("Time: ${String.format(Locale.US, "%.2f", timeOfFlight)} s", style = MaterialTheme.typography.labelMedium, color = CyanSpark)
            }

            Text("Initial Velocity u = ${velocity.toInt()} m/s", style = MaterialTheme.typography.labelSmall)
            Slider(value = velocity, onValueChange = { velocity = it }, valueRange = 10f..45f)
            Text("Launch Angle θ = ${angleDeg.toInt()}°", style = MaterialTheme.typography.labelSmall)
            Slider(value = angleDeg, onValueChange = { angleDeg = it }, valueRange = 15f..85f)
            Text("Gravity g = ${String.format(Locale.US, "%.1f", gravity)} m/s²", style = MaterialTheme.typography.labelSmall)
            Slider(value = gravity, onValueChange = { gravity = it }, valueRange = 1.6f..15f)

            Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                OutlinedButton(
                    onClick = { onAskAiConcept("Explain NEET projectile motion traps for u=${velocity.toInt()}m/s, angle=${angleDeg.toInt()} deg (especially velocity at highest point & complimentary angles).") },
                    modifier = Modifier.weight(1f)
                ) {
                    Icon(Icons.Filled.AutoAwesome, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(4.dp))
                    Text("Ask AI")
                }
                Button(
                    onClick = { onLaunchDrill(NeetSubject.PHYSICS, "Motion in a Plane") },
                    colors = ButtonDefaults.buttonColors(containerColor = PhysicsBlue),
                    modifier = Modifier.weight(1f)
                ) { Text("Physics Drill") }
            }
        }
    }
}

@Composable
private fun ShmPendulumLabCard(
    onAskAiConcept: (String) -> Unit,
    onLaunchDrill: (NeetSubject, String) -> Unit
) {
    var lengthM by remember { mutableFloatStateOf(1.5f) }
    var ampDeg by remember { mutableFloatStateOf(24f) }
    var massKg by remember { mutableFloatStateOf(1.0f) }
    var playing by remember { mutableStateOf(true) }
    var phase by remember { mutableFloatStateOf(0f) }

    val g = 9.8f
    val omega = sqrt(g / lengthM)
    val period = (2f * PI.toFloat()) / omega

    LaunchedEffect(playing, omega) {
        while (playing) {
            delay(30L)
            phase += omega * 0.035f
        }
    }

    val thetaRad = (ampDeg * (PI / 180.0)).toFloat() * cos(phase)
    val peRatio = (cos(phase) * cos(phase)).coerceIn(0f, 1f)
    val keRatio = (1f - peRatio).coerceIn(0f, 1f)

    Card(
        shape = RoundedCornerShape(18.dp),
        modifier = Modifier
            .fillMaxWidth()
            .border(1.dp, CyanSpark.copy(alpha = 0.45f), RoundedCornerShape(18.dp))
    ) {
        Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                Text("⏱️ Simple Pendulum & SHM (T = 2π√(L/g))", style = MaterialTheme.typography.titleSmall, color = CyanSpark)
                IconButton(onClick = { playing = !playing }, modifier = Modifier.size(32.dp)) {
                    Icon(if (playing) Icons.Filled.Pause else Icons.Filled.PlayArrow, contentDescription = "Toggle")
                }
            }

            Canvas(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(190.dp)
                    .clip(RoundedCornerShape(14.dp))
                    .background(Color(0xFF070B14))
            ) {
                val pivot = Offset(size.width / 2f, 24f)
                val ropePx = 70f + lengthM * 32f
                val bobX = pivot.x + ropePx * sin(thetaRad)
                val bobY = pivot.y + ropePx * cos(thetaRad)
                drawLine(Color(0xFF94A3B8), pivot, Offset(bobX, bobY), strokeWidth = 4f)
                drawCircle(Color(0xFF22D3EE), radius = 12f + massKg * 4f, center = Offset(bobX, bobY))
                drawCircle(Color.White, radius = 5f, center = pivot)
            }

            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                Text("Period T = ${String.format(Locale.US, "%.2f", period)} s", style = MaterialTheme.typography.labelMedium, color = EmeraldRank)
                Text("ω = ${String.format(Locale.US, "%.2f", omega)} rad/s", style = MaterialTheme.typography.labelMedium, color = GoldShield)
            }

            Text("Kinetic Energy (KE): ${(keRatio * 100).toInt()}%", style = MaterialTheme.typography.labelSmall, color = EmeraldRank)
            LinearProgressIndicator(progress = { keRatio }, modifier = Modifier.fillMaxWidth().height(7.dp), color = EmeraldRank)
            Text("Potential Energy (PE): ${(peRatio * 100).toInt()}%", style = MaterialTheme.typography.labelSmall, color = ChemistryAmber)
            LinearProgressIndicator(progress = { peRatio }, modifier = Modifier.fillMaxWidth().height(7.dp), color = ChemistryAmber)

            Text("String Length L = ${String.format(Locale.US, "%.1f", lengthM)} m", style = MaterialTheme.typography.labelSmall)
            Slider(value = lengthM, onValueChange = { lengthM = it }, valueRange = 0.5f..3.0f)
            Text("Amplitude θ₀ = ${ampDeg.toInt()}°", style = MaterialTheme.typography.labelSmall)
            Slider(value = ampDeg, onValueChange = { ampDeg = it }, valueRange = 5f..40f)
            Text("Bob Mass m = ${String.format(Locale.US, "%.1f", massKg)} kg (Notice T is independent of m!)", style = MaterialTheme.typography.labelSmall)
            Slider(value = massKg, onValueChange = { massKg = it }, valueRange = 0.5f..4.0f)

            Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                OutlinedButton(
                    onClick = { onAskAiConcept("Explain why SHM time period T=2pi*sqrt(L/g) does NOT depend on bob mass, and what happens in a lift accelerating upwards.") },
                    modifier = Modifier.weight(1f)
                ) { Text("Ask AI") }
                Button(
                    onClick = { onLaunchDrill(NeetSubject.PHYSICS, "Oscillations") },
                    colors = ButtonDefaults.buttonColors(containerColor = CyanSpark),
                    modifier = Modifier.weight(1f)
                ) { Text("SHM Drill") }
            }
        }
    }
}

@Composable
private fun YdseOpticsLabCard(
    onAskAiConcept: (String) -> Unit,
    onLaunchDrill: (NeetSubject, String) -> Unit
) {
    var wavelengthNm by remember { mutableFloatStateOf(550f) }
    var slitDistMm by remember { mutableFloatStateOf(1.0f) }
    var screenDistM by remember { mutableFloatStateOf(1.5f) }

    val fringeWidthMm = (wavelengthNm * 1e-6f * screenDistM * 1000f) / slitDistMm
    val beamColor = when {
        wavelengthNm < 490f -> Color(0xFF3B82F6)
        wavelengthNm < 570f -> Color(0xFF10B981)
        wavelengthNm < 610f -> Color(0xFFF59E0B)
        else -> Color(0xFFEF4444)
    }

    Card(
        shape = RoundedCornerShape(18.dp),
        modifier = Modifier
            .fillMaxWidth()
            .border(1.dp, VioletAi.copy(alpha = 0.45f), RoundedCornerShape(18.dp))
    ) {
        Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Text("🌈 YDSE Interference Fringes (β = λD / d)", style = MaterialTheme.typography.titleSmall, color = VioletAi)

            Canvas(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(150.dp)
                    .clip(RoundedCornerShape(14.dp))
                    .background(Color.Black)
            ) {
                val cols = 120
                val colW = size.width / cols
                val cycles = (5f / fringeWidthMm.coerceAtLeast(0.25f)).coerceIn(2f, 16f)
                for (i in 0 until cols) {
                    val norm = (i.toFloat() / cols) - 0.5f
                    val intensity = cos(norm * cycles * PI).let { (it * it).toFloat() }
                    drawRect(
                        color = beamColor.copy(alpha = intensity.coerceIn(0.05f, 1f)),
                        topLeft = Offset(i * colW, 0f),
                        size = Size(colW + 1f, size.height)
                    )
                }
            }

            Text(
                "Fringe Width β = ${String.format(Locale.US, "%.3f", fringeWidthMm)} mm",
                style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                color = beamColor
            )
            Text("Wavelength λ = ${wavelengthNm.toInt()} nm", style = MaterialTheme.typography.labelSmall)
            Slider(value = wavelengthNm, onValueChange = { wavelengthNm = it }, valueRange = 400f..700f)
            Text("Slit Separation d = ${String.format(Locale.US, "%.2f", slitDistMm)} mm", style = MaterialTheme.typography.labelSmall)
            Slider(value = slitDistMm, onValueChange = { slitDistMm = it }, valueRange = 0.4f..2.5f)
            Text("Screen Distance D = ${String.format(Locale.US, "%.1f", screenDistM)} m", style = MaterialTheme.typography.labelSmall)
            Slider(value = screenDistM, onValueChange = { screenDistM = it }, valueRange = 0.5f..3.0f)

            Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                OutlinedButton(
                    onClick = { onAskAiConcept("Explain what happens to YDSE fringe width beta if the apparatus is immersed in water (mu=1.33) or if one slit is closed.") },
                    modifier = Modifier.weight(1f)
                ) { Text("Ask AI") }
                Button(
                    onClick = { onLaunchDrill(NeetSubject.PHYSICS, "Wave Optics") },
                    colors = ButtonDefaults.buttonColors(containerColor = VioletAi),
                    modifier = Modifier.weight(1f)
                ) { Text("Optics Drill") }
            }
        }
    }
}

@Composable
private fun TitrationCurveLabCard(
    onAskAiConcept: (String) -> Unit,
    onLaunchDrill: (NeetSubject, String) -> Unit
) {
    var mode by remember { mutableIntStateOf(0) } // 0 = Strong Acid + Strong Base, 1 = Weak Acid (CH3COOH) + Strong Base
    var baseVolMl by remember { mutableFloatStateOf(25f) } // 0 to 50 mL of 0.1M NaOH into 25 mL 0.1M acid
    val pKa = 4.76f

    fun computePh(volBase: Float): Float {
        val acidMoles = 25f * 0.1f
        val baseMoles = volBase * 0.1f
        val totalVol = (25f + volBase).coerceAtLeast(1f)
        return if (mode == 0) {
            when {
                volBase < 24.9f -> (-log10(((acidMoles - baseMoles) / totalVol).coerceAtLeast(1e-7f))).coerceIn(0.5f, 6.9f)
                volBase <= 25.1f -> 7.0f
                else -> (14f + log10(((baseMoles - acidMoles) / totalVol).coerceAtLeast(1e-7f))).coerceIn(7.1f, 13.5f)
            }
        } else {
            when {
                volBase <= 0.1f -> (0.5f * (pKa - log10(0.1f))).coerceIn(1f, 5f)
                volBase < 24.8f -> (pKa + log10((baseMoles / (acidMoles - baseMoles)).coerceAtLeast(1e-3f))).coerceIn(2f, 8.2f)
                volBase <= 25.2f -> 8.72f
                else -> (14f + log10(((baseMoles - acidMoles) / totalVol).coerceAtLeast(1e-7f))).coerceIn(9f, 13.5f)
            }
        }
    }

    val currentPh = computePh(baseVolMl)
    val phenolphthaleinColor = if (currentPh >= 8.3f) Color(0xFFEC4899) else Color(0xFF94A3B8)

    Card(
        shape = RoundedCornerShape(18.dp),
        modifier = Modifier
            .fillMaxWidth()
            .border(1.dp, ChemistryAmber.copy(alpha = 0.45f), RoundedCornerShape(18.dp))
    ) {
        Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Text("🧪 Acid-Base Titration pH Curve Lab", style = MaterialTheme.typography.titleSmall, color = ChemistryAmber)
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                FilterChip(selected = mode == 0, onClick = { mode = 0 }, label = { Text("HCl + NaOH (Eq pH=7)") })
                FilterChip(selected = mode == 1, onClick = { mode = 1 }, label = { Text("CH₃COOH + NaOH (Buffer)") })
            }

            Canvas(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(175.dp)
                    .clip(RoundedCornerShape(14.dp))
                    .background(Color(0xFF070B14))
            ) {
                val pad = 24f
                val w = size.width - pad * 2
                val h = size.height - pad * 2
                val path = Path()
                for (v in 0..50) {
                    val ph = computePh(v.toFloat())
                    val x = pad + (v / 50f) * w
                    val y = pad + (1f - (ph / 14f).coerceIn(0f, 1f)) * h
                    if (v == 0) path.moveTo(x, y) else path.lineTo(x, y)
                }
                drawPath(path, color = Color(0xFFF59E0B), style = Stroke(width = 4f, cap = StrokeCap.Round))
                val curX = pad + (baseVolMl / 50f) * w
                val curY = pad + (1f - (currentPh / 14f).coerceIn(0f, 1f)) * h
                drawCircle(phenolphthaleinColor, radius = 10f, center = Offset(curX, curY))
            }

            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                Text("NaOH Added: ${String.format(Locale.US, "%.1f", baseVolMl)} mL", style = MaterialTheme.typography.labelMedium)
                Text("Live pH = ${String.format(Locale.US, "%.2f", currentPh)}", style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold), color = phenolphthaleinColor)
            }
            Text(
                if (mode == 1 && baseVolMl in 12f..13f) "✨ Half-Equivalence Point! pH = pKa (4.76) — Max Buffer Capacity"
                else if (baseVolMl in 24.5f..25.5f) "🎯 Equivalence Point Reached!"
                else "Phenolphthalein indicator: ${if (currentPh >= 8.3f) "Pink (Basic)" else "Colorless"}",
                style = MaterialTheme.typography.labelSmall,
                color = EmeraldRank
            )
            Slider(value = baseVolMl, onValueChange = { baseVolMl = it }, valueRange = 0f..50f)

            Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                OutlinedButton(
                    onClick = { onAskAiConcept("Explain why equivalence point pH > 7 for CH3COOH + NaOH titration and why Phenolphthalein is chosen instead of Methyl Orange.") },
                    modifier = Modifier.weight(1f)
                ) { Text("Ask AI") }
                Button(
                    onClick = { onLaunchDrill(NeetSubject.CHEMISTRY, "Equilibrium") },
                    colors = ButtonDefaults.buttonColors(containerColor = ChemistryAmber),
                    modifier = Modifier.weight(1f)
                ) { Text("Ionic Drill") }
            }
        }
    }
}

@SuppressLint("SetJavaScriptEnabled", "ClickableViewAccessibility")
@Composable
private fun LabWebViewStage(
    html: String,
    reloadNonce: Int,
    modifier: Modifier = Modifier
) {
    AndroidView(
        factory = { ctx ->
            WebView(ctx).apply {
                settings.javaScriptEnabled = true
                settings.domStorageEnabled = true
                settings.allowFileAccess = true
                settings.builtInZoomControls = true
                settings.displayZoomControls = false
                webViewClient = WebViewClient()
                webChromeClient = WebChromeClient()
                setOnTouchListener { v, event ->
                    when (event.actionMasked) {
                        MotionEvent.ACTION_DOWN, MotionEvent.ACTION_MOVE ->
                            v.parent?.requestDisallowInterceptTouchEvent(true)
                        MotionEvent.ACTION_UP, MotionEvent.ACTION_CANCEL ->
                            v.parent?.requestDisallowInterceptTouchEvent(false)
                    }
                    false
                }
            }
        },
        update = { webView ->
            val keyTag = "${html.hashCode()}_$reloadNonce"
            if (webView.tag != keyTag) {
                webView.tag = keyTag
                webView.loadDataWithBaseURL("https://dinu-sim.local/", html, "text/html", "UTF-8", null)
            }
        },
        modifier = modifier
    )
}

@Composable
private fun CustomInteractiveSimCard(
    sim: PhysicsChemSimItem,
    isAdmin: Boolean,
    onAskAiConcept: (String) -> Unit,
    onLaunchDrill: (NeetSubject, String) -> Unit,
    onTogglePublish: () -> Unit,
    onEdit: () -> Unit,
    onDelete: () -> Unit
) {
    var reloadNonce by remember { mutableIntStateOf(0) }
    val accent = if (sim.subject.equals("Chemistry", ignoreCase = true)) ChemistryAmber else PhysicsBlue
    val drillSubject = if (sim.subject.equals("Chemistry", ignoreCase = true)) NeetSubject.CHEMISTRY else NeetSubject.PHYSICS

    Card(
        shape = RoundedCornerShape(18.dp),
        modifier = Modifier
            .fillMaxWidth()
            .border(1.dp, accent.copy(alpha = 0.5f), RoundedCornerShape(18.dp))
    ) {
        Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(sim.title, style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold), color = accent)
                    Text("${sim.subject} • ${sim.chapter}", style = MaterialTheme.typography.labelSmall, color = CyanSpark)
                }
                Row(verticalAlignment = Alignment.CenterVertically) {
                    if (isAdmin) {
                        Surface(
                            shape = RoundedCornerShape(8.dp),
                            color = (if (sim.isPublished) EmeraldRank else GoldShield).copy(alpha = 0.16f)
                        ) {
                            Text(
                                if (sim.isPublished) "LIVE" else "DRAFT",
                                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                color = if (sim.isPublished) EmeraldRank else GoldShield,
                                modifier = Modifier.padding(horizontal = 7.dp, vertical = 3.dp)
                            )
                        }
                    }
                    IconButton(onClick = { reloadNonce++ }, modifier = Modifier.size(36.dp)) {
                        Icon(Icons.Filled.Refresh, contentDescription = "Reload Simulator")
                    }
                }
            }

            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(340.dp)
                    .clip(RoundedCornerShape(14.dp))
                    .background(Color(0xFF060B16))
                    .border(1.dp, accent.copy(alpha = 0.35f), RoundedCornerShape(14.dp))
            ) {
                LabWebViewStage(
                    html = sim.interactiveHtml,
                    reloadNonce = reloadNonce,
                    modifier = Modifier.fillMaxSize()
                )
            }

            if (sim.formulaTag.isNotBlank()) {
                Text("📐 ${sim.formulaTag}", style = MaterialTheme.typography.labelMedium, color = GoldShield)
            }
            if (sim.descriptionHindi.isNotBlank()) {
                Text(sim.descriptionHindi, style = MaterialTheme.typography.bodySmall)
            }
            if (sim.ncertRef.isNotBlank()) {
                Text("📖 ${sim.ncertRef}", style = MaterialTheme.typography.labelSmall, color = EmeraldRank)
            }

            Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                OutlinedButton(
                    onClick = {
                        onAskAiConcept("Explain NEET concepts and high-yield traps for '${sim.title}' (${sim.formulaTag}) in ${sim.subject} - ${sim.chapter}.")
                    },
                    modifier = Modifier.weight(1f).height(48.dp)
                ) {
                    Icon(Icons.Filled.AutoAwesome, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(4.dp))
                    Text("Ask AI")
                }
                Button(
                    onClick = { onLaunchDrill(drillSubject, sim.chapter) },
                    colors = ButtonDefaults.buttonColors(containerColor = accent),
                    modifier = Modifier.weight(1f).height(48.dp)
                ) {
                    Icon(Icons.Filled.Science, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(4.dp))
                    Text("Practice Drill")
                }
            }

            if (isAdmin) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    OutlinedButton(
                        onClick = onTogglePublish,
                        modifier = Modifier.weight(1f).height(48.dp).testTag("sim_toggle_publish_${sim.id}")
                    ) {
                        Icon(
                            if (sim.isPublished) Icons.Filled.VisibilityOff else Icons.Filled.Public,
                            contentDescription = null,
                            modifier = Modifier.size(16.dp)
                        )
                        Spacer(Modifier.width(4.dp))
                        Text(if (sim.isPublished) "Unpublish" else "Publish Live")
                    }
                    OutlinedButton(
                        onClick = onEdit,
                        modifier = Modifier.weight(0.9f).height(48.dp)
                    ) {
                        Icon(Icons.Filled.Edit, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(4.dp))
                        Text("Edit")
                    }
                    OutlinedButton(
                        onClick = onDelete,
                        modifier = Modifier.weight(0.9f).height(48.dp).testTag("sim_delete_${sim.id}")
                    ) {
                        Icon(Icons.Filled.Delete, contentDescription = null, tint = DinuCrimson, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(4.dp))
                        Text("Delete", color = DinuCrimson)
                    }
                }
            }
        }
    }
}

@Composable
private fun AiSimGeneratorDialog(
    onDismiss: () -> Unit,
    onGenerate: (String, String, String, (Result<PhysicsChemSimItem>) -> Unit) -> Unit,
    onSaveOrPublish: (PhysicsChemSimItem) -> Unit,
    onShowToast: (String) -> Unit
) {
    var subject by remember { mutableStateOf("Physics") }
    var chapter by remember { mutableStateOf("Moving Charges & Magnetism") }
    var prompt by remember { mutableStateOf("3D Cyclotron & Lorentz Helix with Magnetic Field B & Velocity Sliders") }
    var isWorking by remember { mutableStateOf(false) }
    var previewSim by remember { mutableStateOf<PhysicsChemSimItem?>(null) }
    var reloadNonce by remember { mutableIntStateOf(0) }

    val presets = listOf(
        Triple("Physics", "Moving Charges & Magnetism", "Cyclotron 3D Helix Trajectory"),
        Triple("Physics", "Atoms", "Rutherford Alpha Scattering Impact Lab"),
        Triple("Physics", "Atoms", "Bohr Hydrogen 3D Orbitals & Spectrum"),
        Triple("Physics", "Thermodynamics", "Carnot Engine P-V Cycle Visualizer"),
        Triple("Chemistry", "Electrochemistry", "Daniell Cell Zn-Cu EMF 3D Lab"),
        Triple("Physics", "Ray Optics", "Convex Lens Dynamic Ray & Image Bench")
    )

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Card(
            shape = RoundedCornerShape(20.dp),
            modifier = Modifier
                .fillMaxWidth(0.95f)
                .heightIn(max = 680.dp)
        ) {
            Column(
                modifier = Modifier
                    .padding(16.dp)
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text("✨ AI 3D Physics/Chem Simulator Studio", style = MaterialTheme.typography.titleMedium, color = VioletAi)
                    TextButton(onClick = onDismiss) { Text("Close") }
                }

                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    listOf("Physics", "Chemistry").forEach { s ->
                        FilterChip(selected = subject == s, onClick = { subject = s }, label = { Text(s) })
                    }
                }

                Text("Quick Presets:", style = MaterialTheme.typography.labelSmall, color = CyanSpark)
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    presets.forEach { (s, ch, pr) ->
                        FilterChip(
                            selected = prompt == pr,
                            onClick = { subject = s; chapter = ch; prompt = pr },
                            label = { Text(pr.take(22)) }
                        )
                    }
                }

                OutlinedTextField(
                    value = chapter,
                    onValueChange = { chapter = it },
                    label = { Text("NEET Chapter") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = prompt,
                    onValueChange = { prompt = it },
                    label = { Text("Describe 3D/2D Simulator, Sliders & Formula") },
                    minLines = 2,
                    modifier = Modifier.fillMaxWidth()
                )

                Button(
                    onClick = {
                        if (prompt.isBlank()) {
                            onShowToast("Prompt likhein!")
                            return@Button
                        }
                        isWorking = true
                        onGenerate(subject, chapter, prompt) { res ->
                            isWorking = false
                            res.onSuccess {
                                previewSim = it
                                reloadNonce++
                            }.onFailure {
                                onShowToast("AI Error: ${it.localizedMessage}")
                            }
                        }
                    },
                    enabled = !isWorking,
                    colors = ButtonDefaults.buttonColors(containerColor = VioletAi),
                    modifier = Modifier.fillMaxWidth().height(48.dp)
                ) {
                    if (isWorking) {
                        CircularProgressIndicator(modifier = Modifier.size(18.dp), color = Color.White, strokeWidth = 2.dp)
                        Spacer(Modifier.width(8.dp))
                        Text("Generating Live Simulator...")
                    } else {
                        Icon(Icons.Filled.AutoAwesome, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(6.dp))
                        Text("Generate & Live Preview")
                    }
                }

                val sim = previewSim
                if (sim != null) {
                    Text("🎬 Live Interactive Preview: ${sim.title}", style = MaterialTheme.typography.titleSmall, color = EmeraldRank)
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(290.dp)
                            .clip(RoundedCornerShape(14.dp))
                            .background(Color(0xFF060B16))
                            .border(1.dp, EmeraldRank.copy(alpha = 0.5f), RoundedCornerShape(14.dp))
                    ) {
                        LabWebViewStage(html = sim.interactiveHtml, reloadNonce = reloadNonce, modifier = Modifier.fillMaxSize())
                    }
                    Text(sim.descriptionHindi, style = MaterialTheme.typography.bodySmall)
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                        OutlinedButton(
                            onClick = { onSaveOrPublish(sim.copy(isPublished = false)) },
                            modifier = Modifier.weight(1f).height(48.dp)
                        ) {
                            Icon(Icons.Filled.Save, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(4.dp))
                            Text("Save Draft")
                        }
                        Button(
                            onClick = { onSaveOrPublish(sim.copy(isPublished = true)) },
                            colors = ButtonDefaults.buttonColors(containerColor = EmeraldRank),
                            modifier = Modifier.weight(1f).height(48.dp)
                        ) {
                            Icon(Icons.Filled.Public, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(4.dp))
                            Text("Publish Live")
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun UploadCodeSimPreviewDialog(
    initialSim: PhysicsChemSimItem?,
    onDismiss: () -> Unit,
    onCompileCode: (String, String, String, String, (Result<PhysicsChemSimItem>) -> Unit) -> Unit,
    onSaveOrPublish: (PhysicsChemSimItem) -> Unit,
    onShowToast: (String) -> Unit
) {
    val context = LocalContext.current
    var subject by remember(initialSim) { mutableStateOf(initialSim?.subject ?: "Physics") }
    var chapter by remember(initialSim) { mutableStateOf(initialSim?.chapter ?: "Mechanics & Waves") }
    var fileName by remember(initialSim) { mutableStateOf(initialSim?.title ?: "custom_lab.html") }
    var rawCode by remember(initialSim) { mutableStateOf(initialSim?.interactiveHtml ?: "") }
    var isCompiling by remember { mutableStateOf(false) }
    var previewSim by remember(initialSim) { mutableStateOf(initialSim) }
    var reloadNonce by remember { mutableIntStateOf(0) }

    val filePicker = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri: Uri? ->
        if (uri == null) return@rememberLauncherForActivityResult
        runCatching {
            val resolvedName = context.contentResolver.query(uri, null, null, null, null)?.use { c ->
                val idx = c.getColumnIndex(OpenableColumns.DISPLAY_NAME)
                if (idx >= 0 && c.moveToFirst()) c.getString(idx) else null
            } ?: uri.lastPathSegment ?: "uploaded_sim.html"
            val text = context.contentResolver.openInputStream(uri)?.bufferedReader()?.use { it.readText() }.orEmpty()
            if (text.isBlank()) {
                onShowToast("Selected file is empty.")
            } else {
                fileName = resolvedName
                rawCode = text
                // Automatically compile/run immediately upon file selection!
                isCompiling = true
                onCompileCode(resolvedName, text, subject, chapter) { res ->
                    isCompiling = false
                    res.onSuccess { compiled ->
                        previewSim = if (initialSim != null) compiled.copy(id = initialSim.id) else compiled
                        reloadNonce++
                    }.onFailure { err ->
                        onShowToast("Preview Error: ${err.localizedMessage}")
                    }
                }
            }
        }.onFailure {
            onShowToast("File read error: ${it.localizedMessage}")
        }
    }

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Card(
            shape = RoundedCornerShape(20.dp),
            modifier = Modifier
                .fillMaxWidth(0.95f)
                .heightIn(max = 700.dp)
        ) {
            Column(
                modifier = Modifier
                    .padding(16.dp)
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text("💻 Upload Code -> Instant AI Live Preview", style = MaterialTheme.typography.titleMedium, color = CobaltAccent)
                    TextButton(onClick = onDismiss) { Text("Close") }
                }

                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    listOf("Physics", "Chemistry").forEach { s ->
                        FilterChip(selected = subject == s, onClick = { subject = s }, label = { Text(s) })
                    }
                }

                OutlinedButton(
                    onClick = { filePicker.launch(arrayOf("text/*", "application/javascript", "application/json", "*/*")) },
                    modifier = Modifier.fillMaxWidth().height(48.dp)
                ) {
                    Icon(Icons.Filled.UploadFile, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(6.dp))
                    Text("Pick Code File (.html / .js / .py / .txt) — Auto Runs Live")
                }

                OutlinedTextField(
                    value = fileName,
                    onValueChange = { fileName = it },
                    label = { Text("Simulator Title / File Name") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = chapter,
                    onValueChange = { chapter = it },
                    label = { Text("Chapter") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = rawCode,
                    onValueChange = { rawCode = it },
                    label = { Text("Paste HTML5 / JS / Python / Physics-Chem Code") },
                    minLines = 4,
                    maxLines = 7,
                    modifier = Modifier.fillMaxWidth()
                )

                Button(
                    onClick = {
                        if (rawCode.isBlank()) {
                            onShowToast("Code file pick ya paste karein!")
                            return@Button
                        }
                        isCompiling = true
                        onCompileCode(fileName, rawCode, subject, chapter) { res ->
                            isCompiling = false
                            res.onSuccess { compiled ->
                                previewSim = if (initialSim != null) compiled.copy(id = initialSim.id) else compiled
                                reloadNonce++
                            }.onFailure { err ->
                                onShowToast("Compile failed: ${err.localizedMessage}")
                            }
                        }
                    },
                    enabled = !isCompiling,
                    colors = ButtonDefaults.buttonColors(containerColor = CobaltAccent),
                    modifier = Modifier.fillMaxWidth().height(48.dp)
                ) {
                    if (isCompiling) {
                        CircularProgressIndicator(modifier = Modifier.size(18.dp), color = Color.White, strokeWidth = 2.dp)
                        Spacer(Modifier.width(8.dp))
                        Text("AI Running Code for Live Preview...")
                    } else {
                        Icon(Icons.Filled.Code, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(6.dp))
                        Text("Run Code & Show Live Preview")
                    }
                }

                val sim = previewSim
                if (sim != null) {
                    Text("🚀 Live Runnable Preview: ${sim.title}", style = MaterialTheme.typography.titleSmall, color = EmeraldRank)
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(290.dp)
                            .clip(RoundedCornerShape(14.dp))
                            .background(Color(0xFF060B16))
                            .border(1.dp, EmeraldRank.copy(alpha = 0.5f), RoundedCornerShape(14.dp))
                    ) {
                        LabWebViewStage(html = sim.interactiveHtml, reloadNonce = reloadNonce, modifier = Modifier.fillMaxSize())
                    }
                    Text(sim.descriptionHindi, style = MaterialTheme.typography.bodySmall)
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                        OutlinedButton(
                            onClick = { onSaveOrPublish(sim.copy(isPublished = false)) },
                            modifier = Modifier.weight(1f).height(48.dp)
                        ) {
                            Icon(Icons.Filled.Save, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(4.dp))
                            Text("Save Draft")
                        }
                        Button(
                            onClick = { onSaveOrPublish(sim.copy(isPublished = true)) },
                            colors = ButtonDefaults.buttonColors(containerColor = EmeraldRank),
                            modifier = Modifier.weight(1f).height(48.dp)
                        ) {
                            Icon(Icons.Filled.Public, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(4.dp))
                            Text("Publish Live")
                        }
                    }
                }
            }
        }
    }
}
