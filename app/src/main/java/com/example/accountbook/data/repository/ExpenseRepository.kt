package com.example.accountbook.data.repository

import com.example.accountbook.data.database.CategorySummary
import com.example.accountbook.data.database.ExpenseDao
import com.example.accountbook.data.database.entity.ExpenseEntity
import kotlinx.coroutines.flow.Flow

class ExpenseRepository(private val expenseDao: ExpenseDao) {

    fun getAllExpenses(): Flow<List<ExpenseEntity>> = expenseDao.getAllExpenses()

    fun getExpensesBetween(start: Long, end: Long): Flow<List<ExpenseEntity>> =
        expenseDao.getExpensesBetween(start, end)

    fun getTotalBetween(start: Long, end: Long): Flow<Double?> =
        expenseDao.getTotalBetween(start, end)

    fun getCategorySummary(start: Long, end: Long): Flow<List<CategorySummary>> =
        expenseDao.getCategorySummary(start, end)

    fun getTotalAll(): Flow<Double?> = expenseDao.getTotalAll()

    suspend fun insert(expense: ExpenseEntity): Long = expenseDao.insert(expense)

    suspend fun update(expense: ExpenseEntity) = expenseDao.update(expense)

    suspend fun delete(expense: ExpenseEntity) = expenseDao.delete(expense)

    suspend fun deleteAll() = expenseDao.deleteAll()
}
