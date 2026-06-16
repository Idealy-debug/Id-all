package com.example.ui

import android.app.Application
import androidx.compose.runtime.mutableStateOf
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.db.AppDatabase
import com.example.data.models.NoteEntity
import com.example.data.models.TaskEntity
import com.example.data.models.EventEntity
import com.example.data.models.SubCategoryEntity
import com.example.data.repository.AppRepository
import kotlinx.coroutines.flow.*
import kotlinx.coroutines.launch
import java.text.SimpleDateFormat
import java.util.*

class AppViewModel(application: Application) : AndroidViewModel(application) {

    private val repository: AppRepository

    init {
        val database = AppDatabase.getDatabase(application)
        repository = AppRepository(
            database.noteDao(),
            database.taskDao(),
            database.eventDao(),
            database.subCategoryDao()
        )
    }

    // UI Navigation State
    val currentTab = MutableStateFlow("NOTES") // NOTES, AGENDA, SETTINGS

    // Theme state (Dark/Light mode) - default to system or custom manual toggle
    val isDarkMode = MutableStateFlow(true) // Default to dark mode ("Blue nuit")

    // Database Flows
    val notes = repository.allNotes.stateIn(viewModelScope, SharingStarted.Lazily, emptyList())
    val tasks = repository.allTasks.stateIn(viewModelScope, SharingStarted.Lazily, emptyList())
    val events = repository.allEvents.stateIn(viewModelScope, SharingStarted.Lazily, emptyList())
    val subCategories = repository.allSubCategories.stateIn(viewModelScope, SharingStarted.Lazily, emptyList())

    // Filter states for Notes
    val activeNoteCategoryFilter = MutableStateFlow("all") // "all" or category name e.g. "DM", "Libre:Idées"
    val noteSearchQuery = MutableStateFlow("")

    val filteredNotes = combine(notes, activeNoteCategoryFilter, noteSearchQuery) { list, catFilter, query ->
        list.filter { note ->
            val matchesCategory = if (catFilter == "all") {
                true
            } else {
                note.categories.split(",").contains(catFilter)
            }
            val matchesSearch = if (query.isBlank()) {
                true
            } else {
                note.title.contains(query, ignoreCase = true) || note.content.contains(query, ignoreCase = true)
            }
            matchesCategory && matchesSearch
        }
    }.stateIn(viewModelScope, SharingStarted.Lazily, emptyList())

    // Filter states for Tasks
    val activeTaskCategoryFilter = MutableStateFlow("all") // "all" or specific name
    val taskCompletedFilter = MutableStateFlow("active") // "active", "completed", "all"
    val taskSortPreference = MutableStateFlow("deadline") // "deadline", "priority", "status"

    val filteredTasks = combine(
        tasks,
        activeTaskCategoryFilter,
        taskCompletedFilter,
        taskSortPreference
    ) { list, catFilter, compFilter, sortPref ->
        var resultList = list

        // Category filter
        if (catFilter != "all") {
            resultList = resultList.filter { it.category == catFilter }
        }

        // Completion filter
        resultList = when (compFilter) {
            "active" -> resultList.filter { !it.completed }
            "completed" -> resultList.filter { it.completed }
            else -> resultList
        }

        // Sorting preference
        resultList = when (sortPref) {
            "deadline" -> resultList.sortedBy { it.deadline + (it.time ?: "23:59") }
            "priority" -> resultList.sortedWith(compareByDescending<TaskEntity> {
                when (it.priority) {
                    "HAUTE" -> 3
                    "MOYENNE" -> 2
                    else -> 1
                }
            }.thenBy { it.deadline })
            "status" -> resultList.sortedBy { it.completed }
            else -> resultList
        }

        resultList
    }.stateIn(viewModelScope, SharingStarted.Lazily, emptyList())

    // Selected day/date for Calendar
    val selectedDate = MutableStateFlow(getTodayString())
    val calendarMonthOffset = MutableStateFlow(0) // Month offset relative to current date
    val agendaView = MutableStateFlow("MONTH") // MONTH, WEEK, DAY

    // Dialog & Creation Form States
    val editingNoteId = MutableStateFlow<Long?>(null)
    val editingTaskId = MutableStateFlow<Long?>(null)
    val editingEventId = MutableStateFlow<Long?>(null)

    // Notes Action
    fun saveNote(
        id: Long,
        title: String,
        content: String,
        isPinned: Boolean,
        date: String,
        categories: List<String>,
        verseBook: String = "",
        verseChapter: Int = 0,
        verseLine: Int = 0,
        verseText: String = ""
    ) {
        viewModelScope.launch {
            val categoriesString = categories.joinToString(",")
            val note = NoteEntity(
                id = id,
                title = title,
                content = content,
                isPinned = isPinned,
                noteDate = date,
                verseBook = verseBook,
                verseChapter = verseChapter,
                verseLine = verseLine,
                verseText = verseText,
                categories = categoriesString,
                createdAt = if (id == 0L) System.currentTimeMillis() else System.currentTimeMillis(), // fallback or keep original if needed
                updatedAt = System.currentTimeMillis()
            )
            repository.insertNote(note)
        }
    }

    fun deleteNoteById(id: Long) {
        viewModelScope.launch {
            repository.deleteNoteById(id)
        }
    }

    fun toggleNotePinned(note: NoteEntity) {
        viewModelScope.launch {
            repository.insertNote(note.copy(isPinned = !note.isPinned, updatedAt = System.currentTimeMillis()))
        }
    }

    // Tasks Action
    fun saveTask(
        id: Long,
        title: String,
        category: String,
        deadline: String,
        time: String?,
        priority: String
    ) {
        viewModelScope.launch {
            val task = TaskEntity(
                id = id,
                title = title,
                category = category,
                deadline = deadline,
                time = time,
                priority = priority,
                completed = false // keep state or reset depending
            )
            repository.insertTask(task)
        }
    }

    fun toggleTaskCompleted(task: TaskEntity) {
        viewModelScope.launch {
            repository.insertTask(task.copy(completed = !task.completed))
        }
    }

    fun deleteTaskById(id: Long) {
        viewModelScope.launch {
            repository.deleteTaskById(id)
        }
    }

    fun clearCompletedTasks() {
        viewModelScope.launch {
            repository.clearCompletedTasks()
        }
    }

    // Subcategories (custom tags under Libre)
    fun addSubCategory(name: String) {
        viewModelScope.launch {
            if (name.isNotBlank()) {
                repository.insertSubCategory(SubCategoryEntity(name = name.trim()))
            }
        }
    }

    fun removeSubCategory(name: String) {
        viewModelScope.launch {
            repository.deleteSubCategoryByName(name)
        }
    }

    // Events Action
    fun saveEvent(
        id: Long,
        title: String,
        type: String,
        date: String,
        startTime: String,
        endTime: String,
        recurrence: String = "none",
        recurrenceDays: String = "",
        reminder: String = "none"
    ) {
        viewModelScope.launch {
            val event = EventEntity(
                id = id,
                title = title,
                type = type,
                date = date,
                startTime = startTime,
                endTime = endTime,
                recurrence = recurrence,
                recurrenceDays = recurrenceDays,
                reminder = reminder
            )
            repository.insertEvent(event)
        }
    }

    fun deleteEventById(id: Long) {
        viewModelScope.launch {
            repository.deleteEventById(id)
        }
    }

    // Backup & Restore
    val importExportStatus = MutableStateFlow<String?>(null)

    fun exportDatabase(): String {
        var jsonResult = ""
        viewModelScope.launch {
            jsonResult = repository.exportToJson()
        }
        return jsonResult
    }

    suspend fun getExportString(): String {
        return repository.exportToJson()
    }

    fun importDatabase(jsonString: String, onComplete: (Boolean) -> Unit) {
        viewModelScope.launch {
            val success = repository.importFromJson(jsonString)
            onComplete(success)
        }
    }

    // Date Utilities
    fun getTodayString(): String {
        val sdf = SimpleDateFormat("yyyy-MM-dd", Locale.US)
        return sdf.format(Date())
    }

    fun formatDateToLocalFrench(dateString: String): String {
        val parser = SimpleDateFormat("yyyy-MM-dd", Locale.US)
        val formatter = SimpleDateFormat("dd MMMM yyyy", Locale.FRENCH)
        return try {
            val date = parser.parse(dateString)
            formatter.format(date ?: Date())
        } catch (e: Exception) {
            dateString
        }
    }

    // Recurrent Event Generator logic
    // Combines calendar inputs and generates virtual events based on category-based rules.
    fun getEventsAndRecurrencesForDate(dateString: String): List<EventEntity> {
        val result = mutableListOf<EventEntity>()

        // Get actual saved events in the database for this date
        val saved = events.value.filter { it.date == dateString }
        result.addAll(saved)

        // Generate virtual recurrent events based on day of week:
        val dayOfWeek = getDayOfWeek(dateString)

        // 1. Bible Reading (BR) - Every Day ("lecture biblique quotidienne")
        val hasManualBr = saved.any { it.title.contains("Lecture biblique", ignoreCase = true) }
        if (!hasManualBr) {
            result.add(
                EventEntity(
                    id = -100, // custom virtual ID
                    title = "📖 Lecture Biblique Quotidienne (BR)",
                    type = "Rappel",
                    date = dateString,
                    startTime = "07:30",
                    endTime = "08:00",
                    recurrence = "BR_DAILY",
                    reminder = "15"
                )
            )
        }

        // 2. Daily Management / Devoirs (DM) - Monday, Tuesday, Thursday automatic events:
        // Calendar days are indices: Mon=2, Tue=3, Wed=4, Thu=5, Fri=6, Sat=7, Sun=1
        if (dayOfWeek == Calendar.MONDAY || dayOfWeek == Calendar.TUESDAY || dayOfWeek == Calendar.THURSDAY) {
            val label = when (dayOfWeek) {
                Calendar.MONDAY -> "📚 DM | Organisation Hebdomadaire & Devoir"
                Calendar.TUESDAY -> "📚 DM | Suivi / Avancement"
                else -> "📚 DM | Finalisation & Évaluation"
            }
            result.add(
                EventEntity(
                    id = -200 - dayOfWeek.toLong(),
                    title = label,
                    type = "Tâche",
                    date = dateString,
                    startTime = "18:00",
                    endTime = "19:30",
                    recurrence = "DM_AUTOMATIC",
                    reminder = "60"
                )
            )
        }

        // 3. CGS - 1 day per week (default Sunday as goal planning day)
        if (dayOfWeek == Calendar.SUNDAY) {
            result.add(
                EventEntity(
                    id = -300,
                    title = "🎯 Objectifs Personnels CGS | Bilan de la semaine",
                    type = "Tâche",
                    date = dateString,
                    startTime = "20:00",
                    endTime = "21:00",
                    recurrence = "CGS_WEEKLY",
                    reminder = "15"
                )
            )
        }

        return result.sortedBy { it.startTime }
    }

    private fun getDayOfWeek(dateString: String): Int {
        val sdf = SimpleDateFormat("yyyy-MM-dd", Locale.US)
        return try {
            val date = sdf.parse(dateString)
            val cal = Calendar.getInstance()
            cal.time = date ?: Date()
            cal.get(Calendar.DAY_OF_WEEK)
        } catch (e: Exception) {
            Calendar.SUNDAY
        }
    }

    // Check if a date has any tasks for Calendar view marks
    fun hasTasksOnDate(dateString: String): Boolean {
        return tasks.value.any { it.deadline == dateString }
    }

    // Get color list of tasks on a date (up to 3 for dots display)
    fun getTaskColorsOnDate(dateString: String): List<String> {
        val dayTasks = tasks.value.filter { it.deadline == dateString }
        return dayTasks.map { it.category }.distinct().take(3)
    }

    // Custom Malagasy Bible configuration
    companion object {
        val BibleBooks = listOf(
            "Genesy", "Eksodosy", "Levitikosy", "Nomery", "Deoteronomia", "Josoa", "Mpitsara", "Rota",
            "1 Samoela", "2 Samoela", "1 Mpanjaka", "2 Mpanjaka", "1 Tantara", "2 Tantara", "Ezra", "Nehemia",
            "Estera", "Joba", "Salamo", "Ohabolana", "Mpitoriteny", "Tononkiran'i Solomona", "Isaia", "Jeremia",
            "Fitomaniana", "Ezekiela", "Daniela", "Hosea", "Joela", "Amosa", "Obadia", "Jona",
            "Mika", "Nahoma", "Habakoka", "Zefania", "Hagai", "Zakaria", "Malakia",
            "Matio", "Marka", "Lioka", "Jaona", "Asan'ny Apostoly", "Romana", "1 Korintiana", "2 Korintiana",
            "Galatiana", "Efesiana", "Filipiana", "Kolosiana", "1 Tesaloniana", "2 Tesaloniana", "1 Timoty", "2 Timoty",
            "Titosy", "Filemona", "Hebreo", "Jakoba", "1 Petera", "2 Petera", "1 Jaona", "2 Jaona", "3 Jaona", "Joda", "Apokalipsy"
        )

        fun getChaptersForBook(bookName: String): Int {
            return when (bookName) {
                "Genesy" -> 50
                "Eksodosy" -> 40
                "Levitikosy" -> 27
                "Nomery" -> 36
                "Deoteronomia" -> 34
                "Josoa" -> 24
                "Mpitsara" -> 21
                "Rota" -> 4
                "1 Samoela" -> 31
                "2 Samoela" -> 24
                "1 Mpanjaka" -> 22
                "2 Mpanjaka" -> 25
                "1 Tantara" -> 29
                "2 Tantara" -> 36
                "Ezra" -> 10
                "Nehemia" -> 13
                "Estera" -> 10
                "Joba" -> 42
                "Salamo" -> 150
                "Ohabolana" -> 31
                "Mpitoriteny" -> 12
                "Tononkiran'i Solomona" -> 8
                "Isaia" -> 66
                "Jeremia" -> 52
                "Fitomaniana" -> 5
                "Ezekiela" -> 48
                "Daniela" -> 12
                "Hosea" -> 14
                "Joela" -> 3
                "Amosa" -> 9
                "Obadia" -> 1
                "Jona" -> 4
                "Mika" -> 7
                "Nahoma" -> 3
                "Habakoka" -> 3
                "Zefania" -> 3
                "Hagai" -> 2
                "Zakaria" -> 14
                "Malakia" -> 4
                "Matio" -> 28
                "Marka" -> 16
                "Lioka" -> 24
                "Jaona" -> 21
                "Asan'ny Apostoly" -> 28
                "Romana" -> 16
                "1 Korintiana" -> 16
                "2 Korintiana" -> 13
                "Galatiana" -> 6
                "Efesiana" -> 6
                "Filipiana" -> 4
                "Kolosiana" -> 4
                "1 Tesaloniana" -> 5
                "2 Tesaloniana" -> 3
                "1 Timoty" -> 6
                "2 Timoty" -> 4
                "Titosy" -> 3
                "Filemona" -> 1
                "Hebreo" -> 13
                "Jakoba" -> 5
                "1 Petera" -> 5
                "2 Petera" -> 3
                "1 Jaona" -> 5
                "2 Jaona" -> 1
                "3 Jaona" -> 1
                "Joda" -> 1
                "Apokalipsy" -> 22
                else -> 50
            }
        }
    }
}
