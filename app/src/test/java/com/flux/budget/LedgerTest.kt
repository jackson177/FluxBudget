package com.flux.budget
import org.junit.Assert.*
import org.junit.Test
import java.time.*

class LedgerTest {
    val jan=YearMonth.of(2028,1)
    val salary=Item(3,Type.Salary,"Pay",100000,jan.atEndOfMonth().toString(),"Salary")
    @Test fun rates(){
        assertEquals(25000L,convert("٢٥٬٠٠٠"))
        assertEquals(16375L,convert("12.50","1310",false))
        assertNull(convert("2.45"))
        assertNull(convert("0"))
        assertNull(convert("1,2"))
        assertEquals("6.25",calculate("12.5","2","÷",false))
        assertNull(calculate("2","0","÷",true))
    }
    @Test fun paydays(){
        val today=jan.plusMonths(2).atDay(30)
        val b=Book(items=listOf(salary)).accruals(today)
        assertEquals(3,b.items.size)
        assertEquals("2028-02-29",b.items.last().date)
        assertEquals(b,b.accruals(today))
        assertEquals(200000L,b.balance(Wallet(),today))
    }
    @Test fun caps(){
        val rule=salary.copy(type=Type.Installment,count=2)
        assertFalse(rule.active(jan.plusMonths(2)))
        val payment=rule.payment(jan,jan.atEndOfMonth())
        val b=Book(items=listOf(rule),limits=mapOf(jan.toString() to 700000L)).put(payment).put(payment.copy(id=88))
        val s=Summary(b,jan)
        assertEquals(0L,s.pending)
        assertEquals(100000L,s.spent)
        assertEquals(30000L,s.allowance(jan.atDay(12)))
    }
    @Test fun backup(){
        val b=Book(items=listOf(salary.copy(title="=bad,formula")))
        assertEquals(b,restore(b.backup()))
        assertThrows(Exception::class.java){restore("{}")}
        assertThrows(Exception::class.java){restore(b.copy(wallets=emptyList()).backup())}
        assertTrue(b.accruals(jan.atEndOfMonth()).csv().contains("'=bad,formula"))
    }
}
