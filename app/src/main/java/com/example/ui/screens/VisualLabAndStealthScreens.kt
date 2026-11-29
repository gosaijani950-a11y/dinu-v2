package com.example.ui.screens

import android.content.Intent
import androidx.compose.foundation.Canvas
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
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.Psychology
import androidx.compose.material.icons.filled.RemoveRedEye
import androidx.compose.material.icons.filled.Share
import androidx.compose.material.icons.filled.Tune
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Slider
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.data.local.AppPrefsState
import com.example.data.local.MistakeNoteEntity
import com.example.data.model.ShieldTier
import com.example.data.model.UserProfile
import com.example.ui.theme.CobaltAccent
import com.example.ui.theme.CyanSpark
import com.example.ui.theme.DinuCrimson
import com.example.ui.theme.EmeraldRank
import com.example.ui.theme.GoldShield
import com.example.ui.theme.VioletAi
import kotlin.math.abs

@Composable
fun VisualLabAndAnalyticsScreen(
    profile: UserProfile?,
    prefs: AppPrefsState,
    mistakes: List<MistakeNoteEntity>,
    eyeGuardRemainingSec: Int,
    onToggleEyeGuard: (Boolean) -> Unit,
    onPracticeWeakRoot: (String) -> Unit
) {
    val context = LocalContext.current
    val clipboard = LocalClipboardManager.current
    var focalCm by remember { mutableFloatStateOf(15f) }
    var objectDistCm by remember { mutableFloatStateOf(30f) }

    // Lens formula: 1/v - 1/u = 1/f with u negative -> v = (f * (-u)) / ((-u) - f)
    val denom = (objectDistCm - focalCm)
    val imageDistCm = if (abs(denom) < 0.5f) 999f else (focalCm * objectDistCm) / denom
    val magnification = if (abs(objectDistCm) < 1f) 1f else (-imageDistCm / objectDistCm)

    val rootLinks = remember(mistakes) {
        val list = mutableListOf<Triple<String, String, String>>()
        if (mistakes.any { it.subject == "Physics" }) {
            list += Triple("Physics Weak-Link", "Trigonometry & Vector Resolution", "Affects Electrostatics, Optics & Mechanics")
        }
        if (mistakes.any { it.subject == "Chemistry" }) {
            list += Triple("Chemistry Weak-Link", "Mole Concept & Periodic Trends", "Affects Coordination, Equilibrium & Electrochemistry")
        }
        if (mistakes.any { it.subject == "Botany" || it.subject == "Zoology" }) {
            list += Triple("Biology Weak-Link", "NCERT Line Retention & Keywords", "Affects Genetics, Lac Operon & Human Physiology")
        }
        if (list.isEmpty()) {
            list += Triple("All Roots Strong", "Units, Vectors & Mole Concept", "Zero critical root gaps detected in your Mistake Notebook!")
        }
        list
    }

    val tier = ShieldTier.fromString(profile?.shieldTier)
    val parentSummaryText = remember(profile, prefs, mistakes, tier) {
        "DINU NEET 2027 Weekly Mentor Report\n" +
            "Student: ${profile?.fullName ?: "Aspirant"} (@${profile?.username ?: "neet"})\n" +
            "Shield Rank: ${tier.title} | Streak: ${profile?.streakDays ?: 1} days\n" +
            "Accuracy: ${profile?.accuracyPct ?: 0}% (${profile?.totalCorrect ?: 0} Correct / ${profile?.totalWrong ?: 0} Wrong)\n" +
            "Total Score: ${profile?.totalPoints ?: 0} pts | Daily Study: ${prefs.dailyStudyMinutes}/${prefs.dailyTargetMinutes} min\n" +
            "Pending Mistake Revisions: ${mistakes.size}"
    }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        item {
            Text("🔬 3D/SVG Visual Lab & Analytics", style = MaterialTheme.typography.titleLarge)
        }

        // 1. Interactive Ray Optics Lens Simulator
        item {
            Card(
                shape = RoundedCornerShape(18.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                modifier = Modifier
                    .fillMaxWidth()
                    .border(1.dp, CyanSpark.copy(alpha = 0.5f), RoundedCornerShape(18.dp))
            ) {
                Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Filled.Tune, contentDescription = null, tint = CyanSpark)
                        Spacer(Modifier.width(8.dp))
                        Text("Interactive Convex Lens Ray Lab", style = MaterialTheme.typography.titleMedium)
                    }

                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(170.dp)
                            .clip(RoundedCornerShape(14.dp))
                            .background(Color(0xFF0B1120))
                    ) {
                        Canvas(modifier = Modifier.fillMaxSize()) {
                            val midY = size.height / 2f
                            val lensX = size.width / 2f
                            val scale = 3.2f

                            // Principal Axis
                            drawLine(Color.White.copy(alpha = 0.35f), Offset(0f, midY), Offset(size.width, midY), 2f)
                            // Convex Lens line
                            drawLine(CyanSpark, Offset(lensX, 18f), Offset(lensX, size.height - 18f), 6f)

                            // Object arrow
                            val objX = (lensX - objectDistCm * scale).coerceAtLeast(16f)
                            val objTop = Offset(objX, midY - 46f)
                            drawLine(GoldShield, Offset(objX, midY), objTop, 5f)

                            // Focus markers
                            val fRightX = (lensX + focalCm * scale).coerceAtMost(size.width - 12f)
                            val fLeftX = (lensX - focalCm * scale).coerceAtLeast(12f)
                            drawCircle(EmeraldRank, 5f, Offset(fRightX, midY))
                            drawCircle(EmeraldRank, 5f, Offset(fLeftX, midY))

                            // Image position
                            val imgX = (lensX + imageDistCm.coerceIn(-45f, 45f) * scale).coerceIn(16f, size.width - 16f)
                            val imgHeight = (46f * magnification).coerceIn(-68f, 68f)
                            val imgTip = Offset(imgX, midY - imgHeight)
                            drawLine(DinuCrimson, Offset(imgX, midY), imgTip, 5f)

                            // Parallel ray through Focus
                            drawLine(Color(0xFF93C5FD), objTop, Offset(lensX, objTop.y), 2.5f)
                            drawLine(Color(0xFF93C5FD), Offset(lensX, objTop.y), imgTip, 2.5f)
                            // Optical center ray
                            drawLine(Color(0xFFFDE68A), objTop, imgTip, 2.5f)
                        }
                    }

                    Text(
                        "f = ${focalCm.toInt()} cm • u = -${objectDistCm.toInt()} cm • v = ${if (abs(imageDistCm) > 400) "∞" else "${imageDistCm.toInt()} cm"} • m = ${"%.2f".format(magnification)}x",
                        style = MaterialTheme.typography.labelLarge,
                        color = CyanSpark
                    )
                    Text("Focal Length (f): ${focalCm.toInt()} cm", style = MaterialTheme.typography.labelSmall)
                    Slider(value = focalCm, onValueChange = { focalCm = it }, valueRange = 8f..30f)
                    Text("Object Distance (|u|): ${objectDistCm.toInt()} cm", style = MaterialTheme.typography.labelSmall)
                    Slider(value = objectDistCm, onValueChange = { objectDistCm = it }, valueRange = 10f..45f)
                }
            }
        }

        // 2. AI Weak-Link Genetic Mapper
        item {
            Card(
                shape = RoundedCornerShape(18.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                modifier = Modifier
                    .fillMaxWidth()
                    .border(1.dp, VioletAi.copy(alpha = 0.45f), RoundedCornerShape(18.dp))
            ) {
                Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Filled.Psychology, contentDescription = null, tint = VioletAi)
                        Spacer(Modifier.width(8.dp))
                        Text("AI Weak-Link Genetic Mapper", style = MaterialTheme.typography.titleMedium)
                    }
                    rootLinks.forEach { (badge, rootTopic, impact) ->
                        Surface(
                            color = VioletAi.copy(alpha = 0.12f),
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(modifier = Modifier.padding(10.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                Text(badge, style = MaterialTheme.typography.labelSmall, color = VioletAi)
                                Text(rootTopic, style = MaterialTheme.typography.titleSmall)
                                Text(impact, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                OutlinedButton(onClick = { onPracticeWeakRoot(rootTopic) }) {
                                    Text("Fix Root Foundation")
                                }
                            }
                        }
                    }
                }
            }
        }

        // 3. 20-20-20 Eye-Fatigue Guard
        item {
            Card(
                shape = RoundedCornerShape(18.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                modifier = Modifier
                    .fillMaxWidth()
                    .border(1.dp, EmeraldRank.copy(alpha = 0.4f), RoundedCornerShape(18.dp))
            ) {
                Row(
                    modifier = Modifier.padding(14.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Row(modifier = Modifier.weight(1f), verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Filled.RemoveRedEye, contentDescription = null, tint = EmeraldRank)
                        Spacer(Modifier.width(10.dp))
                        Column {
                            Text("20-20-20 Eye-Fatigue Guard", style = MaterialTheme.typography.titleSmall)
                            Text(
                                if (prefs.eyeGuardEnabled) "Next 20s break in ${eyeGuardRemainingSec / 60}m ${(eyeGuardRemainingSec % 60)}s (Zero Camera Upload)"
                                else "Eye break reminder paused",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                    Switch(checked = prefs.eyeGuardEnabled, onCheckedChange = onToggleEyeGuard)
                }
            }
        }

        // 4. Parent / Mentor 1-Link Weekly Progress Card
        item {
            Card(
                shape = RoundedCornerShape(18.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                modifier = Modifier
                    .fillMaxWidth()
                    .border(1.dp, GoldShield.copy(alpha = 0.45f), RoundedCornerShape(18.dp))
            ) {
                Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("👨‍👩‍👧 Parent / Mentor Weekly Report Card", style = MaterialTheme.typography.titleMedium, color = GoldShield)
                    Text(parentSummaryText, style = MaterialTheme.typography.bodySmall)
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedButton(
                            onClick = { clipboard.setText(AnnotatedString(parentSummaryText)) },
                            modifier = Modifier.weight(1f)
                        ) {
                            Icon(Icons.Filled.ContentCopy, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(4.dp))
                            Text("Copy")
                        }
                        Button(
                            onClick = {
                                val sendIntent = Intent(Intent.ACTION_SEND).apply {
                                    type = "text/plain"
                                    putExtra(Intent.EXTRA_TEXT, parentSummaryText)
                                }
                                runCatching {
                                    context.startActivity(Intent.createChooser(sendIntent, "Share Weekly NEET Report"))
                                }
                            },
                            modifier = Modifier.weight(1f)
                        ) {
                            Icon(Icons.Filled.Share, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(4.dp))
                            Text("Share Report")
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun StealthNcertScreen(onResumeDinuApp: () -> Unit) {
    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .background(Color(0xFFFAF6EE)),
        contentPadding = PaddingValues(18.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    "NCERT Class XI • Biology Ch. 1",
                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                    color = Color(0xFF1F2937)
                )
                OutlinedButton(onClick = onResumeDinuApp) {
                    Text("Exit Reader")
                }
            }
        }
        item {
            Text(
                "1.1 Diversity in the Living World\n\n" +
                    "If you look around you will see a large variety of living organisms, be it potted plants, insects, birds, your pets or other animals and plants. " +
                    "There are also several organisms that you cannot see with your naked eye but they are all around you. Each different kind of plant, animal or organism that you see, represents a species.\n\n" +
                    "The number of species that are known and described range between 1.7–1.8 million. This refers to biodiversity or the number and types of organisms present on earth.\n\n" +
                    "Binomial Nomenclature (Carolus Linnaeus): Biological names are generally in Latin and written in italics. The first word represents the genus while the second component denotes the specific epithet. " +
                    "Example: Mangifera indica Linn.",
                style = MaterialTheme.typography.bodyLarge,
                color = Color(0xFF111827)
            )
        }
    }
}
