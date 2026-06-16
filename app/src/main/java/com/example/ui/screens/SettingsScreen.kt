package com.example.ui.screens

import android.content.Context
import android.content.Intent
import android.widget.Toast
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import com.example.ui.AppViewModel
import com.example.ui.theme.ThemeHelper
import kotlinx.coroutines.launch
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SettingsScreen(
    viewModel: AppViewModel,
    modifier: Modifier = Modifier
) {
    val isDark by viewModel.isDarkMode.collectAsState()
    val textPrimary = if (isDark) ThemeHelper.DarkTextPrimary else ThemeHelper.LightTextPrimary
    val textSecondary = if (isDark) ThemeHelper.DarkTextSecondary else ThemeHelper.LightTextSecondary
    val surfaceColor = if (isDark) ThemeHelper.DarkSurface else ThemeHelper.LightSurface

    val context = LocalContext.current
    val coroutineScope = rememberCoroutineScope()

    val notesList by viewModel.notes.collectAsState()
    val tasksList by viewModel.tasks.collectAsState()

    // Calculate Stats
    val totalNotes = notesList.size
    val totalTasks = tasksList.size
    val completedTasks = tasksList.count { it.completed }
    val activeTasks = totalTasks - completedTasks
    val completedPercentage = if (totalTasks > 0) (completedTasks.toFloat() / totalTasks) else 0f

    val bibleNotesCount = notesList.count { note ->
        note.categories.split(",").contains("BR") && note.verseText.isNotBlank()
    }

    var showRestorePrompt by remember { mutableStateOf(false) }
    var restoreJsonText by remember { mutableStateOf("") }

    Scaffold(
        topBar = {
            TopAppBar(
                title = {
                    Text(
                        text = "Paramètres & Statistiques",
                        fontWeight = FontWeight.ExtraBold,
                        fontSize = 18.sp,
                        color = textPrimary
                    )
                },
                actions = {
                    IconButton(onClick = { viewModel.isDarkMode.value = !isDark }) {
                        Icon(
                            imageVector = if (isDark) Icons.Default.LightMode else Icons.Default.DarkMode,
                            contentDescription = "Changer Thème",
                            tint = textPrimary
                        )
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = if (isDark) ThemeHelper.DarkBackground else ThemeHelper.LightBackground
                )
            )
        },
        containerColor = if (isDark) ThemeHelper.DarkBackground else ThemeHelper.LightBackground,
        modifier = modifier
    ) { innerPadding ->
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .padding(horizontal = 16.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            // Section 1: Dashboard Analytics
            item {
                Text(
                    "📊 TABLEAU DE BORD LOCAL",
                    fontSize = 11.sp,
                    fontWeight = FontWeight.Bold,
                    color = textSecondary,
                    modifier = Modifier.padding(top = 8.dp)
                )
            }

            item {
                Card(
                    shape = RoundedCornerShape(20.dp),
                    colors = CardDefaults.cardColors(containerColor = surfaceColor),
                    elevation = CardDefaults.cardElevation(defaultElevation = 1.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(14.dp)) {
                        Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                            // Column notes count
                            StatBlock(
                                title = "Notes Totales",
                                value = totalNotes.toString(),
                                isDark = isDark,
                                modifier = Modifier.weight(1f)
                            )

                            // Column bible count
                            StatBlock(
                                title = "Versets Bibliques",
                                value = bibleNotesCount.toString(),
                                isDark = isDark,
                                modifier = Modifier.weight(1f)
                            )
                        }

                        // Tasks Stats Wrapper
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .background(textSecondary.copy(alpha = 0.05f), RoundedCornerShape(12.dp))
                                .padding(12.dp)
                        ) {
                            Row(
                                horizontalArrangement = Arrangement.SpaceBetween,
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    "Productivité To-Do List",
                                    fontSize = 13.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = textPrimary
                                )
                                Text(
                                    "$completedTasks / $totalTasks complétées",
                                    fontSize = 12.sp,
                                    color = textSecondary
                                )
                            }

                            Spacer(modifier = Modifier.height(8.dp))

                            LinearProgressIndicator(
                                progress = { completedPercentage },
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(8.dp)
                                    .clip(RoundedCornerShape(4.dp)),
                                color = ThemeHelper.BluePrimary,
                                trackColor = textSecondary.copy(alpha = 0.15f)
                            )

                            Spacer(modifier = Modifier.height(6.dp))

                            Text(
                                "Taux de complétion : ${(completedPercentage * 100).toInt()}%",
                                fontSize = 11.sp,
                                color = textSecondary,
                                fontWeight = FontWeight.Bold
                            )
                        }
                    }
                }
            }

            // Section 2: Backup & Restore Philosophy
            item {
                Text(
                    "💾 SAUVEGARDE ET RESTAURATION",
                    fontSize = 11.sp,
                    fontWeight = FontWeight.Bold,
                    color = textSecondary
                )
            }

            item {
                Card(
                    shape = RoundedCornerShape(20.dp),
                    colors = CardDefaults.cardColors(containerColor = surfaceColor),
                    elevation = CardDefaults.cardElevation(defaultElevation = 1.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                        Text(
                            text = "L'application 'OM Olona Milamina' est 100% locale et respecte totalement votre vie privée. Vos notes ne sont jamais transmises à des serveurs tiers.",
                            fontSize = 12.sp,
                            color = textSecondary,
                            lineHeight = 18.sp
                        )

                        Divider(color = textSecondary.copy(alpha = 0.1f))

                        // Backup Action
                        Button(
                            onClick = {
                                coroutineScope.launch {
                                    val jsonString = viewModel.getExportString()
                                    shareBackupJson(context, jsonString)
                                }
                            },
                            colors = ButtonDefaults.buttonColors(containerColor = ThemeHelper.BluePrimary),
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("backup_button")
                        ) {
                            Icon(Icons.Default.Backup, contentDescription = "Sauvegarder")
                            Spacer(modifier = Modifier.width(8.dp))
                            Text("Sauvegarder mes données (JSON)", color = Color.White)
                        }

                        // Restore Action
                        OutlinedButton(
                            onClick = { showRestorePrompt = true },
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("restore_button")
                        ) {
                            Icon(Icons.Default.Restore, contentDescription = "Restaurer")
                            Spacer(modifier = Modifier.width(8.dp))
                            Text("Restaurer des données", color = ThemeHelper.BluePrimary)
                        }
                    }
                }
            }

            // Section 3: App info footer
            item {
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = 16.dp)
                ) {
                    Icon(
                        Icons.Default.Security,
                        contentDescription = "🔒 Offline Security",
                        tint = ThemeHelper.BluePrimary,
                        modifier = Modifier.size(32.dp)
                    )
                    Spacer(modifier = Modifier.height(6.dp))
                    Text(
                        "OM Olona Milamina • v1.3",
                        fontWeight = FontWeight.Bold,
                        fontSize = 13.sp,
                        color = textPrimary
                    )
                    Text(
                        "Application 100% gratuite et hors-ligne",
                        fontSize = 11.sp,
                        color = textSecondary
                    )
                    Text(
                        "Rédigé en 2026",
                        fontSize = 10.sp,
                        color = textSecondary.copy(alpha = 0.6f)
                    )
                }
            }
        }
    }

    // Modal: Restore Prompt paste text dialog
    if (showRestorePrompt) {
        Dialog(onDismissRequest = { showRestorePrompt = false }) {
            Card(
                shape = RoundedCornerShape(24.dp),
                colors = CardDefaults.cardColors(containerColor = surfaceColor),
                elevation = CardDefaults.cardElevation(defaultElevation = 8.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 8.dp)
            ) {
                Column(modifier = Modifier.padding(20.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    Text(
                        "Restaurer la sauvegarde JSON",
                        fontWeight = FontWeight.Bold,
                        fontSize = 18.sp,
                        color = textPrimary
                    )

                    Text(
                        "Collez le texte JSON de sauvegarde ci-dessous. Cette opération écrasera ou fusionnera les éléments existants.",
                        fontSize = 12.sp,
                        color = textSecondary,
                        lineHeight = 18.sp
                    )

                    OutlinedTextField(
                        value = restoreJsonText,
                        onValueChange = { restoreJsonText = it },
                        placeholder = { Text("Collez le contenu JSON de sauvegarde ici...", fontSize = 12.sp, color = textSecondary) },
                        textStyle = androidx.compose.ui.text.TextStyle(color = textPrimary, fontSize = 12.sp),
                        shape = RoundedCornerShape(12.dp),
                        minLines = 4,
                        maxLines = 6,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("restore_json_input"),
                        colors = OutlinedTextFieldDefaults.colors(focusedBorderColor = ThemeHelper.BluePrimary)
                    )

                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
                        OutlinedButton(onClick = { showRestorePrompt = false }, modifier = Modifier.weight(1f)) {
                            Text("Annuler")
                        }

                        Button(
                            onClick = {
                                if (restoreJsonText.isNotBlank()) {
                                    viewModel.importDatabase(restoreJsonText) { success ->
                                        if (success) {
                                            Toast.makeText(context, "Restauration réussie avec succès ! ✅", Toast.LENGTH_LONG).show()
                                        } else {
                                            Toast.makeText(context, "Erreur lors de l'import, vérifiez le format JSON ⚠️", Toast.LENGTH_LONG).show()
                                        }
                                    }
                                    showRestorePrompt = false
                                }
                            },
                            colors = ButtonDefaults.buttonColors(containerColor = ThemeHelper.BluePrimary),
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier
                                .weight(1f)
                                .testTag("confirm_restore_button")
                        ) {
                            Text("Importer", color = Color.White)
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun StatBlock(
    title: String,
    value: String,
    isDark: Boolean,
    modifier: Modifier = Modifier
) {
    val textPrimary = if (isDark) ThemeHelper.DarkTextPrimary else ThemeHelper.LightTextPrimary
    val textSecondary = if (isDark) ThemeHelper.DarkTextSecondary else ThemeHelper.LightTextSecondary

    Column(
        modifier = modifier
            .background(textSecondary.copy(alpha = 0.05f), RoundedCornerShape(12.dp))
            .padding(12.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Text(
            title,
            fontSize = 11.sp,
            fontWeight = FontWeight.Bold,
            color = textSecondary,
            textAlign = TextAlign.Center
        )

        Spacer(modifier = Modifier.height(4.dp))

        Text(
            value,
            fontSize = 24.sp,
            fontWeight = FontWeight.ExtraBold,
            color = ThemeHelper.BluePrimary
        )
    }
}

// Share backup string via Android sharing Intent
fun shareBackupJson(context: Context, json: String) {
    val dateStr = SimpleDateFormat("yyyy-MM-dd", Locale.FRANCE).format(Date())
    try {
        val sendIntent: Intent = Intent().apply {
            action = Intent.ACTION_SEND
            putExtra(Intent.EXTRA_TEXT, json)
            putExtra(Intent.EXTRA_TITLE, "om_backup_$dateStr.json")
            type = "application/json"
        }
        val shareIntent = Intent.createChooser(sendIntent, "OM Backup - Sauvegarder dans :")
        context.startActivity(shareIntent)
    } catch (e: Exception) {
        Toast.makeText(context, "Erreur de partage : ${e.localizedMessage}", Toast.LENGTH_SHORT).show()
    }
}
