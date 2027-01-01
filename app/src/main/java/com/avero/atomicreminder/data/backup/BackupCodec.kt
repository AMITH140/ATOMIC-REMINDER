package com.avero.atomicreminder.data.backup

import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json

object BackupCodec {
    const val CURRENT_VERSION = 1

    val json = Json {
        prettyPrint = true
        ignoreUnknownKeys = true
        encodeDefaults = true
        isLenient = false
    }

    fun encode(payload: BackupPayload): String = json.encodeToString(payload)

    fun decode(raw: String): BackupPayload {
        val trimmed = raw.trim()
        require(trimmed.isNotEmpty()) { "Backup file is empty" }
        val payload = json.decodeFromString<BackupPayload>(trimmed)
        require(payload.version in 1..CURRENT_VERSION) { "Unsupported backup version ${payload.version}" }
        payload.habits.forEach { habit ->
            require(habit.title.isNotBlank()) { "Habit title is missing" }
        }
        payload.reminders.forEach { reminder ->
            require(reminder.title.isNotBlank()) { "Reminder title is missing" }
        }
        return payload
    }
}
