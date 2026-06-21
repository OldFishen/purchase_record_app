package com.example.accountbook.data.database.entity

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "expenses")
data class ExpenseEntity(
    @PrimaryKey(autoGenerate = true)
    val id: Long = 0,
    val amount: Double,
    val name: String,
    val category: String,
    val date: Long,          // epoch millis
    val note: String = "",
    val source: String = "manual"  // "manual" or "recognition"
)
