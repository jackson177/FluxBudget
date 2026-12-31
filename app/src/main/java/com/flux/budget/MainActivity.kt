package com.flux.budget

import android.app.DatePickerDialog
import android.os.Build
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.animation.core.*
import androidx.compose.foundation.*
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.*
import androidx.compose.foundation.shape.*
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material.icons.outlined.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.*
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.*
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.*
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.*
import androidx.core.view.WindowCompat
import androidx.lifecycle.viewmodel.compose.viewModel
import java.time.*
import java.time.format.DateTimeFormatter
import java.util.Locale
import kotlin.math.abs

class MainActivity:ComponentActivity() {
    override fun onCreate(state:Bundle?) {
        super.onCreate(state)
        enableEdgeToEdge()
        setContent {
            val vm:BudgetModel=viewModel()
            val dark=if(vm.theme==0) isSystemInDarkTheme() else vm.theme>=2
            val scheme=when {
                vm.dynamic && Build.VERSION.SDK_INT>=31 -> if(dark) dynamicDarkColorScheme(this) else dynamicLightColorScheme(this)
                dark -> darkColorScheme(primary=Color(0xFF9CE6C5),onPrimary=Color(0xFF003828),
                    primaryContainer=Color(0xFF174D3E),onPrimaryContainer=Color(0xFFC3FBE1),
                    secondaryContainer=Color(0xFF364D46),onSecondaryContainer=Color(0xFFD5F2E7),
                    surface=Color(0xFF101513),surfaceContainer=Color(0xFF202724),surfaceContainerHigh=Color(0xFF2B3430),
                    onSurface=Color(0xFFECF3EE),onSurfaceVariant=Color(0xFFBBCAC1))
                else -> lightColorScheme(primary=Color(0xFF106349),onPrimary=Color.White,
                    primaryContainer=Color(0xFFB5F4D8),onPrimaryContainer=Color(0xFF073828),
                    secondaryContainer=Color(0xFFD2E9DF),onSecondaryContainer=Color(0xFF163D32),
                    surface=Color(0xFFF5FAF6),surfaceContainer=Color(0xFFE7EFEB),surfaceContainerHigh=Color(0xFFDCE8E1),
                    onSurface=Color(0xFF14251E),onSurfaceVariant=Color(0xFF44564F))
            }
            SideEffect {
                WindowCompat.getInsetsController(window,window.decorView).apply {
                    isAppearanceLightStatusBars=!dark
                    isAppearanceLightNavigationBars=!dark
                }
            }
            MaterialTheme(colorScheme=if(vm.theme==3) scheme.copy(surface=Color.Black) else scheme) { Budget(vm) }
        }
    }
}

private val c @Composable get()=MaterialTheme.colorScheme
private val categories=linkedMapOf("Food" to Icons.Filled.Restaurant,"Transport" to Icons.Filled.DirectionsCar,
    "Home" to Icons.Filled.Home,"Shopping" to Icons.Filled.ShoppingBag,"Health" to Icons.Filled.Favorite,
    "Fun" to Icons.Filled.SportsEsports,"Bills" to Icons.Filled.ReceiptLong,"Other" to Icons.Filled.MoreHoriz)
private val incomes=linkedMapOf("Salary" to Icons.Filled.Work,"Gift" to Icons.Filled.CardGiftcard,"Other" to Icons.Filled.MoreHoriz)
private val pages=listOf("Home","Activity","Bills","Insights")
private val normal=listOf(Icons.Outlined.Home,Icons.Outlined.ReceiptLong,Icons.Outlined.Event,Icons.Outlined.PieChart)
private val active=listOf(Icons.Filled.Home,Icons.Filled.ReceiptLong,Icons.Filled.Event,Icons.Filled.PieChart)
private fun LocalDate.pretty()=format(DateTimeFormatter.ofPattern("EEE, MMM d, yyyy",Locale.US))
private fun YearMonth.pretty()=format(DateTimeFormatter.ofPattern("MMMM yyyy",Locale.US))
private fun segment(i:Int,n:Int):RoundedCornerShape {
    val top=if(i==0) 26.dp else 5.dp
    val bottom=if(i==n-1) 26.dp else 5.dp
    return RoundedCornerShape(top,top,bottom,bottom)
}

@Composable private fun Title(s:String) {
    Text(s,Modifier.padding(start=8.dp,top=16.dp,bottom=6.dp),fontSize=21.sp,fontWeight=FontWeight.ExtraBold)
}
@Composable private fun Hint(s:String)=Text(s,color=c.onSurfaceVariant,fontSize=14.sp)
@Composable private fun Money(n:Long,large:Boolean=false,color:Color=LocalContentColor.current) {
    val v=n.fmt()
    Text(v,fontWeight=FontWeight.ExtraBold,fontSize=if(!large) 17.sp else when {
        v.length<9->35.sp; v.length<12->28.sp; else->21.sp
    },color=color,letterSpacing=(-.4).sp)
}
@Composable private fun Choices(options:List<String>,selected:Int,choose:(Int)->Unit) {
    val haptic=LocalHapticFeedback.current
    Row(Modifier.fillMaxWidth().clip(CircleShape).background(c.surfaceContainerHigh).padding(4.dp)) {
        options.forEachIndexed { i,label ->
            Box(Modifier.weight(1f).clip(CircleShape).background(if(i==selected)c.primary else Color.Transparent)
                .clickable { if(i!=selected){haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove);choose(i)} }
                .heightIn(min=42.dp),contentAlignment=Alignment.Center) {
                Text(label,fontWeight=FontWeight.Bold,fontSize=14.sp,color=if(i==selected)c.onPrimary else c.onSurface)
            }
        }
    }
}
@Composable private fun Navigation(tab:Int,select:(Int)->Unit) {
    val haptic=LocalHapticFeedback.current
    Row(Modifier.fillMaxWidth().background(c.surfaceContainer).navigationBarsPadding().height(80.dp)) {
        pages.forEachIndexed { i,page ->
            val chosen=tab==i
            val width by animateFloatAsState(if(chosen)1f else 0f,tween(if(chosen)250 else 0),label="Pill")
            Column(Modifier.weight(1f).fillMaxHeight().clickable {
                if(!chosen){haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove);select(i)}
            },horizontalAlignment=Alignment.CenterHorizontally,verticalArrangement=Arrangement.Center) {
                Box(Modifier.size(56.dp,32.dp),contentAlignment=Alignment.Center) {
                    Box(Modifier.fillMaxWidth(width).height(32.dp).background(c.secondaryContainer,CircleShape))
                    Icon(if(chosen)active[i] else normal[i],null,tint=if(chosen)c.onSecondaryContainer else c.onSurfaceVariant)
                }
                Spacer(Modifier.height(4.dp))
                Text(page,fontSize=13.sp,fontWeight=if(chosen)FontWeight.ExtraBold else FontWeight.Medium)
            }
        }
    }
}

@Composable private fun Budget(vm:BudgetModel) {
    var tab by rememberSaveable { mutableIntStateOf(0) }
    var period by rememberSaveable { mutableStateOf(YearMonth.now().toString()) }
    val month=YearMonth.parse(period)
    val s=remember(vm.entries,month,vm.limits){Summary(vm.entries,month,vm.limits[month]?:0L)}
    var modal by rememberSaveable { mutableStateOf("") }
    var editId by rememberSaveable { mutableLongStateOf(0L) }
    var query by rememberSaveable { mutableStateOf("") }
    var filter by rememberSaveable { mutableIntStateOf(0) }
    val list=rememberLazyListState()
    LaunchedEffect(tab,period){list.scrollToItem(0)}
    BackHandler(tab!=0 && modal.isEmpty()){tab=0}
    fun edit(entry:Entry?=null) {editId=entry?.id?:0L;modal="entry"}
    Scaffold(containerColor=c.surface,contentColor=c.onSurface,bottomBar={Navigation(tab){tab=it}},
        floatingActionButton={
            if(tab!=3 && vm.loaded) ExtendedFloatingActionButton(onClick={edit()},containerColor=c.primary,
                contentColor=c.onPrimary,icon={Icon(Icons.Filled.Add,if(tab==2)"New bill" else "Add entry")},text={Text(if(tab==2)"New bill" else "Add entry",fontWeight=FontWeight.Bold)})
        }) { pad ->
        Column(Modifier.padding(pad).fillMaxSize().padding(horizontal=14.dp)) {
            Row(Modifier.fillMaxWidth().height(70.dp),verticalAlignment=Alignment.CenterVertically) {
                Image(painterResource(R.drawable.budget),null,Modifier.size(38.dp))
                Text("flux budget",Modifier.weight(1f).padding(start=10.dp),fontWeight=FontWeight.Black,
                    fontSize=28.sp,letterSpacing=(-1).sp,maxLines=1,overflow=TextOverflow.Ellipsis)
                FilledTonalIconButton({modal="settings"}){Icon(Icons.Filled.Settings,"Settings")}
            }
            Row(Modifier.fillMaxWidth().padding(bottom=10.dp).background(c.surfaceContainer,CircleShape),
                verticalAlignment=Alignment.CenterVertically) {
                IconButton({period=month.minusMonths(1).toString()}){Icon(Icons.Filled.ChevronLeft,"Previous month")}
                Box(Modifier.weight(1f).clickable {period=YearMonth.now().toString()}.padding(vertical=10.dp),
                    contentAlignment=Alignment.Center){Text(month.pretty(),fontWeight=FontWeight.Bold)}
                IconButton({period=month.plusMonths(1).toString()}){Icon(Icons.Filled.ChevronRight,"Next month")}
            }
            if(!vm.loaded) LinearProgressIndicator(Modifier.fillMaxWidth())
            else LazyColumn(Modifier.fillMaxSize(),state=list,contentPadding=PaddingValues(bottom=104.dp),
                verticalArrangement=Arrangement.spacedBy(3.dp)) {
                when(tab) {
                    0 -> {
                        item { Overview(s){modal="limit"} }
                        if(s.awaiting>0) item {
                            TextButton({tab=2}){Text("Unpaid bills  ·  "+s.awaiting.fmt()+" IQD   ›")}
                        }
                        item { Row(verticalAlignment=Alignment.CenterVertically) {
                            Title("Recent activity")
                            Spacer(Modifier.weight(1f))
                            TextButton({query="";filter=0;tab=1}){Text("See all")}
                        } }
                        transactions(s.rows.take(5)){edit(it)}
                    }
                    1 -> {
                        item {
                            OutlinedTextField(query,{query=it},Modifier.fillMaxWidth(),placeholder={Text("Search entries")},
                                singleLine=true,shape=CircleShape,leadingIcon={Icon(Icons.Filled.Search,null)})
                            Spacer(Modifier.height(10.dp))
                            Choices(listOf("All","Expenses","Income"),filter){filter=it}
                            Spacer(Modifier.height(12.dp))
                        }
                        transactions(s.rows.filter {
                            (filter==0 || it.kind==Kind.entries[filter-1]) &&
                                (it.name+" "+it.category).contains(query.trim(),true)
                        }){edit(it)}
                    }
                    2 -> {
                        item {
                            Title("Monthly bills")
                            Text(s.awaiting.fmt()+" IQD unpaid",Modifier.padding(start=8.dp,bottom=14.dp),color=c.primary)
                        }
                        if(s.bills.isEmpty()) item { Empty("Add a monthly bill to track its due date. Mark it paid to record an expense.") }
                        itemsIndexed(s.bills,key={_,e->e.id}) { i,e ->
                            val paid=e.id in s.paid
                            Surface({edit(e)},shape=segment(i,s.bills.size),color=c.surfaceContainer) {
                                Row(Modifier.fillMaxWidth().padding(15.dp),verticalAlignment=Alignment.CenterVertically) {
                                    Column(Modifier.weight(1f)){
                                        Text(e.name,fontWeight=FontWeight.Bold)
                                        Hint("Due "+e.due(month).pretty())
                                        Text(e.amount.fmt()+" IQD",fontWeight=FontWeight.Bold)
                                    }
                                    if(paid) TextButton({edit(s.rows.first{it.bill==e.id})}){Text("Paid ✓")}
                                    else FilledTonalButton({
                                        val date=if(month==YearMonth.now()) LocalDate.now() else e.due(month)
                                        vm.save(e.copy(id=0,kind=Kind.Expense,date=date,bill=e.id))
                                    }){Text("Mark paid")}
                                }
                            }
                        }
                    }
                    else -> {
                        item { Overview(s){modal="limit"};Title("Spending by category") }
                        if(s.spent==0L) item { Empty("Your breakdown will appear after your first expense.") }
                        itemsIndexed(s.byCategory){i,pair->
                            val share=pair.second.toFloat()/s.spent
                            Column(Modifier.fillMaxWidth().background(c.surfaceContainer,segment(i,s.byCategory.size)).padding(18.dp)) {
                                Row { Text(pair.first,Modifier.weight(1f),fontWeight=FontWeight.Bold);Text(pair.second.fmt()+" IQD") }
                                Spacer(Modifier.height(10.dp))
                                LinearProgressIndicator(progress={share},modifier=Modifier.fillMaxWidth().height(10.dp).clip(CircleShape))
                            }
                        }
                    }
                }
            }
        }
    }
    if(vm.error) AlertDialog(onDismissRequest={vm.error=false},title={Text("Couldn’t access records")},
        text={Text("Check device storage and reload your entries.")},confirmButton={TextButton(vm::retry){Text("Reload")}})
    if(modal.isNotEmpty() && vm.loaded) {
        val existing=vm.entries.firstOrNull{it.id==editId}
        Editor(vm,modal,existing,month,if(existing!=null) existing.kind==Kind.Bill else tab==2,{modal=""},{period=it.toString()})
    }
}

@Composable private fun Overview(s:Summary,edit:()->Unit) {
    val hasLimit=s.limit>0
    val amount=if(hasLimit)s.limit-s.spent else s.income-s.spent
    val fraction=if(hasLimit) (s.spent.toFloat()/s.limit).coerceIn(0f,1f) else 0f
    val progress by animateFloatAsState(fraction,tween(450),label="Spent")
    val arc=if(amount<0)c.error else c.primary
    val track=c.onPrimaryContainer.copy(alpha=.12f)
    Surface(onClick=edit,color=c.primaryContainer,contentColor=c.onPrimaryContainer,
        shape=RoundedCornerShape(32.dp,32.dp,6.dp,6.dp)) {
        Row(Modifier.fillMaxWidth().padding(20.dp),verticalAlignment=Alignment.CenterVertically) {
            Column(Modifier.weight(1f)) {
                Text(when { !hasLimit -> "Net balance · IQD";amount<0 -> "Over budget · IQD";else -> "Left to spend · IQD" },
                    fontWeight=FontWeight.SemiBold)
                Spacer(Modifier.height(6.dp))
                Money(if(hasLimit)abs(amount) else amount,true)
                Spacer(Modifier.height(10.dp))
                Text(if(hasLimit)"Limit  "+s.limit.fmt()+"  ›" else "Set monthly budget  ›",fontSize=14.sp,fontWeight=FontWeight.Bold)
            }
            Box(Modifier.size(84.dp),contentAlignment=Alignment.Center) {
                Canvas(Modifier.fillMaxSize().padding(5.dp)){
                    val stroke=Stroke(10.dp.toPx(),cap=StrokeCap.Round)
                    drawCircle(track,style=stroke)
                    if(progress>0) drawArc(arc,-90f,360f*progress,false,style=stroke)
                }
                if(hasLimit) Text(if(s.spent.toDouble()/s.limit>9.99)"999%+" else
                    ((s.spent*100.0/s.limit).toInt().toString()+"%"),fontWeight=FontWeight.Black)
                else Icon(Icons.Filled.AccountBalanceWallet,null,Modifier.size(34.dp))
            }
        }
    }
    Spacer(Modifier.height(3.dp))
    Row(horizontalArrangement=Arrangement.spacedBy(3.dp)) {
        listOf("Income" to s.income,"Spent" to s.spent).forEachIndexed { i,(label,n)->
            val end=if(i==0)6.dp else 26.dp
            Column(Modifier.weight(1f).background(c.surfaceContainer,RoundedCornerShape(6.dp,6.dp,end,if(i==0)26.dp else 6.dp)).padding(16.dp)){
                Text(if(i==0)"↙  $label" else "↗  $label",color=if(i==0)c.primary else c.onSurfaceVariant,fontWeight=FontWeight.Bold)
                Spacer(Modifier.height(5.dp))
                Money(n)
            }
        }
    }
}

@Composable private fun Empty(message:String) {
    Column(Modifier.fillMaxWidth().background(c.surfaceContainer, RoundedCornerShape(26.dp)).padding(22.dp)) {
        Icon(Icons.Outlined.AccountBalanceWallet,null,tint=c.primary)
        Spacer(Modifier.height(12.dp))
        Hint(message)
    }
}

private fun LazyListScope.transactions(rows:List<Entry>,edit:(Entry)->Unit) {
    if(rows.isEmpty()) item { Empty("No entries here yet. Use Add entry to record income or an expense.") }
    itemsIndexed(rows,key={_,e->e.id}){i,e->
        val incoming=e.kind==Kind.Income
        Surface({edit(e)},shape=segment(i,rows.size),color=c.surfaceContainer) {
            Row(Modifier.fillMaxWidth().padding(horizontal=14.dp,vertical=15.dp),verticalAlignment=Alignment.CenterVertically) {
                Box(Modifier.size(44.dp).background(if(incoming)c.primaryContainer else c.secondaryContainer,CircleShape),
                    contentAlignment=Alignment.Center) {
                    Icon((if(incoming)incomes else categories)[e.category]?:Icons.Filled.MoreHoriz,null,
                        tint=if(incoming)c.onPrimaryContainer else c.onSecondaryContainer)
                }
                Column(Modifier.weight(1f).padding(horizontal=10.dp)) {
                    Text(e.name,fontWeight=FontWeight.Bold,maxLines=2,overflow=TextOverflow.Ellipsis)
                    Hint(e.date.format(DateTimeFormatter.ofPattern("MMM d",Locale.US))+" · "+e.category)
                }
                Column(horizontalAlignment=Alignment.End,modifier=Modifier.widthIn(max=150.dp)) {
                    Text((if(incoming)"+" else "−")+e.amount.fmt(),fontWeight=FontWeight.Bold,color=if(incoming)c.primary else c.onSurface)
                    Hint("IQD")
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable private fun Editor(vm:BudgetModel,mode:String,old:Entry?,month:YearMonth,bill:Boolean,
                               close:()->Unit,jump:(YearMonth)->Unit) {
    val context=LocalContext.current
    val limit=mode=="limit"
    val current=vm.limits[month]
    val existing=if(limit) current else old?.amount
    var raw by rememberSaveable { mutableStateOf(existing?.toString().orEmpty()) }
    var title by rememberSaveable { mutableStateOf(old?.name.orEmpty()) }
    var kind by rememberSaveable { mutableStateOf(old?.kind?:if(bill)Kind.Bill else Kind.Expense) }
    var category by rememberSaveable { mutableStateOf(old?.category?:if(bill)"Bills" else "Food") }
    var day by rememberSaveable { mutableStateOf((old?.date?:if(YearMonth.now()==month)LocalDate.now() else month.atDay(1)).toString()) }
    var confirm by rememberSaveable { mutableStateOf(false) }
    val date=LocalDate.parse(day)
    val amount=amountOf(raw)
    ModalBottomSheet(onDismissRequest=close,sheetState=rememberModalBottomSheetState(skipPartiallyExpanded=true),
        containerColor=c.surface,contentColor=c.onSurface) {
        Column(Modifier.fillMaxWidth().imePadding().verticalScroll(rememberScrollState()).padding(horizontal=20.dp)
            .padding(bottom=24.dp),verticalArrangement=Arrangement.spacedBy(12.dp)) {
            if(mode=="settings"){
                Title("Appearance")
                Choices(listOf("System","Light","Dark","OLED"),vm.theme){vm.appearance(it,vm.dynamic)}
                if(Build.VERSION.SDK_INT>=31) Row(verticalAlignment=Alignment.CenterVertically){
                    Text("Wallpaper colors",Modifier.weight(1f))
                    Switch(vm.dynamic,{vm.appearance(vm.theme,it)})
                }
                Title("About Flux Budget")
                Hint("Version 1.0.0 · Iraqi dinar (IQD)")
                Hint("Records stay on this device. Uninstalling or clearing app data deletes them. Bills are recorded only when you mark them paid.")
                Button(close,Modifier.fillMaxWidth()){Text("Done")}
                return@Column
            }
            Text(when{limit->month.pretty()+" budget";old!=null->"Edit "+kind.name.lowercase()
                bill->"Monthly bill";else->"New entry"},fontSize=24.sp,fontWeight=FontWeight.Black)
            if(!limit && !bill && old?.bill==null) Choices(listOf("Expense","Income"),kind.ordinal){
                kind=Kind.entries[it];category=if(it==0)"Food" else "Salary"
            }
            OutlinedTextField(raw,{if(it.length<=18)raw=it},label={Text("Amount in IQD")},
                modifier=Modifier.fillMaxWidth(),singleLine=true,shape=RoundedCornerShape(20.dp),
                keyboardOptions=KeyboardOptions(keyboardType=KeyboardType.Number),isError=raw.isNotEmpty()&&amount==null,
                supportingText={Text(if(amount!=null)amount.fmt()+" IQD" else "Enter a positive whole amount")})
            if(!limit) {
                OutlinedTextField(title,{title=it.take(64)},label={Text(if(bill)"Bill name" else "Description (optional)")},
                    modifier=Modifier.fillMaxWidth(),singleLine=true,shape=RoundedCornerShape(20.dp))
                val choices=if(kind==Kind.Income)incomes else categories
                choices.keys.chunked(3).forEach { group ->
                    Row(horizontalArrangement=Arrangement.spacedBy(5.dp)) {
                        group.forEach { key ->
                            Box(Modifier.weight(1f).clip(CircleShape).background(if(category==key)c.primary else c.surfaceContainerHigh)
                                .clickable {category=key}.heightIn(min=42.dp),contentAlignment=Alignment.Center) {
                                Text(key,fontSize=13.sp,fontWeight=FontWeight.Bold,color=if(category==key)c.onPrimary else c.onSurface)
                            }
                        }
                    }
                }
                if(old?.bill==null) OutlinedButton({
                    DatePickerDialog(context,{_,y,m,d->day=LocalDate.of(y,m+1,d).toString()},
                        date.year,date.monthValue-1,date.dayOfMonth).show()
                },Modifier.fillMaxWidth()) {
                    Icon(Icons.Filled.Event,null);Spacer(Modifier.width(8.dp));Text(date.pretty())
                }
                if(bill) Hint("Repeats monthly from this date. Shorter months use the last day. Existing payments stay unchanged.")
                if(old?.bill!=null) Hint("Bill payment · "+date.pretty())
            }
            Button({
                val value=amount?:return@Button
                if(limit) vm.setLimit(month,value)
                else {
                    vm.save(Entry(old?.id?:0L,kind,title.trim().ifEmpty {category},value,date,category,old?.bill))
                    if(!bill || YearMonth.from(date)>month) jump(YearMonth.from(date))
                }
                close()
            },Modifier.fillMaxWidth().heightIn(min=54.dp),enabled=amount!=null && (!bill || title.isNotBlank())) {
                Text(if(limit)"Save budget" else "Save",fontWeight=FontWeight.Bold)
            }
            if((limit && current!=null)||(!limit && old!=null)) TextButton({confirm=true},Modifier.fillMaxWidth()){
                Text(if(limit)"Remove budget" else if(bill)"Stop monthly bill" else "Delete entry",color=c.error)
            }
        }
    }
    if(confirm) AlertDialog(onDismissRequest={confirm=false},title={Text(if(bill && !limit)"Stop this bill?" else "Remove this record?")},
        text={Text(if(bill && !limit)"The bill will leave all monthly lists. Recorded expenses will stay." else "This cannot be undone.")},
        confirmButton={TextButton({if(limit)vm.setLimit(month,0) else old?.let(vm::remove);close()}){Text("Remove")}},
        dismissButton={TextButton({confirm=false}){Text("Cancel")}})
}
