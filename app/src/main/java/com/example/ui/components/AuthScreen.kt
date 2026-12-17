package com.example.ui.components

import android.content.Intent
import android.net.Uri
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AdminPanelSettings
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.Phone
import androidx.compose.material.icons.filled.Security
import androidx.compose.material.icons.filled.Shield
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Tab
import androidx.compose.material3.TabRow
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.local.LocalAuthSession
import com.example.ui.screens.AdminPinDialog
import com.example.ui.theme.DinuCrimson
import com.example.ui.theme.EmeraldRank
import com.example.ui.theme.GoldShield

@Composable
fun AuthScreen(
    existingSession: LocalAuthSession = LocalAuthSession(),
    onRegisterStudent: (
        fullName: String,
        username: String,
        mobile: String,
        securityCode: String,
        secretCode: String,
        targetYear: String,
        onResult: (Result<Unit>) -> Unit
    ) -> Unit,
    onLoginStudent: (
        identifier: String,
        securityCode: String,
        onResult: (Result<Unit>) -> Unit
    ) -> Unit,
    onResetSingleCode: (
        identifier: String,
        resetSecurity: Boolean,
        knownOtherCode: String,
        newCode: String,
        onResult: (Result<Unit>) -> Unit
    ) -> Unit,
    onSubmitEmergencyRecovery: (
        fullName: String,
        username: String,
        mobile: String,
        onDone: (String) -> Unit
    ) -> Unit,
    onAdminPinUnlock: (String) -> Boolean,
    onAuthSuccess: () -> Unit
) {
    val context = LocalContext.current
    var authTab by remember { mutableIntStateOf(if (existingSession.username.isNotBlank()) 1 else 0) } // 0 = Sign Up, 1 = Login
    var isLoading by remember { mutableStateOf(false) }
    var errorMessage by remember { mutableStateOf<String?>(null) }
    var infoMessage by remember { mutableStateOf<String?>(null) }

    // Sign Up Fields
    var fullName by remember { mutableStateOf(existingSession.fullName) }
    var username by remember { mutableStateOf(existingSession.username) }
    var mobile by remember { mutableStateOf(existingSession.mobile) }
    var securityCode by remember { mutableStateOf("") }
    var secretCode by remember { mutableStateOf("") }
    var targetYear by remember { mutableStateOf("NEET 2027") }

    // Login Fields
    var loginIdentifier by remember { mutableStateOf(existingSession.username.ifBlank { existingSession.mobile }) }
    var loginSecurityCode by remember { mutableStateOf("") }

    // Dual-Code Reset & Forgot Both Dialogs
    var showResetDialog by remember { mutableStateOf(false) }
    var showForgotBothDialog by remember { mutableStateOf(false) }
    var showAdminDialog by remember { mutableStateOf(false) }
    var headerTapCount by remember { mutableIntStateOf(0) }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(
                Brush.verticalGradient(
                    listOf(
                        MaterialTheme.colorScheme.background,
                        MaterialTheme.colorScheme.surface
                    )
                )
            )
            .safeDrawingPadding()
            .padding(16.dp),
        contentAlignment = Alignment.Center
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .widthIn(max = 520.dp)
                .verticalScroll(rememberScrollState()),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            // Hero Banner (Triple-Tap opens Admin Login directly)
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(148.dp)
                    .clip(RoundedCornerShape(22.dp))
                    .clickable {
                        headerTapCount++
                        if (headerTapCount >= 3) {
                            headerTapCount = 0
                            showAdminDialog = true
                        }
                    }
            ) {
                Image(
                    painter = painterResource(id = R.drawable.img_hero_neet_2027),
                    contentDescription = "DINU NEET 2027 Banner",
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.fillMaxSize()
                )
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(
                            Brush.verticalGradient(
                                listOf(Color.Transparent, Color(0xE6070B14))
                            )
                        )
                )
                Row(
                    modifier = Modifier
                        .align(Alignment.BottomStart)
                        .padding(14.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Box(
                        modifier = Modifier
                            .size(42.dp)
                            .clip(CircleShape)
                            .background(DinuCrimson),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Filled.Shield,
                            contentDescription = "DINU Shield",
                            tint = Color.White
                        )
                    }
                    Spacer(Modifier.width(12.dp))
                    Column {
                        Text(
                            text = "DINU NEET 2027 V2",
                            style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.ExtraBold),
                            color = Color.White
                        )
                        Text(
                            text = "Stage 1: Compulsory Aspirant Verification Gate",
                            style = MaterialTheme.typography.labelSmall,
                            color = GoldShield
                        )
                    }
                }
            }

            Card(
                colors = CardDefaults.cardColors(
                    containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.65f)
                ),
                shape = RoundedCornerShape(20.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .border(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.25f), RoundedCornerShape(20.dp))
            ) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    TabRow(selectedTabIndex = authTab) {
                        Tab(
                            selected = authTab == 0,
                            onClick = { authTab = 0; errorMessage = null; infoMessage = null },
                            text = { Text("🆕 New Sign Up", fontWeight = FontWeight.Bold) },
                            modifier = Modifier.testTag("auth_tab_signup")
                        )
                        Tab(
                            selected = authTab == 1,
                            onClick = { authTab = 1; errorMessage = null; infoMessage = null },
                            text = { Text("🔑 Student Login", fontWeight = FontWeight.Bold) },
                            modifier = Modifier.testTag("auth_tab_login")
                        )
                    }

                    if (authTab == 0) {
                        // STAGE 1A: COMPULSORY NEW USER SIGN UP
                        OutlinedTextField(
                            value = fullName,
                            onValueChange = { fullName = it; errorMessage = null },
                            leadingIcon = { Icon(Icons.Filled.Person, contentDescription = null) },
                            label = { Text("Full Name (पूरा नाम)") },
                            singleLine = true,
                            modifier = Modifier.fillMaxWidth().testTag("signup_fullname")
                        )
                        OutlinedTextField(
                            value = username,
                            onValueChange = {
                                username = it.lowercase().filter { c -> c.isLetterOrDigit() || c == '_' }.take(24)
                                errorMessage = null
                            },
                            label = { Text("Unique Username (e.g. rahul_aiims27)") },
                            prefix = { Text("@") },
                            singleLine = true,
                            modifier = Modifier.fillMaxWidth().testTag("signup_username")
                        )
                        OutlinedTextField(
                            value = mobile,
                            onValueChange = {
                                mobile = it.filter { c -> c.isDigit() }.take(10)
                                errorMessage = null
                            },
                            leadingIcon = { Icon(Icons.Filled.Phone, contentDescription = null) },
                            label = { Text("10-Digit Mobile Number") },
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone),
                            singleLine = true,
                            modifier = Modifier.fillMaxWidth().testTag("signup_mobile")
                        )
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            OutlinedTextField(
                                value = securityCode,
                                onValueChange = { securityCode = it.take(16); errorMessage = null },
                                leadingIcon = { Icon(Icons.Filled.Lock, contentDescription = null) },
                                label = { Text("Security Code") },
                                singleLine = true,
                                modifier = Modifier.weight(1f).testTag("signup_security_code")
                            )
                            OutlinedTextField(
                                value = secretCode,
                                onValueChange = { secretCode = it.take(16); errorMessage = null },
                                leadingIcon = { Icon(Icons.Filled.Security, contentDescription = null) },
                                label = { Text("Secret Code") },
                                singleLine = true,
                                modifier = Modifier.weight(1f).testTag("signup_secret_code")
                            )
                        }
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            listOf("NEET 2027", "NEET 2028").forEach { yr ->
                                FilterChip(
                                    selected = targetYear == yr,
                                    onClick = { targetYear = yr },
                                    label = { Text(yr) }
                                )
                            }
                        }

                        Button(
                            onClick = {
                                val cleanName = fullName.trim()
                                val cleanUser = username.trim()
                                val cleanMob = mobile.trim()
                                when {
                                    cleanName.length < 2 -> errorMessage = "कृपया अपना पूरा नाम लिखें।"
                                    cleanUser.length < 3 -> errorMessage = "Username कम से कम 3 अक्षरों का होना चाहिए।"
                                    cleanMob.length != 10 -> errorMessage = "कृपया 10 अंकों का सही मोबाइल नंबर दर्ज करें।"
                                    securityCode.trim().length < 4 -> errorMessage = "Security Code कम से कम 4 अक्षरों का रखें।"
                                    secretCode.trim().length < 4 -> errorMessage = "Secret Code कम से कम 4 अक्षरों का रखें।"
                                    else -> {
                                        isLoading = true
                                        errorMessage = null
                                        onRegisterStudent(
                                            cleanName,
                                            cleanUser,
                                            cleanMob,
                                            securityCode.trim(),
                                            secretCode.trim(),
                                            targetYear
                                        ) { res ->
                                            isLoading = false
                                            res.onSuccess { onAuthSuccess() }
                                                .onFailure { errorMessage = it.message ?: "Sign Up विफल रहा।" }
                                        }
                                    }
                                }
                            },
                            enabled = !isLoading,
                            shape = RoundedCornerShape(14.dp),
                            colors = ButtonDefaults.buttonColors(containerColor = EmeraldRank),
                            modifier = Modifier.fillMaxWidth().height(52.dp).testTag("signup_submit_button")
                        ) {
                            if (isLoading) {
                                CircularProgressIndicator(Modifier.size(20.dp), color = Color.White, strokeWidth = 2.dp)
                            } else {
                                Text("Create Account & Enter App →", fontWeight = FontWeight.ExtraBold)
                            }
                        }
                    } else {
                        // STAGE 1B: RETURNING STUDENT LOGIN
                        OutlinedTextField(
                            value = loginIdentifier,
                            onValueChange = { loginIdentifier = it; errorMessage = null },
                            leadingIcon = { Icon(Icons.Filled.Person, contentDescription = null) },
                            label = { Text("Username or 10-Digit Mobile") },
                            singleLine = true,
                            modifier = Modifier.fillMaxWidth().testTag("login_identifier")
                        )
                        OutlinedTextField(
                            value = loginSecurityCode,
                            onValueChange = { loginSecurityCode = it; errorMessage = null },
                            leadingIcon = { Icon(Icons.Filled.Lock, contentDescription = null) },
                            label = { Text("Security Code") },
                            singleLine = true,
                            modifier = Modifier.fillMaxWidth().testTag("login_security_code")
                        )

                        Button(
                            onClick = {
                                if (loginIdentifier.isBlank() || loginSecurityCode.isBlank()) {
                                    errorMessage = "कृपया Username/Mobile और Security Code दोनों डालें।"
                                } else {
                                    isLoading = true
                                    errorMessage = null
                                    onLoginStudent(loginIdentifier.trim(), loginSecurityCode.trim()) { res ->
                                        isLoading = false
                                        res.onSuccess { onAuthSuccess() }
                                            .onFailure { errorMessage = it.message ?: "Login विफल: कोड या यूज़रनेम गलत है।" }
                                    }
                                }
                            },
                            enabled = !isLoading,
                            shape = RoundedCornerShape(14.dp),
                            colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.primary),
                            modifier = Modifier.fillMaxWidth().height(52.dp).testTag("login_submit_button")
                        ) {
                            if (isLoading) {
                                CircularProgressIndicator(Modifier.size(20.dp), color = Color.White, strokeWidth = 2.dp)
                            } else {
                                Text("Verify & Unlock Session →", fontWeight = FontWeight.ExtraBold)
                            }
                        }

                        // Dual-Code Self-Reset & Forgot Both Recovery Triggers
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            TextButton(onClick = { showResetDialog = true }) {
                                Text("Reset Security / Secret Code", style = MaterialTheme.typography.labelSmall)
                            }
                            TextButton(onClick = { showForgotBothDialog = true }) {
                                Text(
                                    "Forgot Both — Find Help",
                                    style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                    color = DinuCrimson
                                )
                            }
                        }
                    }

                    if (errorMessage != null) {
                        Surface(
                            color = DinuCrimson.copy(alpha = 0.15f),
                            shape = RoundedCornerShape(10.dp),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text(
                                text = "⚠️ $errorMessage",
                                style = MaterialTheme.typography.bodySmall,
                                color = DinuCrimson,
                                textAlign = TextAlign.Center,
                                modifier = Modifier.padding(10.dp)
                            )
                        }
                    }

                    if (infoMessage != null) {
                        Surface(
                            color = EmeraldRank.copy(alpha = 0.15f),
                            shape = RoundedCornerShape(10.dp),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text(
                                text = "✅ $infoMessage",
                                style = MaterialTheme.typography.bodySmall,
                                color = EmeraldRank,
                                textAlign = TextAlign.Center,
                                modifier = Modifier.padding(10.dp)
                            )
                        }
                    }
                }
            }

            // Admin Direct Bypass Trigger (Bypasses Stage 2 App Lock automatically)
            TextButton(
                onClick = { showAdminDialog = true },
                modifier = Modifier.testTag("auth_admin_login_button")
            ) {
                Icon(Icons.Filled.AdminPanelSettings, contentDescription = null, tint = GoldShield, modifier = Modifier.size(16.dp))
                Spacer(Modifier.width(6.dp))
                Text("Admin / Sub-Admin Command Login", style = MaterialTheme.typography.labelMedium, color = GoldShield)
            }
        }
    }

    // 1. Self-Service Dual-Code Reset Dialog (Security requires Secret, Secret requires Security)
    if (showResetDialog) {
        var idInput by remember { mutableStateOf(loginIdentifier) }
        var resetSecurity by remember { mutableStateOf(true) }
        var knownCode by remember { mutableStateOf("") }
        var freshCode by remember { mutableStateOf("") }
        AlertDialog(
            onDismissRequest = { showResetDialog = false },
            title = { Text("🔐 Dual-Code Self Reset") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        FilterChip(selected = resetSecurity, onClick = { resetSecurity = true }, label = { Text("Reset Security") })
                        FilterChip(selected = !resetSecurity, onClick = { resetSecurity = false }, label = { Text("Reset Secret") })
                    }
                    OutlinedTextField(
                        value = idInput,
                        onValueChange = { idInput = it },
                        label = { Text("Username or Mobile") },
                        singleLine = true
                    )
                    OutlinedTextField(
                        value = knownCode,
                        onValueChange = { knownCode = it },
                        label = { Text(if (resetSecurity) "Enter Current Secret Code" else "Enter Current Security Code") },
                        singleLine = true
                    )
                    OutlinedTextField(
                        value = freshCode,
                        onValueChange = { freshCode = it.take(16) },
                        label = { Text(if (resetSecurity) "New Security Code (4+ chars)" else "New Secret Code (4+ chars)") },
                        singleLine = true
                    )
                }
            },
            confirmButton = {
                Button(onClick = {
                    onResetSingleCode(idInput.trim(), resetSecurity, knownCode.trim(), freshCode.trim()) { res ->
                        res.onSuccess {
                            showResetDialog = false
                            infoMessage = "Code सफलतापूर्वक अपडेट हो गया! अब नए कोड से लॉगिन करें।"
                        }.onFailure {
                            errorMessage = it.message ?: "कोड रीसेट विफल।"
                        }
                    }
                }) { Text("Update Code") }
            },
            dismissButton = { TextButton(onClick = { showResetDialog = false }) { Text("Cancel") } }
        )
    }

    // 2. Forgot Both Codes — 2 Recovery Buttons (WhatsApp Admin + Emergency Box)
    if (showForgotBothDialog) {
        var recName by remember { mutableStateOf(fullName) }
        var recUser by remember { mutableStateOf(loginIdentifier) }
        var recMobile by remember { mutableStateOf(mobile) }
        AlertDialog(
            onDismissRequest = { showForgotBothDialog = false },
            title = { Text("🚨 Forgot Both Codes — Find Help") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(
                        "यदि आप Security Code और Secret Code दोनों भूल गए हैं, तो नीचे दिए गए 2 विकल्पों से तुरंत सहायता प्राप्त करें:",
                        style = MaterialTheme.typography.bodySmall
                    )
                    OutlinedTextField(value = recName, onValueChange = { recName = it }, label = { Text("Full Name") }, singleLine = true)
                    OutlinedTextField(value = recUser, onValueChange = { recUser = it }, label = { Text("Username") }, singleLine = true)
                    OutlinedTextField(
                        value = recMobile,
                        onValueChange = { recMobile = it.filter { c -> c.isDigit() }.take(10) },
                        label = { Text("Registered Mobile Number") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone),
                        singleLine = true
                    )
                    OutlinedButton(
                        onClick = {
                            val msg = Uri.encode(
                                "Hello Admin, I forgot BOTH Security & Secret codes in DINU NEET 2027.\nName: $recName\nUsername: @$recUser\nMobile: $recMobile\nPlease reset my codes."
                            )
                            runCatching {
                                context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse("https://wa.me/22379778524?text=$msg")))
                            }
                        },
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text("1. 📲 WhatsApp Admin Direct", color = EmeraldRank, fontWeight = FontWeight.Bold)
                    }
                    Button(
                        onClick = {
                            onSubmitEmergencyRecovery(recName, recUser, recMobile) { statusMsg ->
                                showForgotBothDialog = false
                                infoMessage = statusMsg
                            }
                        },
                        colors = ButtonDefaults.buttonColors(containerColor = DinuCrimson),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text("2. 🚨 Send Ticket to Admin Emergency Box", fontWeight = FontWeight.Bold)
                    }
                }
            },
            confirmButton = { TextButton(onClick = { showForgotBothDialog = false }) { Text("Close") } }
        )
    }

    if (showAdminDialog) {
        AdminPinDialog(
            onVerifyPin = { key ->
                val ok = onAdminPinUnlock(key)
                if (ok) onAuthSuccess()
                ok
            },
            onDismiss = { showAdminDialog = false }
        )
    }
}
