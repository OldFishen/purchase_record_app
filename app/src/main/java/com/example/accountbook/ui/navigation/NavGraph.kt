package com.example.accountbook.ui.navigation

sealed class Screen(val route: String, val title: String) {
    object Home : Screen("home", "首页")
    object AddExpense : Screen("add_expense", "记一笔")
    object ExpenseList : Screen("expense_list", "账单明细")
    object Analytics : Screen("analytics", "数据分析")
}
