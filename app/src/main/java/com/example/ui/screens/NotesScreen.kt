package com.example.ui.screens

import android.content.Context
import android.content.Intent
import android.widget.Toast
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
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
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.TextFieldValue
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import com.example.data.models.NoteEntity
import com.example.ui.AppViewModel
import com.example.ui.theme.ThemeHelper

// Basic Rich Text parsing for <b> and <i> tags
fun parseRichText(text: String): AnnotatedString {
    val builder = AnnotatedString.Builder()
    var index = 0
    while (index < text.length) {
        if (text.startsWith("<b>", index)) {
            val end = text.indexOf("</b>", index + 3)
            if (end != -1) {
                builder.pushStyle(SpanStyle(fontWeight = FontWeight.Bold))
                builder.append(text.substring(index + 3, end))
                builder.pop()
                index = end + 4
                continue
            }
        }
        if (text.startsWith("<i>", index)) {
            val end = text.indexOf("</i>", index + 3)
            if (end != -1) {
                builder.pushStyle(SpanStyle(fontStyle = FontStyle.Italic))
                builder.append(text.substring(index + 3, end))
                builder.pop()
                index = end + 4
                continue
            }
        }
        builder.append(text[index])
        index++
    }
    return builder.toAnnotatedString()
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun NotesScreen(
    viewModel: AppViewModel,
    modifier: Modifier = Modifier,
    onOpenDrawer: () -> Unit
) {
    val context = LocalContext.current
    val notesList by viewModel.filteredNotes.collectAsState()
    val isDark by viewModel.isDarkMode.collectAsState()
    val searchQuery by viewModel.noteSearchQuery.collectAsState()
    val activeFilter by viewModel.activeNoteCategoryFilter.collectAsState()
    val customSubCats by viewModel.subCategories.collectAsState()

    var showCreateDialog by remember { mutableStateOf(false) }
    var viewingNote by remember { mutableStateOf<NoteEntity?>(null) }
    var editingNote by remember { mutableStateOf<NoteEntity?>(null) }

    val textPrimaryColor = if (isDark) ThemeHelper.DarkTextPrimary else ThemeHelper.LightTextPrimary
    val textSecondaryColor = if (isDark) ThemeHelper.DarkTextSecondary else ThemeHelper.LightTextSecondary
    val surfaceColor = if (isDark) ThemeHelper.DarkSurface else ThemeHelper.LightSurface

    Scaffold(
        topBar = {
            TopAppBar(
                title = {
                    Column {
                        Text(
                            text = "OM Olona Milamina",
                            fontWeight = FontWeight.Bold,
                            fontSize = 18.sp,
                            color = textPrimaryColor
                        )
                        Text(
                            text = if (activeFilter == "all") "Toutes les Notes" else "Filtré: ${ThemeHelper.getCategoryTitle(activeFilter)}",
                            fontSize = 12.sp,
                            color = textSecondaryColor
                        )
                    }
                },
                navigationIcon = {
                    IconButton(onClick = onOpenDrawer, modifier = Modifier.testTag("notes_drawer_toggle")) {
                        Icon(Icons.Default.Menu, contentDescription = "Menu de catégories", tint = textPrimaryColor)
                    }
                },
                actions = {
                    IconButton(onClick = { viewModel.isDarkMode.value = !isDark }) {
                        Icon(
                            imageVector = if (isDark) Icons.Default.LightMode else Icons.Default.DarkMode,
                            contentDescription = "Changer Thème",
                            tint = textPrimaryColor
                        )
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = if (isDark) ThemeHelper.DarkBackground else ThemeHelper.LightBackground
                )
            )
        },
        floatingActionButton = {
            FloatingActionButton(
                onClick = { showCreateDialog = true },
                containerColor = ThemeHelper.BluePrimary,
                contentColor = Color.White,
                modifier = Modifier
                    .testTag("add_note_fab")
                    .padding(bottom = 16.dp, end = 16.dp)
            ) {
                Icon(Icons.Default.Add, contentDescription = "Créer une note")
            }
        },
        containerColor = if (isDark) ThemeHelper.DarkBackground else ThemeHelper.LightBackground,
        modifier = modifier
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .padding(horizontal = 16.dp)
        ) {
            // Search Bar
            OutlinedTextField(
                value = searchQuery,
                onValueChange = { viewModel.noteSearchQuery.value = it },
                placeholder = { Text("Rechercher dans les titres et contenus...", color = textSecondaryColor) },
                leadingIcon = { Icon(Icons.Default.Search, contentDescription = "Recherche", tint = textSecondaryColor) },
                trailingIcon = {
                    if (searchQuery.isNotEmpty()) {
                        IconButton(onClick = { viewModel.noteSearchQuery.value = "" }) {
                            Icon(Icons.Default.Clear, contentDescription = "Effacer", tint = textSecondaryColor)
                        }
                    }
                },
                shape = RoundedCornerShape(12.dp),
                colors = OutlinedTextFieldDefaults.colors(
                    focusedTextColor = textPrimaryColor,
                    unfocusedTextColor = textPrimaryColor,
                    focusedContainerColor = surfaceColor,
                    unfocusedContainerColor = surfaceColor,
                    focusedBorderColor = ThemeHelper.BluePrimary,
                    unfocusedBorderColor = textSecondaryColor.copy(alpha = 0.4f)
                ),
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(vertical = 8.dp)
                    .testTag("notes_search_input")
            )

            // Results count
            Text(
                text = "${notesList.size} notes trouvées",
                fontSize = 12.sp,
                fontWeight = FontWeight.Medium,
                color = textSecondaryColor,
                modifier = Modifier.padding(bottom = 8.dp)
            )

            if (notesList.isEmpty()) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .weight(1f),
                    contentAlignment = Alignment.Center
                ) {
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Icon(
                            Icons.Default.NoteAdd,
                            contentDescription = "Aucune Note",
                            modifier = Modifier.size(64.dp),
                            tint = textSecondaryColor.copy(alpha = 0.5f)
                        )
                        Spacer(modifier = Modifier.height(16.dp))
                        Text(
                            text = if (searchQuery.isNotEmpty() || activeFilter != "all") "Aucune note ne correspond aux critères" else "Votre bloc-notes est vide",
                            fontWeight = FontWeight.Bold,
                            color = textPrimaryColor
                        )
                        Text(
                            text = "Cliquez sur + pour créer une note",
                            fontSize = 13.sp,
                            color = textSecondaryColor,
                            modifier = Modifier.padding(top = 4.dp)
                        )
                    }
                }
            } else {
                LazyColumn(
                    verticalArrangement = Arrangement.spacedBy(12.dp),
                    modifier = Modifier.weight(1f)
                ) {
                    items(notesList, key = { it.id }) { note ->
                        NoteCard(
                            note = note,
                            isDark = isDark,
                            onClick = { viewingNote = note },
                            onPinToggle = { viewModel.toggleNotePinned(note) },
                            onEdit = { editingNote = note },
                            onDelete = { viewModel.deleteNoteById(note.id) }
                        )
                    }
                }
            }
        }
    }

    // Modal: Create Note Dialog
    if (showCreateDialog) {
        NoteEditDialog(
            note = null,
            isDark = isDark,
            viewModel = viewModel,
            onDismiss = { showCreateDialog = false },
            onSave = { title, content, isPinned, date, categories, verseB, verseC, verseV, verseText ->
                viewModel.saveNote(
                    id = 0,
                    title = title,
                    content = content,
                    isPinned = isPinned,
                    date = date,
                    categories = categories,
                    verseBook = verseB,
                    verseChapter = verseC,
                    verseLine = verseV,
                    verseText = verseText
                )
                showCreateDialog = false
            }
        )
    }

    // Modal: Edit Note Dialog
    editingNote?.let { note ->
        NoteEditDialog(
            note = note,
            isDark = isDark,
            viewModel = viewModel,
            onDismiss = { editingNote = null },
            onSave = { title, content, isPinned, date, categories, verseB, verseC, verseV, verseText ->
                viewModel.saveNote(
                    id = note.id,
                    title = title,
                    content = content,
                    isPinned = isPinned,
                    date = date,
                    categories = categories,
                    verseBook = verseB,
                    verseChapter = verseC,
                    verseLine = verseV,
                    verseText = verseText
                )
                editingNote = null
            }
        )
    }

    // Modal: View Note Details
    viewingNote?.let { note ->
        NoteDetailsDialog(
            note = note,
            isDark = isDark,
            onDismiss = { viewingNote = null },
            onEdit = {
                editingNote = note
                viewingNote = null
            },
            onDelete = {
                viewModel.deleteNoteById(note.id)
                viewingNote = null
            }
        )
    }
}

@Composable
fun NoteCard(
    note: NoteEntity,
    isDark: Boolean,
    onClick: () -> Unit,
    onPinToggle: () -> Unit,
    onEdit: () -> Unit,
    onDelete: () -> Unit
) {
    val textPrimaryColor = if (isDark) ThemeHelper.DarkTextPrimary else ThemeHelper.LightTextPrimary
    val textSecondaryColor = if (isDark) ThemeHelper.DarkTextSecondary else ThemeHelper.LightTextSecondary
    val surfaceColor = if (isDark) ThemeHelper.DarkSurface else ThemeHelper.LightSurface
    val isBrNote = note.categories.split(",").contains("BR")

    Card(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
            .testTag("note_card_${note.id}"),
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = surfaceColor),
        elevation = CardDefaults.cardElevation(defaultElevation = 2.dp)
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            // Header: Title, Pin, Action Buttons
            Row(
                verticalAlignment = Alignment.Top,
                modifier = Modifier.fillMaxWidth()
            ) {
                if (note.isPinned) {
                    Icon(
                        Icons.Default.PushPin,
                        contentDescription = "Épinglé",
                        tint = Color(0xFFF59E0B),
                        modifier = Modifier
                            .size(18.dp)
                            .padding(end = 4.dp)
                    )
                }

                Text(
                    text = note.title,
                    fontWeight = FontWeight.Bold,
                    fontSize = 16.sp,
                    color = textPrimaryColor,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f)
                )

                // Actions Icons row
                Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                    IconButton(onClick = onPinToggle, modifier = Modifier.size(24.dp)) {
                        Icon(
                            imageVector = if (note.isPinned) Icons.Default.PushPin else Icons.Default.PushPin,
                            contentDescription = "Épingler",
                            tint = if (note.isPinned) Color(0xFFF59E0B) else textSecondaryColor.copy(alpha = 0.5f),
                            modifier = Modifier.size(16.dp)
                        )
                    }
                    IconButton(onClick = onEdit, modifier = Modifier.size(24.dp)) {
                        Icon(
                            Icons.Default.Edit,
                            contentDescription = "Modifier",
                            tint = ThemeHelper.BlueLight,
                            modifier = Modifier.size(16.dp)
                        )
                    }
                    IconButton(onClick = onDelete, modifier = Modifier.size(24.dp)) {
                        Icon(
                            Icons.Default.Delete,
                            contentDescription = "Supprimer",
                            tint = Color.Red.copy(alpha = 0.7f),
                            modifier = Modifier.size(16.dp)
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(8.dp))

            // Content preview (un-HTML parsed text for simple previews)
            val cleanContent = note.content.replace(Regex("<[^>]*>"), "")
            Text(
                text = cleanContent,
                fontSize = 14.sp,
                color = textSecondaryColor,
                maxLines = 3,
                overflow = TextOverflow.Ellipsis
            )

            // Render Bible reading reference if exists
            if (isBrNote && note.verseText.isNotBlank()) {
                Spacer(modifier = Modifier.height(10.dp))
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier
                        .background(Color(0xFFF59E0B).copy(alpha = 0.15f), RoundedCornerShape(8.dp))
                        .padding(horizontal = 10.dp, vertical = 6.dp)
                ) {
                    Icon(
                        Icons.Default.MenuBook,
                        contentDescription = "Bible Reference",
                        tint = Color(0xFFF59E0B),
                        modifier = Modifier.size(16.dp)
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = "📖 ${note.verseText}",
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Bold,
                        color = Color(0xFFD97706)
                    )
                }
            }

            Spacer(modifier = Modifier.height(12.dp))

            // Footer: Categories chips & Date
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
                modifier = Modifier.fillMaxWidth()
            ) {
                // Category Chips List
                LazyRow(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    modifier = Modifier.weight(1f)
                ) {
                    val catList = note.categories.split(",").filter { it.isNotBlank() }
                    items(catList) { cat ->
                        Box(
                            modifier = Modifier
                                .background(
                                    ThemeHelper.getCategoryColor(cat).copy(alpha = 0.15f),
                                    RoundedCornerShape(6.dp)
                                )
                                .border(
                                    0.5.dp,
                                    ThemeHelper.getCategoryColor(cat).copy(alpha = 0.4f),
                                    RoundedCornerShape(6.dp)
                                )
                                .padding(horizontal = 8.dp, vertical = 3.dp)
                        ) {
                            Text(
                                text = cat.replace("Libre:", ""),
                                fontSize = 10.sp,
                                fontWeight = FontWeight.Bold,
                                color = ThemeHelper.getCategoryColor(cat)
                            )
                        }
                    }
                }

                Spacer(modifier = Modifier.width(8.dp))

                // Note Date
                Text(
                    text = note.noteDate,
                    fontSize = 11.sp,
                    color = textSecondaryColor
                )
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun NoteEditDialog(
    note: NoteEntity?,
    isDark: Boolean,
    viewModel: AppViewModel,
    onDismiss: () -> Unit,
    onSave: (
        title: String,
        content: String,
        isPinned: Boolean,
        date: String,
        categories: List<String>,
        verseBook: String,
        verseChapter: Int,
        verseLine: Int,
        verseText: String
    ) -> Unit
) {
    val textPrimary = if (isDark) ThemeHelper.DarkTextPrimary else ThemeHelper.LightTextPrimary
    val textSecondary = if (isDark) ThemeHelper.DarkTextSecondary else ThemeHelper.LightTextSecondary
    val surface = if (isDark) ThemeHelper.DarkSurface else ThemeHelper.LightSurface

    var titleState by remember { mutableStateOf(note?.title ?: "") }
    var rawText by remember { mutableStateOf(note?.content ?: "") }
    var contentState by remember { mutableStateOf(TextFieldValue(rawText)) }
    var isPinnedState by remember { mutableStateOf(note?.isPinned ?: false) }
    var dateState by remember { mutableStateOf(note?.noteDate ?: viewModel.getTodayString()) }

    // Multi categories setup
    val preloadedCats = listOf("DM", "CGS", "BR", "PM", "Meeting", "Formation")
    val dbSubCats by viewModel.subCategories.collectAsState()
    val allAvailableCats = preloadedCats + dbSubCats.map { "Libre:${it.name}" }

    // Start with preselected note categories, or if creating note from a filtered category drawer pre-select that filter!
    val activeFilter = viewModel.activeNoteCategoryFilter.value
    var selectedCats by remember {
        mutableStateOf(
            if (note != null) {
                note.categories.split(",").filter { it.isNotBlank() }
            } else if (activeFilter != "all") {
                listOf(activeFilter)
            } else {
                emptyList()
            }
        )
    }

    // Bible Reference fields - active ONLY when "BR" category is checked
    val isBrChecked = selectedCats.contains("BR")
    var selectedBook by remember { mutableStateOf(note?.verseBook?.ifBlank { null } ?: AppViewModel.BibleBooks.first()) }
    var selectedChapter by remember { mutableStateOf(if (note != null && note.verseChapter > 0) note.verseChapter else 1) }
    var selectedVerse by remember { mutableStateOf(if (note != null && note.verseLine > 0) note.verseLine else 1) }

    val chaptersCount = AppViewModel.getChaptersForBook(selectedBook)

    // Selection controls for rich editor (Bold/Italic tag injections)
    fun injectTag(tagOpen: String, tagClose: String) {
        val selStart = contentState.selection.start
        val selEnd = contentState.selection.end
        val currentText = contentState.text

        val newText: String
        val newCursorPos: Int

        if (selStart != selEnd) {
            // Text is selected, wrap it
            val tagged = tagOpen + currentText.substring(selStart, selEnd) + tagClose
            newText = currentText.substring(0, selStart) + tagged + currentText.substring(selEnd)
            newCursorPos = selStart + tagged.length
        } else {
            // No selection, insert tag pair
            newText = currentText.substring(0, selStart) + tagOpen + tagClose + currentText.substring(selStart)
            newCursorPos = selStart + tagOpen.length
        }

        contentState = TextFieldValue(
            text = newText,
            selection = androidx.compose.ui.text.TextRange(newCursorPos)
        )
        rawText = newText
    }

    Dialog(onDismissRequest = onDismiss) {
        Card(
            modifier = Modifier
                .fillMaxWidth()
                .fillMaxHeight(0.9f)
                .testTag("note_edit_dialog"),
            shape = RoundedCornerShape(24.dp),
            colors = CardDefaults.cardColors(containerColor = surface),
            elevation = CardDefaults.cardElevation(defaultElevation = 8.dp)
        ) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(20.dp)
            ) {
                // Title
                Text(
                    text = if (note == null) "Nouvelle Note" else "Modifier la Note",
                    fontWeight = FontWeight.Bold,
                    fontSize = 20.sp,
                    color = textPrimary,
                    modifier = Modifier.padding(bottom = 16.dp)
                )

                // Form Scroll Area
                LazyColumn(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    // Title input
                    item {
                        OutlinedTextField(
                            value = titleState,
                            onValueChange = { titleState = it },
                            label = { Text("Titre de la note", color = textSecondary) },
                            textStyle = androidx.compose.ui.text.TextStyle(color = textPrimary),
                            singleLine = true,
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("note_title_input"),
                            colors = OutlinedTextFieldDefaults.colors(
                                focusedBorderColor = ThemeHelper.BluePrimary,
                                unfocusedBorderColor = textSecondary.copy(alpha = 0.4f)
                            )
                        )
                    }

                    // Date & Pin toggles
                    item {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            // Simple manual Date input
                            OutlinedTextField(
                                value = dateState,
                                onValueChange = { dateState = it },
                                label = { Text("Date (AAAA-MM-JJ)", color = textSecondary) },
                                textStyle = androidx.compose.ui.text.TextStyle(color = textPrimary),
                                singleLine = true,
                                shape = RoundedCornerShape(12.dp),
                                modifier = Modifier
                                    .width(200.dp)
                                    .testTag("note_date_input"),
                                colors = OutlinedTextFieldDefaults.colors(
                                    focusedBorderColor = ThemeHelper.BluePrimary,
                                    unfocusedBorderColor = textSecondary.copy(alpha = 0.4f)
                                )
                            )

                            // Pinned Status
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                modifier = Modifier.clickable { isPinnedState = !isPinnedState }
                            ) {
                                Checkbox(
                                    checked = isPinnedState,
                                    onCheckedChange = { isPinnedState = it },
                                    colors = CheckboxDefaults.colors(checkedColor = ThemeHelper.BluePrimary)
                                )
                                Text("Épingler 📌", fontSize = 14.sp, color = textPrimary)
                            }
                        }
                    }

                    // Categories Selection
                    item {
                        Column {
                            Text("Catégories (Sélection multiple)", fontWeight = FontWeight.Bold, fontSize = 13.sp, color = textPrimary)
                            Spacer(modifier = Modifier.height(6.dp))
                            FlowRow(
                                horizontalArrangement = Arrangement.spacedBy(6.dp),
                                verticalArrangement = Arrangement.spacedBy(6.dp),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                allAvailableCats.forEach { catName ->
                                    val isSelected = selectedCats.contains(catName)
                                    val catColor = ThemeHelper.getCategoryColor(catName)
                                    FilterChip(
                                        selected = isSelected,
                                        onClick = {
                                            selectedCats = if (isSelected) {
                                                selectedCats - catName
                                            } else {
                                                selectedCats + catName
                                            }
                                        },
                                        label = {
                                            Text(
                                                catName.replace("Libre:", ""),
                                                fontSize = 11.sp,
                                                fontWeight = FontWeight.Bold
                                            )
                                        },
                                        colors = FilterChipDefaults.filterChipColors(
                                            selectedContainerColor = catColor.copy(alpha = 0.2f),
                                            selectedLabelColor = catColor,
                                            containerColor = surface,
                                            labelColor = textSecondary
                                        )
                                    )
                                }
                            }
                        }
                    }

                    // Bible Reading (BR) Special Panel
                    if (isBrChecked) {
                        item {
                            Card(
                                shape = RoundedCornerShape(12.dp),
                                colors = CardDefaults.cardColors(containerColor = Color(0xFFF59E0B).copy(alpha = 0.08f)),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .border(1.dp, Color(0xFFF59E0B).copy(alpha = 0.2f), RoundedCornerShape(12.dp))
                                    .padding(12.dp)
                            ) {
                                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        modifier = Modifier.fillMaxWidth()
                                    ) {
                                        Icon(Icons.Default.MenuBook, "BR Info", tint = Color(0xFFD97706), modifier = Modifier.size(18.dp))
                                        Spacer(modifier = Modifier.width(6.dp))
                                        Text("📖 VERSET BIBLIQUE (BR)", fontWeight = FontWeight.Bold, fontSize = 13.sp, color = Color(0xFFD97706))
                                    }

                                    // Three Row Pickers
                                    Row(
                                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                                        modifier = Modifier.fillMaxWidth()
                                    ) {
                                        // 1. Book picker (Simple list preview dropdown/select option helper)
                                        var showBookSelect by remember { mutableStateOf(false) }
                                        Box(modifier = Modifier.weight(1.5f)) {
                                            OutlinedButton(
                                                onClick = { showBookSelect = true },
                                                shape = RoundedCornerShape(8.dp),
                                                colors = ButtonDefaults.outlinedButtonColors(contentColor = textPrimary),
                                                modifier = Modifier.fillMaxWidth(),
                                                contentPadding = PaddingValues(horizontal = 4.dp, vertical = 2.dp)
                                            ) {
                                                Text(selectedBook, maxLines = 1, overflow = TextOverflow.Ellipsis, fontSize = 12.sp)
                                                Icon(Icons.Default.ArrowDropDown, null, modifier = Modifier.size(16.dp))
                                            }

                                            DropdownMenu(
                                                expanded = showBookSelect,
                                                onDismissRequest = { showBookSelect = false },
                                                modifier = Modifier.height(280.dp)
                                            ) {
                                                AppViewModel.BibleBooks.forEach { bk ->
                                                    DropdownMenuItem(
                                                        text = { Text(bk, fontSize = 13.sp) },
                                                        onClick = {
                                                            selectedBook = bk
                                                            selectedChapter = 1
                                                            selectedVerse = 1
                                                            showBookSelect = false
                                                        }
                                                    )
                                                }
                                            }
                                        }

                                        // 2. Chapter input numeric
                                        OutlinedTextField(
                                            value = selectedChapter.toString(),
                                            onValueChange = {
                                                val value = it.toIntOrNull() ?: 1
                                                selectedChapter = value.coerceIn(1, chaptersCount)
                                            },
                                            label = { Text("Ch", fontSize = 10.sp, color = textSecondary) },
                                            textStyle = androidx.compose.ui.text.TextStyle(color = textPrimary, fontSize = 12.sp),
                                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                                            shape = RoundedCornerShape(8.dp),
                                            modifier = Modifier.weight(0.9f),
                                            colors = OutlinedTextFieldDefaults.colors(focusedBorderColor = Color(0xFFF59E0B))
                                        )

                                        // 3. Verse input numeric
                                        OutlinedTextField(
                                            value = selectedVerse.toString(),
                                            onValueChange = {
                                                val value = it.toIntOrNull() ?: 1
                                                selectedVerse = value.coerceAtLeast(1)
                                            },
                                            label = { Text("Ver", fontSize = 10.sp, color = textSecondary) },
                                            textStyle = androidx.compose.ui.text.TextStyle(color = textPrimary, fontSize = 12.sp),
                                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                                            shape = RoundedCornerShape(8.dp),
                                            modifier = Modifier.weight(0.9f),
                                            colors = OutlinedTextFieldDefaults.colors(focusedBorderColor = Color(0xFFF59E0B))
                                        )
                                    }

                                    // Display built verse info
                                    val currentReference = "$selectedBook $selectedChapter:$selectedVerse"
                                    Text(
                                        text = "Référence : $currentReference",
                                        fontWeight = FontWeight.Bold,
                                        fontSize = 12.sp,
                                        color = Color(0xFFB45309)
                                    )
                                }
                            }
                        }
                    }

                    // Rich Text toolbar & Content Field
                    item {
                        Column {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .background(textSecondary.copy(alpha = 0.08f), RoundedCornerShape(topStart = 12.dp, topEnd = 12.dp))
                                    .padding(horizontal = 12.dp, vertical = 6.dp),
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                TextButton(
                                    onClick = { injectTag("<b>", "</b>") },
                                    modifier = Modifier.height(36.dp),
                                    contentPadding = PaddingValues(0.dp)
                                ) {
                                    Text("B (Gras)", fontWeight = FontWeight.Bold, color = textPrimary)
                                }
                                TextButton(
                                    onClick = { injectTag("<i>", "</i>") },
                                    modifier = Modifier.height(36.dp),
                                    contentPadding = PaddingValues(0.dp)
                                ) {
                                    Text("I (Italique)", fontStyle = FontStyle.Italic, color = textPrimary)
                                }
                                Spacer(modifier = Modifier.weight(1f))
                                Text(
                                    "Balises supportées: <b> <i>",
                                    fontSize = 10.sp,
                                    color = textSecondary,
                                    modifier = Modifier.align(Alignment.CenterVertically)
                                )
                            }

                            // Content input
                            OutlinedTextField(
                                value = contentState,
                                onValueChange = {
                                    contentState = it
                                    rawText = it.text
                                },
                                label = { Text("Contenu de la note", color = textSecondary) },
                                textStyle = androidx.compose.ui.text.TextStyle(color = textPrimary),
                                minLines = 5,
                                maxLines = 10,
                                shape = RoundedCornerShape(bottomStart = 12.dp, bottomEnd = 12.dp),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("note_content_input"),
                                colors = OutlinedTextFieldDefaults.colors(
                                    focusedBorderColor = ThemeHelper.BluePrimary,
                                    unfocusedBorderColor = textSecondary.copy(alpha = 0.4f)
                                )
                            )
                        }
                    }
                }

                Spacer(modifier = Modifier.height(16.dp))

                // Action Buttons Bar
                Row(
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    OutlinedButton(
                        onClick = onDismiss,
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier.weight(1f)
                    ) {
                        Text("Annuler")
                    }

                    Button(
                        onClick = {
                            if (titleState.isBlank()) {
                                titleState = "Sans titre"
                            }
                            val finalRef = if (isBrChecked) "$selectedBook $selectedChapter:$selectedVerse" else ""
                            onSave(
                                titleState,
                                rawText,
                                isPinnedState,
                                dateState,
                                selectedCats,
                                if (isBrChecked) selectedBook else "",
                                if (isBrChecked) selectedChapter else 0,
                                if (isBrChecked) selectedVerse else 0,
                                finalRef
                            )
                        },
                        colors = ButtonDefaults.buttonColors(containerColor = ThemeHelper.BluePrimary),
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier
                            .weight(1f)
                            .testTag("save_note_button")
                    ) {
                        Text("Enregistrer", color = Color.White)
                    }
                }
            }
        }
    }
}

@Composable
fun NoteDetailsDialog(
    note: NoteEntity,
    isDark: Boolean,
    onDismiss: () -> Unit,
    onEdit: () -> Unit,
    onDelete: () -> Unit
) {
    val context = LocalContext.current
    val textPrimary = if (isDark) ThemeHelper.DarkTextPrimary else ThemeHelper.LightTextPrimary
    val textSecondary = if (isDark) ThemeHelper.DarkTextSecondary else ThemeHelper.LightTextSecondary
    val surface = if (isDark) ThemeHelper.DarkSurface else ThemeHelper.LightSurface
    val isBrNote = note.categories.split(",").contains("BR")

    // Export Note as TXT File directly shareable via intent
    fun shareNoteAsTxt() {
        val emailHeader = "OM Olona Milamina - Export Notes\n===============================\n\n"
        val pinHeader = if (note.isPinned) "[📌 ÉPINGLÉ] " else ""
        val brSection = if (isBrNote && note.verseText.isNotBlank()) "📖 Verset biblique: ${note.verseText}\n" else ""
        val bodyText = "$emailHeader${pinHeader}${note.title}\n" +
                "Date: ${note.noteDate}\n" +
                "Catégories: ${note.categories.replace("Libre:", "")}\n" +
                brSection +
                "-------------------------------\n\n" +
                note.content.replace("<b>", "").replace("</b>", "").replace("<i>", "").replace("</i>", "")

        val intent = Intent(Intent.ACTION_SEND).apply {
            type = "text/plain"
            putExtra(Intent.EXTRA_SUBJECT, note.title)
            putExtra(Intent.EXTRA_TEXT, bodyText)
        }
        context.startActivity(Intent.createChooser(intent, "Exporter avec..."))
    }

    Dialog(onDismissRequest = onDismiss) {
        Card(
            modifier = Modifier
                .fillMaxWidth()
                .fillMaxHeight(0.75f)
                .testTag("note_details_dialog"),
            shape = RoundedCornerShape(24.dp),
            colors = CardDefaults.cardColors(containerColor = surface),
            elevation = CardDefaults.cardElevation(defaultElevation = 8.dp)
        ) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(20.dp)
            ) {
                // Header (Title & Close)
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(
                        text = "Détails de la Note",
                        fontWeight = FontWeight.Bold,
                        fontSize = 15.sp,
                        color = textSecondary,
                        modifier = Modifier.weight(1f)
                    )
                    IconButton(onClick = onDismiss, modifier = Modifier.size(32.dp)) {
                        Icon(Icons.Default.Close, contentDescription = "Fermer", tint = textPrimary)
                    }
                }

                Spacer(modifier = Modifier.height(14.dp))

                // Scrollable details content
                LazyColumn(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(16.dp)
                ) {
                    // Pinned status & Title
                    item {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            if (note.isPinned) {
                                Icon(Icons.Default.PushPin, "Pin", tint = Color(0xFFF59E0B), modifier = Modifier.size(20.dp))
                                Spacer(modifier = Modifier.width(6.dp))
                            }
                            Text(
                                text = note.title,
                                fontWeight = FontWeight.ExtraBold,
                                fontSize = 22.sp,
                                color = textPrimary
                            )
                        }
                    }

                    // Metadata row (Date & Categorization chips)
                    item {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text("Créé: ${note.noteDate}", fontSize = 12.sp, color = textSecondary)

                            // Quick Categories
                            Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                                note.categories.split(",").filter { it.isNotBlank() }.forEach { cat ->
                                    Box(
                                        modifier = Modifier
                                            .background(
                                                ThemeHelper.getCategoryColor(cat).copy(alpha = 0.15f),
                                                RoundedCornerShape(6.dp)
                                            )
                                            .padding(horizontal = 8.dp, vertical = 3.dp)
                                    ) {
                                        Text(
                                            cat.replace("Libre:", ""),
                                            fontSize = 10.sp,
                                            fontWeight = FontWeight.Bold,
                                            color = ThemeHelper.getCategoryColor(cat)
                                        )
                                    }
                                }
                            }
                        }
                    }

                    // Bible reference banner
                    if (isBrNote && note.verseText.isNotBlank()) {
                        item {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .background(Color(0xFFF59E0B).copy(alpha = 0.12f), RoundedCornerShape(10.dp))
                                    .padding(12.dp)
                            ) {
                                Icon(Icons.Default.MenuBook, "Bible Study", tint = Color(0xFFF59E0B), modifier = Modifier.size(20.dp))
                                Spacer(modifier = Modifier.width(8.dp))
                                Text(
                                    text = "📖 Bible Malagasy : ${note.verseText}",
                                    fontSize = 14.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = Color(0xFFD97706)
                                )
                            }
                        }
                    }

                    // Rich parsed Content Body
                    item {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .background(textSecondary.copy(alpha = 0.05f), RoundedCornerShape(12.dp))
                                .padding(16.dp)
                        ) {
                            Text(
                                text = parseRichText(note.content),
                                fontSize = 15.sp,
                                lineHeight = 22.sp,
                                color = textPrimary
                            )
                        }
                    }
                }

                Spacer(modifier = Modifier.height(16.dp))

                // Bottom Action Tools: Edit, Delete, Export/Share TXT
                Row(
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    IconButton(
                        onClick = { shareNoteAsTxt() },
                        modifier = Modifier
                            .background(ThemeHelper.BluePrimary.copy(alpha = 0.12f), RoundedCornerShape(12.dp))
                            .size(48.dp)
                    ) {
                        Icon(Icons.Default.Share, "Exporter Note", tint = ThemeHelper.BluePrimary)
                    }

                    Button(
                        onClick = onEdit,
                        colors = ButtonDefaults.buttonColors(containerColor = ThemeHelper.BluePrimary),
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier.weight(1f)
                    ) {
                        Icon(Icons.Default.Edit, "Modifier", modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(8.dp))
                        Text("Modifier", color = Color.White)
                    }

                    Button(
                        onClick = onDelete,
                        colors = ButtonDefaults.buttonColors(containerColor = Color.Red.copy(alpha = 0.15f)),
                        elevation = null,
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier.weight(1f)
                    ) {
                        Text("Supprimer", color = Color.Red)
                    }
                }
            }
        }
    }
}
