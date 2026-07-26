package com.example.data.db

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "tasbeeh_logs")
data class TasbeehEntity(
    @PrimaryKey(autoGenerate = true) val id: Int = 0,
    val title: String,
    val count: Int,
    val target: Int,
    val timestamp: Long = System.currentTimeMillis()
)
