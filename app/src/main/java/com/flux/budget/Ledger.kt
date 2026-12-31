package com.flux.budget

import java.time.*
import java.util.Locale
import java.math.BigDecimal
import java.math.RoundingMode
import kotlinx.serialization.*
import kotlinx.serialization.json.Json

const val MAX = 999_999_999_999L
enum class Type { Expense, Income, Bill, Subscription, Installment, Salary, Goal, Owed, Lent, Transfer, Saved, SavingsWithdrawal, Repaid, Collected }
val recurring=setOf(Type.Bill,Type.Subscription,Type.Installment,Type.Salary)
val trackers=setOf(Type.Goal,Type.Owed,Type.Lent)
val transactions=setOf(Type.Expense,Type.Income)
val planMovements=setOf(Type.Saved,Type.SavingsWithdrawal,Type.Repaid,Type.Collected)
val movements=planMovements+Type.Transfer
val activityTypes=transactions+movements
fun Type.planType()=when(this) {
    Type.Saved,Type.SavingsWithdrawal->Type.Goal
    Type.Repaid->Type.Owed
    Type.Collected->Type.Lent
    else->null
}
fun Type.inflow()=this in setOf(Type.Income,Type.SavingsWithdrawal,Type.Collected)

@Serializable data class Wallet(val id:Long=1,val name:String="Cash",val code:String="IQD",
    val rate:String="1",val opening:Long=0,val color:Int=0,val pattern:Int=0)
@Serializable data class Category(val name:String,val icon:Int,val color:Int)
@Serializable data class Item(
    val id:Long, val type:Type, val title:String, val amount:Long, val date:String,
    val category:String, val wallet:Long=1, val parent:Long=0, val count:Int=1,
    val progress:Long=0, val original:String="",val currency:String="IQD",
    val stopped:String="",val rate:String="1",val destination:Long=0,val tracker:Long=0
) {
    fun day()=LocalDate.parse(date)
    fun due(m:YearMonth)=m.atDay(minOf(day().dayOfMonth,m.lengthOfMonth()))
    fun active(m:YearMonth):Boolean {
        val first=YearMonth.from(day())
        return m>=first && (stopped.isBlank() || m<YearMonth.parse(stopped)) &&
            (type!=Type.Installment || m<first.plusMonths(count.toLong()))
    }
    fun payment(m:YearMonth,today:LocalDate)=copy(id=newId(),parent=id,type=if(type==Type.Salary)Type.Income else Type.Expense,
        date=(if(YearMonth.from(today)==m && type!=Type.Salary)today else due(m)).toString(),stopped="")
}
fun newId()=java.util.UUID.randomUUID().mostSignificantBits.and(Long.MAX_VALUE).coerceAtLeast(2)
fun Long.fmt()=String.format(Locale.US,"%,d",this)
fun digits(text:String)=text.trim().map { it.digitToIntOrNull()?.toString()?:it.toString() }.joinToString("")
    .replace('٬',',').replace('٫','.')
fun number(s:String):BigDecimal? {
    val value=digits(s)
    if(value.length>22 || !Regex("""(?:[0-9]+|[0-9]{1,3}(?:,[0-9]{3})+)(?:\.[0-9]{1,6})?""").matches(value)) return null
    return value.replace(",","").toBigDecimalOrNull()
}
fun convert(input:String,rate:String="1",iqd:Boolean=true):Long? {
    val value=number(input)?:return null
    if(value.stripTrailingZeros().scale()>(if(iqd)0 else 2))return null
    val r=number(rate)?:return null
    return runCatching { (value*r).setScale(0,RoundingMode.HALF_UP).longValueExact() }.getOrNull()?.takeIf{it in 1..MAX}
}
fun calculate(a:String,b:String,op:String,iqd:Boolean):String? {
    val x=number(a)?:return null
    val y=number(b)?:return null
    val z=when(op){
        "+" -> x+y
        "−" -> x-y
        "×" -> x*y
        else -> if(y.signum()==0)return null else x.divide(y,8,RoundingMode.HALF_UP)
    }
    return z.setScale(if(iqd)0 else 2,RoundingMode.HALF_UP).takeIf{it.signum()>0}?.stripTrailingZeros()?.toPlainString()
}

@Serializable data class Book(
    val format:Int=3,val wallets:List<Wallet> = listOf(Wallet()),val custom:List<Category> = emptyList(),
    val items:List<Item> = emptyList(),val limits:Map<String,Long> = emptyMap()
) {
    fun validate():Book {
        require(format==3 && wallets.size in 1..100 && items.size<=100000 && custom.size<=500)
        val ids=wallets.map{ it.id }.toSet()
        require(ids.size==wallets.size && 1L in ids)
        wallets.forEach {
            require(it.id>0 && it.name.length in 1..60 && it.color in 0..5 && it.pattern in 0..2 &&
                it.code in listOf("IQD","USD","EUR") && (number(it.rate)?.signum()==1) &&
                (it.code!="IQD" || it.rate=="1") && it.opening in 0..MAX)
        }
        require(custom.distinctBy { it.name }.size==custom.size)
        custom.forEach {require(it.name.length in 1..40 && it.icon in 0..7 && it.color in 0..5)}
        require(items.distinctBy{it.id}.size==items.size)
        items.forEach {
            require(it.id>0 && it.wallet in ids && it.day().year in 1..9999 && it.amount in 1..MAX &&
                it.progress in 0..it.amount && it.count in 1..600 && it.title.length in 1..100 &&
                it.category.length in 1..60 && it.original.length<=24 && it.currency in listOf("IQD","USD","EUR"))
            if(it.stopped.isNotEmpty())YearMonth.parse(it.stopped)
            if(it.type==Type.Transfer)require(it.destination in ids && it.destination!=it.wallet && it.tracker==0L)
            else require(it.destination==0L)
            if(it.type in planMovements)require(it.tracker!=0L)
            else require(it.tracker==0L)
            if(it.type in movements)require(it.parent==0L)
        }
        val plans=items.filter{it.type in trackers}.associateBy{it.id}
        val linked=items.filter{it.type in planMovements}.groupBy{it.tracker}
        linked.forEach{(id,entries)->
            val plan=requireNotNull(plans[id])
            require(entries.all{it.type.planType()==plan.type})
            require(plan.progress+entries.sumOf{it.planDelta()} in 0..plan.amount)
        }
        val payments=items.filter{it.parent!=0L}.map{it.parent to YearMonth.from(it.day())}
        require(payments.size==payments.toSet().size)
        limits.forEach{(k,v)-> YearMonth.parse(k.substringBefore('|'));require(v in 1..MAX)}
        return this
    }

    fun put(item:Item):Book {
        if(item.parent!=0L && items.any{it.id!=item.id && it.parent==item.parent && it.date.take(7)==item.date.take(7)})return this
        return copy(items=items.filterNot{it.id==item.id}+item)
    }

    // Materialize missing paydays on open or background sync. Never rewrite past amounts.
    fun accruals(today:LocalDate):Book {
        val posted=items.filter{it.parent!=0L}.map{it.parent to YearMonth.from(it.day())}.toHashSet()
        val additions=mutableListOf<Item>()
        for(rule in items.filter{it.type==Type.Salary}) {
            var m=YearMonth.from(rule.day())
            while(rule.active(m) && rule.due(m)<=today){
                if(posted.add(rule.id to m)) additions.add(rule.payment(m,today))
                require(additions.size+items.size<=100000)
                m=m.plusMonths(1)
            }
        }
        return if(additions.isEmpty())this else copy(items=items+additions)
    }

    fun planProgress(plan:Item,excluding:Long=0)=plan.progress+items.filter{
        it.tracker==plan.id && it.id!=excluding && it.type in planMovements
    }.sumOf{it.planDelta()}

    fun balance(wallet:Wallet,until:LocalDate)=wallet.opening+items.asSequence().filter{
        it.type in activityTypes && it.day()<=until
    }.sumOf{
        when {
            it.type==Type.Transfer && it.destination==wallet.id->it.amount
            it.wallet!=wallet.id->0L
            it.type.inflow()->it.amount
            else->-it.amount
        }
    }

    // Forecast is conservative: no expected income is spent before it reaches the ledger.
    // Consider current-month overdue bills, then scheduled obligations before the next payday.
    fun forecast(today:LocalDate):CashForecast {
        val current=YearMonth.from(today)
        val horizonMonths=listOf(current,current.plusMonths(1))
        val paydays=items.filter{it.type==Type.Salary}.flatMap{rule->
            horizonMonths.filter{rule.active(it)}.map{rule.due(it)}.filter{day->
                day>today && items.none{it.parent==rule.id && YearMonth.from(it.day())==YearMonth.from(day) && it.day()<=today}
            }
        }
        val payday=paydays.minOrNull()
        val until=payday?.minusDays(1)?:current.atEndOfMonth()
        val months=horizonMonths.filter{it<=YearMonth.from(until)}
        val paid=items.filter{it.parent!=0L}.associateBy{it.parent to YearMonth.from(it.day())}
        val rules=items.filter{it.type in recurring && it.type!=Type.Salary}
        fun scheduled(month:YearMonth,through:LocalDate):Long=rules.filter{rule->
            rule.active(month) && rule.due(month)<=through &&
                (paid[rule.id to month]?.day()?.let{it>through}?:true)
        }.sumOf{it.amount}
        val pending=months.sumOf{scheduled(it,minOf(it.atEndOfMonth(),until))}
        val posted=items.filter{it.type==Type.Expense && it.day()>today && it.day()<=until}.sumOf{it.amount}
        val cash=wallets.sumOf{balance(it,today)}
        val days=java.time.temporal.ChronoUnit.DAYS.between(today,until)+1
        val available=(cash-pending-posted).coerceAtLeast(0)
        val cashDaily=available/days
        val budgetDaily=months.mapNotNull{m->
            limits[m.toString()]?.let{limit->
                val spending=items.filter{it.type==Type.Expense && YearMonth.from(it.day())==m}.sumOf{it.amount}
                val reserved=scheduled(m,m.atEndOfMonth())
                val start=maxOf(today,m.atDay(1))
                val end=minOf(until,m.atEndOfMonth())
                val count=java.time.temporal.ChronoUnit.DAYS.between(start,end)+1
                (limit-spending-reserved).coerceAtLeast(0)/count
            }
        }.minOrNull()
        val daily=minOf(cashDaily,budgetDaily?:cashDaily)
        return CashForecast(payday,until,days,cash,pending,posted,daily,daily*days)
    }
}
fun Item.planDelta()=if(type==Type.SavingsWithdrawal)-amount else amount
data class CashForecast(val payday:LocalDate?,val until:LocalDate,val days:Long,val cash:Long,
    val pending:Long,val futureExpenses:Long,val daily:Long,val safeTotal:Long)

class Summary(val book:Book,val month:YearMonth) {
    val limit=book.limits[month.toString()]?:0L
    val rows=book.items.asReversed().filter{it.type in activityTypes && YearMonth.from(it.day())==month}.sortedByDescending{it.date}
    val byCategory=rows.filter{it.type==Type.Expense}.groupBy{it.category}.mapValues{(_,v)->v.sumOf{it.amount}}
    val spent=byCategory.values.sum()
    val income=rows.filter{it.type==Type.Income}.sumOf{it.amount}
    val plans=book.items.filter{it.type in recurring && it.active(month)}.sortedBy{it.due(month)}
    fun paid(item:Item)=rows.firstOrNull{it.parent==item.id}
    val pending=plans.filter{it.type!=Type.Salary && paid(it)==null}.sumOf{it.amount}
    fun allowance(today:LocalDate):Long {
        val days=when{month<YearMonth.from(today)->return 0L; month==YearMonth.from(today)->month.lengthOfMonth()-today.dayOfMonth+1;else->month.lengthOfMonth()}
        return (limit-spent).coerceAtLeast(0L)/days
    }
}
private val codec=Json { encodeDefaults=true }
fun Book.backup()=codec.encodeToString(this)
fun restore(text:String):Book {
    require(text.length<=32_000_000)
    val keys=codec.parseToJsonElement(text) as? kotlinx.serialization.json.JsonObject ?: error("format")
    require(keys.keys.containsAll(listOf("format","wallets","items","custom","limits")))
    val old=codec.decodeFromString<Book>(text)
    require(old.format==2 || old.format==3)
    if(old.format==2)require(old.items.none{it.type in movements || it.destination!=0L || it.tracker!=0L})
    return old.copy(format=3).validate()
}
fun Book.csv():String {
    fun quote(s:String):String {
        val safe=if(s.trimStart().firstOrNull() in listOf('=','+','-','@')) "'"+s else s
        return "\""+safe.replace("\"","\"\"")+"\""
    }
    val walletNames=wallets.associate{it.id to it.name}
    val planNames=items.filter{it.type in trackers}.associate{it.id to it.title}
    return buildString {
        appendLine("Date,Type,Title,Category,Wallet,Amount IQD,Original,Currency,Destination wallet,Linked plan")
        for(i in items.filter{it.type in activityTypes}.sortedBy{it.date}){
            appendLine(listOf(i.date,i.type.name,i.title,i.category,walletNames.getValue(i.wallet),i.amount.toString(),i.original,i.currency,walletNames[i.destination].orEmpty(),planNames[i.tracker].orEmpty()).joinToString(","){quote(it)})
        }
    }
}
