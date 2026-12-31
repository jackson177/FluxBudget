package com.flux.budget

import java.time.LocalDate
import java.time.YearMonth
import java.util.Locale

enum class Kind { Expense, Income, Bill }
data class Entry(val id:Long=0, val kind:Kind, val name:String, val amount:Long,
                 val date:LocalDate, val category:String, val bill:Long?=null)

fun amountOf(input:String):Long? {
    val digits = input.trim().map { it.digitToIntOrNull()?.toString() ?: it.toString() }.joinToString("").replace('٬', ',')
    if (!Regex("""(?:[0-9]+|[0-9]{1,3}(?:,[0-9]{3})+)""").matches(digits)) return null
    return digits.replace(",","").toLongOrNull()?.takeIf { it in 1..999_999_999_999L }
}
fun Long.fmt() = String.format(Locale.US, "%,d", this)
fun Entry.due(month:YearMonth) = month.atDay(minOf(date.dayOfMonth, month.lengthOfMonth()))

class Summary(all:List<Entry>, val month:YearMonth, val limit:Long) {
    val rows = all.filter { it.kind != Kind.Bill && YearMonth.from(it.date)==month }
        .sortedWith(compareByDescending<Entry>{it.date}.thenByDescending{it.id})
    val spent = rows.filter { it.kind==Kind.Expense }.sumOf { it.amount }
    val income = rows.filter { it.kind==Kind.Income }.sumOf { it.amount }
    val bills = all.filter { it.kind==Kind.Bill && YearMonth.from(it.date)<=month }.sortedBy { it.due(month) }
    val paid = rows.mapNotNull { it.bill }.toSet()
    val awaiting = bills.filterNot { it.id in paid }.sumOf { it.amount }
    val byCategory = rows.filter { it.kind==Kind.Expense }.groupBy { it.category }
        .mapValues { (_, entries) -> entries.sumOf { it.amount } }.toList().sortedByDescending { it.second }
}
