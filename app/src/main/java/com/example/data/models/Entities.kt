package com.example.data.models

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "notes")
data class NoteEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val title: String,
    val content: String,
    val isPinned: Boolean = false,
    val noteDate: String, // YYYY-MM-DD
    val verseBook: String = "",
    val verseChapter: Int = 0,
    val verseLine: Int = 0,
    val verseText: String = "", // e.g., "Salamo 23:1"
    val categories: String, // Comma-separated list like "DM,BR,Libre:Idées"
    val createdAt: Long = System.currentTimeMillis(),
    val updatedAt: Long = System.currentTimeMillis()
)

@Entity(tableName = "tasks")
data class TaskEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val title: String,
    val category: String, // Personnel, Travail, Urgent, Études, Santé, Autre
    val deadline: String, // YYYY-MM-DD
    val time: String? = null, // Optional HH:MM
    val priority: String = "MOYENNE", // BASSE, MOYENNE, HAUTE
    val completed: Boolean = false,
    val createdAt: Long = System.currentTimeMillis()
)

@Entity(tableName = "events")
data class EventEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val title: String,
    val type: String, // Meeting, Tâche, Date limite, Rappel
    val date: String, // YYYY-MM-DD
    val startTime: String, // HH:MM
    val endTime: String, // HH:MM
    val recurrence: String = "none", // none, daily, weekly, active (specific custom)
    val recurrenceDays: String = "", // Comma-separated day indices, e.g., "1,2,4" for Mon,Tue,Thu
    val reminder: String = "none", // none, 15, 60, 1440
    val createdAt: Long = System.currentTimeMillis()
)

@Entity(tableName = "subcategories")
data class SubCategoryEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val name: String
)
