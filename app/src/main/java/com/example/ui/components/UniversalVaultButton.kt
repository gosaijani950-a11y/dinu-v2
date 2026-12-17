package com.example.ui.components

import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Folder
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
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
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.local.StudyFolderEntity
import com.example.ui.theme.CyanSpark
import com.example.ui.theme.DinuCrimson
import com.example.ui.theme.EmeraldRank
import com.example.ui.theme.GoldShield

@Composable
fun UniversalVaultButton(
    isInVault: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    testTag: String = "universal_vault_button"
) {
    val haptics = LocalHapticFeedback.current
    val infiniteTransition = rememberInfiniteTransition(label = "vault_glow")
    val glowAlpha by infiniteTransition.animateFloat(
        initialValue = 0.45f,
        targetValue = 0.92f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 1050),
            repeatMode = RepeatMode.Reverse
        ),
        label = "vault_glow_alpha"
    )

    Box(
        modifier = modifier
            .then(
                if (isInVault) {
                    Modifier.drawBehind {
                        val r = (size.maxDimension * 0.72f).coerceAtLeast(1f)
                        if (size.maxDimension > 0f) {
                            drawCircle(
                                brush = Brush.radialGradient(
                                    colors = listOf(
                                        EmeraldRank.copy(alpha = glowAlpha * 0.65f),
                                        CyanSpark.copy(alpha = glowAlpha * 0.30f),
                                        Color.Transparent
                                    ),
                                    radius = r
                                ),
                                radius = r
                            )
                        }
                    }
                } else {
                    Modifier
                }
            )
            .clip(RoundedCornerShape(50))
            .background(
                if (isInVault) EmeraldRank.copy(alpha = 0.20f)
                else MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.65f)
            )
            .border(
                width = if (isInVault) 1.5.dp else 1.dp,
                color = if (isInVault) EmeraldRank else MaterialTheme.colorScheme.outline.copy(alpha = 0.45f),
                shape = RoundedCornerShape(50)
            )
            .clickable {
                haptics.performHapticFeedback(HapticFeedbackType.LongPress)
                onClick()
            }
            .padding(horizontal = 10.dp, vertical = 6.dp)
            .testTag(testTag),
        contentAlignment = Alignment.Center
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            Icon(
                imageVector = if (isInVault) Icons.Filled.CheckCircle else Icons.Filled.Lock,
                contentDescription = if (isInVault) "Saved in Private Vault" else "Move to Private Vault",
                tint = if (isInVault) EmeraldRank else GoldShield,
                modifier = Modifier.size(14.dp)
            )
            Text(
                text = if (isInVault) "In Vault" else "Vault",
                style = MaterialTheme.typography.labelSmall.copy(
                    fontWeight = if (isInVault) FontWeight.ExtraBold else FontWeight.SemiBold
                ),
                color = if (isInVault) EmeraldRank else MaterialTheme.colorScheme.onSurface,
                maxLines = 1
            )
        }
    }
}

@Composable
fun MoveToVaultFolderDialog(
    folders: List<StudyFolderEntity>,
    currentFolderId: String?,
    itemTitle: String,
    allowRemove: Boolean = false,
    onSelectFolder: (String) -> Unit,
    onCreateSubFolder: (name: String, parentId: String?) -> Unit,
    onRemoveFromVault: (() -> Unit)? = null,
    onDismiss: () -> Unit
) {
    var newFolderName by remember { mutableStateOf("") }
    var selectedParentId by remember { mutableStateOf<String?>(null) }

    // Build flat DFS list with indentation depth for clean visual hierarchy
    val orderedTree = remember(folders) {
        val byParent = folders.groupBy { it.parentFolderId }
        val result = mutableListOf<Pair<StudyFolderEntity, Int>>()
        fun walk(parentId: String?, depth: Int) {
            val children = byParent[parentId].orEmpty().sortedBy { it.name.lowercase() }
            children.forEach { folder ->
                result.add(folder to depth)
                if (depth < 6) walk(folder.id, depth + 1)
            }
        }
        walk(null, 0)
        // Add any orphaned folders defensively
        val seen = result.map { it.first.id }.toSet()
        folders.filterNot { seen.contains(it.id) }.forEach { result.add(it to 0) }
        result
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("📁 Move to Private Vault Folder") },
        text = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(max = 420.dp)
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Text(
                    text = itemTitle,
                    style = MaterialTheme.typography.labelMedium,
                    color = GoldShield,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )

                Text(
                    text = "Select destination folder or sub-folder:",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )

                orderedTree.forEach { (folder, depth) ->
                    val isCurrent = folder.id == currentFolderId
                    Surface(
                        color = if (isCurrent) EmeraldRank.copy(alpha = 0.16f) else MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f),
                        shape = RoundedCornerShape(10.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(start = (depth * 14).dp)
                            .border(
                                1.dp,
                                if (isCurrent) EmeraldRank else MaterialTheme.colorScheme.outline.copy(alpha = 0.25f),
                                RoundedCornerShape(10.dp)
                            )
                            .clip(RoundedCornerShape(10.dp))
                            .clickable {
                                onSelectFolder(folder.id)
                                onDismiss()
                            }
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                modifier = Modifier.weight(1f)
                            ) {
                                Icon(
                                    Icons.Filled.Folder,
                                    contentDescription = null,
                                    tint = Color(folder.colorHex),
                                    modifier = Modifier.size(18.dp)
                                )
                                Spacer(Modifier.width(8.dp))
                                Text(
                                    text = folder.name,
                                    style = MaterialTheme.typography.bodySmall.copy(
                                        fontWeight = if (isCurrent) FontWeight.Bold else FontWeight.Medium
                                    ),
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                            TextButton(
                                onClick = { selectedParentId = folder.id },
                                modifier = Modifier.height(30.dp)
                            ) {
                                Text("+ Sub", style = MaterialTheme.typography.labelSmall)
                            }
                        }
                    }
                }

                Spacer(Modifier.height(4.dp))
                val parentLabel = folders.firstOrNull { it.id == selectedParentId }?.name ?: "Root Vault"
                Text(
                    text = "Create new folder inside: $parentLabel",
                    style = MaterialTheme.typography.labelSmall,
                    color = CyanSpark
                )
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    OutlinedTextField(
                        value = newFolderName,
                        onValueChange = { newFolderName = it },
                        placeholder = { Text("Sub-folder name...") },
                        singleLine = true,
                        modifier = Modifier.weight(1f)
                    )
                    Button(
                        onClick = {
                            if (newFolderName.isNotBlank()) {
                                onCreateSubFolder(newFolderName.trim(), selectedParentId)
                                newFolderName = ""
                            }
                        },
                        modifier = Modifier.height(48.dp)
                    ) {
                        Icon(Icons.Filled.Add, contentDescription = "Create")
                    }
                }
            }
        },
        confirmButton = {
            if (allowRemove && onRemoveFromVault != null) {
                OutlinedButton(
                    onClick = {
                        onRemoveFromVault()
                        onDismiss()
                    },
                    colors = ButtonDefaults.outlinedButtonColors(contentColor = DinuCrimson)
                ) {
                    Text("Remove")
                }
            } else {
                TextButton(onClick = onDismiss) { Text("Done") }
            }
        },
        dismissButton = {
            if (allowRemove) {
                TextButton(onClick = onDismiss) { Text("Close") }
            }
        }
    )
}
