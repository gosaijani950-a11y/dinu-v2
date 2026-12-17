package com.example.ui.screens

import android.content.Intent
import android.net.Uri
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AdminPanelSettings
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.Bolt
import androidx.compose.material.icons.filled.Bookmark
import androidx.compose.material.icons.filled.CameraAlt
import androidx.compose.material.icons.filled.CloudUpload
import androidx.compose.material.icons.filled.Description
import androidx.compose.material.icons.filled.Flag
import androidx.compose.material.icons.filled.GridView
import androidx.compose.material.icons.filled.HistoryEdu
import androidx.compose.material.icons.filled.Hub
import androidx.compose.material.icons.filled.Inventory2
import androidx.compose.material.icons.filled.LocalFireDepartment
import androidx.compose.material.icons.filled.MenuBook
import androidx.compose.material.icons.filled.OndemandVideo
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Psychology
import androidx.compose.material.icons.filled.Science
import androidx.compose.material.icons.filled.SelfImprovement
import androidx.compose.material.icons.filled.Star
import androidx.compose.material.icons.filled.ViewInAr
import androidx.compose.material.icons.filled.VolumeUp
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material.icons.filled.WorkspacePremium
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.local.AppPrefsState
import com.example.data.model.NeetSubject
import com.example.data.model.SubScreen
import com.example.data.model.UserProfile
import com.example.data.seed.NeetQuestionBank
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.material.icons.filled.Analytics
import androidx.compose.runtime.rememberCoroutineScope
import com.example.data.model.ConceptMasteryStat
import com.example.data.model.PracticeAnalyticsDashboard
import com.example.ui.components.AnalyticsHubSection
import com.example.ui.theme.CyanSpark
import kotlinx.coroutines.launch
import com.example.ui.theme.BiologyEmerald
import com.example.ui.theme.ChemistryAmber
import com.example.ui.theme.CobaltAccent
import com.example.ui.theme.DinuCrimson
import com.example.ui.theme.EmeraldRank
import com.example.ui.theme.GoldShield
import com.example.ui.theme.PhysicsBlue
import com.example.ui.theme.VioletAi

@Composable
fun HomeScreen(
    profile: UserProfile?,
    prefs: AppPrefsState,
    isAdmin: Boolean,
    dndRemainingSeconds: Int,
    whatsappChannelUrl: String = "https://whatsapp.com/channel/",
    analyticsDashboard: PracticeAnalyticsDashboard = PracticeAnalyticsDashboard(),
    onDrillWeakConcept: (ConceptMasteryStat) -> Unit = {},
    onOpenDndModal: () -> Unit,
    onStartRelaxBoost: () -> Unit,
    onStartRapidMock: () -> Unit,
    onResumeQuiz: () -> Unit,
    onOpenLiveOmr: () -> Unit,
    onOpenSubScreen: (SubScreen, String?, NeetSubject?) -> Unit,
    onOpenReportModal: () -> Unit
) {
    val context = LocalContext.current
    val listState = rememberLazyListState()
    val scope = rememberCoroutineScope()
    val dailyPct = ((prefs.dailyStudyMinutes * 100f) / prefs.dailyTargetMinutes.coerceAtLeast(1)).toInt().coerceIn(0, 100)

    LazyColumn(
        state = listState,
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 12.dp, bottom = 104.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        // 0. Open AI Quiz & Publishing Studio Banner (Accessible to All Users + Admin Cloud Publish)
        item {
            Card(
                shape = RoundedCornerShape(20.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                modifier = Modifier
                    .fillMaxWidth()
                    .border(
                        1.5.dp,
                        Brush.horizontalGradient(listOf(VioletAi, CobaltAccent)),
                        RoundedCornerShape(20.dp)
                    )
                    .clip(RoundedCornerShape(20.dp))
                    .clickable { onOpenSubScreen(SubScreen.AI_QUIZ_STUDIO, null, null) }
                    .testTag("home_open_ai_studio_card")
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(
                            Brush.horizontalGradient(
                                listOf(
                                    VioletAi.copy(alpha = 0.16f),
                                    CobaltAccent.copy(alpha = 0.12f)
                                )
                            )
                        )
                ) {
                    Column(
                        modifier = Modifier.padding(14.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                modifier = Modifier.weight(1f)
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(34.dp)
                                        .clip(CircleShape)
                                        .background(VioletAi.copy(alpha = 0.22f)),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Icon(
                                        Icons.Filled.AutoAwesome,
                                        contentDescription = "AI Quiz Studio",
                                        tint = VioletAi,
                                        modifier = Modifier.size(20.dp)
                                    )
                                }
                                Column {
                                    Text(
                                        text = "AI Quiz & Publishing Studio",
                                        style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                                        color = MaterialTheme.colorScheme.onSurface
                                    )
                                    Text(
                                        text = "Pure Hindi NEET 2027 Generator • NCERT & Concept Basis",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                            }
                        }
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Surface(
                                color = (if (isAdmin) GoldShield else EmeraldRank).copy(alpha = 0.16f),
                                shape = RoundedCornerShape(50)
                            ) {
                                Text(
                                    text = if (isAdmin) "Admin Cloud Sync" else "100% Local Vault Sync",
                                    style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                    color = if (isAdmin) GoldShield else EmeraldRank,
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                                )
                            }
                            Button(
                                onClick = { onOpenSubScreen(SubScreen.AI_QUIZ_STUDIO, null, null) },
                                shape = RoundedCornerShape(12.dp),
                                colors = ButtonDefaults.buttonColors(containerColor = VioletAi),
                                contentPadding = PaddingValues(horizontal = 14.dp, vertical = 6.dp),
                                modifier = Modifier.height(38.dp).testTag("home_open_ai_studio_button")
                            ) {
                                Icon(Icons.Filled.AutoAwesome, contentDescription = null, modifier = Modifier.size(16.dp))
                                Spacer(Modifier.width(6.dp))
                                Text("Open AI Studio", style = MaterialTheme.typography.labelMedium)
                            }
                        }
                    }
                }
            }
        }

        // 1. Daily 650+ Rank Booster Mission Card
        item {
            Card(
                shape = RoundedCornerShape(22.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                modifier = Modifier
                    .fillMaxWidth()
                    .border(
                        1.dp,
                        MaterialTheme.colorScheme.outline.copy(alpha = 0.5f),
                        RoundedCornerShape(22.dp)
                    )
            ) {
                Box(modifier = Modifier.fillMaxWidth()) {
                    Image(
                        painter = painterResource(id = R.drawable.img_hero_neet_2027),
                        contentDescription = "Rank Booster Mission Banner",
                        contentScale = ContentScale.Crop,
                        modifier = Modifier
                            .matchParentSize()
                            .clip(RoundedCornerShape(22.dp))
                    )
                    Box(
                        modifier = Modifier
                            .matchParentSize()
                            .background(
                                Brush.horizontalGradient(
                                    listOf(
                                        Color(0xEB070B14),
                                        Color(0xBF0F172A)
                                    )
                                )
                            )
                    )
                    Column(
                        modifier = Modifier.padding(18.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Surface(
                                color = EmeraldRank.copy(alpha = 0.2f),
                                shape = RoundedCornerShape(50)
                            ) {
                                Text(
                                    text = "DAILY 650+ RANK BOOSTER",
                                    style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                    color = EmeraldRank,
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                                )
                            }
                            Text(
                                text = "${prefs.dailyStudyMinutes}/${prefs.dailyTargetMinutes} min",
                                style = MaterialTheme.typography.labelMedium,
                                color = Color.White
                            )
                        }

                        Text(
                            text = "Welcome back, ${profile?.fullName?.substringBefore(" ") ?: "Aspirant"}",
                            style = MaterialTheme.typography.headlineSmall,
                            color = Color.White
                        )

                        LinearProgressIndicator(
                            progress = { dailyPct / 100f },
                            color = EmeraldRank,
                            trackColor = Color.White.copy(alpha = 0.16f),
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(8.dp)
                                .clip(RoundedCornerShape(4.dp))
                        )

                        Button(
                            onClick = onResumeQuiz,
                            shape = RoundedCornerShape(14.dp),
                            colors = ButtonDefaults.buttonColors(containerColor = DinuCrimson),
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(48.dp)
                                .testTag("resume_quiz_button")
                        ) {
                            Icon(Icons.Filled.PlayArrow, contentDescription = null)
                            Spacer(Modifier.width(6.dp))
                            Text(
                                text = "Resume Quiz (Q ${prefs.unfinishedQuizIndex}/${prefs.unfinishedQuizTotal} • ${prefs.unfinishedQuizTopic})",
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                style = MaterialTheme.typography.labelLarge
                            )
                        }
                    }
                }
            }
        }

        // 2. 4 Quick-Focus Pills (DND Focus / Relax Boost / Mock Drill / Pro Vault)
        item {
            Text(
                text = "Quick Focus & Rapid Drills",
                style = MaterialTheme.typography.titleMedium,
                color = MaterialTheme.colorScheme.onBackground
            )
            Spacer(Modifier.height(8.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                QuickFocusPill(
                    title = if (dndRemainingSeconds > 0) "${dndRemainingSeconds / 60}m:${(dndRemainingSeconds % 60).toString().padStart(2, '0')}" else "DND Focus",
                    subtitle = "25m+ Timer",
                    icon = Icons.Filled.SelfImprovement,
                    accent = VioletAi,
                    tag = "pill_dnd_focus",
                    modifier = Modifier.weight(1f),
                    onClick = onOpenDndModal
                )
                QuickFocusPill(
                    title = "Relax Boost",
                    subtitle = "4 Qs Drill",
                    icon = Icons.Filled.Bolt,
                    accent = EmeraldRank,
                    tag = "pill_relax_boost",
                    modifier = Modifier.weight(1f),
                    onClick = onStartRelaxBoost
                )
                QuickFocusPill(
                    title = "Mock Drill",
                    subtitle = "20 MCQ",
                    icon = Icons.Filled.LocalFireDepartment,
                    accent = DinuCrimson,
                    tag = "pill_mock_drill",
                    modifier = Modifier.weight(1f),
                    onClick = onStartRapidMock
                )
                QuickFocusPill(
                    title = "Personal Vault",
                    subtitle = "Private Local",
                    icon = Icons.Filled.WorkspacePremium,
                    accent = GoldShield,
                    tag = "pill_pro_vault",
                    modifier = Modifier.weight(1f),
                    onClick = { onOpenSubScreen(SubScreen.PRO_VAULT, null, null) }
                )
            }
        }

        // 3. NEET 2027 Ultra-Advanced Prep Suite Strip
        item {
            Text(
                text = "NEET 2027 Ultra-Advanced Prep Suite",
                style = MaterialTheme.typography.titleMedium,
                color = MaterialTheme.colorScheme.onBackground
            )
            Spacer(Modifier.height(8.dp))
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                SuiteShortcutPill("Video & Doc AI", Icons.Filled.OndemandVideo, CobaltAccent) {
                    onOpenSubScreen(SubScreen.VIDEO_DOC_QUIZ, null, null)
                }
                SuiteShortcutPill("Trap Hunter", Icons.Filled.Warning, DinuCrimson) {
                    onOpenSubScreen(SubScreen.TRAP_HUNTER, null, null)
                }
                SuiteShortcutPill("SM-2 Recall", Icons.Filled.Psychology, VioletAi) {
                    onOpenSubScreen(SubScreen.FSRS_RECALL, null, null)
                }
                SuiteShortcutPill("Live OMR (+4/-1)", Icons.Filled.GridView, EmeraldRank) {
                    onOpenLiveOmr()
                }
                SuiteShortcutPill("3D Library", Icons.Filled.ViewInAr, CyanSpark) {
                    onOpenSubScreen(SubScreen.THREE_D_LIBRARY, null, null)
                }
                SuiteShortcutPill("Snap-to-Clone", Icons.Filled.CameraAlt, GoldShield) {
                    onOpenSubScreen(SubScreen.SNAP_TO_CLONE, null, null)
                }
                SuiteShortcutPill("NCERT Decoder", Icons.Filled.MenuBook, PhysicsBlue) {
                    onOpenSubScreen(SubScreen.NCERT_DECODER, null, null)
                }
                SuiteShortcutPill("Organic Lab", Icons.Filled.Science, ChemistryAmber) {
                    onOpenSubScreen(SubScreen.ORGANIC_LAB, null, null)
                }
                SuiteShortcutPill("Concept Web", Icons.Filled.Hub, VioletAi) {
                    onOpenSubScreen(SubScreen.CONCEPT_WEB, null, null)
                }
                SuiteShortcutPill("Voice Revision", Icons.Filled.VolumeUp, EmeraldRank) {
                    onOpenSubScreen(SubScreen.VOICE_REVISION, null, null)
                }
                if (isAdmin) {
                    SuiteShortcutPill("Upload Studio", Icons.Filled.CloudUpload, GoldShield) {
                        onOpenSubScreen(SubScreen.AI_UPLOAD_STUDIO, null, null)
                    }
                }
            }
        }

        // 4. Subject Mastery Rings
        item {
            Text(
                text = "Subject Mastery Rings",
                style = MaterialTheme.typography.titleMedium,
                color = MaterialTheme.colorScheme.onBackground
            )
            Spacer(Modifier.height(8.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                val acc = profile?.accuracyPct ?: 74
                SubjectRingCard(
                    subject = NeetSubject.PHYSICS,
                    progress = ((acc + 68) / 2f).coerceIn(25f, 95f) / 100f,
                    color = PhysicsBlue,
                    modifier = Modifier.weight(1f),
                    onClick = { onOpenSubScreen(SubScreen.STUDY_LIBRARY, "NOTES", NeetSubject.PHYSICS) }
                )
                SubjectRingCard(
                    subject = NeetSubject.CHEMISTRY,
                    progress = ((acc + 76) / 2f).coerceIn(30f, 96f) / 100f,
                    color = ChemistryAmber,
                    modifier = Modifier.weight(1f),
                    onClick = { onOpenSubScreen(SubScreen.STUDY_LIBRARY, "SHORT_NOTES", NeetSubject.CHEMISTRY) }
                )
                SubjectRingCard(
                    subject = NeetSubject.BOTANY,
                    progress = ((acc + 84) / 2f).coerceIn(40f, 98f) / 100f,
                    color = BiologyEmerald,
                    modifier = Modifier.weight(1f),
                    onClick = { onOpenSubScreen(SubScreen.STUDY_LIBRARY, "PYQS", NeetSubject.BOTANY) }
                )
            }
        }

        // 5. Core Study Library & Clear Vault Separation (Study Vault Global Admin Links vs Personal Private Vault)
        item {
            Text(
                text = "Core Study Library & Dual Vaults",
                style = MaterialTheme.typography.titleMedium,
                color = MaterialTheme.colorScheme.onBackground
            )
            Spacer(Modifier.height(8.dp))
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    LibraryTile("Notes", Icons.Filled.MenuBook, CobaltAccent, Modifier.weight(1f)) {
                        onOpenSubScreen(SubScreen.STUDY_LIBRARY, "NOTES", null)
                    }
                    LibraryTile("Short Notes", Icons.Filled.Bolt, ChemistryAmber, Modifier.weight(1f)) {
                        onOpenSubScreen(SubScreen.STUDY_LIBRARY, "SHORT_NOTES", null)
                    }
                    LibraryTile("PYQs", Icons.Filled.HistoryEdu, VioletAi, Modifier.weight(1f)) {
                        onOpenSubScreen(SubScreen.STUDY_LIBRARY, "PYQS", null)
                    }
                    LibraryTile("Modules", Icons.Filled.Inventory2, BiologyEmerald, Modifier.weight(1f)) {
                        onOpenSubScreen(SubScreen.STUDY_LIBRARY, "MODULES", null)
                    }
                }
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    LibraryTile("Study Vault", Icons.Filled.Description, PhysicsBlue, Modifier.weight(1f)) {
                        onOpenSubScreen(SubScreen.STUDY_VAULT, null, null)
                    }
                    LibraryTile("Personal Vault", Icons.Filled.WorkspacePremium, GoldShield, Modifier.weight(1f)) {
                        onOpenSubScreen(SubScreen.PRO_VAULT, null, null)
                    }
                    LibraryTile("Analytics", Icons.Filled.Analytics, CyanSpark, Modifier.weight(1f)) {
                        scope.launch { listState.animateScrollToItem(6) }
                    }
                    LibraryTile("Special", Icons.Filled.AutoAwesome, DinuCrimson, Modifier.weight(1f)) {
                        onOpenSubScreen(SubScreen.STUDY_LIBRARY, "SPECIAL", null)
                    }
                }
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    LibraryTile("3D Library", Icons.Filled.ViewInAr, CyanSpark, Modifier.weight(1f)) {
                        onOpenSubScreen(SubScreen.THREE_D_LIBRARY, null, null)
                    }
                    LibraryTile("Mistakes", Icons.Filled.Warning, DinuCrimson, Modifier.weight(1f)) {
                        onOpenSubScreen(SubScreen.MISTAKE_NOTEBOOK, null, null)
                    }
                    LibraryTile("FSRS Recall", Icons.Filled.Psychology, VioletAi, Modifier.weight(1f)) {
                        onOpenSubScreen(SubScreen.FSRS_RECALL, null, null)
                    }
                    LibraryTile("Suggest", Icons.Filled.Flag, Color(0xFFF43F5E), Modifier.weight(1f)) {
                        onOpenReportModal()
                    }
                }
            }
        }

        // 5.5 Multi-Graph Practice & Mastery Analytics Hub
        item {
            AnalyticsHubSection(
                dashboard = analyticsDashboard,
                onDrillWeakConcept = onDrillWeakConcept
            )
        }

        // 6. Master Admin & AI Upload & Modules Studio Bar (Strictly Visible ONLY in Admin Mode)
        if (isAdmin) {
            item {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Card(
                        shape = RoundedCornerShape(18.dp),
                        colors = CardDefaults.cardColors(
                            containerColor = GoldShield.copy(alpha = 0.14f)
                        ),
                        modifier = Modifier
                            .fillMaxWidth()
                            .border(1.dp, GoldShield.copy(alpha = 0.55f), RoundedCornerShape(18.dp))
                            .clickable { onOpenSubScreen(SubScreen.AI_UPLOAD_STUDIO, null, null) }
                            .testTag("admin_upload_studio_card")
                    ) {
                        Row(
                            modifier = Modifier.padding(14.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(
                                Icons.Filled.AutoAwesome,
                                contentDescription = "AI Upload & Modules Studio",
                                tint = GoldShield,
                                modifier = Modifier.size(28.dp)
                            )
                            Spacer(Modifier.width(12.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    "AI Upload & Modules Studio (Admin Only)",
                                    style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                                Text(
                                    "Drop PDFs & Handwritten Scans • 1-Click Hindi MCQs, Detailed Notes, 1-Page Sheet & Exceptions",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            Icon(Icons.Filled.Description, contentDescription = null, tint = GoldShield)
                        }
                    }

                    Card(
                        shape = RoundedCornerShape(18.dp),
                        colors = CardDefaults.cardColors(
                            containerColor = DinuCrimson.copy(alpha = 0.14f)
                        ),
                        modifier = Modifier
                            .fillMaxWidth()
                            .border(1.dp, DinuCrimson.copy(alpha = 0.5f), RoundedCornerShape(18.dp))
                            .clickable { onOpenSubScreen(SubScreen.ADMIN_COMMAND, null, null) }
                            .testTag("admin_quick_bar")
                    ) {
                        Row(
                            modifier = Modifier.padding(14.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(
                                Icons.Filled.AdminPanelSettings,
                                contentDescription = "Admin Command Center",
                                tint = DinuCrimson,
                                modifier = Modifier.size(28.dp)
                            )
                            Spacer(Modifier.width(12.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    "Master Admin Command Center V2",
                                    style = MaterialTheme.typography.titleSmall,
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                                Text(
                                    "Emergency Box • Sub-Admins • Bulk Uploader • Health Monitor",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            Icon(Icons.Filled.Description, contentDescription = null, tint = DinuCrimson)
                        }
                    }
                }
            }
        }

        // 7. Creator: DINU SARAN Footer + WhatsApp Channel
        item {
            Card(
                shape = RoundedCornerShape(18.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                modifier = Modifier
                    .fillMaxWidth()
                    .border(1.dp, EmeraldRank.copy(alpha = 0.35f), RoundedCornerShape(18.dp))
            ) {
                Row(
                    modifier = Modifier.padding(14.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "Creator: DINU SARAN",
                            style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        Text(
                            text = "DINU NEET 2027 V2 • Official Updates & PDFs",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    OutlinedButton(
                        onClick = {
                            val url = whatsappChannelUrl.ifBlank { "https://whatsapp.com/channel/" }
                            runCatching {
                                context.startActivity(
                                    Intent(Intent.ACTION_VIEW, Uri.parse(url))
                                )
                            }
                        },
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier.height(40.dp).testTag("whatsapp_channel_button")
                    ) {
                        Text("WhatsApp Channel", style = MaterialTheme.typography.labelSmall, color = EmeraldRank)
                    }
                }
            }
        }
    }
}

@Composable
private fun SuiteShortcutPill(
    label: String,
    icon: ImageVector,
    accent: Color,
    onClick: () -> Unit
) {
    Surface(
        color = accent.copy(alpha = 0.14f),
        shape = RoundedCornerShape(12.dp),
        modifier = Modifier
            .border(1.dp, accent.copy(alpha = 0.38f), RoundedCornerShape(12.dp))
            .clip(RoundedCornerShape(12.dp))
            .clickable(onClick = onClick)
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 9.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Icon(icon, contentDescription = label, tint = accent, modifier = Modifier.size(16.dp))
            Text(label, style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold), color = accent)
        }
    }
}

@Composable
private fun QuickFocusPill(
    title: String,
    subtitle: String,
    icon: ImageVector,
    accent: Color,
    tag: String,
    modifier: Modifier = Modifier,
    onClick: () -> Unit
) {
    Card(
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        modifier = modifier
            .border(1.dp, accent.copy(alpha = 0.35f), RoundedCornerShape(16.dp))
            .clip(RoundedCornerShape(16.dp))
            .clickable(onClick = onClick)
            .testTag(tag)
    ) {
        Column(
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 10.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Box(
                modifier = Modifier
                    .size(32.dp)
                    .clip(CircleShape)
                    .background(accent.copy(alpha = 0.16f)),
                contentAlignment = Alignment.Center
            ) {
                Icon(icon, contentDescription = title, tint = accent, modifier = Modifier.size(18.dp))
            }
            Spacer(Modifier.height(6.dp))
            Text(
                text = title,
                style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                color = MaterialTheme.colorScheme.onSurface,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Text(
                text = subtitle,
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1
            )
        }
    }
}

@Composable
private fun SubjectRingCard(
    subject: NeetSubject,
    progress: Float,
    color: Color,
    modifier: Modifier = Modifier,
    onClick: () -> Unit
) {
    Card(
        shape = RoundedCornerShape(18.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        modifier = modifier
            .border(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.4f), RoundedCornerShape(18.dp))
            .clip(RoundedCornerShape(18.dp))
            .clickable(onClick = onClick)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(12.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Box(modifier = Modifier.size(58.dp), contentAlignment = Alignment.Center) {
                Canvas(modifier = Modifier.fillMaxSize()) {
                    drawArc(
                        color = color.copy(alpha = 0.2f),
                        startAngle = 0f,
                        sweepAngle = 360f,
                        useCenter = false,
                        style = Stroke(width = 7.dp.toPx(), cap = StrokeCap.Round)
                    )
                    drawArc(
                        color = color,
                        startAngle = -90f,
                        sweepAngle = 360f * progress,
                        useCenter = false,
                        style = Stroke(width = 7.dp.toPx(), cap = StrokeCap.Round)
                    )
                }
                Text(
                    text = "${(progress * 100).toInt()}%",
                    style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                    color = color
                )
            }
            Spacer(Modifier.height(8.dp))
            Text(
                text = subject.label,
                style = MaterialTheme.typography.labelLarge,
                color = MaterialTheme.colorScheme.onSurface
            )
            Text(
                text = "${NeetQuestionBank.chaptersBySubject[subject]?.size ?: 25} Chs",
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}

@Composable
private fun LibraryTile(
    label: String,
    icon: ImageVector,
    color: Color,
    modifier: Modifier = Modifier,
    onClick: () -> Unit
) {
    Card(
        shape = RoundedCornerShape(14.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        modifier = modifier
            .height(78.dp)
            .border(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.35f), RoundedCornerShape(14.dp))
            .clip(RoundedCornerShape(14.dp))
            .clickable(onClick = onClick)
            .testTag("lib_${label.lowercase().replace(" ", "_")}")
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(6.dp),
            verticalArrangement = Arrangement.Center,
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Icon(icon, contentDescription = label, tint = color, modifier = Modifier.size(22.dp))
            Spacer(Modifier.height(4.dp))
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
                color = MaterialTheme.colorScheme.onSurface,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}
