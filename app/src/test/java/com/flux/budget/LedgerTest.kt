package com.flux.budget

import org.junit.Test
import org.junit.Assert.*
import java.time.YearMonth

class LedgerTest {
    val feb = YearMonth.of(2028,2)
    val rent = Entry(4,Kind.Bill,"Rent",400000,feb.minusMonths(1).atDay(31),"Home")
    @Test fun amounts() {
        assertEquals(25000L,amountOf("٢٥٬٠٠٠"))
        assertEquals(25000L,amountOf("25,000"))
        listOf("1,5","0","-8","2.1","1000000000000").forEach { assertNull(amountOf(it)) }
    }
    @Test fun dates() {
        assertEquals(29,rent.due(feb).dayOfMonth)
        assertEquals(28,rent.due(feb.plusYears(1)).dayOfMonth)
        assertEquals(31,rent.due(feb.plusMonths(1)).dayOfMonth)
        assertTrue(Summary(listOf(rent),feb.minusMonths(2),0).bills.isEmpty())
    }
    @Test fun posting() {
        val payment=rent.copy(id=5,kind=Kind.Expense,date=feb.atDay(1),bill=4)
        val pay=Entry(6,Kind.Income,"Salary",800000,feb.atDay(1),"Salary")
        val items=listOf(rent,payment,pay,payment.copy(id=7,date=feb.minusMonths(1).atDay(31)))
        val s=Summary(items,feb,500000)
        assertEquals(400000L,s.spent)
        assertEquals(800000L,s.income)
        assertEquals(0L,s.awaiting)
        assertEquals(400000L,Summary(items,feb.plusMonths(1),0).awaiting)
        assertEquals(listOf("Home" to 400000L),s.byCategory)
    }
}
