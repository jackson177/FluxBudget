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
    @Test fun transfersAreOneAtomicMovementAndNotOrdinaryIncomeOrExpense(){
        val cash=Wallet(opening=100000)
        val bank=Wallet(id=2,name="Bank",code="USD",rate="1500",opening=30000)
        val day=jan.atDay(5)
        val movement=Item(90,Type.Transfer,"Transfer",30000,day.toString(),"Transfer",wallet=1,destination=2)
        val before=Book(wallets=listOf(cash,bank))
        val b=before.put(movement).validate()
        assertEquals(70000L,b.balance(cash,day))
        assertEquals(60000L,b.balance(bank,day))
        assertEquals(100000L,b.balance(cash,day.minusDays(1)))
        assertEquals(130000L,b.wallets.sumOf{b.balance(it,day)})
        assertEquals(0L,Summary(b,jan).spent)
        assertEquals(0L,Summary(b,jan).income)
        assertEquals(listOf(movement),Summary(b,jan).rows)
        assertEquals(b,restore(b.backup()))
        assertTrue(b.csv().contains("Bank"))
        assertThrows(Exception::class.java){before.put(movement.copy(destination=1)).validate()}
        assertThrows(Exception::class.java){b.copy(wallets=listOf(cash)).validate()}
        assertEquals(80000L,b.put(movement.copy(amount=20000)).validate().balance(cash,day))
    }
    @Test fun linkedPlansPreserveManualStartingProgressAndAllowMultiplePayments(){
        val d=jan.atDay(5)
        val cash=Wallet(opening=200000)
        val goal=Item(10,Type.Goal,"Trip",50000,d.toString(),"Other",progress=10000)
        val debt=Item(11,Type.Owed,"Debt",40000,d.toString(),"Other",progress=2000)
        val lent=Item(12,Type.Lent,"Receivable",30000,d.toString(),"Other")
        fun move(id:Long,type:Type,plan:Item,amount:Long)=Item(id,type,plan.title,amount,d.toString(),type.name,tracker=plan.id)
        val base=Book(wallets=listOf(cash),items=listOf(goal,debt,lent))
        val saved=move(20,Type.Saved,goal,15000)
        val again=move(21,Type.Saved,goal,5000)
        val withdraw=move(22,Type.SavingsWithdrawal,goal,3000)
        val repayment=move(23,Type.Repaid,debt,10000)
        val collection=move(24,Type.Collected,lent,4000)
        val b=listOf(saved,again,withdraw,repayment,collection).fold(base){book,item->book.put(item)}.validate()
        assertEquals(27000L,b.planProgress(goal))
        assertEquals(12000L,b.planProgress(debt))
        assertEquals(4000L,b.planProgress(lent))
        assertEquals(177000L,b.balance(cash,d))
        assertEquals(0L,Summary(b,jan).spent)
        assertEquals(0L,Summary(b,jan).income)
        assertEquals(b,restore(b.backup()))
        assertEquals(22000L,b.copy(items=b.items.filterNot{it.id==again.id}).validate().planProgress(goal))
        assertThrows(Exception::class.java){b.put(saved.copy(amount=60000)).validate()}
        assertThrows(Exception::class.java){b.copy(items=b.items.filterNot{it.id==goal.id}).validate()}
        assertThrows(Exception::class.java){b.put(repayment.copy(tracker=goal.id)).validate()}
    }
    @Test fun forecastReservesCurrentUnpaidBillsAndFutureExpensesWithoutDoubleCounting(){
        val today=jan.atDay(25)
        val cash=Wallet(opening=100000)
        val overdue=Item(80,Type.Bill,"Internet",10000,jan.atDay(10).toString(),"Bills")
        val upcoming=Item(81,Type.Installment,"Laptop",12000,jan.atDay(26).toString(),"Bills",count=2)
        val posted=upcoming.payment(jan,jan.atDay(26))
        val b=Book(wallets=listOf(cash),items=listOf(salary.copy(date=jan.atDay(31).toString()),overdue,upcoming,posted),
            limits=mapOf(jan.toString() to 60000L))
        val f=b.forecast(today)
        assertEquals(jan.atDay(31),f.payday)
        assertEquals(jan.atDay(30),f.until)
        assertEquals(6L,f.days)
        assertEquals(100000L,f.cash)
        assertEquals(10000L,f.pending)
        assertEquals(12000L,f.futureExpenses)
        assertEquals(6333L,f.daily)
        assertEquals(37998L,f.safeTotal)
        assertEquals(jan.atEndOfMonth(),Book(wallets=listOf(cash)).forecast(today).until)
    }
    @Test fun readsOldFormatWithExistingTrackerProgressIntact(){
        val old="""{"format":2,"wallets":[{"id":1}],"custom":[],"items":[{"id":5,"type":"Goal","title":"Goal","amount":20000,"date":"2028-01-01","category":"Other","progress":6000}],"limits":{}}"""
        val b=restore(old)
        assertEquals(3,b.format)
        assertEquals(6000L,b.planProgress(b.items.single()))
        assertEquals(b,restore(b.backup()))
    }
}
