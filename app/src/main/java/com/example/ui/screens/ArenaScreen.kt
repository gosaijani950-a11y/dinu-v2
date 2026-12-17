package com.example.ui.screens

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
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Bolt
import androidx.compose.material.icons.filled.CalendarMonth
import androidx.compose.material.icons.filled.EmojiEvents
import androidx.compose.material.icons.filled.Groups
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.Shield
import androidx.compose.material.icons.filled.SportsKabaddi
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.DatePicker
import androidx.compose.material3.DatePickerDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.SelectableDates
import androidx.compose.material3.Surface
import androidx.compose.material3.Tab
import androidx.compose.material3.TabRow
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberDatePickerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.data.analytics.PracticeAnalyticsEngine
import com.example.data.local.PracticeAttemptEntity
import com.example.data.model.DuelMatch
import com.example.data.model.NeetQuestion
import com.example.data.model.ShieldTier
import com.example.data.model.Squad
import com.example.data.model.UserProfile
import com.example.data.seed.NeetQuestionBank
import com.example.ui.components.shieldColor
import com.example.ui.theme.CyanSpark
import com.example.ui.theme.DinuCrimson
import com.example.ui.theme.EmeraldRank
import com.example.ui.theme.GoldShield
import com.example.ui.theme.VioletAi
import com.example.ui.viewmodel.SoloLeaderboardRow
import com.example.ui.viewmodel.SquadLeaderboardRow
import kotlinx.coroutines.delay
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale
import java.util.UUID

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ArenaScreen(
    profile: UserProfile?,
    squads: List<Squad>,
    waitingDuels: List<DuelMatch>,
    myDuels: List<DuelMatch> = emptyList(),
    computeSolo: (Long, Long) -> List<SoloLeaderboardRow>,
    computeSquad: (Long, Long) -> List<SquadLeaderboardRow>,
    onOpenShieldRules: () -> Unit,
    onCreateSquad: (String) -> Unit,
    onJoinSquad: (String) -> Unit,
    onCreateDuel: (String) -> Unit,
    onJoinDuel: (DuelMatch) -> Unit,
    onStartSundayMegaCbt: () -> Unit,
    onCompleteSpeedBuzzerDuel: (String, List<PracticeAttemptEntity>, Int) -> Unit = { _, _, _ -> }
) {
    val tier = ShieldTier.fromString(profile?.shieldTier)
    val tColor = shieldColor(tier)

    var boardMode by remember { mutableIntStateOf(0) } // 0 = Solo, 1 = Squad
    var timeFilter by remember { mutableIntStateOf(0) } // 0 = Weekly, 1 = Custom 30d

    val nowMillis = System.currentTimeMillis()
    val thirtyDaysAgo = nowMillis - 30L * 86_400_000L
    val weekStart = remember {
        Calendar.getInstance().apply {
            set(Calendar.DAY_OF_WEEK, Calendar.MONDAY)
            set(Calendar.HOUR_OF_DAY, 0)
            set(Calendar.MINUTE, 0)
        }.timeInMillis
    }

    var customStartDateMillis by remember { mutableLongStateOf(nowMillis - 3L * 86_400_000L) }
    var customEndDateMillis by remember { mutableLongStateOf(nowMillis) }
    var startHour by remember { mutableIntStateOf(0) }
    var startMinute by remember { mutableIntStateOf(0) }
    var endHour by remember { mutableIntStateOf(23) }
    var endMinute by remember { mutableIntStateOf(59) }
    var pickingStart by remember { mutableStateOf(false) }
    var pickingEnd by remember { mutableStateOf(false) }

    var showSquadDialog by remember { mutableStateOf(false) }
    var squadInput by remember { mutableStateOf("") }
    var duelTopic by remember { mutableStateOf("Full NEET Mix") }
    var showCreateDuelDialog by remember { mutableStateOf(false) }
    var showSpeedBuzzerDialog by remember { mutableStateOf(false) }
    var buzzerQuestions by remember { mutableStateOf<List<NeetQuestion>>(emptyList()) }

    val activeStart = if (timeFilter == 0) weekStart else (customStartDateMillis + startHour * 3600_000L + startMinute * 60_000L)
    val activeEnd = if (timeFilter == 0) nowMillis else (customEndDateMillis + endHour * 3600_000L + endMinute * 60_000L + 59_000L)

    val soloRows = remember(boardMode, timeFilter, activeStart, activeEnd, profile, squads) {
        computeSolo(activeStart, activeEnd)
    }
    val squadRows = remember(boardMode, timeFilter, activeStart, activeEnd, squads) {
        computeSquad(activeStart, activeEnd)
    }
    val dateFmt = remember { SimpleDateFormat("dd MMM", Locale.getDefault()) }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 12.dp, bottom = 104.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        // 1. Shield Tier & Monthly Protector Card
        item {
            Card(
                shape = RoundedCornerShape(20.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                modifier = Modifier
                    .fillMaxWidth()
                    .border(1.5.dp, tColor.copy(alpha = 0.6f), RoundedCornerShape(20.dp))
                    .clickable(onClick = onOpenShieldRules)
            ) {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Box(
                            modifier = Modifier
                                .size(44.dp)
                                .clip(CircleShape)
                                .background(tColor.copy(alpha = 0.2f)),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(Icons.Filled.Shield, contentDescription = tier.title, tint = tColor, modifier = Modifier.size(26.dp))
                        }
                        Spacer(Modifier.width(12.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(tier.title, style = MaterialTheme.typography.titleMedium, color = tColor)
                            Text(
                                "${profile?.totalPoints ?: 0} pts • ${profile?.accuracyPct ?: 0}% Accuracy",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        Surface(color = tColor.copy(alpha = 0.16f), shape = RoundedCornerShape(50)) {
                            Text(
                                "🛡️ ${profile?.shieldProtectorsLeft ?: tier.monthlyProtectors} Left",
                                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                color = tColor,
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp)
                            )
                        }
                    }
                    val nextTier = ShieldTier.entries.getOrNull(tier.ordinal + 1)
                    if (nextTier != null) {
                        val prog = ((profile?.totalPoints ?: 0L).toFloat() / nextTier.minPoints.coerceAtLeast(1)).coerceIn(0f, 1f)
                        LinearProgressIndicator(
                            progress = { prog },
                            color = tColor,
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(6.dp)
                                .clip(RoundedCornerShape(3.dp))
                        )
                        Text(
                            "Next: ${nextTier.title} (${nextTier.minPoints} pts & ${nextTier.minAccuracyPct}%+ Accuracy) • Tap for Protector Rules",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }
        }

        // 2. Dual Leaderboard Toggle (Solo vs Squad) + Time Filter (Weekly vs 30-Day Custom Date + Time)
        item {
            Card(
                shape = RoundedCornerShape(20.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                modifier = Modifier
                    .fillMaxWidth()
                    .border(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.45f), RoundedCornerShape(20.dp))
            ) {
                Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    TabRow(selectedTabIndex = boardMode, containerColor = Color.Transparent) {
                        Tab(
                            selected = boardMode == 0,
                            onClick = { boardMode = 0 },
                            text = { Text("Solo") },
                            icon = { Icon(Icons.Filled.Person, contentDescription = null, modifier = Modifier.size(18.dp)) }
                        )
                        Tab(
                            selected = boardMode == 1,
                            onClick = { boardMode = 1 },
                            text = { Text("Squads") },
                            icon = { Icon(Icons.Filled.Groups, contentDescription = null, modifier = Modifier.size(18.dp)) }
                        )
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        FilterChip(
                            selected = timeFilter == 0,
                            onClick = { timeFilter = 0 },
                            label = { Text("Weekly League") },
                            modifier = Modifier.weight(1f)
                        )
                        FilterChip(
                            selected = timeFilter == 1,
                            onClick = { timeFilter = 1 },
                            label = { Text("Custom 30d Window") },
                            modifier = Modifier.weight(1f)
                        )
                    }

                    if (timeFilter == 1) {
                        Surface(
                            color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.6f),
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(modifier = Modifier.padding(10.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                Text(
                                    "30-Day Hard Guard Active (dates older than 30d locked)",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = GoldShield
                                )
                                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                    OutlinedButton(onClick = { pickingStart = true }, modifier = Modifier.weight(1f)) {
                                        Icon(Icons.Filled.CalendarMonth, contentDescription = null, modifier = Modifier.size(15.dp))
                                        Spacer(Modifier.width(4.dp))
                                        Text("${dateFmt.format(Date(customStartDateMillis))} ${startHour.toString().padStart(2, '0')}:${startMinute.toString().padStart(2, '0')}", maxLines = 1)
                                    }
                                    OutlinedButton(onClick = { pickingEnd = true }, modifier = Modifier.weight(1f)) {
                                        Icon(Icons.Filled.CalendarMonth, contentDescription = null, modifier = Modifier.size(15.dp))
                                        Spacer(Modifier.width(4.dp))
                                        Text("${dateFmt.format(Date(customEndDateMillis))} ${endHour.toString().padStart(2, '0')}:${endMinute.toString().padStart(2, '0')}", maxLines = 1)
                                    }
                                }
                                Row(
                                    modifier = Modifier.horizontalScroll(rememberScrollState()),
                                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    listOf(0, 6, 12, 18).forEach { h ->
                                        FilterChip(selected = startHour == h, onClick = { startHour = h }, label = { Text("From ${h}h") })
                                    }
                                    listOf(0, 30).forEach { m ->
                                        FilterChip(selected = startMinute == m, onClick = { startMinute = m }, label = { Text(":${m.toString().padStart(2, '0')}") })
                                    }
                                    listOf(12, 18, 21, 23).forEach { h ->
                                        FilterChip(selected = endHour == h, onClick = { endHour = h }, label = { Text("To ${h}h") })
                                    }
                                    listOf(0, 30, 59).forEach { m ->
                                        FilterChip(selected = endMinute == m, onClick = { endMinute = m }, label = { Text(":${m.toString().padStart(2, '0')}") })
                                    }
                                }
                            }
                        }
                    }

                    if (boardMode == 1) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = if (profile?.squadId?.isNotBlank() == true) "Your Squad Active" else "Join or Create a 5–10 Member Squad",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            TextButton(onClick = { showSquadDialog = true }) {
                                Icon(Icons.Filled.Add, contentDescription = null, modifier = Modifier.size(16.dp))
                                Spacer(Modifier.width(4.dp))
                                Text("Squad")
                            }
                        }
                    }
                }
            }
        }

        // Leaderboard Rows
        if (boardMode == 0) {
            if (soloRows.isEmpty()) {
                item {
                    EmptyLeaderboardCard("Complete a quiz or drill to claim Rank #1 in this window!")
                }
            } else {
                itemsIndexed(soloRows) { idx, row ->
                    val rColor = shieldColor(row.shieldTier)
                    LeaderboardEntryCard(
                        rank = idx + 1,
                        title = "@${row.username}",
                        subtitle = "${row.shieldTier.badgeLabel} • ${row.accuracyPct}% Acc (${row.correct}✓/${row.wrong}✗)",
                        score = "${row.score} pts",
                        accent = rColor,
                        isMine = row.userId == profile?.userId
                    )
                }
            }
        } else {
            if (squadRows.isEmpty()) {
                item {
                    EmptyLeaderboardCard("Create or join a Squad to battle in the Group Leaderboard!")
                }
            } else {
                itemsIndexed(squadRows) { idx, sq ->
                    LeaderboardEntryCard(
                        rank = idx + 1,
                        title = sq.squadName,
                        subtitle = "Avg Accuracy: ${sq.accuracyPct}% • ${sq.correct} Correct",
                        score = "${sq.score} pts",
                        accent = EmeraldRank,
                        isMine = sq.squadId == profile?.squadId
                    )
                }
            }
        }

        // 3. Live 1v1 Battles & Sunday All-India Mega CBT
        item {
            Text(
                text = "Live Battles & Sunday Mega CBT",
                style = MaterialTheme.typography.titleMedium,
                color = MaterialTheme.colorScheme.onBackground
            )
            Spacer(Modifier.height(8.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Button(
                    onClick = { showCreateDuelDialog = true },
                    shape = RoundedCornerShape(14.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = VioletAi),
                    modifier = Modifier
                        .weight(1f)
                        .height(50.dp)
                        .testTag("create_1v1_duel_button")
                ) {
                    Icon(Icons.Filled.SportsKabaddi, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(6.dp))
                    Text("1v1 Duel")
                }
                Button(
                    onClick = onStartSundayMegaCbt,
                    shape = RoundedCornerShape(14.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = DinuCrimson),
                    modifier = Modifier
                        .weight(1f)
                        .height(50.dp)
                        .testTag("sunday_mega_cbt_button")
                ) {
                    Icon(Icons.Filled.EmojiEvents, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(6.dp))
                    Text("Sunday CBT")
                }
            }
            Spacer(Modifier.height(10.dp))
            Card(
                shape = RoundedCornerShape(18.dp),
                colors = CardDefaults.cardColors(containerColor = CyanSpark.copy(alpha = 0.12f)),
                modifier = Modifier
                    .fillMaxWidth()
                    .border(1.2.dp, CyanSpark.copy(alpha = 0.55f), RoundedCornerShape(18.dp))
                    .clip(RoundedCornerShape(18.dp))
                    .clickable {
                        buzzerQuestions = NeetQuestionBank.questions.shuffled().take(5)
                        showSpeedBuzzerDialog = true
                    }
                    .testTag("speed_buzzer_duel_card")
            ) {
                Row(
                    modifier = Modifier.padding(14.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                        Text(
                            "⚡ 2-Player Live Speed Buzzer Duel",
                            style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                            color = CyanSpark
                        )
                        Text(
                            "5 Rapid-Fire MCQs • Beat the millisecond clock for +3/+2/+1 Speed Bonus",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    Spacer(Modifier.width(8.dp))
                    Button(
                        onClick = {
                            buzzerQuestions = NeetQuestionBank.questions.shuffled().take(5)
                            showSpeedBuzzerDialog = true
                        },
                        colors = ButtonDefaults.buttonColors(containerColor = CyanSpark, contentColor = Color.Black),
                        modifier = Modifier.height(40.dp).testTag("launch_speed_buzzer_btn")
                    ) {
                        Icon(Icons.Filled.Bolt, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(4.dp))
                        Text("Buzzer", fontWeight = FontWeight.Bold)
                    }
                }
            }
        }

        if (myDuels.isNotEmpty()) {
            item {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("Your Active & Completed Duels", style = MaterialTheme.typography.labelLarge, color = VioletAi)
                    myDuels.forEach { d ->
                        Card(
                            shape = RoundedCornerShape(14.dp),
                            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                            modifier = Modifier.fillMaxWidth().border(1.dp, VioletAi.copy(alpha = 0.4f), RoundedCornerShape(14.dp))
                        ) {
                            Row(
                                modifier = Modifier.padding(12.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text("${d.topic} • ${d.status}", style = MaterialTheme.typography.titleSmall)
                                    Text(
                                        "${d.hostName} (${d.hostScore}) vs ${d.guestName.ifBlank { "Waiting..." }} (${d.guestScore})",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                                if (d.status != "FINISHED") {
                                    Button(onClick = { onJoinDuel(d) }) { Text("Play") }
                                }
                            }
                        }
                    }
                }
            }
        }

        if (waitingDuels.isNotEmpty()) {
            item {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    waitingDuels.forEach { duel ->
                        Card(
                            shape = RoundedCornerShape(14.dp),
                            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Row(
                                modifier = Modifier.padding(12.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Column {
                                    Text("${duel.hostName} challenges you!", style = MaterialTheme.typography.titleSmall)
                                    Text("Topic: ${duel.topic} • 10 Qs Race", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                }
                                Button(onClick = { onJoinDuel(duel) }) {
                                    Text(if (duel.hostUid == profile?.userId) "Open" else "Battle")
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    // 30-Day Guarded DatePickers
    if (pickingStart || pickingEnd) {
        val state = rememberDatePickerState(
            initialSelectedDateMillis = if (pickingStart) customStartDateMillis else customEndDateMillis,
            selectableDates = object : SelectableDates {
                override fun isSelectableDate(utcTimeMillis: Long): Boolean {
                    return utcTimeMillis in thirtyDaysAgo..nowMillis
                }
            }
        )
        DatePickerDialog(
            onDismissRequest = { pickingStart = false; pickingEnd = false },
            confirmButton = {
                TextButton(onClick = {
                    val picked = state.selectedDateMillis
                    if (picked != null) {
                        if (pickingStart) customStartDateMillis = picked
                        else customEndDateMillis = picked
                    }
                    pickingStart = false
                    pickingEnd = false
                }) { Text("Apply") }
            },
            dismissButton = {
                TextButton(onClick = { pickingStart = false; pickingEnd = false }) { Text("Cancel") }
            }
        ) {
            DatePicker(state = state)
        }
    }

    if (showSquadDialog) {
        AlertDialog(
            onDismissRequest = { showSquadDialog = false },
            title = { Text("Study Squad (5–10 Members)") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    OutlinedTextField(
                        value = squadInput,
                        onValueChange = { squadInput = it },
                        label = { Text("Squad Name (to Create) OR Invite Code (to Join)") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            },
            confirmButton = {
                Button(onClick = {
                    onCreateSquad(squadInput)
                    showSquadDialog = false
                }) { Text("Create New") }
            },
            dismissButton = {
                OutlinedButton(onClick = {
                    onJoinSquad(squadInput)
                    showSquadDialog = false
                }) { Text("Join by Code") }
            }
        )
    }

    if (showCreateDuelDialog) {
        AlertDialog(
            onDismissRequest = { showCreateDuelDialog = false },
            title = { Text("Launch 1v1 Live Quiz Duel") },
            text = {
                OutlinedTextField(
                    value = duelTopic,
                    onValueChange = { duelTopic = it },
                    label = { Text("Duel Topic (e.g., Genetics, Optics, Organic)") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
            },
            confirmButton = {
                Button(onClick = {
                    onCreateDuel(duelTopic)
                    showCreateDuelDialog = false
                }) { Text("Create Room") }
            },
            dismissButton = {
                TextButton(onClick = { showCreateDuelDialog = false }) { Text("Cancel") }
            }
        )
    }

    if (showSpeedBuzzerDialog && buzzerQuestions.isNotEmpty()) {
        SpeedBuzzerDuelDialog(
            questions = buzzerQuestions,
            onFinish = { attempts, bonusPts ->
                onCompleteSpeedBuzzerDuel("Speed Buzzer 5-Q Duel", attempts, bonusPts)
                showSpeedBuzzerDialog = false
            },
            onDismiss = { showSpeedBuzzerDialog = false }
        )
    }
}

@Composable
private fun SpeedBuzzerDuelDialog(
    questions: List<NeetQuestion>,
    onFinish: (List<PracticeAttemptEntity>, Int) -> Unit,
    onDismiss: () -> Unit
) {
    var qIndex by remember { mutableIntStateOf(0) }
    var elapsedMs by remember { mutableLongStateOf(0L) }
    var playerScore by remember { mutableIntStateOf(0) }
    var rivalScore by remember { mutableIntStateOf(0) }
    var speedBonus by remember { mutableIntStateOf(0) }
    var lastStatus by remember { mutableStateOf("Hit the right answer faster than your rival!") }
    var isFinished by remember { mutableStateOf(false) }
    val sessionId = remember { "buzzer_${System.currentTimeMillis()}" }
    val attempts = remember { mutableStateListOf<PracticeAttemptEntity>() }

    LaunchedEffect(qIndex, isFinished) {
        if (!isFinished) {
            elapsedMs = 0L
            while (elapsedMs < 15_000L && !isFinished) {
                delay(100L)
                elapsedMs += 100L
            }
            if (!isFinished && elapsedMs >= 15_000L) {
                rivalScore += 4
                lastStatus = "⏱ Time up on Q.${qIndex + 1}! Rival scored +4."
                if (qIndex < questions.lastIndex) {
                    qIndex++
                } else {
                    isFinished = true
                }
            }
        }
    }

    val currentQ = questions[qIndex.coerceIn(0, questions.lastIndex)]

    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text("⚡ Speed Buzzer (${qIndex + 1}/${questions.size})", style = MaterialTheme.typography.titleMedium)
                Text(
                    "${"%.1f".format((15_000L - elapsedMs).coerceAtLeast(0L) / 1000f)}s",
                    style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                    color = if (elapsedMs > 10_000L) DinuCrimson else CyanSpark
                )
            }
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text("You: $playerScore pts (+$speedBonus⚡)", color = EmeraldRank, style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold))
                    Text("Rival Bot: $rivalScore pts", color = GoldShield, style = MaterialTheme.typography.labelMedium)
                }
                LinearProgressIndicator(
                    progress = { ((15_000L - elapsedMs).coerceAtLeast(0L) / 15_000f) },
                    color = CyanSpark,
                    modifier = Modifier.fillMaxWidth().height(6.dp).clip(RoundedCornerShape(3.dp))
                )
                Text(lastStatus, style = MaterialTheme.typography.labelSmall, color = GoldShield)

                if (!isFinished) {
                    Text(
                        currentQ.hindiStem.ifBlank { currentQ.stem },
                        style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.SemiBold)
                    )
                    currentQ.options.forEachIndexed { optIdx, optText ->
                        val letter = listOf("A", "B", "C", "D").getOrElse(optIdx) { "?" }
                        OutlinedButton(
                            onClick = {
                                val secSpent = (elapsedMs / 1000L).toInt().coerceAtLeast(1)
                                val isOk = optIdx == currentQ.correctIndex
                                val bonus = when {
                                    !isOk -> 0
                                    elapsedMs <= 4_000L -> 3
                                    elapsedMs <= 8_000L -> 2
                                    else -> 1
                                }
                                if (isOk) {
                                    playerScore += 4 + bonus
                                    speedBonus += bonus
                                    lastStatus = "⚡ Buzzer Hit (${"%.1f".format(elapsedMs / 1000f)}s)! +4 & +$bonus Speed Bonus"
                                } else {
                                    playerScore -= 1
                                    rivalScore += 4
                                    lastStatus = "❌ Wrong (-1). Rival buzzed +4!"
                                }
                                if (elapsedMs > 6500L && isOk) rivalScore += 4

                                val nowMs = System.currentTimeMillis()
                                attempts.add(
                                    PracticeAttemptEntity(
                                        id = "${sessionId}_${qIndex}_${UUID.randomUUID().toString().take(4)}",
                                        sessionId = sessionId,
                                        questionId = currentQ.id,
                                        subject = currentQ.subject.label,
                                        chapter = currentQ.chapter,
                                        topic = currentQ.chapter,
                                        difficulty = currentQ.level.name,
                                        basis = currentQ.basis.name,
                                        isCorrect = isOk,
                                        isTrapQuestion = currentQ.isTrapQuestion,
                                        timeSpentSec = secSpent,
                                        optionSwitchCount = 0,
                                        isTukka = false,
                                        sourceType = "SPEED_BUZZER_DUEL",
                                        timestampMillis = nowMs,
                                        dayKey = PracticeAnalyticsEngine.dayKeyFor(nowMs)
                                    )
                                )
                                if (qIndex < questions.lastIndex) {
                                    qIndex++
                                } else {
                                    isFinished = true
                                }
                            },
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text("$letter. $optText", modifier = Modifier.fillMaxWidth())
                        }
                    }
                } else {
                    Surface(
                        color = (if (playerScore >= rivalScore) EmeraldRank else DinuCrimson).copy(alpha = 0.14f),
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                            Text(
                                if (playerScore >= rivalScore) "🏆 Victory! You Out-Buzzed Rival!" else "🥈 Close Race! Save & Rematch",
                                style = MaterialTheme.typography.titleSmall,
                                color = if (playerScore >= rivalScore) EmeraldRank else GoldShield
                            )
                            Text(
                                "Final Score: $playerScore pts (Speed Bonus +$speedBonus) vs Rival $rivalScore pts",
                                style = MaterialTheme.typography.bodySmall
                            )
                        }
                    }
                }
            }
        },
        confirmButton = {
            if (isFinished) {
                Button(onClick = { onFinish(attempts.toList(), speedBonus) }) {
                    Text("Save Duel to Analytics")
                }
            } else {
                TextButton(onClick = onDismiss) { Text("Forfeit") }
            }
        }
    )
}

@Composable
private fun LeaderboardEntryCard(
    rank: Int,
    title: String,
    subtitle: String,
    score: String,
    accent: Color,
    isMine: Boolean
) {
    Card(
        shape = RoundedCornerShape(14.dp),
        colors = CardDefaults.cardColors(
            containerColor = if (isMine) accent.copy(alpha = 0.12f) else MaterialTheme.colorScheme.surface
        ),
        modifier = Modifier
            .fillMaxWidth()
            .border(
                width = if (isMine) 1.5.dp else 1.dp,
                color = if (isMine) accent else MaterialTheme.colorScheme.outline.copy(alpha = 0.35f),
                shape = RoundedCornerShape(14.dp)
            )
    ) {
        Row(
            modifier = Modifier.padding(12.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                modifier = Modifier
                    .size(34.dp)
                    .clip(CircleShape)
                    .background(accent.copy(alpha = 0.18f)),
                contentAlignment = Alignment.Center
            ) {
                Text("#$rank", style = MaterialTheme.typography.labelLarge, color = accent)
            }
            Spacer(Modifier.width(12.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(title, style = MaterialTheme.typography.titleSmall, color = MaterialTheme.colorScheme.onSurface)
                Text(subtitle, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
            Text(score, style = MaterialTheme.typography.labelLarge, color = accent)
        }
    }
}

@Composable
private fun EmptyLeaderboardCard(message: String) {
    Card(
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f)),
        modifier = Modifier.fillMaxWidth()
    ) {
        Text(
            text = message,
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.padding(16.dp)
        )
    }
}
