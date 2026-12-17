package com.example.ui.screens

import android.Manifest
import android.annotation.SuppressLint
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.webkit.WebChromeClient
import android.webkit.WebSettings
import android.webkit.WebView
import android.webkit.WebViewClient
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.camera.core.CameraSelector
import androidx.camera.core.Preview
import androidx.camera.lifecycle.ProcessCameraProvider
import androidx.camera.view.PreviewView
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.gestures.detectTransformGestures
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
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.Autorenew
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Code
import androidx.compose.material.icons.filled.CreateNewFolder
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Folder
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.Link
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Quiz
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.UploadFile
import androidx.compose.material.icons.filled.Videocam
import androidx.compose.material.icons.filled.Visibility
import androidx.compose.material.icons.filled.VisibilityOff
import androidx.compose.material.icons.filled.ZoomIn
import androidx.compose.material.icons.filled.ZoomOut
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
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
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.core.content.ContextCompat
import androidx.lifecycle.compose.LocalLifecycleOwner
import com.example.data.model.ThreeDModelItem
import com.example.data.model.ThreeDSourceType
import com.example.data.model.ThreeDTopicFolder
import com.example.data.seed.NeetQuestionBank
import com.example.ui.components.UniversalVaultButton
import com.example.ui.theme.CobaltAccent
import com.example.ui.theme.CyanSpark
import com.example.ui.theme.DinuCrimson
import com.example.ui.theme.EmeraldRank
import com.example.ui.theme.GoldShield
import com.example.ui.theme.VioletAi
import java.util.UUID
import kotlin.math.cos
import kotlin.math.hypot
import kotlin.math.sin

data class Colorful3DNode(
    val id: String,
    val labelHindi: String,
    val detailHindi: String,
    val x: Float,
    val y: Float,
    val z: Float,
    val radius: Float,
    val primaryColor: Color,
    val highlightColor: Color,
    val isCustomAdded: Boolean = false
)

data class Colorful3DEdge(
    val fromIndex: Int,
    val toIndex: Int,
    val color: Color,
    val isHydrogenOrLonePair: Boolean = false
)

private fun buildPreset3DGeometry(
    presetKey: String,
    vseprIndex: Int
): Pair<List<Colorful3DNode>, List<Colorful3DEdge>> {
    return when (presetKey) {
        "OVARY_3D" -> {
            val nodes = listOf(
                Colorful3DNode("ov_1", "प्राथमिक पुटक (Primary Follicle)", "अंडजनन की प्रारंभिक अवस्था जिसमें प्राथमिक अंडक ग्रैनुलोसा कोशिकाओं से घिरा होता है।", -1.4f, -0.8f, 0.5f, 20f, Color(0xFF38BDF8), Color(0xFFBAE6FD)),
                Colorful3DNode("ov_2", "तृतीयक पुटक (Tertiary Follicle)", "द्रव से भरी गुहा 'एंट्रम' (Antrum) इसकी प्रमुख पहचान है।", -0.5f, -1.2f, -0.4f, 25f, Color(0xFF818CF8), Color(0xFFE0E7FF)),
                Colorful3DNode("ov_3", "परिपक्व ग्राफी पुटक (Graafian Follicle)", "अंडोत्सर्ग से ठीक पहले का परिपक्व पुटक जिसमें ज़ोना पेलुसिडा विकसित होती है।", 0.9f, -0.7f, 0.6f, 32f, Color(0xFFF43F5E), Color(0xFFFECDD3)),
                Colorful3DNode("ov_4", "अंडोत्सर्ग (Ovulation - Ovum)", "14वें दिन LH सर्ज के कारण द्वितीयक अंडक (Secondary Oocyte) मुक्त होता है।", 1.75f, 0.15f, 0.2f, 22f, Color(0xFFF59E0B), Color(0xFFFEF08A)),
                Colorful3DNode("ov_5", "पीत पिंड (Corpus Luteum)", "अत्यधिक मात्रा में प्रोजेस्टेरॉन (Progesterone) स्रावित करता है जो गर्भाशय अंतःस्तर बनाए रखता है।", 0.4f, 1.15f, -0.3f, 29f, Color(0xFFEAB308), Color(0xFFFEF9C3)),
                Colorful3DNode("ov_6", "रक्त वाहिकाएँ (Ovarian Medulla Vessels)", "अंडाशय के आंतरिक मध्यांश (Medulla) में रक्त व तंत्रिका आपूर्ति।", -1.1f, 0.85f, -0.5f, 19f, Color(0xFF10B981), Color(0xFFA7F3D0))
            )
            val edges = listOf(
                Colorful3DEdge(0, 1, CyanSpark),
                Colorful3DEdge(1, 2, VioletAi),
                Colorful3DEdge(2, 3, DinuCrimson, true),
                Colorful3DEdge(2, 4, GoldShield),
                Colorful3DEdge(4, 5, EmeraldRank),
                Colorful3DEdge(5, 0, CobaltAccent)
            )
            nodes to edges
        }
        "HEART_3D" -> {
            val nodes = listOf(
                Colorful3DNode("ht_1", "दायाँ अलिंद (Right Atrium)", "महाशिराओं (Vena Cava) से अशुद्ध (विऑक्सीजनित) रक्त प्राप्त करता है।", -1.1f, -0.95f, 0.35f, 26f, Color(0xFF3B82F6), Color(0xFF93C5FD)),
                Colorful3DNode("ht_2", "बायाँ अलिंद (Left Atrium)", "फुफ्फुसीय शिराओं से शुद्ध ऑक्सीजनित रक्त प्राप्त करता है।", 1.1f, -0.95f, 0.35f, 26f, Color(0xFFEF4444), Color(0xFFFCA5A5)),
                Colorful3DNode("ht_3", "दायाँ निलय (Right Ventricle)", "फुफ्फुसीय धमनी द्वारा रक्त को फेफड़ों में पंप करता है।", -0.85f, 0.95f, -0.25f, 30f, Color(0xFF06B6D4), Color(0xFFA5F3FC)),
                Colorful3DNode("ht_4", "बायाँ निलय (Left Ventricle)", "सबसे मोटी पेशीय भित्ति; महाधमनी (Aorta) द्वारा पूरे शरीर में रक्त भेजता है।", 0.85f, 1.05f, -0.25f, 33f, Color(0xFFE11D48), Color(0xFFFDA4AF)),
                Colorful3DNode("ht_5", "SA नोड (Pacemaker)", "दाएँ अलिंद के ऊपरी दाएँ कोने पर स्थित; 70–75 क्रिया विभव/मिनट उत्पन्न करता है।", -1.55f, -1.25f, 0.55f, 17f, Color(0xFFF59E0B), Color(0xFFFEF08A))
            )
            val edges = listOf(
                Colorful3DEdge(0, 2, CyanSpark),
                Colorful3DEdge(1, 3, DinuCrimson),
                Colorful3DEdge(0, 1, VioletAi, true),
                Colorful3DEdge(2, 3, GoldShield, true),
                Colorful3DEdge(4, 0, EmeraldRank)
            )
            nodes to edges
        }
        "VSEPR_3D" -> {
            val centralLabel = when (vseprIndex) {
                0 -> "कार्बन (C) • sp³ (109.5°)"
                1 -> "नाइट्रोजन (N) • sp³ (107°)"
                2 -> "ऑक्सीजन (O) • sp³ (104.5°)"
                else -> "सल्फर (S) • sp³d² (90°)"
            }
            val nodes = mutableListOf(
                Colorful3DNode("vs_c", centralLabel, "केंद्रीय परमाणु जिस पर बंध युग्म एवं एकाकी युग्म प्रतिकर्षण (VSEPR) कार्य करता है।", 0f, 0f, 0f, 31f, Color(0xFF8B5CF6), Color(0xFFDDD6FE)),
                Colorful3DNode("vs_1", "बंध परमाणु 1 (Bond Pair)", "सहसंयोजक सिग्मा (σ) बंध युग्म।", 1.45f, 0.85f, 0.65f, 21f, Color(0xFF10B981), Color(0xFFA7F3D0)),
                Colorful3DNode("vs_2", "बंध परमाणु 2 (Bond Pair)", "सहसंयोजक सिग्मा (σ) बंध युग्म।", -1.45f, 0.85f, 0.65f, 21f, Color(0xFF10B981), Color(0xFFA7F3D0)),
                Colorful3DNode("vs_3", if (vseprIndex == 2) "एकाकी युग्म 1 (Lone Pair)" else "बंध परमाणु 3", if (vseprIndex == 2) "lp-lp प्रतिकर्षण कोण को 109.5° से घटाकर 104.5° कर देता है।" else "सिग्मा बंध युग्म", 0f, -1.45f, 0.85f, 22f, if (vseprIndex == 2) GoldShield else Color(0xFF06B6D4), Color(0xFFFEF08A)),
                Colorful3DNode("vs_4", if (vseprIndex >= 1) "एकाकी युग्म (Lone Pair)" else "बंध परमाणु 4", if (vseprIndex >= 1) "एकाकी युग्म-बंध युग्म प्रतिकर्षण के कारण बंध कोण संकुचित होता है।" else "चतुष्फलकीय शीर्ष परमाणु", 0f, 0.35f, -1.55f, 22f, if (vseprIndex >= 1) GoldShield else Color(0xFF06B6D4), Color(0xFFFEF08A))
            )
            if (vseprIndex == 3) {
                nodes.add(Colorful3DNode("vs_5", "अक्षीय फ्लोरीन 5 (90°)", "अष्टफलकीय ज्यामिति में सभी 12 कोण 90° के होते हैं।", 0f, 1.65f, 0f, 20f, Color(0xFFF43F5E), Color(0xFFFECDD3)))
                nodes.add(Colorful3DNode("vs_6", "अक्षीय फ्लोरीन 6 (90°)", "पूर्णतः सममित एवं अध्रुवीय (μ = 0 D) अणु।", 0f, -1.65f, 0f, 20f, Color(0xFFF43F5E), Color(0xFFFECDD3)))
            }
            val edges = (1 until nodes.size).map { idx ->
                Colorful3DEdge(0, idx, if (nodes[idx].labelHindi.contains("एकाकी")) GoldShield else CyanSpark, nodes[idx].labelHindi.contains("एकाकी"))
            }
            nodes to edges
        }
        else -> {
            // Colorful DNA Double Helix (Default)
            val nodes = mutableListOf<Colorful3DNode>()
            val edges = mutableListOf<Colorful3DEdge>()
            val basePairs = listOf(
                "A = T (2 हाइड्रोजन बंध)" to (Color(0xFF10B981) to Color(0xFFF43F5E)),
                "G ≡ C (3 हाइड्रोजन बंध)" to (Color(0xFF38BDF8) to Color(0xFFF59E0B)),
                "फॉस्फोडाइएस्टर मेरुदंड (5'→3')" to (Color(0xFF8B5CF6) to Color(0xFFEC4899)),
                "A = T क्षार युग्म" to (Color(0xFF10B981) to Color(0xFFF43F5E)),
                "G ≡ C क्षार युग्म" to (Color(0xFF38BDF8) to Color(0xFFF59E0B)),
                "प्रतिसमानांतर रज्जु (3'→5')" to (Color(0xFF8B5CF6) to Color(0xFFEC4899)),
                "A = T क्षार युग्म" to (Color(0xFF10B981) to Color(0xFFF43F5E)),
                "G ≡ C क्षार युग्म" to (Color(0xFF38BDF8) to Color(0xFFF59E0B))
            )
            for (i in 0 until 8) {
                val angle = i * 0.78f
                val y = (i - 3.5f) * 0.44f
                val (label, pairColors) = basePairs[i]
                nodes.add(
                    Colorful3DNode(
                        id = "dna_a_$i",
                        labelHindi = "रज्जु-1: $label",
                        detailHindi = "दो क्रमिक क्षार युग्मों के बीच दूरी 0.34 nm तथा एक पूर्ण घुमाव (10 bp) की पिच 3.4 nm होती है।",
                        x = cos(angle) * 1.15f,
                        y = y,
                        z = sin(angle) * 1.15f,
                        radius = 18f,
                        primaryColor = pairColors.first,
                        highlightColor = Color.White
                    )
                )
                nodes.add(
                    Colorful3DNode(
                        id = "dna_b_$i",
                        labelHindi = "रज्जु-2: $label",
                        detailHindi = "चारगैफ नियम के अनुसार A + G = T + C (प्यूरीन = पिरिमिडीन)।",
                        x = cos(angle + 3.1416f) * 1.15f,
                        y = y,
                        z = sin(angle + 3.1416f) * 1.15f,
                        radius = 18f,
                        primaryColor = pairColors.second,
                        highlightColor = Color.White
                    )
                )
                edges.add(Colorful3DEdge(i * 2, i * 2 + 1, GoldShield, true))
                if (i > 0) {
                    edges.add(Colorful3DEdge((i - 1) * 2, i * 2, CyanSpark, false))
                    edges.add(Colorful3DEdge((i - 1) * 2 + 1, i * 2 + 1, VioletAi, false))
                }
            }
            nodes to edges
        }
    }
}

@SuppressLint("SetJavaScriptEnabled")
@Composable
fun VisualLab3DScreen(
    isAdmin: Boolean = false,
    privateVaultRefs: Set<String> = emptySet(),
    persistedFolders: List<ThreeDTopicFolder> = emptyList(),
    persistedModels: List<ThreeDModelItem> = emptyList(),
    onSaveFolder: (ThreeDTopicFolder) -> Unit = {},
    onDeleteFolder: (String) -> Unit = {},
    onPublishModel: (ThreeDModelItem) -> Unit = {},
    onDeleteModel: (String) -> Unit = {},
    onSave3DToPrivateVault: (ThreeDModelItem) -> Unit = {},
    onGenerateAi3DModel: (
        subject: String,
        chapter: String,
        topic: String,
        prompt: String,
        onResult: (Result<ThreeDModelItem>) -> Unit
    ) -> Unit = { _, _, _, _, cb -> cb(Result.failure(IllegalStateException("AI generator not wired"))) },
    onBackHome: () -> Unit = {},
    onShowToast: (String) -> Unit = {}
) {
    val context = LocalContext.current

    // 3-Level Hierarchy Folders: Subject -> Chapter -> Topic (Seeded + Room-Persisted Public Admin Models)
    val defaultFolders = remember {
        listOf(
            ThreeDTopicFolder("f_bio_repro_ovary", "Biology", "Human Reproduction", "Ovary & Follicular Development"),
            ThreeDTopicFolder("f_bio_mol_dna", "Biology", "Molecular Basis of Inheritance", "DNA Double Helix (B-DNA)"),
            ThreeDTopicFolder("f_bio_circ_heart", "Biology", "Body Fluids & Circulation", "Human Heart Chambers & SA Node"),
            ThreeDTopicFolder("f_chem_bond_vsepr", "Chemistry", "Chemical Bonding", "VSEPR Molecular Geometry & Bond Angles"),
            ThreeDTopicFolder("f_phy_opt_lens", "Physics", "Ray Optics", "3D Convex Lens & Magnetic Solenoid")
        )
    }

    val defaultModels = remember {
        listOf(
            ThreeDModelItem(
                id = "3d_ovary_1",
                folderId = "f_bio_repro_ovary",
                subjectName = "Biology",
                chapterName = "Human Reproduction",
                topicName = "Ovary & Follicular Development",
                title = "Human Ovary 3D Cross-Section (ग्राफी पुटक एवं पीत पिंड)",
                descriptionHindi = "अंडाशय के भीतर प्राथमिक पुटक से परिपक्व ग्राफी पुटक, अंडोत्सर्ग (14वाँ दिन) तथा प्रोजेस्टेरॉन स्रावी पीत पिंड की 360° त्रिविमीय संरचना।",
                ncertRef = "NCERT कक्षा 12 Biology अध्याय 3 • पृष्ठ 48",
                sourceType = ThreeDSourceType.PROCEDURAL,
                presetKey = "OVARY_3D",
                hotspotLabelsHindi = listOf("प्राथमिक पुटक", "तृतीयक पुटक (Antrum)", "ग्राफी पुटक", "अंडोत्सर्ग (Ovum)", "पीत पिंड (Corpus Luteum)")
            ),
            ThreeDModelItem(
                id = "3d_dna_1",
                folderId = "f_bio_mol_dna",
                subjectName = "Biology",
                chapterName = "Molecular Basis of Inheritance",
                topicName = "DNA Double Helix (B-DNA)",
                title = "Watson-Crick B-DNA 3D Double Helix",
                descriptionHindi = "दो प्रतिसमानांतर पॉलीन्यूक्लियोटाइड रज्जुओं (5'→3' एवं 3'→5'), A=T (2 H-बंध) व G≡C (3 H-बंध) का रंगीन 3D मॉडल।",
                ncertRef = "NCERT कक्षा 12 Biology अध्याय 6 • पृष्ठ 97",
                sourceType = ThreeDSourceType.PROCEDURAL,
                presetKey = "DNA_3D",
                hotspotLabelsHindi = listOf("A=T क्षार युग्म", "G≡C क्षार युग्म", "फॉस्फोडाइएस्टर मेरुदंड")
            ),
            ThreeDModelItem(
                id = "3d_heart_1",
                folderId = "f_bio_circ_heart",
                subjectName = "Biology",
                chapterName = "Body Fluids & Circulation",
                topicName = "Human Heart Chambers & SA Node",
                title = "Human Heart 4-Chamber & Pacemaker 3D",
                descriptionHindi = "चारों कक्षों (अलिंद व निलय), बाएँ निलय की मोटी पेशीय भित्ति तथा SA नोड की वास्तविक 3D स्थिति।",
                ncertRef = "NCERT कक्षा 11 Biology अध्याय 18 • पृष्ठ 283",
                sourceType = ThreeDSourceType.PROCEDURAL,
                presetKey = "HEART_3D",
                hotspotLabelsHindi = listOf("दायाँ अलिंद", "बायाँ अलिंद", "दायाँ निलय", "बायाँ निलय", "SA नोड")
            ),
            ThreeDModelItem(
                id = "3d_vsepr_1",
                folderId = "f_chem_bond_vsepr",
                subjectName = "Chemistry",
                chapterName = "Chemical Bonding",
                topicName = "VSEPR Molecular Geometry & Bond Angles",
                title = "VSEPR 3D Geometry & Lone-Pair Bond Angle Visualizer",
                descriptionHindi = "CH₄ (109.5°), NH₃ (107°), H₂O (104.5°) तथा SF₆ (90°) में एकाकी युग्म प्रतिकर्षण से बंध कोण परिवर्तन का 3D प्रदर्शन।",
                ncertRef = "NCERT कक्षा 11 Chemistry अध्याय 4 • पृष्ठ 114",
                sourceType = ThreeDSourceType.PROCEDURAL,
                presetKey = "VSEPR_3D",
                hotspotLabelsHindi = listOf("केंद्रीय परमाणु", "सिग्मा बंध युग्म", "एकाकी युग्म (Lone Pair)")
            )
        )
    }

    val folders = remember { mutableStateListOf<ThreeDTopicFolder>().apply { addAll(defaultFolders) } }
    val models = remember { mutableStateListOf<ThreeDModelItem>().apply { addAll(defaultModels) } }

    LaunchedEffect(persistedFolders) {
        if (persistedFolders.isNotEmpty()) {
            folders.clear()
            folders.addAll(persistedFolders)
        }
    }
    LaunchedEffect(persistedModels) {
        if (persistedModels.isNotEmpty()) {
            models.clear()
            models.addAll(persistedModels)
        }
    }

    // Navigation & Search State
    var searchQuery by remember { mutableStateOf("") }
    var selectedSubject by remember { mutableStateOf<String?>(null) }
    var selectedChapter by remember { mutableStateOf<String?>(null) }
    var selectedTopicFolder by remember { mutableStateOf<ThreeDTopicFolder?>(null) }
    var activeModel by remember { mutableStateOf<ThreeDModelItem?>(models.firstOrNull()) }
    LaunchedEffect(models.toList()) {
        if (activeModel == null && models.isNotEmpty()) {
            activeModel = models.first()
        }
    }

    // 3D Manipulation & Customization State
    var rotX by remember { mutableFloatStateOf(0.32f) }
    var rotY by remember { mutableFloatStateOf(0.45f) }
    var zoomScale by remember { mutableFloatStateOf(1.0f) }
    var panOffsetX by remember { mutableFloatStateOf(0f) }
    var panOffsetY by remember { mutableFloatStateOf(0f) }
    var explodeFactor by remember { mutableFloatStateOf(0f) }
    var layerPeelFactor by remember { mutableFloatStateOf(0f) }
    var arDeskMode by remember { mutableStateOf(false) }
    var autoRotate by remember { mutableStateOf(true) }
    var wireframeOnly by remember { mutableStateOf(false) }
    var vseprMoleculeIdx by remember { mutableIntStateOf(0) }
    var mechanismIdx by remember { mutableIntStateOf(0) }
    var mechanismStep by remember { mutableIntStateOf(0) }
    var showMechanismLab by remember { mutableStateOf(false) }
    val lifecycleOwner = LocalLifecycleOwner.current
    val arCamPermLauncher = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { granted ->
        if (granted) arDeskMode = true
        else onShowToast("Camera permission needed for AR 3D Desk Mode.")
    }

    // Student Interactive Customization: Add Custom Part / Remove-Hide Existing Parts + Practical Quiz Test Mode
    val customAddedNodes = remember { mutableStateListOf<Colorful3DNode>() }
    val hiddenNodeIds = remember { mutableStateOf(setOf<String>()) }
    var selectedNodeInfo by remember { mutableStateOf<Colorful3DNode?>(null) }
    var showAddPartDialog by remember { mutableStateOf(false) }
    var newPartName by remember { mutableStateOf("") }
    var newPartDetail by remember { mutableStateOf("") }
    var newPartColorIdx by remember { mutableIntStateOf(0) }

    // Interactive 3D Practical Test Mode
    var testModeActive by remember { mutableStateOf(false) }
    var testTargetNode by remember { mutableStateOf<Colorful3DNode?>(null) }
    var testScore by remember { mutableIntStateOf(0) }
    var testAttempts by remember { mutableIntStateOf(0) }
    var testFeedback by remember { mutableStateOf<String?>(null) }

    // Admin Folder & Model Creation / Edit Dialogs
    var showAdminCreateFolderDialog by remember { mutableStateOf(false) }
    var adminSubjInput by remember { mutableStateOf("Biology") }
    var adminChapInput by remember { mutableStateOf("Human Reproduction") }
    var adminTopicInput by remember { mutableStateOf("") }

    var showAdminModelDialog by remember { mutableStateOf(false) }
    var editingModel by remember { mutableStateOf<ThreeDModelItem?>(null) }
    var adminModelTitle by remember { mutableStateOf("") }
    var adminModelDesc by remember { mutableStateOf("") }
    var adminModelNcert by remember { mutableStateOf("") }
    var adminSourceType by remember { mutableStateOf(ThreeDSourceType.AI_GENERATED) }
    var adminCodeOrUrlInput by remember { mutableStateOf("") }
    var isAiGenerating3D by remember { mutableStateOf(false) }

    val glbOrVideoPicker = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri: Uri? ->
        if (uri != null) {
            adminCodeOrUrlInput = uri.toString()
            onShowToast("✅ 3D File / Video attached: ${uri.lastPathSegment ?: "Asset"}")
        }
    }

    val infiniteTransition = rememberInfiniteTransition(label = "3d_spin")
    val autoAngle by infiniteTransition.animateFloat(
        initialValue = 0f,
        targetValue = 6.28318f,
        animationSpec = infiniteRepeatable(tween(14000, easing = LinearEasing), RepeatMode.Restart),
        label = "auto_spin_angle"
    )
    val effectiveRotY = if (autoRotate) rotY + autoAngle else rotY

    // Search results across all 3 levels
    val searchResults = remember(searchQuery, models.toList(), folders.toList()) {
        val q = searchQuery.trim()
        if (q.isBlank()) emptyList()
        else models.filter {
            it.title.contains(q, ignoreCase = true) ||
                it.subjectName.contains(q, ignoreCase = true) ||
                it.chapterName.contains(q, ignoreCase = true) ||
                it.topicName.contains(q, ignoreCase = true) ||
                it.descriptionHindi.contains(q, ignoreCase = true)
        }
    }

    val currentGeometry = remember(activeModel?.id, activeModel?.presetKey, vseprMoleculeIdx, customAddedNodes.toList(), hiddenNodeIds.value) {
        val (baseNodes, baseEdges) = buildPreset3DGeometry(activeModel?.presetKey ?: "DNA_3D", vseprMoleculeIdx)
        val combined = (baseNodes + customAddedNodes).filterNot { hiddenNodeIds.value.contains(it.id) }
        combined to baseEdges
    }

    fun startNew3DTestQuestion() {
        val visibleNodes = currentGeometry.first
        if (visibleNodes.isNotEmpty()) {
            testTargetNode = visibleNodes.random()
            testFeedback = null
        }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(start = 14.dp, end = 14.dp, top = 10.dp, bottom = 104.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        // Top Header: Back 1 Level vs Home + Admin Create Buttons
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
                IconButton(
                    onClick = {
                        when {
                            selectedTopicFolder != null -> selectedTopicFolder = null
                            selectedChapter != null -> selectedChapter = null
                            selectedSubject != null -> selectedSubject = null
                            else -> onBackHome()
                        }
                    },
                    modifier = Modifier.size(38.dp).testTag("3d_lib_back_button")
                ) {
                    Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back 1 Level")
                }
                Column {
                    Text(
                        "🧬 Interactive 3D NEET Library",
                        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.ExtraBold),
                        color = CyanSpark
                    )
                    Text(
                        text = listOfNotNull(selectedSubject, selectedChapter, selectedTopicFolder?.topicName)
                            .joinToString(" › ")
                            .ifBlank { "360° Touch Rotate • Zoom • Add/Remove Parts • 3D Test" },
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
            IconButton(onClick = onBackHome, modifier = Modifier.size(36.dp)) {
                Icon(Icons.Filled.Home, contentDescription = "Home", tint = MaterialTheme.colorScheme.primary)
            }
        }

        // Global 3D Library Search Bar
        OutlinedTextField(
            value = searchQuery,
            onValueChange = { searchQuery = it },
            leadingIcon = { Icon(Icons.Filled.Search, contentDescription = null) },
            trailingIcon = {
                if (searchQuery.isNotBlank()) {
                    IconButton(onClick = { searchQuery = "" }) {
                        Icon(Icons.Filled.Close, contentDescription = "Clear")
                    }
                }
            },
            label = { Text("Search 3D models: Ovary, DNA, Heart, VSEPR, Bond Angle...") },
            singleLine = true,
            modifier = Modifier.fillMaxWidth().testTag("3d_search_input")
        )

        // Admin Control Strip (Create 3-Level Folder + Add 3D Model)
        if (isAdmin) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Button(
                    onClick = {
                        adminSubjInput = selectedSubject ?: "Biology"
                        adminChapInput = selectedChapter ?: "Human Reproduction"
                        adminTopicInput = ""
                        showAdminCreateFolderDialog = true
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = GoldShield, contentColor = Color.Black),
                    modifier = Modifier.weight(1f).height(42.dp).testTag("admin_add_3d_folder")
                ) {
                    Icon(Icons.Filled.CreateNewFolder, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(4.dp))
                    Text("+ Subject/Ch/Topic", style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold))
                }
                Button(
                    onClick = {
                        editingModel = null
                        adminModelTitle = ""
                        adminModelDesc = ""
                        adminModelNcert = "NCERT ${selectedSubject ?: "Biology"} • ${selectedChapter ?: "Chapter"}"
                        adminCodeOrUrlInput = ""
                        adminSourceType = ThreeDSourceType.AI_GENERATED
                        showAdminModelDialog = true
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = VioletAi),
                    modifier = Modifier.weight(1f).height(42.dp).testTag("admin_add_3d_model")
                ) {
                    Icon(Icons.Filled.Add, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(4.dp))
                    Text("+ Add 3D Model", style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold))
                }
            }
        }

        // Instant Search Results Strip
        if (searchQuery.isNotBlank()) {
            Card(
                shape = RoundedCornerShape(14.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.6f)),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(10.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text("Search Results (${searchResults.size})", style = MaterialTheme.typography.labelMedium, color = CyanSpark)
                    if (searchResults.isEmpty()) {
                        Text("कोई 3D मॉडल नहीं मिला।", style = MaterialTheme.typography.bodySmall)
                    } else {
                        searchResults.forEach { item ->
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(8.dp))
                                    .clickable {
                                        activeModel = item
                                        customAddedNodes.clear()
                                        hiddenNodeIds.value = emptySet()
                                        selectedNodeInfo = null
                                        searchQuery = ""
                                    }
                                    .padding(8.dp),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(item.title, style = MaterialTheme.typography.labelLarge, color = GoldShield)
                                    Text("${item.subjectName} › ${item.chapterName} › ${item.topicName}", style = MaterialTheme.typography.labelSmall)
                                }
                                Text("Load 3D →", style = MaterialTheme.typography.labelSmall, color = EmeraldRank)
                            }
                        }
                    }
                }
            }
        }

        // 3-Level Drill-Down Folder Browser (Subject -> Chapter -> Topic -> Models)
        Card(
            shape = RoundedCornerShape(16.dp),
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
            modifier = Modifier
                .fillMaxWidth()
                .border(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.25f), RoundedCornerShape(16.dp))
        ) {
            Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                when {
                    selectedSubject == null -> {
                        Text("Level 1: Select Subject Folder", style = MaterialTheme.typography.labelMedium, color = GoldShield)
                        val subjects = folders.map { it.subjectName }.distinct()
                        Row(
                            modifier = Modifier.horizontalScroll(rememberScrollState()),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            subjects.forEach { subj ->
                                val count = models.count { it.subjectName.equals(subj, ignoreCase = true) }
                                FilterChip(
                                    selected = false,
                                    onClick = { selectedSubject = subj },
                                    leadingIcon = { Icon(Icons.Filled.Folder, contentDescription = null, tint = GoldShield, modifier = Modifier.size(16.dp)) },
                                    label = { Text("$subj ($count)") }
                                )
                            }
                        }
                    }
                    selectedChapter == null -> {
                        Text("Level 2: $selectedSubject › Select Chapter Sub-Folder", style = MaterialTheme.typography.labelMedium, color = CyanSpark)
                        val chapters = folders.filter { it.subjectName.equals(selectedSubject, ignoreCase = true) }
                            .map { it.chapterName }.distinct()
                        Row(
                            modifier = Modifier.horizontalScroll(rememberScrollState()),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            chapters.forEach { chap ->
                                FilterChip(
                                    selected = false,
                                    onClick = { selectedChapter = chap },
                                    leadingIcon = { Icon(Icons.Filled.Folder, contentDescription = null, tint = CyanSpark, modifier = Modifier.size(16.dp)) },
                                    label = { Text(chap) }
                                )
                            }
                        }
                    }
                    selectedTopicFolder == null -> {
                        Text("Level 3: $selectedChapter › Select Topic Box", style = MaterialTheme.typography.labelMedium, color = EmeraldRank)
                        val topics = folders.filter {
                            it.subjectName.equals(selectedSubject, ignoreCase = true) &&
                                it.chapterName.equals(selectedChapter, ignoreCase = true)
                        }
                        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            topics.forEach { topic ->
                                val topicModels = models.filter { it.folderId == topic.id }
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clip(RoundedCornerShape(10.dp))
                                        .background(MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f))
                                        .clickable {
                                            selectedTopicFolder = topic
                                            topicModels.firstOrNull()?.let {
                                                activeModel = it
                                                customAddedNodes.clear()
                                                hiddenNodeIds.value = emptySet()
                                            }
                                        }
                                        .padding(10.dp),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text("📦 ${topic.topicName} (${topicModels.size} 3D models)", style = MaterialTheme.typography.labelLarge)
                                    if (isAdmin) {
                                        IconButton(
                                            onClick = {
                                                folders.removeAll { it.id == topic.id }
                                                models.removeAll { it.folderId == topic.id }
                                                onDeleteFolder(topic.id)
                                            },
                                            modifier = Modifier.size(28.dp)
                                        ) {
                                            Icon(Icons.Filled.Delete, contentDescription = "Delete Topic", tint = DinuCrimson, modifier = Modifier.size(16.dp))
                                        }
                                    }
                                }
                            }
                        }
                    }
                    else -> {
                        val topicModels = models.filter { it.folderId == selectedTopicFolder!!.id }
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text("Topic: ${selectedTopicFolder!!.topicName} (${topicModels.size})", style = MaterialTheme.typography.labelMedium, color = EmeraldRank)
                            if (isAdmin) {
                                TextButton(onClick = {
                                    editingModel = null
                                    adminSubjInput = selectedTopicFolder!!.subjectName
                                    adminChapInput = selectedTopicFolder!!.chapterName
                                    adminTopicInput = selectedTopicFolder!!.topicName
                                    adminModelTitle = ""
                                    adminModelDesc = ""
                                    adminCodeOrUrlInput = ""
                                    showAdminModelDialog = true
                                }) {
                                    Text("+ Add Model Here", color = VioletAi)
                                }
                            }
                        }
                        Row(
                            modifier = Modifier.horizontalScroll(rememberScrollState()),
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            topicModels.forEach { m ->
                                FilterChip(
                                    selected = activeModel?.id == m.id,
                                    onClick = {
                                        activeModel = m
                                        customAddedNodes.clear()
                                        hiddenNodeIds.value = emptySet()
                                        selectedNodeInfo = null
                                    },
                                    label = { Text(m.title.take(26)) }
                                )
                            }
                        }
                    }
                }
            }
        }

        // ACTIVE 3D VIEWER CARD (Colorful Shaded 3D Stage + WebView for AI/GLB/Link + Add/Remove Parts + Test Mode)
        val current = activeModel
        if (current != null) {
            Card(
                shape = RoundedCornerShape(20.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                modifier = Modifier
                    .fillMaxWidth()
                    .border(1.dp, CyanSpark.copy(alpha = 0.45f), RoundedCornerShape(20.dp))
            ) {
                Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(current.title, style = MaterialTheme.typography.titleMedium, color = GoldShield)
                            Text("${current.ncertRef} • ${current.sourceType.label}", style = MaterialTheme.typography.labelSmall, color = CyanSpark)
                        }
                        Row(horizontalArrangement = Arrangement.spacedBy(4.dp), verticalAlignment = Alignment.CenterVertically) {
                            UniversalVaultButton(
                                isInVault = privateVaultRefs.contains("3d_${current.id}"),
                                onClick = { onSave3DToPrivateVault(current) },
                                testTag = "vault_btn_3d_${current.id}"
                            )
                            if (isAdmin) {
                                IconButton(
                                    onClick = {
                                        editingModel = current
                                        adminModelTitle = current.title
                                        adminModelDesc = current.descriptionHindi
                                        adminModelNcert = current.ncertRef
                                        adminSourceType = current.sourceType
                                        adminCodeOrUrlInput = current.codeOrUrl
                                        showAdminModelDialog = true
                                    },
                                    modifier = Modifier.size(32.dp)
                                ) {
                                    Icon(Icons.Filled.Edit, contentDescription = "Edit 3D", tint = CobaltAccent, modifier = Modifier.size(16.dp))
                                }
                                IconButton(
                                    onClick = {
                                        models.removeAll { it.id == current.id }
                                        onDeleteModel(current.id)
                                        activeModel = models.firstOrNull()
                                    },
                                    modifier = Modifier.size(32.dp)
                                ) {
                                    Icon(Icons.Filled.Delete, contentDescription = "Delete 3D", tint = DinuCrimson, modifier = Modifier.size(16.dp))
                                }
                            }
                        }
                    }

                    // VSEPR Molecule Selector if VSEPR model is active
                    if (current.presetKey == "VSEPR_3D") {
                        Row(
                            modifier = Modifier.horizontalScroll(rememberScrollState()),
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            listOf("CH₄ (109.5°)", "NH₃ (107°)", "H₂O (104.5°)", "SF₆ (90°)").forEachIndexed { idx, label ->
                                FilterChip(
                                    selected = vseprMoleculeIdx == idx,
                                    onClick = { vseprMoleculeIdx = idx; selectedNodeInfo = null },
                                    label = { Text(label) }
                                )
                            }
                        }
                    }

                    // Interactive 3D Practical Test Mode Banner
                    if (testModeActive) {
                        val target = testTargetNode
                        Surface(
                            color = VioletAi.copy(alpha = 0.18f),
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .border(1.dp, VioletAi, RoundedCornerShape(12.dp))
                        ) {
                            Column(modifier = Modifier.padding(10.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    Text("🧪 3D Practical Test Mode", style = MaterialTheme.typography.labelLarge, color = VioletAi)
                                    Text("Score: $testScore / $testAttempts", style = MaterialTheme.typography.labelMedium, color = EmeraldRank)
                                }
                                Text(
                                    text = "🎯 3D ऑब्जेक्ट को घुमाकर इस भाग पर टैप करें: ${target?.labelHindi ?: "कोई भी भाग"}",
                                    style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.Bold)
                                )
                                if (testFeedback != null) {
                                    Text(
                                        text = testFeedback!!,
                                        style = MaterialTheme.typography.labelSmall,
                                        color = if (testFeedback!!.startsWith("✅")) EmeraldRank else DinuCrimson
                                    )
                                }
                            }
                        }
                    }

                    // 3D VIEWPORT: WebView for AI-Generated HTML / External 3D URL / Video OR Colorful Interactive 3D Canvas
                    val useWebStage = (current.sourceType == ThreeDSourceType.AI_GENERATED ||
                        current.sourceType == ThreeDSourceType.EXTERNAL_LINK ||
                        current.sourceType == ThreeDSourceType.GLB_OR_CODE) && current.codeOrUrl.isNotBlank()

                    if (useWebStage) {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(320.dp)
                                .clip(RoundedCornerShape(16.dp))
                                .background(Color(0xFF070B14))
                                .border(1.dp, VioletAi.copy(alpha = 0.55f), RoundedCornerShape(16.dp))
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
                                    }
                                },
                                update = { webView ->
                                    val payload = current.codeOrUrl.trim()
                                    if (payload.startsWith("http://") || payload.startsWith("https://")) {
                                        if (webView.url != payload) webView.loadUrl(payload)
                                    } else {
                                        webView.loadDataWithBaseURL("https://dinu-3d.local/", payload, "text/html", "UTF-8", null)
                                    }
                                },
                                modifier = Modifier.fillMaxSize()
                            )
                        }
                    } else {
                        // Colorful 3D Shaded Interactive Stage with Touch Rotation, Node Tap Inspection & Test Detection
                        var projectedHitList by remember { mutableStateOf<List<Pair<Colorful3DNode, Offset>>>(emptyList()) }

                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(310.dp)
                                .clip(RoundedCornerShape(16.dp))
                                .background(
                                    if (arDeskMode) Brush.verticalGradient(listOf(Color.Transparent, Color.Transparent))
                                    else Brush.radialGradient(listOf(Color(0xFF131D36), Color(0xFF060912)))
                                )
                                .border(1.dp, (if (arDeskMode) EmeraldRank else CyanSpark).copy(alpha = 0.55f), RoundedCornerShape(16.dp))
                                .pointerInput(Unit) {
                                    detectTransformGestures { _, pan, zoom, _ ->
                                        autoRotate = false
                                        if (zoom != 1f) {
                                            zoomScale = (zoomScale * zoom).coerceIn(0.45f, 3.0f)
                                            panOffsetX = (panOffsetX + pan.x).coerceIn(-220f, 220f)
                                            panOffsetY = (panOffsetY + pan.y).coerceIn(-180f, 180f)
                                        } else {
                                            rotY += pan.x * 0.012f
                                            rotX += pan.y * 0.012f
                                        }
                                    }
                                }
                                .pointerInput(testModeActive, testTargetNode) {
                                    detectTapGestures { tapOffset ->
                                        val hit = projectedHitList.minByOrNull { (_, pos) ->
                                            hypot(pos.x - tapOffset.x, pos.y - tapOffset.y)
                                        }
                                        if (hit != null && hypot(hit.second.x - tapOffset.x, hit.second.y - tapOffset.y) <= 58f) {
                                            val tappedNode = hit.first
                                            selectedNodeInfo = tappedNode
                                            if (testModeActive && testTargetNode != null) {
                                                testAttempts++
                                                if (tappedNode.id == testTargetNode!!.id) {
                                                    testScore++
                                                    testFeedback = "✅ बिल्कुल सही! आपने '${tappedNode.labelHindi}' की सही पहचान की (+4 अंक)!"
                                                    startNew3DTestQuestion()
                                                } else {
                                                    testFeedback = "❌ गलत! आपने '${tappedNode.labelHindi}' चुना, जबकि '${testTargetNode!!.labelHindi}' पूछा गया था।"
                                                }
                                            }
                                        }
                                    }
                                }
                        ) {
                            if (arDeskMode && ContextCompat.checkSelfPermission(context, Manifest.permission.CAMERA) == PackageManager.PERMISSION_GRANTED) {
                                AndroidView(
                                    factory = { ctx ->
                                        val pv = PreviewView(ctx)
                                        val pf = ProcessCameraProvider.getInstance(ctx)
                                        pf.addListener({
                                            runCatching {
                                                val p = pf.get()
                                                val prev = Preview.Builder().build().also { it.surfaceProvider = pv.surfaceProvider }
                                                p.unbindAll()
                                                p.bindToLifecycle(lifecycleOwner, CameraSelector.DEFAULT_BACK_CAMERA, prev)
                                            }
                                        }, ContextCompat.getMainExecutor(ctx))
                                        pv
                                    },
                                    modifier = Modifier.fillMaxSize()
                                )
                            }
                            Canvas(modifier = Modifier.fillMaxSize()) {
                                val cx = size.width / 2f + panOffsetX
                                val cy = size.height / 2f + panOffsetY
                                val scale = (size.minDimension * 0.25f) * zoomScale
                                val (nodes, edges) = currentGeometry
                                val expansion = 1f + explodeFactor * 0.65f

                                fun project(x: Float, y: Float, z: Float): Triple<Float, Float, Float> {
                                    val ex = x * expansion
                                    val ey = y * expansion
                                    val ez = z * expansion
                                    val x1 = ex * cos(effectiveRotY) - ez * sin(effectiveRotY)
                                    val z1 = ex * sin(effectiveRotY) + ez * cos(effectiveRotY)
                                    val y2 = ey * cos(rotX) - z1 * sin(rotX)
                                    val z2 = ey * sin(rotX) + z1 * cos(rotX)
                                    val perspective = 3.6f / (3.6f + z2 * 0.42f)
                                    return Triple(cx + x1 * scale * perspective, cy + y2 * scale * perspective, z2)
                                }

                                val projected = nodes.map { n ->
                                    val (px, py, pz) = project(n.x, n.y, n.z)
                                    Triple(n, Offset(px, py), pz)
                                }
                                projectedHitList = projected.map { it.first to it.second }

                                // Draw 3D Bonds / Connections
                                edges.forEach { edge ->
                                    if (edge.fromIndex < projected.size && edge.toIndex < projected.size) {
                                        val p1 = projected[edge.fromIndex].second
                                        val p2 = projected[edge.toIndex].second
                                        drawLine(
                                            color = edge.color.copy(alpha = 0.78f),
                                            start = p1,
                                            end = p2,
                                            strokeWidth = if (edge.isHydrogenOrLonePair) 4f else 7f,
                                            pathEffect = if (edge.isHydrogenOrLonePair) PathEffect.dashPathEffect(floatArrayOf(12f, 10f)) else null
                                        )
                                    }
                                }

                                // Painter's algorithm (back-to-front depth sort) for realistic 3D spheres + Layer Peel cut
                                projected.sortedByDescending { it.third }.forEach { (node, pos, depthZ) ->
                                    val depthFactor = (1.15f - depthZ * 0.14f).coerceIn(0.68f, 1.45f)
                                    val r = (node.radius * depthFactor * zoomScale.coerceIn(0.7f, 1.8f)).coerceAtLeast(1f)
                                    val isSelected = selectedNodeInfo?.id == node.id
                                    val radialDist = kotlin.math.sqrt(node.x * node.x + node.y * node.y + node.z * node.z)
                                    val peelAlpha = if (layerPeelFactor > 0.05f && radialDist > (2.6f - layerPeelFactor * 2.2f)) 0.16f else 1f

                                    if (isSelected) {
                                        drawCircle(
                                            color = Color.White.copy(alpha = 0.35f),
                                            radius = r + 9f,
                                            center = pos
                                        )
                                    }

                                    if (wireframeOnly) {
                                        drawCircle(
                                            color = node.primaryColor.copy(alpha = peelAlpha),
                                            radius = r,
                                            center = pos,
                                            style = Stroke(width = 3.5f)
                                        )
                                    } else {
                                        // 3D Specular Gradient Sphere Shading
                                        drawCircle(
                                            brush = Brush.radialGradient(
                                                colors = listOf(
                                                    node.highlightColor.copy(alpha = peelAlpha),
                                                    node.primaryColor.copy(alpha = peelAlpha),
                                                    node.primaryColor.copy(alpha = 0.55f * peelAlpha),
                                                    Color(0xFF04070E).copy(alpha = peelAlpha)
                                                ),
                                                center = Offset(pos.x - r * 0.32f, pos.y - r * 0.32f),
                                                radius = (r * 1.35f).coerceAtLeast(1f)
                                            ),
                                            radius = r,
                                            center = pos
                                        )
                                    }
                                }
                            }

                            // Top-left 360° & Zoom Overlay Controls
                            Row(
                                modifier = Modifier.align(Alignment.TopStart).padding(8.dp),
                                horizontalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                Surface(color = Color.Black.copy(alpha = 0.6f), shape = CircleShape) {
                                    IconButton(onClick = { zoomScale = (zoomScale + 0.25f).coerceAtMost(3.0f) }, modifier = Modifier.size(32.dp)) {
                                        Icon(Icons.Filled.ZoomIn, contentDescription = "Zoom In", tint = Color.White, modifier = Modifier.size(16.dp))
                                    }
                                }
                                Surface(color = Color.Black.copy(alpha = 0.6f), shape = CircleShape) {
                                    IconButton(onClick = { zoomScale = (zoomScale - 0.25f).coerceAtLeast(0.45f) }, modifier = Modifier.size(32.dp)) {
                                        Icon(Icons.Filled.ZoomOut, contentDescription = "Zoom Out", tint = Color.White, modifier = Modifier.size(16.dp))
                                    }
                                }
                                Surface(color = Color.Black.copy(alpha = 0.6f), shape = CircleShape) {
                                    IconButton(onClick = {
                                        rotX = 0.32f; rotY = 0.45f; zoomScale = 1f; panOffsetX = 0f; panOffsetY = 0f; explodeFactor = 0f
                                    }, modifier = Modifier.size(32.dp)) {
                                        Icon(Icons.Filled.Refresh, contentDescription = "Reset Camera", tint = CyanSpark, modifier = Modifier.size(16.dp))
                                    }
                                }
                            }

                            Text(
                                text = "👆 Drag 360° • Pinch Zoom/Move • Tap sphere to inspect",
                                style = MaterialTheme.typography.labelSmall,
                                color = Color.White.copy(alpha = 0.78f),
                                modifier = Modifier.align(Alignment.BottomCenter).padding(bottom = 8.dp)
                            )
                        }
                    }

                    // External Video / 3D Link Open Button if URL present
                    if (current.sourceType == ThreeDSourceType.VIDEO_3D && current.codeOrUrl.isNotBlank()) {
                        Button(
                            onClick = {
                                runCatching {
                                    context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(current.codeOrUrl)))
                                }
                            },
                            colors = ButtonDefaults.buttonColors(containerColor = DinuCrimson),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Icon(Icons.Filled.PlayArrow, contentDescription = null)
                            Spacer(Modifier.width(6.dp))
                            Text("Play 3D Explainer Video")
                        }
                    }

                    // Exploded View & Layer Peel Sliders
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text("Explode:", style = MaterialTheme.typography.labelSmall, modifier = Modifier.width(64.dp))
                        Slider(
                            value = explodeFactor,
                            onValueChange = { explodeFactor = it },
                            valueRange = 0f..1f,
                            modifier = Modifier.weight(1f).height(26.dp)
                        )
                    }
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text("Layer Peel:", style = MaterialTheme.typography.labelSmall, color = CyanSpark, modifier = Modifier.width(64.dp))
                        Slider(
                            value = layerPeelFactor,
                            onValueChange = { layerPeelFactor = it },
                            valueRange = 0f..1f,
                            modifier = Modifier.weight(1f).height(26.dp)
                        )
                    }

                    // Interactive Action Chips: Auto-Rotate, Wireframe, AR Desk Mode, Mechanism Stepper, Add Part, Test Mode
                    Row(
                        modifier = Modifier.horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        FilterChip(
                            selected = autoRotate,
                            onClick = { autoRotate = !autoRotate },
                            leadingIcon = { Icon(Icons.Filled.Autorenew, contentDescription = null, modifier = Modifier.size(14.dp)) },
                            label = { Text(if (autoRotate) "360° Auto" else "Manual") }
                        )
                        FilterChip(
                            selected = wireframeOnly,
                            onClick = { wireframeOnly = !wireframeOnly },
                            label = { Text(if (wireframeOnly) "Wireframe" else "Colorful 3D") }
                        )
                        FilterChip(
                            selected = arDeskMode,
                            onClick = {
                                if (arDeskMode) arDeskMode = false
                                else if (ContextCompat.checkSelfPermission(context, Manifest.permission.CAMERA) == PackageManager.PERMISSION_GRANTED) {
                                    arDeskMode = true
                                } else {
                                    arCamPermLauncher.launch(Manifest.permission.CAMERA)
                                }
                            },
                            label = { Text(if (arDeskMode) "📷 AR Desk ON" else "📷 AR Desk") }
                        )
                        FilterChip(
                            selected = showMechanismLab,
                            onClick = { showMechanismLab = !showMechanismLab },
                            label = { Text("⚗️ Mechanism Stepper") }
                        )
                        FilterChip(
                            selected = false,
                            onClick = { showAddPartDialog = true },
                            leadingIcon = { Icon(Icons.Filled.Add, contentDescription = null, modifier = Modifier.size(14.dp)) },
                            label = { Text("Add Part") }
                        )
                        FilterChip(
                            selected = testModeActive,
                            onClick = {
                                testModeActive = !testModeActive
                                if (testModeActive) {
                                    testScore = 0
                                    testAttempts = 0
                                    startNew3DTestQuestion()
                                }
                            },
                            leadingIcon = { Icon(Icons.Filled.Quiz, contentDescription = null, modifier = Modifier.size(14.dp)) },
                            label = { Text(if (testModeActive) "Exit 3D Test" else "🧪 Test on 3D") }
                        )
                    }

                    if (showMechanismLab) {
                        val mechs = listOf(
                            Triple(
                                "SN2 (Backside Inversion)",
                                "Rate = k[R-X][Nu⁻] • Polar Aprotic • 1° > 2° > 3°",
                                listOf(
                                    "Step 1: Nu⁻ attacks C from 180° opposite to leaving group X⁻ (curved arrow → C)",
                                    "Step 2: Pentavalent Transition State [Nu---C---X]‡ (sp² planar carbon)",
                                    "Step 3: Leaving group X⁻ departs → 100% Walden Inversion of configuration!"
                                )
                            ),
                            Triple(
                                "SN1 (Carbocation Intermediate)",
                                "Rate = k[R-X] • Polar Protic • 3° > 2° > 1°",
                                listOf(
                                    "Step 1 (RDS): Slow C–X bond heterolysis → Planar sp² Carbocation intermediate",
                                    "Step 2: Hydride/Methyl shift if a more stable 3° or resonance carbocation forms",
                                    "Step 3: Nu⁻ attacks from both front & back faces → Racemization (±)!"
                                )
                            ),
                            Triple(
                                "Aldol Condensation",
                                "α-H Aldehyde/Ketone + dil. NaOH → β-hydroxy carbonyl → α,β-unsaturated",
                                listOf(
                                    "Step 1: OH⁻ abstracts acidic α-H → Resonance-stabilized Enolate nucleophile",
                                    "Step 2: Enolate attacks electrophilic carbonyl C=O of 2nd molecule (arrow → C=O)",
                                    "Step 3: Protonation gives Aldol; heating (−H₂O) yields conjugated Enone!"
                                )
                            ),
                            Triple(
                                "Cannizzaro Reaction",
                                "No α-H (HCHO, PhCHO) + conc. NaOH → Disproportionation",
                                listOf(
                                    "Step 1: OH⁻ attacks carbonyl C=O forming tetrahedral oxyanion intermediate",
                                    "Step 2 (RDS): Direct Hydride (H⁻) transfer to second aldehyde molecule",
                                    "Step 3: Rapid proton exchange → Alcohol + Carboxylate salt (RCOO⁻Na⁺)!"
                                )
                            )
                        )
                        val curMech = mechs[mechanismIdx % mechs.size]
                        val curStepText = curMech.third[mechanismStep % curMech.third.size]
                        Surface(
                            color = VioletAi.copy(alpha = 0.14f),
                            shape = RoundedCornerShape(14.dp),
                            modifier = Modifier.fillMaxWidth().border(1.dp, VioletAi.copy(alpha = 0.5f), RoundedCornerShape(14.dp))
                        ) {
                            Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                Text("⚗️ Animated Mechanism Stepper", style = MaterialTheme.typography.titleSmall, color = VioletAi)
                                Row(modifier = Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                    listOf("SN2", "SN1", "Aldol", "Cannizzaro").forEachIndexed { mIdx, mName ->
                                        FilterChip(
                                            selected = mechanismIdx == mIdx,
                                            onClick = { mechanismIdx = mIdx; mechanismStep = 0 },
                                            label = { Text(mName) }
                                        )
                                    }
                                }
                                Text(curMech.first, style = MaterialTheme.typography.labelLarge, color = GoldShield)
                                Text(curMech.second, style = MaterialTheme.typography.labelSmall, color = CyanSpark)
                                Canvas(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(64.dp)
                                        .clip(RoundedCornerShape(10.dp))
                                        .background(Color(0xFF070B14))
                                ) {
                                    val cy = size.height / 2f
                                    val x1 = size.width * 0.2f
                                    val x2 = size.width * 0.5f
                                    val x3 = size.width * 0.8f
                                    drawCircle(Color(0xFF22D3EE), radius = 16f, center = Offset(x1, cy))
                                    drawCircle(Color(0xFFF59E0B), radius = 18f, center = Offset(x2, cy))
                                    drawCircle(Color(0xFFEF4444), radius = 15f, center = Offset(x3, cy))
                                    val arrowStart = if (mechanismStep == 0) Offset(x1 + 18f, cy - 12f) else Offset(x2 + 18f, cy - 12f)
                                    val arrowEnd = if (mechanismStep == 0) Offset(x2 - 18f, cy - 12f) else Offset(x3 - 18f, cy - 12f)
                                    drawLine(Color(0xFF10B981), arrowStart, arrowEnd, strokeWidth = 5f)
                                }
                                Text(curStepText, style = MaterialTheme.typography.bodySmall)
                                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                    OutlinedButton(onClick = { mechanismStep = (mechanismStep + 2) % 3 }, modifier = Modifier.weight(1f)) { Text("Prev Step") }
                                    Button(onClick = { mechanismStep = (mechanismStep + 1) % 3 }, modifier = Modifier.weight(1f)) { Text("Next Step (${(mechanismStep % 3) + 1}/3)") }
                                }
                            }
                        }
                    }

                    // Selected Part Explanation Box (Hindi Medium)
                    if (selectedNodeInfo != null) {
                        val sel = selectedNodeInfo!!
                        Surface(
                            color = sel.primaryColor.copy(alpha = 0.16f),
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .border(1.dp, sel.primaryColor, RoundedCornerShape(12.dp))
                        ) {
                            Column(modifier = Modifier.padding(10.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                Text("🔬 ${sel.labelHindi}", style = MaterialTheme.typography.titleSmall, color = sel.primaryColor)
                                Text(sel.detailHindi, style = MaterialTheme.typography.bodySmall)
                            }
                        }
                    }

                    // Interactive Parts List (Tap to Inspect OR Hide/Remove Part to Test Structure)
                    Text("3D Components & Parts (Tap to inspect • Eye icon to remove/restore part):", style = MaterialTheme.typography.labelMedium, color = GoldShield)
                    val (allBaseNodes, _) = buildPreset3DGeometry(current.presetKey, vseprMoleculeIdx)
                    val allParts = allBaseNodes + customAddedNodes
                    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        allParts.forEach { part ->
                            val isHidden = hiddenNodeIds.value.contains(part.id)
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(8.dp))
                                    .background(MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f))
                                    .clickable { selectedNodeInfo = part }
                                    .padding(horizontal = 10.dp, vertical = 6.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
                                    Box(modifier = Modifier.size(10.dp).clip(CircleShape).background(part.primaryColor))
                                    Spacer(Modifier.width(8.dp))
                                    Text(
                                        text = part.labelHindi,
                                        style = MaterialTheme.typography.bodySmall,
                                        color = if (isHidden) MaterialTheme.colorScheme.onSurfaceVariant else MaterialTheme.colorScheme.onSurface
                                    )
                                }
                                Row {
                                    IconButton(
                                        onClick = {
                                            hiddenNodeIds.value = if (isHidden) {
                                                hiddenNodeIds.value - part.id
                                            } else {
                                                hiddenNodeIds.value + part.id
                                            }
                                        },
                                        modifier = Modifier.size(28.dp)
                                    ) {
                                        Icon(
                                            if (isHidden) Icons.Filled.VisibilityOff else Icons.Filled.Visibility,
                                            contentDescription = "Toggle Part",
                                            tint = if (isHidden) DinuCrimson else EmeraldRank,
                                            modifier = Modifier.size(16.dp)
                                        )
                                    }
                                    if (part.isCustomAdded) {
                                        IconButton(
                                            onClick = { customAddedNodes.removeAll { it.id == part.id } },
                                            modifier = Modifier.size(28.dp)
                                        ) {
                                            Icon(Icons.Filled.Delete, contentDescription = "Remove Custom Part", tint = DinuCrimson, modifier = Modifier.size(16.dp))
                                        }
                                    }
                                }
                            }
                        }
                    }

                    Text(current.descriptionHindi, style = MaterialTheme.typography.bodyMedium)
                }
            }
        }
    }

    // Student Interactive "Add Custom Part to 3D Object" Dialog
    if (showAddPartDialog) {
        val colorChoices = listOf(
            "Cyan" to Color(0xFF06B6D4),
            "Rose" to Color(0xFFF43F5E),
            "Emerald" to Color(0xFF10B981),
            "Gold" to Color(0xFFF59E0B),
            "Violet" to Color(0xFF8B5CF6)
        )
        AlertDialog(
            onDismissRequest = { showAddPartDialog = false },
            title = { Text("➕ Add Custom Part / Ligand / Organelle to 3D") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = newPartName,
                        onValueChange = { newPartName = it },
                        label = { Text("Part Name (e.g. Zona Pellucida / Lone Pair)") },
                        singleLine = true
                    )
                    OutlinedTextField(
                        value = newPartDetail,
                        onValueChange = { newPartDetail = it },
                        label = { Text("Hindi Function / NCERT Note") },
                        minLines = 2
                    )
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        colorChoices.forEachIndexed { idx, (label, c) ->
                            FilterChip(
                                selected = newPartColorIdx == idx,
                                onClick = { newPartColorIdx = idx },
                                label = { Text(label, color = c) }
                            )
                        }
                    }
                }
            },
            confirmButton = {
                Button(onClick = {
                    if (newPartName.isNotBlank()) {
                        val chosen = colorChoices[newPartColorIdx].second
                        val angle = customAddedNodes.size * 1.1f
                        customAddedNodes.add(
                            Colorful3DNode(
                                id = "custom_${UUID.randomUUID().toString().take(6)}",
                                labelHindi = newPartName.trim(),
                                detailHindi = newPartDetail.trim().ifBlank { "कस्टम जोड़ा गया NCERT भाग" },
                                x = cos(angle) * 1.55f,
                                y = sin(angle) * 1.25f,
                                z = 0.75f,
                                radius = 21f,
                                primaryColor = chosen,
                                highlightColor = Color.White,
                                isCustomAdded = true
                            )
                        )
                        newPartName = ""
                        newPartDetail = ""
                        showAddPartDialog = false
                        onShowToast("✅ नया रंगीन भाग 3D मॉडल में जुड़ गया!")
                    }
                }) { Text("Add to 3D") }
            },
            dismissButton = { TextButton(onClick = { showAddPartDialog = false }) { Text("Cancel") } }
        )
    }

    // Admin Create 3-Level Folder (Subject -> Chapter -> Topic) Dialog
    if (showAdminCreateFolderDialog && isAdmin) {
        AlertDialog(
            onDismissRequest = { showAdminCreateFolderDialog = false },
            title = { Text("📁 Create 3D Library Folder Hierarchy") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(value = adminSubjInput, onValueChange = { adminSubjInput = it }, label = { Text("Level 1: Subject (e.g. Biology)") }, singleLine = true)
                    OutlinedTextField(value = adminChapInput, onValueChange = { adminChapInput = it }, label = { Text("Level 2: Chapter (e.g. Human Reproduction)") }, singleLine = true)
                    OutlinedTextField(value = adminTopicInput, onValueChange = { adminTopicInput = it }, label = { Text("Level 3: Topic Box (e.g. Ovary)") }, singleLine = true)
                }
            },
            confirmButton = {
                Button(onClick = {
                    if (adminSubjInput.isNotBlank() && adminChapInput.isNotBlank() && adminTopicInput.isNotBlank()) {
                        val created = ThreeDTopicFolder(
                            id = "f_${UUID.randomUUID().toString().take(8)}",
                            subjectName = adminSubjInput.trim(),
                            chapterName = adminChapInput.trim(),
                            topicName = adminTopicInput.trim()
                        )
                        folders.add(created)
                        onSaveFolder(created)
                        selectedSubject = created.subjectName
                        selectedChapter = created.chapterName
                        selectedTopicFolder = created
                        showAdminCreateFolderDialog = false
                        onShowToast("✅ 3D Topic Box '${created.topicName}' बन गया!")
                    }
                }) { Text("Create Folder") }
            },
            dismissButton = { TextButton(onClick = { showAdminCreateFolderDialog = false }) { Text("Cancel") } }
        )
    }

    // Admin Add / Edit 3D Model Dialog (AI Generate 3D / .glb or Code / Video / External Link)
    // Admin Add / Edit 3D Model Dialog (AI Generate Chemistry Compound / Science 3D + Live Preview + Public Publish)
    if (showAdminModelDialog && isAdmin) {
        AlertDialog(
            onDismissRequest = { showAdminModelDialog = false },
            title = { Text(if (editingModel != null) "✏️ Edit 3D Model" else "🧬 Admin AI Chemistry & Science 3D Generator") },
            text = {
                Column(
                    modifier = Modifier.verticalScroll(rememberScrollState()),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Text("🧪 Quick Chemistry Compound & Science Presets:", style = MaterialTheme.typography.labelSmall, color = GoldShield)
                    Row(
                        modifier = Modifier.horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        listOf(
                            "Glucose (C₆H₁₂O₆)" to "Glucose D-Glucopyranose 3D Cyclic Structure with Hydroxy groups",
                            "Benzene (C₆H₆)" to "Benzene Aromatic Ring sp² carbons delocalized pi electrons",
                            "Methane (CH₄)" to "Methane Tetrahedral 109.5 degrees sp3 hybridization",
                            "Water (H₂O)" to "Water V-shape bent molecule 104.5 degrees lp-lp repulsion",
                            "ATP Molecule" to "Adenosine Triphosphate high-energy phosphoanhydride bonds",
                            "Hemoglobin" to "Hemoglobin Fe-porphyrin oxygen transporter core"
                        ).forEach { (label, promptText) ->
                            FilterChip(
                                selected = adminModelTitle == promptText,
                                onClick = {
                                    adminModelTitle = promptText
                                    adminModelDesc = "Advanced 3D Colorful Atomic & Bond Structure for $label (NCERT Verified)."
                                    adminModelNcert = "NCERT Advanced Chemistry • $label"
                                },
                                label = { Text(label, style = MaterialTheme.typography.labelSmall) }
                            )
                        }
                    }

                    Row(
                        modifier = Modifier.horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        ThreeDSourceType.entries.filter { it != ThreeDSourceType.PROCEDURAL }.forEach { src ->
                            FilterChip(
                                selected = adminSourceType == src,
                                onClick = { adminSourceType = src },
                                label = { Text(src.label, style = MaterialTheme.typography.labelSmall) }
                            )
                        }
                    }

                    OutlinedTextField(
                        value = adminModelTitle,
                        onValueChange = { adminModelTitle = it },
                        label = { Text("Compound / Structure Name & AI Prompt") },
                        singleLine = true
                    )
                    OutlinedTextField(
                        value = adminModelNcert,
                        onValueChange = { adminModelNcert = it },
                        label = { Text("NCERT Reference & Hybridization") },
                        singleLine = true
                    )
                    OutlinedTextField(
                        value = adminModelDesc,
                        onValueChange = { adminModelDesc = it },
                        label = { Text("Hindi Explanation, Bond Angle & Stereochemistry") },
                        minLines = 2
                    )

                    if (adminSourceType == ThreeDSourceType.AI_GENERATED) {
                        Button(
                            onClick = {
                                val subj = selectedSubject ?: adminSubjInput
                                val chap = selectedChapter ?: adminChapInput
                                val top = selectedTopicFolder?.topicName ?: adminTopicInput.ifBlank { "Chemistry Compound 3D" }
                                isAiGenerating3D = true
                                onGenerateAi3DModel(subj, chap, top, adminModelTitle.ifBlank { "Advanced Chemistry 3D Structure" }) { res ->
                                    isAiGenerating3D = false
                                    res.onSuccess { generated ->
                                        adminModelTitle = generated.title
                                        adminModelDesc = generated.descriptionHindi
                                        adminModelNcert = generated.ncertRef
                                        adminCodeOrUrlInput = generated.codeOrUrl
                                        onShowToast("✨ AI Advanced 3D Chemistry structure ready for Live Preview!")
                                    }.onFailure {
                                        onShowToast("⚠️ AI 3D Generation error: ${it.message}")
                                    }
                                }
                            },
                            enabled = !isAiGenerating3D,
                            colors = ButtonDefaults.buttonColors(containerColor = VioletAi),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            if (isAiGenerating3D) {
                                CircularProgressIndicator(Modifier.size(16.dp), color = Color.White, strokeWidth = 2.dp)
                            } else {
                                Icon(Icons.Filled.AutoAwesome, contentDescription = null, modifier = Modifier.size(16.dp))
                                Spacer(Modifier.width(6.dp))
                                Text("✨ AI Generate Advanced Colorful 3D Structure")
                            }
                        }
                    }

                    if (adminCodeOrUrlInput.isNotBlank() && adminSourceType == ThreeDSourceType.AI_GENERATED) {
                        Text("📺 Live 3D Preview (Test before publishing):", style = MaterialTheme.typography.labelSmall, color = CyanSpark)
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(160.dp)
                                .clip(RoundedCornerShape(10.dp))
                                .background(Color(0xFF070B14))
                                .border(1.dp, EmeraldRank, RoundedCornerShape(10.dp))
                        ) {
                            AndroidView(
                                factory = { ctx ->
                                    WebView(ctx).apply {
                                        settings.javaScriptEnabled = true
                                        webViewClient = WebViewClient()
                                    }
                                },
                                update = { webView ->
                                    webView.loadDataWithBaseURL("https://dinu-3d.local/", adminCodeOrUrlInput, "text/html", "UTF-8", null)
                                },
                                modifier = Modifier.fillMaxSize()
                            )
                        }
                    }

                    OutlinedTextField(
                        value = adminCodeOrUrlInput,
                        onValueChange = { adminCodeOrUrlInput = it },
                        label = { Text("Generated Interactive HTML-3D / WebGL Code") },
                        minLines = 3,
                        maxLines = 5
                    )
                }
            },
            confirmButton = {
                Button(onClick = {
                    val targetFolder = selectedTopicFolder ?: folders.firstOrNull {
                        it.subjectName.equals(adminSubjInput, ignoreCase = true)
                    } ?: folders.firstOrNull() ?: ThreeDTopicFolder(
                        id = "f_chem_bond_vsepr",
                        subjectName = "Chemistry",
                        chapterName = "Chemical Bonding",
                        topicName = adminModelTitle.take(28).ifBlank { "3D Compound" }
                    )
                    if (folders.none { it.id == targetFolder.id }) {
                        folders.add(targetFolder)
                        onSaveFolder(targetFolder)
                    }
                    val newItem = ThreeDModelItem(
                        id = editingModel?.id ?: "3d_${UUID.randomUUID().toString().take(8)}",
                        folderId = targetFolder.id,
                        subjectName = targetFolder.subjectName,
                        chapterName = targetFolder.chapterName,
                        topicName = targetFolder.topicName,
                        title = adminModelTitle.trim().ifBlank { "${targetFolder.topicName} 3D" },
                        descriptionHindi = adminModelDesc.trim().ifBlank { "Advanced Colorful 3D Chemistry Structure" },
                        ncertRef = adminModelNcert.trim(),
                        sourceType = adminSourceType,
                        presetKey = editingModel?.presetKey.orEmpty(),
                        codeOrUrl = adminCodeOrUrlInput.trim()
                    )
                    if (editingModel != null) {
                        val idx = models.indexOfFirst { it.id == editingModel!!.id }
                        if (idx >= 0) models[idx] = newItem
                    } else {
                        models.add(0, newItem)
                    }
                    onPublishModel(newItem)
                    activeModel = newItem
                    showAdminModelDialog = false
                }) { Text("🚀 Publish Publicly") }
            },
            dismissButton = { TextButton(onClick = { showAdminModelDialog = false }) { Text("Cancel") } }
        )
    }
}

@Composable
fun StealthNcertReaderScreen(
    onExitStealth: () -> Unit
) {
    var search by remember { mutableStateOf("") }
    val lines = remember(search) {
        if (search.isBlank()) NeetQuestionBank.ncertDecoderLines
        else NeetQuestionBank.ncertDecoderLines.filter {
            it.first.contains(search, true) || it.second.contains(search, true)
        }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
            .padding(start = 16.dp, end = 16.dp, top = 12.dp, bottom = 92.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column {
                Text("NCERT Textbook Reader", style = MaterialTheme.typography.titleMedium)
                Text("Class XI & XII Reference Notes • Distraction-Free", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
            TextButton(onClick = onExitStealth) { Text("Exit Reader") }
        }

        OutlinedTextField(
            value = search,
            onValueChange = { search = it },
            label = { Text("Search NCERT chapter or line...") },
            singleLine = true,
            modifier = Modifier.fillMaxWidth()
        )

        lines.forEach { (ref, line, note) ->
            Card(
                shape = RoundedCornerShape(12.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Text(ref, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.primary)
                    Text(line, style = MaterialTheme.typography.bodyMedium)
                    Text("Note: $note", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
            }
        }
    }
}
