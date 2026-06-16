package com.example.data.repository

import com.example.data.db.NoteDao
import com.example.data.db.TaskDao
import com.example.data.db.EventDao
import com.example.data.db.SubCategoryDao
import com.example.data.models.NoteEntity
import com.example.data.models.TaskEntity
import com.example.data.models.EventEntity
import com.example.data.models.SubCategoryEntity
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import org.json.JSONArray
import org.json.JSONObject

class AppRepository(
    private val noteDao: NoteDao,
    private val taskDao: TaskDao,
    private val eventDao: EventDao,
    private val subCategoryDao: SubCategoryDao
) {
    val allNotes: Flow<List<NoteEntity>> = noteDao.getAllNotes()
    val allTasks: Flow<List<TaskEntity>> = taskDao.getAllTasks()
    val allEvents: Flow<List<EventEntity>> = eventDao.getAllEvents()
    val allSubCategories: Flow<List<SubCategoryEntity>> = subCategoryDao.getAllSubCategories()

    // Note operations
    suspend fun insertNote(note: NoteEntity): Long = noteDao.insertNote(note)
    suspend fun deleteNote(note: NoteEntity) = noteDao.deleteNote(note)
    suspend fun deleteNoteById(id: Long) = noteDao.deleteNoteById(id)

    // Task operations
    suspend fun insertTask(task: TaskEntity): Long = taskDao.insertTask(task)
    suspend fun deleteTask(task: TaskEntity) = taskDao.deleteTask(task)
    suspend fun deleteTaskById(id: Long) = taskDao.deleteTaskById(id)
    suspend fun clearCompletedTasks() = taskDao.clearCompletedTasks()

    // Event operations
    suspend fun insertEvent(event: EventEntity): Long = eventDao.insertEvent(event)
    suspend fun deleteEvent(event: EventEntity) = eventDao.deleteEvent(event)
    suspend fun deleteEventById(id: Long) = eventDao.deleteEventById(id)

    // Subcategory operations
    suspend fun insertSubCategory(subCategory: SubCategoryEntity): Long = subCategoryDao.insertSubCategory(subCategory)
    suspend fun deleteSubCategoryByName(name: String) = subCategoryDao.deleteSubCategoryByName(name)
    suspend fun deleteSubCategory(sub: SubCategoryEntity) = subCategoryDao.deleteSubCategory(sub)

    // Export entire database as a JSON string
    suspend fun exportToJson(): String {
        val root = JSONObject()

        // 1. Export Notes
        val notesArray = JSONArray()
        allNotes.first().forEach { note ->
            val obj = JSONObject().apply {
                put("id", note.id)
                put("title", note.title)
                put("content", note.content)
                put("isPinned", note.isPinned)
                put("noteDate", note.noteDate)
                put("verseBook", note.verseBook)
                put("verseChapter", note.verseChapter)
                put("verseLine", note.verseLine)
                put("verseText", note.verseText)
                put("categories", note.categories)
                put("createdAt", note.createdAt)
                put("updatedAt", note.updatedAt)
            }
            notesArray.put(obj)
        }
        root.put("notes", notesArray)

        // 2. Export Tasks
        val tasksArray = JSONArray()
        allTasks.first().forEach { task ->
            val obj = JSONObject().apply {
                put("id", task.id)
                put("title", task.title)
                put("category", task.category)
                put("deadline", task.deadline)
                put("time", task.time ?: JSONObject.NULL)
                put("priority", task.priority)
                put("completed", task.completed)
                put("createdAt", task.createdAt)
            }
            tasksArray.put(obj)
        }
        root.put("tasks", tasksArray)

        // 3. Export Events
        val eventsArray = JSONArray()
        allEvents.first().forEach { event ->
            val obj = JSONObject().apply {
                put("id", event.id)
                put("title", event.title)
                put("type", event.type)
                put("date", event.date)
                put("startTime", event.startTime)
                put("endTime", event.endTime)
                put("recurrence", event.recurrence)
                put("recurrenceDays", event.recurrenceDays)
                put("reminder", event.reminder)
                put("createdAt", event.createdAt)
            }
            eventsArray.put(obj)
        }
        root.put("events", eventsArray)

        // 4. Export SubCategories
        val subCatsArray = JSONArray()
        allSubCategories.first().forEach { sub ->
            val obj = JSONObject().apply {
                put("id", sub.id)
                put("name", sub.name)
            }
            subCatsArray.put(obj)
        }
        root.put("subCategories", subCatsArray)

        return root.toString(2) // Beautiful indented format
    }

    // Import entire database from JSON string
    suspend fun importFromJson(jsonString: String): Boolean {
        return try {
            val root = JSONObject(jsonString)

            // 1. Process Notes
            if (root.has("notes")) {
                val array = root.getJSONArray("notes")
                for (i in 0 until array.length()) {
                    val obj = array.getJSONObject(i)
                    val note = NoteEntity(
                        id = if (obj.has("id")) obj.getLong("id") else 0,
                        title = obj.getString("title"),
                        content = obj.getString("content"),
                        isPinned = obj.optBoolean("isPinned", false),
                        noteDate = obj.getString("noteDate"),
                        verseBook = obj.optString("verseBook", ""),
                        verseChapter = obj.optInt("verseChapter", 0),
                        verseLine = obj.optInt("verseLine", 0),
                        verseText = obj.optString("verseText", ""),
                        categories = obj.getString("categories"),
                        createdAt = obj.optLong("createdAt", System.currentTimeMillis()),
                        updatedAt = obj.optLong("updatedAt", System.currentTimeMillis())
                    )
                    noteDao.insertNote(note)
                }
            }

            // 2. Process Tasks
            if (root.has("tasks")) {
                val array = root.getJSONArray("tasks")
                for (i in 0 until array.length()) {
                    val obj = array.getJSONObject(i)
                    val task = TaskEntity(
                        id = if (obj.has("id")) obj.getLong("id") else 0,
                        title = obj.getString("title"),
                        category = obj.getString("category"),
                        deadline = obj.getString("deadline"),
                        time = if (obj.isNull("time")) null else obj.getString("time"),
                        priority = obj.optString("priority", "MOYENNE"),
                        completed = obj.optBoolean("completed", false),
                        createdAt = obj.optLong("createdAt", System.currentTimeMillis())
                    )
                    taskDao.insertTask(task)
                }
            }

            // 3. Process Events
            if (root.has("events")) {
                val array = root.getJSONArray("events")
                for (i in 0 until array.length()) {
                    val obj = array.getJSONObject(i)
                    val event = EventEntity(
                        id = if (obj.has("id")) obj.getLong("id") else 0,
                        title = obj.getString("title"),
                        type = obj.getString("type"),
                        date = obj.getString("date"),
                        startTime = obj.getString("startTime"),
                        endTime = obj.getString("endTime"),
                        recurrence = obj.optString("recurrence", "none"),
                        recurrenceDays = obj.optString("recurrenceDays", ""),
                        reminder = obj.optString("reminder", "none"),
                        createdAt = obj.optLong("createdAt", System.currentTimeMillis())
                    )
                    eventDao.insertEvent(event)
                }
            }

            // 4. Process Subcategories
            if (root.has("subCategories")) {
                val array = root.getJSONArray("subCategories")
                for (i in 0 until array.length()) {
                    val obj = array.getJSONObject(i)
                    val sub = SubCategoryEntity(
                        id = if (obj.has("id")) obj.getLong("id") else 0,
                        name = obj.getString("name")
                    )
                    subCategoryDao.insertSubCategory(sub)
                }
            }

            true
        } catch (e: Exception) {
            e.printStackTrace()
            false
        }
    }
}
