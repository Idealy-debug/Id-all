package com.example.ui.theme

import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector

object ThemeHelper {
    // Official primary accent colors
    val BluePrimary = Color(0xFF2563EB)
    val BlueDark = Color(0xFF1E40AF)
    val BlueLight = Color(0xFF60A5FA)

    // Deep cosmic slate theme palette (for Dark Mode)
    val DarkBackground = Color(0xFF0F172A) // slate-900 (deep blue-navy)
    val DarkSurface = Color(0xFF1E293B) // slate-800
    val DarkSurfaceVariant = Color(0xFF334155) // slate-700
    val DarkTextPrimary = Color(0xFFF8FAFC) // slate-50
    val DarkTextSecondary = Color(0xFF94A3B8) // slate-400

    // Soft organic chalk palette (for Light Mode)
    val LightBackground = Color(0xFFF8FAFC)
    val LightSurface = Color(0xFFFFFFFF)
    val LightSurfaceVariant = Color(0xFFE2E8F0)
    val LightTextPrimary = Color(0xFF0F172A)
    val LightTextSecondary = Color(0xFF64748B)

    // Notes Category definitions & styles
    // DM: Devoir Maison / Daily Management -> 📚, Blue
    // CGS: (User specific goals) -> 🎯, Violet
    // BR: Bible Reading -> 📖, Amber
    // PM: Project Management -> ⚡, Green
    // Meeting: Réunions -> 🤝, Indigo
    // Formation: Apprentissage -> 🎓, Pink
    // Libre: Custom categories -> 🏷️, Gray

    fun getCategoryColor(category: String): Color {
        val cleanCat = category.trim().lowercase()
        return when {
            cleanCat.startsWith("dm") || cleanCat == "personnel" -> Color(0xFF2563EB) // Blue
            cleanCat.startsWith("cgs") || cleanCat == "travail" -> Color(0xFF8B5CF6) // Violet
            cleanCat.startsWith("br") || cleanCat == "urgent" -> Color(0xFFF59E0B) // Amber
            cleanCat.startsWith("pm") || cleanCat == "études" -> Color(0xFF10B981) // Green
            cleanCat.startsWith("meeting") -> Color(0xFF6366F1) // Indigo
            cleanCat.startsWith("formation") || cleanCat == "santé" -> Color(0xFFEC4899) // Pink
            else -> Color(0xFF6B7280) // Gray (Libre / Autre)
        }
    }

    fun getCategoryIcon(category: String): ImageVector {
        val cleanCat = category.trim().lowercase()
        return when {
            cleanCat.startsWith("dm") -> Icons.Default.Book
            cleanCat == "personnel" -> Icons.Default.Person
            cleanCat.startsWith("cgs") -> Icons.Default.AdsClick // target center click representation
            cleanCat == "travail" -> Icons.Default.Work
            cleanCat.startsWith("br") -> Icons.Default.MenuBook
            cleanCat == "urgent" -> Icons.Default.Warning
            cleanCat.startsWith("pm") -> Icons.Default.ElectricBolt
            cleanCat == "études" -> Icons.Default.School
            cleanCat.startsWith("meeting") -> Icons.Default.Handshake
            cleanCat.startsWith("formation") -> Icons.Default.School
            cleanCat == "santé" -> Icons.Default.Favorite
            cleanCat.startsWith("libre") -> Icons.Default.Label
            else -> Icons.Default.Pin
        }
    }

    fun getCategoryTitle(category: String): String {
        return when (category) {
            "DM" -> "Devoir Maison / Daily Management"
            "CGS" -> "Objectifs CGS"
            "BR" -> "Bible Reading"
            "PM" -> "Project Management"
            "Meeting" -> "Réunions"
            "Formation" -> "Apprentissage"
            else -> category.replace("Libre:", "")
        }
    }
}
