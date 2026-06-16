package com.example.ui.screens

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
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
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import com.example.data.models.EventEntity
import com.example.data.models.TaskEntity
import com.example.ui.AppViewModel
import com.example.ui.theme.ThemeHelper
import java.text.SimpleDateFormat
import java.util.*

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AgendaScreen(
    viewModel: AppViewModel,
    modifier: Modifier = Modifier,
    onOpenDrawer: () -> Unit     // To-Do list drawer toggle
) {
    val isDark by viewModel.isDarkMode.collectAsState()
    val selectedDateState by viewModel.selectedDate.collectAsState()
    val viewModeState by viewModel.agendaView.collectAsState()
    val monthOffsetState by viewModel.calendarMonthOffset.collectAsState()

    val textPrimary = if (isDark) ThemeHelper.DarkTextPrimary else ThemeHelper.LightTextPrimary
    val textSecondary = if (isDark) ThemeHelper.DarkTextSecondary else ThemeHelper.LightTextSecondary
    val surfaceColor = if (isDark) ThemeHelper.DarkSurface else ThemeHelper.LightSurface

    var showEventCreator by remember { mutableStateOf(false) }
    var showTaskCreator by remember { mutableStateOf(false) }

    Scaffold(
        topBar = {
            TopAppBar(
                title = {
                    Column {
                        Text(
                            text = "Agenda & Planification",
                            fontWeight = FontWeight.ExtraBold,
                            fontSize = 18.sp,
                            color = textPrimary
                        )
                        Text(
                            text = viewModel.formatDateToLocalFrench(selectedDateState),
                            fontSize = 12.sp,
                            color = textSecondary
                        )
                    }
                },
                navigationIcon = {
                    IconButton(onClick = onOpenDrawer, modifier = Modifier.testTag("agenda_drawer_toggle")) {
                        Icon(Icons.Default.FormatListBulleted, contentDescription = "Tâches To-Do Stream", tint = textPrimary)
                    }
                },
                actions = {
                    // Segmented view controls
                    Row(
                        modifier = Modifier
                            .clip(RoundedCornerShape(8.dp))
                            .background(textSecondary.copy(alpha = 0.1f))
                            .padding(2.dp)
                    ) {
                        listOf("MONTH" to "Mois", "WEEK" to "Sem.", "DAY" to "Jour").forEach { (mode, label) ->
                            val active = viewModeState == mode
                            Box(
                                contentAlignment = Alignment.Center,
                                modifier = Modifier
                                    .clip(RoundedCornerShape(6.dp))
                                    .background(if (active) ThemeHelper.BluePrimary else Color.Transparent)
                                    .clickable { viewModel.agendaView.value = mode }
                                    .padding(horizontal = 10.dp, vertical = 5.dp)
                            ) {
                                Text(
                                    text = label,
                                    fontSize = 11.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = if (active) Color.White else textSecondary
                                )
                            }
                        }
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = if (isDark) ThemeHelper.DarkBackground else ThemeHelper.LightBackground
                )
            )
        },
        floatingActionButton = {
            Column(
                verticalArrangement = Arrangement.spacedBy(10.dp),
                horizontalAlignment = Alignment.End,
                modifier = Modifier.padding(bottom = 16.dp, end = 16.dp)
            ) {
                // Add Quick Task Button
                SmallFloatingActionButton(
                    onClick = { showTaskCreator = true },
                    containerColor = ThemeHelper.getCategoryColor("travail"),
                    contentColor = Color.White,
                    modifier = Modifier.testTag("add_quick_task_fab")
                ) {
                    Icon(Icons.Default.AddTask, contentDescription = "Nouvelle tâche")
                }

                // Add Calendar Event Button
                FloatingActionButton(
                    onClick = { showEventCreator = true },
                    containerColor = ThemeHelper.BluePrimary,
                    contentColor = Color.White,
                    modifier = Modifier.testTag("add_event_fab")
                ) {
                    Icon(Icons.Default.Event, contentDescription = "Nouvel événement")
                }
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
            // Render Selected View mode wrapper
            when (viewModeState) {
                "MONTH" -> CalendarMonthView(viewModel, isDark, textPrimary, textSecondary, surfaceColor)
                "WEEK" -> CalendarWeekView(viewModel, isDark, textPrimary, textSecondary, surfaceColor)
                else -> CalendarDayView(viewModel, isDark, textPrimary, textSecondary, surfaceColor)
            }

            Spacer(modifier = Modifier.height(16.dp))

            // Lower Section: Detailed lists for the focused calendar selected day
            Card(
                shape = RoundedCornerShape(20.dp),
                colors = CardDefaults.cardColors(containerColor = surfaceColor),
                elevation = CardDefaults.cardElevation(defaultElevation = 1.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f)
            ) {
                val eventsForDay = remember(selectedDateState, viewModel.events.collectAsState().value, viewModel.tasks.collectAsState().value) {
                    viewModel.getEventsAndRecurrencesForDate(selectedDateState)
                }

                val tasksForDay = viewModel.tasks.collectAsState().value.filter { it.deadline == selectedDateState }

                Column(modifier = Modifier.padding(16.dp)) {
                    Text(
                        text = "Événements & Échéances du Jour",
                        fontWeight = FontWeight.Bold,
                        fontSize = 15.sp,
                        color = textPrimary,
                        modifier = Modifier.padding(bottom = 10.dp)
                    )

                    if (eventsForDay.isEmpty() && tasksForDay.isEmpty()) {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .weight(1f),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                "Rien de planifié pour cette journée 🎯",
                                fontSize = 13.sp,
                                color = textSecondary
                            )
                        }
                    } else {
                        LazyColumn(
                            verticalArrangement = Arrangement.spacedBy(10.dp),
                            modifier = Modifier.weight(1f)
                        ) {
                            // Section: Events
                            if (eventsForDay.isNotEmpty()) {
                                item {
                                    Text("Planning de la journée (${eventsForDay.size}) :", fontSize = 11.sp, fontWeight = FontWeight.Bold, color = textSecondary)
                                }
                                items(eventsForDay) { event ->
                                    CalendarEventRow(
                                        event = event,
                                        isDark = isDark,
                                        onDelete = {
                                            if (event.id > 0) {
                                                viewModel.deleteEventById(event.id)
                                            }
                                        }
                                    )
                                }
                            }

                            // Section: Day Deadlines of To-Do items
                            if (tasksForDay.isNotEmpty()) {
                                item {
                                    Spacer(modifier = Modifier.height(8.dp))
                                    Text("Tâches échues ce jour (${tasksForDay.size}) :", fontSize = 11.sp, fontWeight = FontWeight.Bold, color = textSecondary)
                                }
                                items(tasksForDay) { task ->
                                    TaskDeadlineItem(
                                        task = task,
                                        isDark = isDark,
                                        onCheckToggle = { viewModel.toggleTaskCompleted(task) },
                                        onDelete = { viewModel.deleteTaskById(task.id) }
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    // Modal Dialog: Event Creator Form
    if (showEventCreator) {
        EventCreateDialog(
            isDark = isDark,
            selectedDate = selectedDateState,
            onDismiss = { showEventCreator = false },
            onSave = { title, type, date, start, end, recur, recurDays, remind ->
                viewModel.saveEvent(0, title, type, date, start, end, recur, recurDays, remind)
                showEventCreator = false
            }
        )
    }

    // Modal Dialog: Quick Task Creator Form
    if (showTaskCreator) {
        TaskCreateDialog(
            isDark = isDark,
            selectedDate = selectedDateState,
            onDismiss = { showTaskCreator = false },
            onSave = { title, cat, date, time, prior ->
                viewModel.saveTask(0, title, cat, date, time, prior)
                showTaskCreator = false
            }
        )
    }
}

// ---------------------- Calendar Subviews ----------------------

@Composable
fun CalendarMonthView(
    viewModel: AppViewModel,
    isDark: Boolean,
    textPrimary: Color,
    textSecondary: Color,
    surface: Color
) {
    val monthOffset by viewModel.calendarMonthOffset.collectAsState()
    val selectedDate by viewModel.selectedDate.collectAsState()

    // Compute Calendar Instance based on offset
    val calendar = remember(monthOffset) {
        Calendar.getInstance().apply {
            add(Calendar.MONTH, monthOffset)
        }
    }

    val monthName = remember(calendar) {
        val sdf = SimpleDateFormat("MMMM yyyy", Locale.FRENCH)
        sdf.format(calendar.time).replaceFirstChar { it.uppercase() }
    }

    val totalDays = remember(calendar) {
        calendar.getActualMaximum(Calendar.DAY_OF_MONTH)
    }

    // Days representation of month starting offset
    val firstDayOfWeek = remember(calendar) {
        val firstDayCal = Calendar.getInstance().apply {
            time = calendar.time
            set(Calendar.DAY_OF_MONTH, 1)
        }
        firstDayCal.get(Calendar.DAY_OF_WEEK) // Sun=1, Mon=2, Tue=3, Wed=4, Thu=5, Fri=6, Sat=7
    }

    // Align padding indices in grid (FRENCH uses Monday first, let's adapt standard 7-day grid starting Sunday for ease)
    // Sunday starts week. Offset = firstDayOfWeek - 1
    val startOffset = firstDayOfWeek - 1

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .background(surface, RoundedCornerShape(20.dp))
            .border(1.dp, textSecondary.copy(alpha = 0.1f), RoundedCornerShape(20.dp))
            .padding(14.dp)
    ) {
        // Navigation Header
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
            modifier = Modifier.fillMaxWidth()
        ) {
            IconButton(onClick = { viewModel.calendarMonthOffset.value = monthOffset - 1 }) {
                Icon(Icons.Default.ArrowBackIos, contentDescription = "Mois précédent", tint = textPrimary, modifier = Modifier.size(16.dp))
            }

            Text(
                text = monthName,
                fontWeight = FontWeight.ExtraBold,
                fontSize = 16.sp,
                color = textPrimary
            )

            IconButton(onClick = { viewModel.calendarMonthOffset.value = monthOffset + 1 }) {
                Icon(Icons.Default.ArrowForwardIos, contentDescription = "Mois suivant", tint = textPrimary, modifier = Modifier.size(16.dp))
            }
        }

        Spacer(modifier = Modifier.height(10.dp))

        // Week Headers Row
        Row(modifier = Modifier.fillMaxWidth()) {
            val weekLabels = listOf("Dim", "Lun", "Mar", "Mer", "Jeu", "Ven", "Sam")
            weekLabels.forEach { label ->
                Text(
                    text = label,
                    fontSize = 11.sp,
                    fontWeight = FontWeight.Bold,
                    color = textSecondary.copy(alpha = 0.7f),
                    textAlign = TextAlign.Center,
                    modifier = Modifier.weight(1f)
                )
            }
        }

        Spacer(modifier = Modifier.height(8.dp))

        // Days Grid
        val gridItemsCount = startOffset + totalDays
        val sdfFormat = SimpleDateFormat("yyyy-MM-dd", Locale.US)

        LazyVerticalGrid(
            columns = GridCells.Fixed(7),
            verticalArrangement = Arrangement.spacedBy(8.dp),
            modifier = Modifier.height(180.dp),
            userScrollEnabled = false
        ) {
            items((0 until gridItemsCount).toList()) { index ->
                if (index < startOffset) {
                    Box(modifier = Modifier.aspectRatio(1f)) // empty space padding
                } else {
                    val dayNum = index - startOffset + 1
                    // build date string representation
                    val itemCal = Calendar.getInstance().apply {
                        time = calendar.time
                        set(Calendar.DAY_OF_MONTH, dayNum)
                    }
                    val itemDateString = sdfFormat.format(itemCal.time)
                    val isDaySelected = itemDateString == selectedDate

                    val hasTasks = viewModel.hasTasksOnDate(itemDateString)
                    val taskCatsList = viewModel.getTaskColorsOnDate(itemDateString)

                    // Get today's marker
                    val isToday = sdfFormat.format(Date()) == itemDateString

                    Box(
                        contentAlignment = Alignment.Center,
                        modifier = Modifier
                            .aspectRatio(1f)
                            .clip(CircleShape)
                            .background(
                                when {
                                    isDaySelected -> ThemeHelper.BluePrimary
                                    isToday -> ThemeHelper.BluePrimary.copy(alpha = 0.15f)
                                    else -> Color.Transparent
                                }
                            )
                            .clickable { viewModel.selectedDate.value = itemDateString }
                    ) {
                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            Text(
                                text = dayNum.toString(),
                                fontSize = 13.sp,
                                fontWeight = if (isDaySelected || isToday) FontWeight.Bold else FontWeight.Normal,
                                color = when {
                                    isDaySelected -> Color.White
                                    isToday -> ThemeHelper.BluePrimary
                                    else -> textPrimary
                                }
                            )

                            // Show Dots under active dates containing task requirements
                            if (taskCatsList.isNotEmpty()) {
                                Spacer(modifier = Modifier.height(2.dp))
                                Row(
                                    horizontalArrangement = Arrangement.spacedBy(2.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    taskCatsList.forEach { colName ->
                                        Box(
                                            modifier = Modifier
                                                .size(4.dp)
                                                .clip(CircleShape)
                                                .background(ThemeHelper.getCategoryColor(colName))
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun CalendarWeekView(
    viewModel: AppViewModel,
    isDark: Boolean,
    textPrimary: Color,
    textSecondary: Color,
    surface: Color
) {
    val selectedDate by viewModel.selectedDate.collectAsState()
    val sdf = SimpleDateFormat("yyyy-MM-dd", Locale.US)

    // Compute Monday to Sunday around the focused date
    val weekDays = remember(selectedDate) {
        val days = mutableListOf<String>()
        val cal = Calendar.getInstance()
        val focusedDate = try {
            sdf.parse(selectedDate) ?: Date()
        } catch (e: Exception) {
            Date()
        }
        cal.time = focusedDate

        // Set to Monday of this week
        val dayOfWeek = cal.get(Calendar.DAY_OF_WEEK) // Sun=1, Mon=2, Tue=3...
        val diffToMonday = if (dayOfWeek == Calendar.SUNDAY) -6 else 2 - dayOfWeek
        cal.add(Calendar.DAY_OF_YEAR, diffToMonday)

        for (i in 0..6) {
            days.add(sdf.format(cal.time))
            cal.add(Calendar.DAY_OF_YEAR, 1)
        }
        days
    }

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .background(surface, RoundedCornerShape(16.dp))
            .border(1.dp, textSecondary.copy(alpha = 0.1f), RoundedCornerShape(16.dp))
            .padding(12.dp),
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        weekDays.forEach { dateString ->
            val cal = Calendar.getInstance().apply {
                time = sdf.parse(dateString) ?: Date()
            }
            val dayOfMonth = cal.get(Calendar.DAY_OF_MONTH)
            val dayOfWeekName = cal.getDisplayName(Calendar.DAY_OF_WEEK, Calendar.SHORT, Locale.FRENCH) ?: ""
            val isSelected = dateString == selectedDate
            val isToday = sdf.format(Date()) == dateString

            val taskColors = viewModel.getTaskColorsOnDate(dateString)

            Box(
                modifier = Modifier
                    .weight(1f)
                    .clip(RoundedCornerShape(12.dp))
                    .background(
                        when {
                            isSelected -> ThemeHelper.BluePrimary
                            isToday -> ThemeHelper.BluePrimary.copy(alpha = 0.15f)
                            else -> Color.Transparent
                        }
                    )
                    .clickable { viewModel.selectedDate.value = dateString }
                    .padding(vertical = 10.dp),
                contentAlignment = Alignment.Center
            ) {
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Text(
                        text = dayOfWeekName.take(3),
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Bold,
                        color = if (isSelected) Color.White else textSecondary
                    )

                    Spacer(modifier = Modifier.height(4.dp))

                    Text(
                        text = dayOfMonth.toString(),
                        fontSize = 14.sp,
                        fontWeight = FontWeight.ExtraBold,
                        color = if (isSelected) Color.White else textPrimary
                    )

                    if (taskColors.isNotEmpty()) {
                        Spacer(modifier = Modifier.height(4.dp))
                        Row(horizontalArrangement = Arrangement.spacedBy(2.dp)) {
                            taskColors.forEach { colName ->
                                Box(
                                    modifier = Modifier
                                        .size(4.dp)
                                        .clip(CircleShape)
                                        .background(ThemeHelper.getCategoryColor(colName))
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun CalendarDayView(
    viewModel: AppViewModel,
    isDark: Boolean,
    textPrimary: Color,
    textSecondary: Color,
    surface: Color
) {
    val selectedDate by viewModel.selectedDate.collectAsState()
    val eventsForDay = remember(selectedDate, viewModel.events.collectAsState().value) {
        viewModel.getEventsAndRecurrencesForDate(selectedDate)
    }

    // Display Hourly Strip (6h - 22h)
    val hoursList = listOf("06:00", "08:00", "10:00", "12:00", "14:00", "16:00", "18:00", "20:00", "22:00")

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .background(surface, RoundedCornerShape(16.dp))
            .border(1.dp, textSecondary.copy(alpha = 0.1f), RoundedCornerShape(16.dp))
            .padding(12.dp)
    ) {
        Text("Planning Horaire", fontSize = 13.sp, fontWeight = FontWeight.Bold, color = textPrimary)
        Spacer(modifier = Modifier.height(10.dp))

        LazyRow(
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            modifier = Modifier.fillMaxWidth()
        ) {
            items(hoursList) { hour ->
                // Check if any event has this hour slot (e.g. falls in between hour and hour+2h)
                val relevantEvents = eventsForDay.filter { ev ->
                    val evHourNum = ev.startTime.take(2).toIntOrNull() ?: 0
                    val slotHourNum = hour.take(2).toIntOrNull() ?: 0
                    evHourNum >= slotHourNum && evHourNum < slotHourNum + 2
                }

                Card(
                    shape = RoundedCornerShape(12.dp),
                    colors = CardDefaults.cardColors(
                        containerColor = if (relevantEvents.isNotEmpty()) ThemeHelper.BluePrimary.copy(alpha = 0.1f) else Color.Transparent
                    ),
                    modifier = Modifier
                        .width(110.dp)
                        .border(
                            0.5.dp,
                            if (relevantEvents.isNotEmpty()) ThemeHelper.BluePrimary.copy(alpha = 0.3f) else textSecondary.copy(alpha = 0.15f),
                            RoundedCornerShape(12.dp)
                        )
                ) {
                    Column(modifier = Modifier.padding(10.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                        Text(hour, fontSize = 11.sp, fontWeight = FontWeight.ExtraBold, color = textSecondary)
                        Spacer(modifier = Modifier.height(6.dp))

                        if (relevantEvents.isNotEmpty()) {
                            Text(
                                text = relevantEvents.first().title,
                                fontSize = 11.sp,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                color = ThemeHelper.BluePrimary,
                                fontWeight = FontWeight.Bold,
                                textAlign = TextAlign.Center
                            )
                        } else {
                            Text(
                                "Disponible",
                                fontSize = 10.sp,
                                color = textSecondary.copy(alpha = 0.4f),
                                fontStyle = FontStyle.Italic
                            )
                        }
                    }
                }
            }
        }
    }
}

// ---------------------- Rows Components ----------------------

@Composable
fun CalendarEventRow(
    event: EventEntity,
    isDark: Boolean,
    onDelete: () -> Unit
) {
    val textPrimary = if (isDark) ThemeHelper.DarkTextPrimary else ThemeHelper.LightTextPrimary
    val textSecondary = if (isDark) ThemeHelper.DarkTextSecondary else ThemeHelper.LightTextSecondary
    val surface = if (isDark) ThemeHelper.DarkSurfaceVariant else ThemeHelper.LightSurfaceVariant

    Row(
        verticalAlignment = Alignment.CenterVertically,
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(12.dp))
            .background(surface)
            .padding(12.dp)
    ) {
        // Time Box representation
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            modifier = Modifier.padding(end = 12.dp)
        ) {
            Text(event.startTime, fontSize = 12.sp, fontWeight = FontWeight.Bold, color = ThemeHelper.BluePrimary)
            Text(event.endTime, fontSize = 10.sp, color = textSecondary)
        }

        // Dividers
        Box(
            modifier = Modifier
                .width(3.dp)
                .height(32.dp)
                .clip(RoundedCornerShape(2.dp))
                .background(
                    when (event.type) {
                        "Meeting" -> Color(0xFF6366F1)
                        "Tâche" -> Color(0xFF10B981)
                        "Date limite" -> Color.Red
                        else -> Color(0xFFF59E0B)
                    }
                )
        )

        Spacer(modifier = Modifier.width(10.dp))

        // Content
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = event.title,
                fontSize = 14.sp,
                fontWeight = FontWeight.Bold,
                color = textPrimary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )

            // Recurrence tags and reminders info
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(4.dp))
                        .background(textSecondary.copy(alpha = 0.15f))
                        .padding(horizontal = 5.dp, vertical = 2.dp)
                ) {
                    Text(
                        text = event.type,
                        fontSize = 9.sp,
                        fontWeight = FontWeight.Bold,
                        color = textSecondary
                    )
                }

                if (event.recurrence != "none") {
                    Text("🔄 Récurrent", fontSize = 9.sp, color = ThemeHelper.getCategoryColor("travail"))
                }
            }
        }

        // Delete button only on actual database items (IDs > 0)
        if (event.id > 0) {
            IconButton(onClick = onDelete, modifier = Modifier.size(28.dp)) {
                Icon(Icons.Default.Delete, contentDescription = "Supprimer", tint = Color.Red.copy(alpha = 0.6f), modifier = Modifier.size(16.dp))
            }
        }
    }
}

@Composable
fun TaskDeadlineItem(
    task: TaskEntity,
    isDark: Boolean,
    onCheckToggle: () -> Unit,
    onDelete: () -> Unit
) {
    val textPrimary = if (isDark) ThemeHelper.DarkTextPrimary else ThemeHelper.LightTextPrimary
    val textSecondary = if (isDark) ThemeHelper.DarkTextSecondary else ThemeHelper.LightTextSecondary

    Row(
        verticalAlignment = Alignment.CenterVertically,
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(12.dp))
            .background(textSecondary.copy(alpha = 0.05f))
            .padding(8.dp)
    ) {
        Checkbox(
            checked = task.completed,
            onCheckedChange = { onCheckToggle() },
            colors = CheckboxDefaults.colors(checkedColor = ThemeHelper.BluePrimary)
        )

        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = task.title,
                fontSize = 13.sp,
                fontWeight = FontWeight.Bold,
                color = if (task.completed) textSecondary else textPrimary,
                textDecoration = if (task.completed) TextDecoration.LineThrough else null,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )

            Row(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) {
                // Priority Box
                val priColor = when (task.priority) {
                    "HAUTE" -> Color.Red
                    "MOYENNE" -> Color(0xFFF59E0B)
                    else -> Color(0xFF10B981)
                }
                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(3.dp))
                        .background(priColor.copy(alpha = 0.12f))
                        .padding(horizontal = 4.dp, vertical = 1.dp)
                ) {
                    Text(task.priority, fontSize = 8.sp, fontWeight = FontWeight.Bold, color = priColor)
                }

                // Category
                Text(
                    task.category,
                    fontSize = 10.sp,
                    color = ThemeHelper.getCategoryColor(task.category),
                    fontWeight = FontWeight.Bold
                )

                if (task.time != null) {
                    Text("⏰ ${task.time}", fontSize = 10.sp, color = textSecondary)
                }
            }
        }

        IconButton(onClick = onDelete, modifier = Modifier.size(24.dp)) {
            Icon(Icons.Default.Delete, contentDescription = "Supprimer", tint = textSecondary.copy(alpha = 0.5f), modifier = Modifier.size(14.dp))
        }
    }
}

// ---------------------- Creator Dialogs ----------------------

@Composable
fun EventCreateDialog(
    isDark: Boolean,
    selectedDate: String,
    onDismiss: () -> Unit,
    onSave: (
        title: String,
        type: String,
        date: String,
        startTime: String,
        endTime: String,
        recurrence: String,
        recurrenceDays: String,
        reminder: String
    ) -> Unit
) {
    val textPrimary = if (isDark) ThemeHelper.DarkTextPrimary else ThemeHelper.LightTextPrimary
    val textSecondary = if (isDark) ThemeHelper.DarkTextSecondary else ThemeHelper.LightTextSecondary
    val surface = if (isDark) ThemeHelper.DarkSurface else ThemeHelper.LightSurface

    var title by remember { mutableStateOf("") }
    var type by remember { mutableStateOf("Meeting") } // Meeting, Tâche, Date limite, Rappel
    val eventTypes = listOf("Meeting", "Tâche", "Date limite", "Rappel")

    var dateState by remember { mutableStateOf(selectedDate) }
    var startT by remember { mutableStateOf("09:00") }
    var endT by remember { mutableStateOf("10:00") }

    var recurrence by remember { mutableStateOf("none") }
    var reminder by remember { mutableStateOf("none") }

    Dialog(onDismissRequest = onDismiss) {
        Card(
            shape = RoundedCornerShape(24.dp),
            colors = CardDefaults.cardColors(containerColor = surface),
            elevation = CardDefaults.cardElevation(defaultElevation = 8.dp),
            modifier = Modifier.fillMaxWidth().padding(horizontal = 8.dp)
        ) {
            Column(modifier = Modifier.padding(20.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Text("Nouvel Événement Calendar", fontWeight = FontWeight.Bold, fontSize = 18.sp, color = textPrimary)

                OutlinedTextField(
                    value = title,
                    onValueChange = { title = it },
                    label = { Text("Titre de l'événement", color = textSecondary) },
                    textStyle = androidx.compose.ui.text.TextStyle(color = textPrimary),
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.fillMaxWidth().testTag("event_title_input"),
                    colors = OutlinedTextFieldDefaults.colors(focusedBorderColor = ThemeHelper.BluePrimary)
                )

                // Type Chips Selection
                Text("Type d'événement", fontSize = 12.sp, color = textSecondary, fontWeight = FontWeight.Bold)
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    eventTypes.forEach { evType ->
                        val active = type == evType
                        Box(
                            modifier = Modifier
                                .clip(RoundedCornerShape(8.dp))
                                .background(if (active) ThemeHelper.BluePrimary else textSecondary.copy(alpha = 0.1f))
                                .clickable { type = evType }
                                .padding(horizontal = 8.dp, vertical = 5.dp)
                        ) {
                            Text(evType, fontSize = 11.sp, color = if (active) Color.White else textSecondary, fontWeight = FontWeight.Medium)
                        }
                    }
                }

                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = dateState,
                        onValueChange = { dateState = it },
                        label = { Text("Date (AAAA-MM-JJ)", color = textSecondary) },
                        textStyle = androidx.compose.ui.text.TextStyle(color = textPrimary, fontSize = 12.sp),
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier.weight(1.3f),
                        colors = OutlinedTextFieldDefaults.colors(focusedBorderColor = ThemeHelper.BluePrimary)
                    )

                    OutlinedTextField(
                        value = startT,
                        onValueChange = { startT = it },
                        label = { Text("Début (HH:MM)", color = textSecondary) },
                        textStyle = androidx.compose.ui.text.TextStyle(color = textPrimary, fontSize = 12.sp),
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier.weight(0.9f),
                        colors = OutlinedTextFieldDefaults.colors(focusedBorderColor = ThemeHelper.BluePrimary)
                    )

                    OutlinedTextField(
                        value = endT,
                        onValueChange = { endT = it },
                        label = { Text("Fin (HH:MM)", color = textSecondary) },
                        textStyle = androidx.compose.ui.text.TextStyle(color = textPrimary, fontSize = 12.sp),
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier.weight(0.8f),
                        colors = OutlinedTextFieldDefaults.colors(focusedBorderColor = ThemeHelper.BluePrimary)
                    )
                }

                Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
                    OutlinedButton(onClick = onDismiss, modifier = Modifier.weight(1f)) {
                        Text("Annuler")
                    }

                    Button(
                        onClick = {
                            if (title.isBlank()) {
                                title = "Réunion OM"
                            }
                            onSave(title, type, dateState, startT, endT, recurrence, "", reminder)
                        },
                        colors = ButtonDefaults.buttonColors(containerColor = ThemeHelper.BluePrimary),
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier.weight(1f).testTag("save_event_button")
                    ) {
                        Text("Save", color = Color.White)
                    }
                }
            }
        }
    }
}

@Composable
fun TaskCreateDialog(
    isDark: Boolean,
    selectedDate: String,
    onDismiss: () -> Unit,
    onSave: (
        title: String,
        category: String,
        deadline: String,
        time: String?,
        priority: String
    ) -> Unit
) {
    val textPrimary = if (isDark) ThemeHelper.DarkTextPrimary else ThemeHelper.LightTextPrimary
    val textSecondary = if (isDark) ThemeHelper.DarkTextSecondary else ThemeHelper.LightTextSecondary
    val surface = if (isDark) ThemeHelper.DarkSurface else ThemeHelper.LightSurface

    var title by remember { mutableStateOf("") }
    var category by remember { mutableStateOf("Personnel") } // Personnel, Travail, Urgent, Études, Santé, Autre
    val customTaskCategories = listOf("Personnel", "Travail", "Urgent", "Études", "Santé", "Autre")

    var deadline by remember { mutableStateOf(selectedDate) }
    var timeState by remember { mutableStateOf("") }
    var priority by remember { mutableStateOf("MOYENNE") } // BASSE, MOYENNE, HAUTE
    val priorities = listOf("BASSE", "MOYENNE", "HAUTE")

    Dialog(onDismissRequest = onDismiss) {
        Card(
            shape = RoundedCornerShape(24.dp),
            colors = CardDefaults.cardColors(containerColor = surface),
            elevation = CardDefaults.cardElevation(defaultElevation = 8.dp),
            modifier = Modifier.fillMaxWidth().padding(horizontal = 8.dp)
        ) {
            Column(modifier = Modifier.padding(20.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Text("Nouvelle Tâche To-Do", fontWeight = FontWeight.Bold, fontSize = 18.sp, color = textPrimary)

                OutlinedTextField(
                    value = title,
                    onValueChange = { title = it },
                    label = { Text("Titre de la tâche", color = textSecondary) },
                    textStyle = androidx.compose.ui.text.TextStyle(color = textPrimary),
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.fillMaxWidth().testTag("task_title_input"),
                    colors = OutlinedTextFieldDefaults.colors(focusedBorderColor = ThemeHelper.BluePrimary)
                )

                // Category selection chips
                Text("Catégorie classification", fontSize = 12.sp, color = textSecondary, fontWeight = FontWeight.Bold)
                LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    items(customTaskCategories) { catName ->
                        val active = category == catName
                        val catColor = ThemeHelper.getCategoryColor(catName)
                        Box(
                            modifier = Modifier
                                .clip(RoundedCornerShape(8.dp))
                                .background(if (active) catColor.copy(alpha = 0.2f) else textSecondary.copy(alpha = 0.1f))
                                .border(1.dp, if (active) catColor else Color.Transparent, RoundedCornerShape(8.dp))
                                .clickable { category = catName }
                                .padding(horizontal = 10.dp, vertical = 5.dp)
                        ) {
                            Text(catName, fontSize = 11.sp, color = if (active) catColor else textSecondary, fontWeight = FontWeight.Bold)
                        }
                    }
                }

                // Priorities Selection
                Text("Priorité", fontSize = 12.sp, color = textSecondary, fontWeight = FontWeight.Bold)
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    priorities.forEach { pri ->
                        val active = priority == pri
                        val col = when (pri) {
                            "HAUTE" -> Color.Red
                            "MOYENNE" -> Color(0xFFF59E0B)
                            else -> Color(0xFF10B981)
                        }
                        Box(
                            modifier = Modifier
                                .clip(RoundedCornerShape(8.dp))
                                .background(if (active) col.copy(alpha = 0.15f) else textSecondary.copy(alpha = 0.1f))
                                .border(1.dp, if (active) col else Color.Transparent, RoundedCornerShape(8.dp))
                                .clickable { priority = pri }
                                .padding(horizontal = 12.dp, vertical = 5.dp)
                        ) {
                            Text(pri, fontSize = 11.sp, color = if (active) col else textSecondary, fontWeight = FontWeight.ExtraBold)
                        }
                    }
                }

                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = deadline,
                        onValueChange = { deadline = it },
                        label = { Text("Échéance (AAAA-MM-JJ)", color = textSecondary) },
                        textStyle = androidx.compose.ui.text.TextStyle(color = textPrimary, fontSize = 12.sp),
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier.weight(1.3f),
                        colors = OutlinedTextFieldDefaults.colors(focusedBorderColor = ThemeHelper.BluePrimary)
                    )

                    OutlinedTextField(
                        value = timeState,
                        onValueChange = { timeState = it },
                        label = { Text("Heure (HH:MM)", color = textSecondary) },
                        textStyle = androidx.compose.ui.text.TextStyle(color = textPrimary, fontSize = 12.sp),
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier.weight(0.9f),
                        colors = OutlinedTextFieldDefaults.colors(focusedBorderColor = ThemeHelper.BluePrimary)
                    )
                }

                Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
                    OutlinedButton(onClick = onDismiss, modifier = Modifier.weight(1f)) {
                        Text("Annuler")
                    }

                    Button(
                        onClick = {
                            if (title.isNotBlank()) {
                                onSave(
                                    title,
                                    category,
                                    deadline,
                                    timeState.ifBlank { null },
                                    priority
                                )
                            }
                        },
                        colors = ButtonDefaults.buttonColors(containerColor = ThemeHelper.BluePrimary),
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier.weight(1f).testTag("save_task_button")
                    ) {
                        Text("Save", color = Color.White)
                    }
                }
            }
        }
    }
}
