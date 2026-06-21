package com.example.accountbook

import android.app.Application
import com.example.accountbook.data.database.AppDatabase
import com.example.accountbook.data.repository.ExpenseRepository

class AccountBookApp : Application() {

    val database: AppDatabase by lazy { AppDatabase.getDatabase(this) }
    val repository: ExpenseRepository by lazy { ExpenseRepository(database.expenseDao()) }
}
