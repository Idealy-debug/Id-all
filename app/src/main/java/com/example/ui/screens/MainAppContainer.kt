package com.example.ui.screens

import android.widget.Toast
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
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
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.models.NoteEntity
import com.example.data.models.TaskEntity
import com.example.ui.AppViewModel
import com.example.ui.theme.ThemeHelper
import kotlinx.coroutines.launch

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun MainAppContainer(
    viewModel: AppViewModel,
    modifier: Modifier = Modifier
) {
    val currentTabState by viewModel.currentTab.collectAsState()
    val isDark by viewModel.isDarkMode.collectAsState()

    val drawerState = rememberDrawerState(initialValue = DrawerValue.Closed)
    val coroutineScope = rememberCoroutineScope()

    val notesList by viewModel.notes.collectAsState()
    val tasksList by viewModel.tasks.collectAsState()
    val subCategoriesList by viewModel.subCategories.collectAsState()

    val textPrimary = if (isDark) ThemeHelper.DarkTextPrimary else ThemeHelper.LightTextPrimary
    val textSecondary = if (isDark) ThemeHelper.DarkTextSecondary else ThemeHelper.LightTextSecondary
    val surfaceColor = if (isDark) ThemeHelper.DarkSurface else ThemeHelper.LightSurface

    // Drawer Contents representation depending on active screen context
    ModalNavigationDrawer(
        drawerState = drawerState,
        drawerContent = {
            ModalDrawerSheet(
                drawerContainerColor = surfaceColor,
                drawerContentColor = textPrimary,
                modifier = Modifier
                    .width(310.dp)
                    .fillMaxHeight()
                    .testTag("app_navigation_drawer")
            ) {
                // Render custom drawer contents depends on currentTabState context
                if (currentTabState == "NOTES") {
                    NotesDrawerContent(
                        notesList = notesList,
                        subCategoriesList = subCategoriesList,
                        viewModel = viewModel,
                        isDark = isDark,
                        onClose = { coroutineScope.launch { drawerState.close() } }
                    )
                } else {
                    TodoDrawerContent(
                        tasksList = tasksList,
                        viewModel = viewModel,
                        isDark = isDark,
                        onClose = { coroutineScope.launch { drawerState.close() } }
                    )
                }
            }
        },
        gesturesEnabled = currentTabState != "SETTINGS" // Disable drawer on Settings Screen
    ) {
        Scaffold(
            bottomBar = {
                NavigationBar(
                    containerColor = surfaceColor,
                    modifier = Modifier
                        .windowInsetsPadding(WindowInsets.navigationBars)
                        .testTag("app_bottom_nav_bar")
                ) {
                    val tabs = listOf(
                        Triple("NOTES", "Notes", Icons.Default.Note),
                        Triple("AGENDA", "Agenda", Icons.Default.Event),
                        Triple("SETTINGS", "Paramètres", Icons.Default.Settings)
                    )

                    tabs.forEach { (tabId, label, icon) ->
                        val active = currentTabState == tabId
                        NavigationBarItem(
                            selected = active,
                            onClick = { viewModel.currentTab.value = tabId },
                            icon = { Icon(icon, contentDescription = label) },
                            label = { Text(label, fontSize = 11.sp, fontWeight = FontWeight.Bold) },
                            colors = NavigationBarItemDefaults.colors(
                                selectedIconColor = Color.White,
                                selectedTextColor = ThemeHelper.BluePrimary,
                                indicatorColor = ThemeHelper.BluePrimary,
                                unselectedIconColor = textSecondary,
                                unselectedTextColor = textSecondary
                            )
                        )
                    }
                }
            },
            containerColor = if (isDark) ThemeHelper.DarkBackground else ThemeHelper.LightBackground,
            modifier = modifier
        ) { innerPadding ->
            Box(modifier = Modifier.padding(innerPadding)) {
                when (currentTabState) {
                    "NOTES" -> NotesScreen(
                        viewModel = viewModel,
                        onOpenDrawer = { coroutineScope.launch { drawerState.open() } }
                    )
                    "AGENDA" -> AgendaScreen(
                        viewModel = viewModel,
                        onOpenDrawer = { coroutineScope.launch { drawerState.open() } }
                    )
                    else -> SettingsScreen(
                        viewModel = viewModel
                    )
                }
            }
        }
    }
}

// ---------------------- Drawer: Notes screen filters ----------------------

@Composable
fun NotesDrawerContent(
    notesList: List<NoteEntity>,
    subCategoriesList: List<com.example.data.models.SubCategoryEntity>,
    viewModel: AppViewModel,
    isDark: Boolean,
    onClose: () -> Unit
) {
    val textPrimary = if (isDark) ThemeHelper.DarkTextPrimary else ThemeHelper.LightTextPrimary
    val textSecondary = if (isDark) ThemeHelper.DarkTextSecondary else ThemeHelper.LightTextSecondary
    val activeFilter by viewModel.activeNoteCategoryFilter.collectAsState()

    var showAddCustomCatInput by remember { mutableStateOf(false) }
    var newCustomCatText by remember { mutableStateOf("") }

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        item {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
                modifier = Modifier.fillMaxWidth()
            ) {
                Column {
                    Text("Catégories de Notes", fontWeight = FontWeight.Black, fontSize = 16.sp, color = textPrimary)
                    Text("Filtrer vos notes", fontSize = 12.sp, color = textSecondary)
                }
                IconButton(onClick = onClose) {
                    Icon(Icons.Default.Close, "Fermer")
                }
            }
            Divider(modifier = Modifier.padding(vertical = 12.dp), color = textSecondary.copy(alpha = 0.15f))
        }

        // Toutes les notes filter Button
        item {
            NavigationDrawerItem(
                label = {
                    Row(
                        horizontalArrangement = Arrangement.SpaceBetween,
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text("📋 Toutes les notes", fontWeight = FontWeight.Bold, fontSize = 13.sp)
                        Text(
                            notesList.size.toString(),
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Bold,
                            color = textSecondary
                        )
                    }
                },
                selected = activeFilter == "all",
                onClick = {
                    viewModel.activeNoteCategoryFilter.value = "all"
                    onClose()
                },
                colors = NavigationDrawerItemDefaults.colors(
                    selectedContainerColor = ThemeHelper.BluePrimary.copy(alpha = 0.12f),
                    selectedTextColor = ThemeHelper.BluePrimary
                )
            )
        }

        // Official categories List
        val officialCategories = listOf("DM", "CGS", "BR", "PM", "Meeting", "Formation")
        item {
            Text(
                "Catégories Officielles",
                fontSize = 11.sp,
                color = textSecondary,
                fontWeight = FontWeight.Bold,
                modifier = Modifier.padding(top = 10.dp, bottom = 4.dp)
            )
        }

        items(officialCategories) { cat ->
            val count = notesList.count { it.categories.split(",").contains(cat) }
            val icon = ThemeHelper.getCategoryIcon(cat)
            val title = ThemeHelper.getCategoryTitle(cat)
            val color = ThemeHelper.getCategoryColor(cat)

            NavigationDrawerItem(
                label = {
                    Row(
                        horizontalArrangement = Arrangement.SpaceBetween,
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(icon, contentDescription = title, tint = color, modifier = Modifier.size(16.dp))
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(title, fontSize = 13.sp, fontWeight = FontWeight.Medium)
                        }
                        Text(
                            count.toString(),
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Bold,
                            color = textSecondary
                        )
                    }
                },
                selected = activeFilter == cat,
                onClick = {
                    viewModel.activeNoteCategoryFilter.value = cat
                    onClose()
                },
                colors = NavigationDrawerItemDefaults.colors(
                    selectedContainerColor = color.copy(alpha = 0.12f),
                    selectedTextColor = color
                )
            )
        }

        // Personal "Libre" category add subCategories Section
        item {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 14.dp, bottom = 4.dp)
            ) {
                Text(
                    "Libre (personnel)",
                    fontSize = 11.sp,
                    color = textSecondary,
                    fontWeight = FontWeight.Bold
                )

                IconButton(
                    onClick = { showAddCustomCatInput = !showAddCustomCatInput },
                    modifier = Modifier.size(24.dp)
                ) {
                    Icon(Icons.Default.Add, contentDescription = "Ajouter Catégorie", tint = textSecondary)
                }
            }

            AnimatedVisibility(visible = showAddCustomCatInput) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    OutlinedTextField(
                        value = newCustomCatText,
                        onValueChange = { newCustomCatText = it },
                        placeholder = { Text("Nom...", fontSize = 11.sp, color = textSecondary) },
                        textStyle = androidx.compose.ui.text.TextStyle(color = textPrimary, fontSize = 12.sp),
                        singleLine = true,
                        shape = RoundedCornerShape(8.dp),
                        modifier = Modifier
                            .weight(1f)
                            .height(48.dp)
                            .testTag("add_custom_cat_input")
                    )

                    IconButton(
                        onClick = {
                            if (newCustomCatText.isNotBlank()) {
                                viewModel.addSubCategory(newCustomCatText)
                                newCustomCatText = ""
                                showAddCustomCatInput = false
                            }
                        },
                        modifier = Modifier
                            .clip(RoundedCornerShape(8.dp))
                            .background(ThemeHelper.BluePrimary)
                            .size(36.dp)
                    ) {
                        Icon(Icons.Default.Check, contentDescription = "OK", tint = Color.White)
                    }
                }
            }
        }

        // SubCategories list items
        items(subCategoriesList) { sub ->
            val catFilterName = "Libre:${sub.name}"
            val count = notesList.count { it.categories.split(",").contains(catFilterName) }

            NavigationDrawerItem(
                label = {
                    Row(
                        horizontalArrangement = Arrangement.SpaceBetween,
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(Icons.Default.Label, contentDescription = sub.name, tint = Color.Gray, modifier = Modifier.size(16.dp))
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(sub.name, fontSize = 13.sp, fontWeight = FontWeight.Normal)
                        }

                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                            Text(
                                count.toString(),
                                fontSize = 11.sp,
                                color = textSecondary
                            )
                            IconButton(onClick = { viewModel.removeSubCategory(sub.name) }, modifier = Modifier.size(24.dp)) {
                                Icon(Icons.Default.Delete, "Supprimer", tint = Color.Red.copy(alpha = 0.5f), modifier = Modifier.size(12.dp))
                            }
                        }
                    }
                },
                selected = activeFilter == catFilterName,
                onClick = {
                    viewModel.activeNoteCategoryFilter.value = catFilterName
                    onClose()
                }
            )
        }

        // Drawer Bottom Footer Note
        item {
            Spacer(modifier = Modifier.height(24.dp))
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.Center,
                modifier = Modifier.fillMaxWidth()
            ) {
                Icon(Icons.Default.CloudOff, contentDescription = "Hors Ligne", tint = Color(0xFF10B981), modifier = Modifier.size(14.dp))
                Spacer(modifier = Modifier.width(6.dp))
                Text("🟢 100% Hors-ligne", fontSize = 11.sp, color = textSecondary)
            }
        }
    }
}

// ---------------------- Drawer: Agenda screen ToDo filters & checklist list ----------------------

@Composable
fun TodoDrawerContent(
    tasksList: List<TaskEntity>,
    viewModel: AppViewModel,
    isDark: Boolean,
    onClose: () -> Unit
) {
    val textPrimary = if (isDark) ThemeHelper.DarkTextPrimary else ThemeHelper.LightTextPrimary
    val textSecondary = if (isDark) ThemeHelper.DarkTextSecondary else ThemeHelper.LightTextSecondary

    val activeTodoFilter by viewModel.activeTaskCategoryFilter.collectAsState()
    val completedFilterState by viewModel.taskCompletedFilter.collectAsState()

    var showTaskFormInDrawer by remember { mutableStateOf(false) }
    var taskTitleInDrawer by remember { mutableStateOf("") }
    var taskCategoryInDrawer by remember { mutableStateOf("Personnel") }

    val taskCategories = listOf("Personnel", "Travail", "Urgent", "Études", "Santé", "Autre")

    // Filter active tasks
    val activeTasksCount = tasksList.count { !it.completed }
    val completedCount = tasksList.count { it.completed }

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        item {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
                modifier = Modifier.fillMaxWidth()
            ) {
                Column {
                    Text("To Do List", fontWeight = FontWeight.Black, fontSize = 16.sp, color = textPrimary)
                    Text("Gérer vos tâches", fontSize = 12.sp, color = textSecondary)
                }
                IconButton(onClick = onClose) {
                    Icon(Icons.Default.Close, "Fermer")
                }
            }
            Divider(modifier = Modifier.padding(vertical = 12.dp), color = textSecondary.copy(alpha = 0.15f))
        }

        // Add Quick Task Expansion trigger row
        item {
            Button(
                onClick = { showTaskFormInDrawer = !showTaskFormInDrawer },
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("drawer_new_task_trigger"),
                colors = ButtonDefaults.buttonColors(containerColor = ThemeHelper.BluePrimary)
            ) {
                Icon(if (showTaskFormInDrawer) Icons.Default.Close else Icons.Default.Add, null)
                Spacer(modifier = Modifier.width(8.dp))
                Text(if (showTaskFormInDrawer) "Annuler" else "[+ Nouvelle tâche]", color = Color.White)
            }

            AnimatedVisibility(visible = showTaskFormInDrawer) {
                Card(
                    shape = RoundedCornerShape(12.dp),
                    colors = CardDefaults.cardColors(containerColor = textSecondary.copy(alpha = 0.05f)),
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = 8.dp)
                ) {
                    Column(modifier = Modifier.padding(10.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        OutlinedTextField(
                            value = taskTitleInDrawer,
                            onValueChange = { taskTitleInDrawer = it },
                            placeholder = { Text("Qu'y a-t-il à faire...", fontSize = 11.sp, color = textSecondary) },
                            textStyle = androidx.compose.ui.text.TextStyle(color = textPrimary, fontSize = 12.sp),
                            singleLine = true,
                            shape = RoundedCornerShape(8.dp),
                            modifier = Modifier.fillMaxWidth()
                        )

                        // Selector
                        Text("Catégorie :", fontSize = 10.sp, fontWeight = FontWeight.Bold, color = textSecondary)
                        Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                            taskCategories.take(4).forEach { catName ->
                                val active = taskCategoryInDrawer == catName
                                val col = ThemeHelper.getCategoryColor(catName)
                                Box(
                                    modifier = Modifier
                                        .clip(RoundedCornerShape(6.dp))
                                        .background(if (active) col.copy(alpha = 0.2f) else textSecondary.copy(alpha = 0.1f))
                                        .clickable { taskCategoryInDrawer = catName }
                                        .padding(horizontal = 6.dp, vertical = 3.dp)
                                ) {
                                    Text(catName, fontSize = 9.sp, color = if (active) col else textSecondary, fontWeight = FontWeight.Bold)
                                }
                            }
                        }

                        Button(
                            onClick = {
                                if (taskTitleInDrawer.isNotBlank()) {
                                    viewModel.saveTask(
                                        id = 0,
                                        title = taskTitleInDrawer,
                                        category = taskCategoryInDrawer,
                                        deadline = viewModel.getTodayString(),
                                        time = null,
                                        priority = "MOYENNE"
                                    )
                                    taskTitleInDrawer = ""
                                    showTaskFormInDrawer = false
                                }
                            },
                            colors = ButtonDefaults.buttonColors(containerColor = ThemeHelper.BluePrimary),
                            modifier = Modifier.fillMaxWidth(),
                            shape = RoundedCornerShape(8.dp)
                        ) {
                            Text("Sauvegarder", fontSize = 11.sp, color = Color.White)
                        }
                    }
                }
            }
        }

        // Filtering options header
        item {
            Text(
                "Filtrer par catégorie",
                fontSize = 11.sp,
                color = textSecondary,
                fontWeight = FontWeight.Bold,
                modifier = Modifier.padding(top = 10.dp, bottom = 4.dp)
            )
        }

        // Toutes les catégories item
        item {
            NavigationDrawerItem(
                label = {
                    Row(
                        horizontalArrangement = Arrangement.SpaceBetween,
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text("📋 Toutes (Active list)", fontSize = 13.sp, fontWeight = FontWeight.Bold)
                        Text(activeTasksCount.toString(), fontSize = 11.sp, fontWeight = FontWeight.Bold, color = textSecondary)
                    }
                },
                selected = activeTodoFilter == "all",
                onClick = {
                    viewModel.activeTaskCategoryFilter.value = "all"
                },
                colors = NavigationDrawerItemDefaults.colors(
                    selectedContainerColor = ThemeHelper.BluePrimary.copy(alpha = 0.12f),
                    selectedTextColor = ThemeHelper.BluePrimary
                )
            )
        }

        // Cat items loops
        items(taskCategories) { catName ->
            val count = tasksList.count { it.category == catName && !it.completed }
            val col = ThemeHelper.getCategoryColor(catName)

            NavigationDrawerItem(
                label = {
                    Row(
                        horizontalArrangement = Arrangement.SpaceBetween,
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Box(modifier = Modifier.size(8.dp).clip(RoundedCornerShape(2.dp)).background(col))
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(catName, fontSize = 13.sp, fontWeight = FontWeight.Medium)
                        }
                        Text(count.toString(), fontSize = 11.sp, fontWeight = FontWeight.Bold, color = textSecondary)
                    }
                },
                selected = activeTodoFilter == catName,
                onClick = { viewModel.activeTaskCategoryFilter.value = catName },
                colors = NavigationDrawerItemDefaults.colors(
                    selectedContainerColor = col.copy(alpha = 0.12f),
                    selectedTextColor = col
                )
            )
        }

        // Segments filters (Achevé / Non achevé details)
        item {
            Divider(color = textSecondary.copy(alpha = 0.12f), modifier = Modifier.padding(vertical = 10.dp))
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(8.dp))
                    .background(textSecondary.copy(alpha = 0.08f))
                    .padding(2.dp),
                horizontalArrangement = Arrangement.SpaceEvenly
            ) {
                listOf("active" to "Actives", "completed" to "Achevées", "all" to "Toutes").forEach { (v, name) ->
                    val active = completedFilterState == v
                    Box(
                        contentAlignment = Alignment.Center,
                        modifier = Modifier
                            .weight(1f)
                            .clip(RoundedCornerShape(6.dp))
                            .background(if (active) ThemeHelper.BluePrimary else Color.Transparent)
                            .clickable { viewModel.taskCompletedFilter.value = v }
                            .padding(vertical = 4.dp)
                    ) {
                        Text(name, fontSize = 10.sp, fontWeight = FontWeight.Bold, color = if (active) Color.White else textSecondary)
                    }
                }
            }
        }

        // Inner items tasks loop list in Drawer
        val localFilteredList = tasksList.filter { task ->
            val matchesCategory = (activeTodoFilter == "all" || task.category == activeTodoFilter)
            val matchesCompleted = when (completedFilterState) {
                "active" -> !task.completed
                "completed" -> task.completed
                else -> true
            }
            matchesCategory && matchesCompleted
        }

        item {
            Text(
                "Tâches (${localFilteredList.size})",
                fontSize = 11.sp,
                fontWeight = FontWeight.Bold,
                color = textSecondary,
                modifier = Modifier.padding(top = 10.dp, bottom = 4.dp)
            )
        }

        if (localFilteredList.isEmpty()) {
            item {
                Text(
                    "Aucune tâche dans cette liste.",
                    fontSize = 11.sp,
                    color = textSecondary.copy(alpha = 0.5f),
                    textAlign = TextAlign.Center,
                    modifier = Modifier.fillMaxWidth().padding(vertical = 12.dp)
                )
            }
        } else {
            items(localFilteredList, key = { it.id }) { task ->
                DrawerTaskRawItem(
                    task = task,
                    isDark = isDark,
                    onToggle = { viewModel.toggleTaskCompleted(task) },
                    onDelete = { viewModel.deleteTaskById(task.id) }
                )
            }
        }

        // Clear completed button
        if (completedCount > 0) {
            item {
                Spacer(modifier = Modifier.height(12.dp))
                TextButton(
                    onClick = { viewModel.clearCompletedTasks() },
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text("$completedCount complétées | Effacer", color = Color.Red, fontSize = 11.sp, fontWeight = FontWeight.Bold)
                }
            }
        }
    }
}

@Composable
fun DrawerTaskRawItem(
    task: TaskEntity,
    isDark: Boolean,
    onToggle: () -> Unit,
    onDelete: () -> Unit
) {
    val textPrimary = if (isDark) ThemeHelper.DarkTextPrimary else ThemeHelper.LightTextPrimary
    val textSecondary = if (isDark) ThemeHelper.DarkTextSecondary else ThemeHelper.LightTextSecondary
    val themeColor = ThemeHelper.getCategoryColor(task.category)

    Row(
        verticalAlignment = Alignment.CenterVertically,
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(8.dp))
            .background(textSecondary.copy(alpha = 0.05f))
            .padding(horizontal = 4.dp, vertical = 2.dp)
    ) {
        Checkbox(
            checked = task.completed,
            onCheckedChange = { onToggle() },
            colors = CheckboxDefaults.colors(checkedColor = ThemeHelper.BluePrimary),
            modifier = Modifier.size(32.dp)
        )

        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = task.title,
                fontSize = 12.sp,
                color = if (task.completed) textSecondary else textPrimary,
                textDecoration = if (task.completed) TextDecoration.LineThrough else null,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )

            Row(horizontalArrangement = Arrangement.spacedBy(4.dp), verticalAlignment = Alignment.CenterVertically) {
                Box(modifier = Modifier.size(5.dp).clip(RoundedCornerShape(1f)).background(themeColor))
                Text(task.category, fontSize = 9.sp, color = textSecondary, fontWeight = FontWeight.Bold)
                Text("• ${task.deadline}", fontSize = 9.sp, color = textSecondary)
            }
        }

        IconButton(onClick = onDelete, modifier = Modifier.size(24.dp)) {
            Icon(Icons.Default.Delete, "Delete", tint = textSecondary.copy(alpha = 0.4f), modifier = Modifier.size(12.dp))
        }
    }
}
