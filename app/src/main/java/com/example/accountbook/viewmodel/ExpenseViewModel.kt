package com.example.accountbook.viewmodel

import android.app.Application
import android.content.Context
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.accountbook.AccountBookApp
import com.example.accountbook.data.database.CategorySummary
import com.example.accountbook.data.database.entity.ExpenseEntity
import com.example.accountbook.recognition.ExpenseRecognizer
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.launch
import java.util.Calendar

class ExpenseViewModel(application: Application) : AndroidViewModel(application) {

    private val repository = (application as AccountBookApp).repository
    private val prefs = application.getSharedPreferences("categories", Context.MODE_PRIVATE)

    // All expenses (no range filter)
    val allExpenses: Flow<List<ExpenseEntity>> = repository.getAllExpenses()

    // Selected time range
    private val _selectedRange = MutableStateFlow(TimeRange.THIS_MONTH)
    val selectedRange: StateFlow<TimeRange> = _selectedRange.asStateFlow()

    // Range start/end — reactive
    private val _rangeStart = MutableStateFlow(getRangeStart(TimeRange.THIS_MONTH))
    private val _rangeEnd = MutableStateFlow(getRangeEnd(TimeRange.THIS_MONTH))
    val rangeStart: StateFlow<Long> = _rangeStart.asStateFlow()
    val rangeEnd: StateFlow<Long> = _rangeEnd.asStateFlow()

    // Total expense for range — reactive to _rangeStart/_rangeEnd changes
    val totalExpense: Flow<Double?> = combine(_rangeStart, _rangeEnd) { start, end -> Pair(start, end) }
        .flatMapLatest { (start, end) -> repository.getTotalBetween(start, end) }

    // Category summary for range — reactive
    val categorySummary: Flow<List<CategorySummary>> = combine(_rangeStart, _rangeEnd) { start, end -> Pair(start, end) }
        .flatMapLatest { (start, end) -> repository.getCategorySummary(start, end) }

    // Expenses in range — reactive
    val expensesInRange: Flow<List<ExpenseEntity>> = combine(_rangeStart, _rangeEnd) { start, end -> Pair(start, end) }
        .flatMapLatest { (start, end) -> repository.getExpensesBetween(start, end) }

    // All time total
    val totalAll: Flow<Double?> = repository.getTotalAll()

    // Recognition result
    private val _recognizedExpense = MutableStateFlow<RecognizedPreview?>(null)
    val recognizedExpense: StateFlow<RecognizedPreview?> = _recognizedExpense.asStateFlow()

    // Custom categories
    private val _customCategories = MutableStateFlow(loadCustomCategories())
    val customCategories: StateFlow<List<String>> = _customCategories.asStateFlow()

    private val _allCategories = MutableStateFlow(computeAllCategories())
    val allCategories: StateFlow<List<String>> = _allCategories.asStateFlow()

    fun setTimeRange(range: TimeRange) {
        _selectedRange.value = range
        _rangeStart.value = getRangeStart(range)
        _rangeEnd.value = getRangeEnd(range)
    }

    fun addExpense(name: String, amount: Double, category: String, note: String = "", source: String = "manual") {
        viewModelScope.launch {
            repository.insert(
                ExpenseEntity(amount = amount, name = name, category = category,
                    date = System.currentTimeMillis(), note = note, source = source)
            )
        }
    }

    fun addExpenseWithDate(name: String, amount: Double, category: String, date: Long, note: String = "", source: String = "manual") {
        viewModelScope.launch {
            repository.insert(
                ExpenseEntity(amount = amount, name = name, category = category,
                    date = date, note = note, source = source)
            )
        }
    }

    fun updateExpense(expense: ExpenseEntity) {
        viewModelScope.launch { repository.update(expense) }
    }

    fun deleteExpense(expense: ExpenseEntity) {
        viewModelScope.launch { repository.delete(expense) }
    }

    fun deleteAll() {
        viewModelScope.launch { repository.deleteAll() }
    }

    fun recognizeText(text: String) {
        val result = ExpenseRecognizer.recognize(text)
        _recognizedExpense.value = if (result != null) {
            RecognizedPreview(name = result.name, amount = result.amount,
                category = result.category, rawText = text, date = result.date)
        } else null
    }

    fun clearRecognizedResult() { _recognizedExpense.value = null }

    fun getCategories(): List<String> = _allCategories.value

    fun addCustomCategory(name: String): Boolean {
        val trimmed = name.trim()
        if (trimmed.isBlank()) return false
        if (trimmed in ExpenseRecognizer.getCategories()) return false
        val current = _customCategories.value
        if (trimmed in current) return false
        _customCategories.value = current + trimmed
        saveCustomCategories(_customCategories.value)
        _allCategories.value = computeAllCategories()
        return true
    }

    fun removeCustomCategory(name: String) {
        _customCategories.value = _customCategories.value - name
        saveCustomCategories(_customCategories.value)
        _allCategories.value = computeAllCategories()
    }

    private fun loadCustomCategories(): List<String> {
        return prefs.getString("custom_categories", "")?.split(",")?.filter { it.isNotBlank() } ?: emptyList()
    }

    private fun saveCustomCategories(categories: List<String>) {
        prefs.edit().putString("custom_categories", categories.joinToString(",")).apply()
    }

    private fun computeAllCategories(): List<String> {
        val builtIn = ExpenseRecognizer.getCategories()
        return builtIn + _customCategories.value.filter { it !in builtIn }
    }

    
    fun shiftRange(offset: Int) {
        val range = _selectedRange.value
        val cal = Calendar.getInstance()
        cal.timeInMillis = _rangeStart.value
        val days = when (range) {
            TimeRange.TODAY -> 1
            TimeRange.THIS_WEEK -> 7
            TimeRange.THIS_MONTH -> 30
            TimeRange.THIS_YEAR -> 365
            TimeRange.ALL -> return
        }
        cal.add(Calendar.DAY_OF_YEAR, days * offset)
        _rangeStart.value = cal.timeInMillis
        cal.add(Calendar.DAY_OF_YEAR, days)
        _rangeEnd.value = cal.timeInMillis
    }

    private fun getRangeStart(range: TimeRange): Long {
        val cal = Calendar.getInstance()
        when (range) {
            TimeRange.TODAY -> {
                cal.set(Calendar.HOUR_OF_DAY, 0); cal.set(Calendar.MINUTE, 0)
                cal.set(Calendar.SECOND, 0); cal.set(Calendar.MILLISECOND, 0)
            }
            TimeRange.THIS_WEEK -> {
                cal.set(Calendar.DAY_OF_WEEK, cal.firstDayOfWeek)
                cal.set(Calendar.HOUR_OF_DAY, 0); cal.set(Calendar.MINUTE, 0)
                cal.set(Calendar.SECOND, 0); cal.set(Calendar.MILLISECOND, 0)
            }
            TimeRange.THIS_MONTH -> {
                cal.set(Calendar.DAY_OF_MONTH, 1)
                cal.set(Calendar.HOUR_OF_DAY, 0); cal.set(Calendar.MINUTE, 0)
                cal.set(Calendar.SECOND, 0); cal.set(Calendar.MILLISECOND, 0)
            }
            TimeRange.THIS_YEAR -> {
                cal.set(Calendar.DAY_OF_YEAR, 1)
                cal.set(Calendar.HOUR_OF_DAY, 0); cal.set(Calendar.MINUTE, 0)
                cal.set(Calendar.SECOND, 0); cal.set(Calendar.MILLISECOND, 0)
            }
            TimeRange.ALL -> return 0L
        }
        return cal.timeInMillis
    }

    private fun getRangeEnd(range: TimeRange): Long {
        return if (range == TimeRange.ALL) System.currentTimeMillis() + 86400000L
        else System.currentTimeMillis() + 86400000L
    }
}

enum class TimeRange(val label: String) {
    TODAY("今天"), THIS_WEEK("本周"), THIS_MONTH("本月"), THIS_YEAR("今年"), ALL("全部")
}

data class RecognizedPreview(
    val name: String, val amount: Double, val category: String,
    val rawText: String, val date: Long = 0
)
