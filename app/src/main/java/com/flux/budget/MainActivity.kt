package com.flux.budget

import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.text.font.FontFamily

import android.app.DatePickerDialog
import android.os.Build
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.animation.core.*
import androidx.compose.animation.animateContentSize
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

import androidx.activity.result.contract.ActivityResultContracts
import androidx.fragment.app.FragmentActivity
import androidx.biometric.BiometricManager
import androidx.biometric.BiometricPrompt
import android.content.Intent
import android.view.WindowManager
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.draw.scale
import androidx.compose.ui.semantics.*
import androidx.compose.ui.graphics.drawscope.*
import androidx.compose.foundation.pager.*
import kotlinx.coroutines.delay
import java.math.RoundingMode

class MainActivity:FragmentActivity() {
    var unlocked by mutableStateOf(false)
    var quick by mutableStateOf(false)
    override fun onStop(){
        if(preferences().getBoolean("lock",false))unlocked=false
        super.onStop()
    }
    override fun onNewIntent(intent:Intent){
        super.onNewIntent(intent)
        quick=intent.getBooleanExtra("quick",false)
    }
    private fun authenticate(vm:BudgetModel,done:()->Unit){
        val methods=BiometricManager.Authenticators.BIOMETRIC_STRONG or BiometricManager.Authenticators.DEVICE_CREDENTIAL
        if(BiometricManager.from(this).canAuthenticate(methods)!=BiometricManager.BIOMETRIC_SUCCESS){
            android.widget.Toast.makeText(this,vm.tr("Set up a screen lock first","فعّل قفل الشاشة أولاً"),1).show()
            return
        }
        val prompt=BiometricPrompt(this,androidx.core.content.ContextCompat.getMainExecutor(this),
            object:BiometricPrompt.AuthenticationCallback(){
                override fun onAuthenticationSucceeded(result:BiometricPrompt.AuthenticationResult){done()}
            })
        prompt.authenticate(BiometricPrompt.PromptInfo.Builder().setAllowedAuthenticators(methods)
            .setTitle(vm.tr("Unlock Flux Budget","فتح فلكس للميزانية")).build())
    }
    override fun onCreate(state:Bundle?) {
        super.onCreate(state)
        enableEdgeToEdge()
        if(state==null)quick=intent.getBooleanExtra("quick",false)
        schedule(this)
        setContent {
            val vm:BudgetModel=viewModel()
            DisposableEffect(vm){
                val observer=androidx.lifecycle.LifecycleEventObserver{_,event->
                    if(event==androidx.lifecycle.Lifecycle.Event.ON_RESUME)vm.update()
                }
                lifecycle.addObserver(observer)
                onDispose {lifecycle.removeObserver(observer)}
            }
            LaunchedEffect(vm){while(true){delay(60000);if(vm.today!=LocalDate.now())vm.update()}}
            val dark=if(vm.theme==0) isSystemInDarkTheme() else vm.theme>=2
            val scheme=fluxPalette(this,dark,vm.theme==3,vm.dynamic)
            SideEffect {
                if(vm.locked || vm.hidden)window.addFlags(WindowManager.LayoutParams.FLAG_SECURE)
                else window.clearFlags(WindowManager.LayoutParams.FLAG_SECURE)
                WindowCompat.getInsetsController(window,window.decorView).apply {
                    isAppearanceLightStatusBars=!dark
                    isAppearanceLightNavigationBars=!dark
                }
            }
            MaterialTheme(colorScheme=scheme) {
                CompositionLocalProvider(LocalLayoutDirection provides if(vm.arabic) LayoutDirection.Rtl else LayoutDirection.Ltr,
                    LocalBudget provides vm){
                    Surface(Modifier.fillMaxSize(),color=c.surface){
                        if(vm.locked && !unlocked) Box(contentAlignment=Alignment.Center){
                            Button({authenticate(vm){unlocked=true}}){ Text(vm.tr("Unlock","فتح القفل")) }
                        } else Budget(vm,quick,{quick=false}){
                            authenticate(vm){unlocked=true;vm.locked=!vm.locked;vm.settings()}
                        }
                    }
                }
            }
        }
    }
}

private val c @Composable get()=MaterialTheme.colorScheme
private val categories=linkedMapOf("Food" to Icons.Filled.Restaurant,"Transport" to Icons.Filled.DirectionsCar,
    "Home" to Icons.Filled.Home,"Shopping" to Icons.Filled.ShoppingBag,"Health" to Icons.Filled.Favorite,
    "Fun" to Icons.Filled.SportsEsports,"Bills" to Icons.Filled.ReceiptLong,"Other" to Icons.Filled.MoreHoriz)
private val incomes=linkedMapOf("Salary" to Icons.Filled.Work,"Gift" to Icons.Filled.CardGiftcard,"Other" to Icons.Filled.MoreHoriz)
private val LocalBudget=staticCompositionLocalOf<BudgetModel>{error("Budget")}
private val pages=listOf("Home","Activity","Insights","Menu")
private val normal=listOf(Icons.Outlined.Home,Icons.Outlined.ReceiptLong,Icons.Outlined.PieChart,Icons.Outlined.Menu)
private val active=listOf(Icons.Filled.Home,Icons.Filled.ReceiptLong,Icons.Filled.PieChart,Icons.Filled.Menu)
private val colors=listOf(0xFF205747,0xFF314C79,0xFF7B4058,0xFF574680,0xFF874528,0xFF345962).map{Color(it)}
private val accents=listOf(0xFF92E1BD,0xFFA8C9FF,0xFFFFB3C9,0xFFD1B9FF,0xFFFFBD91,0xFF8EDBE0).map{Color(it)}
private val words=mapOf("Home" to "الرئيسية","Activity" to "الحركات","Insights" to "التحليل","Menu" to "القائمة",
    "Expense" to "مصروف","Income" to "دخل","Bill" to "فاتورة","Bills" to "الفواتير","Subscription" to "اشتراك",
    "Installment" to "قسط","Salary" to "راتب","Goal" to "هدف","Owed" to "عليّ","Lent" to "لي",
    "Cash" to "نقد","Food" to "طعام","Transport" to "نقل","Shopping" to "تسوق","Health" to "صحة",
    "Fun" to "ترفيه","Other" to "أخرى","Gift" to "هدية","Housing" to "السكن",
    "Transfer" to "تحويل","Saved" to "إيداع للادخار","SavingsWithdrawal" to "سحب من الادخار",
    "Repaid" to "سداد دين","Collected" to "استرداد دين")
private fun BudgetModel.word(value:String)=if(arabic)words[value]?:value else value
private fun BudgetModel.show(n:Long)=if(hidden)"••••" else n.fmt()
private fun BudgetModel.date(value:LocalDate)=value.format(DateTimeFormatter.ofPattern("d MMM yyyy",if(arabic)Locale("ar") else Locale.US))
private fun BudgetModel.month(value:YearMonth)=value.format(DateTimeFormatter.ofPattern("MMMM yyyy",if(arabic)Locale("ar") else Locale.US))
private fun BudgetModel.cat(value:String)=word(if(value=="Home")"Housing" else value)
private val glyphs=categories.values.toList()
private fun Book.icon(k:String)=custom.find{it.name==k}?.let{glyphs[it.icon]}?:categories[k]?:incomes[k]?:Icons.Filled.MoreHoriz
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
    val vm=LocalBudget.current
    val animated by animateFloatAsState(if(n in -16000000L..16000000L)n.toFloat() else 0f,tween(350),label="Balance")
    val v=vm.show(if(n in -16000000L..16000000L)animated.toLong() else n)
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
// Fixed bar height matches Flux Phone/Calendar; pill and motion retain the Flux Weather dimensions.
@Composable private fun Navigation(tab:Int,select:(Int)->Unit) {
    val haptic=LocalHapticFeedback.current
    val position by animateFloatAsState(tab.toFloat(),tween(280),label="Dock position")
    val pill=c.secondaryContainer
    Box(Modifier.fillMaxWidth().background(c.surfaceContainerLow).navigationBarsPadding()
        .height(FLUX_DOCK_HEIGHT_DP.dp).padding(top=FLUX_DOCK_TOP_DP.dp)){
        Canvas(Modifier.fillMaxWidth().height(32.dp)){
            val slot=size.width/pages.size
            val cx=slot*(position+.5f)
            val x=if(layoutDirection==LayoutDirection.Rtl)size.width-cx else cx
            val w=minOf(slot,fluxPillWidth(position).dp.toPx())
            drawRoundRect(pill,Offset(x-w/2,0f),Size(w,size.height),CornerRadius(size.height/2))
        }
        Row(Modifier.fillMaxWidth().selectableGroup()){
            pages.forEachIndexed { i,page ->
                val density=LocalDensity.current
                var slot by remember{mutableFloatStateOf(0f)}
                val filled=fluxCoversTab(position,i,slot)
                val scale by animateFloatAsState(if(filled)1.06f else 1f,tween(150),label="Dock icon")
                Column(Modifier.weight(1f).onSizeChanged{slot=it.width/density.density}
                    .selectable(tab==i,role=Role.Tab,
                        interactionSource=remember{androidx.compose.foundation.interaction.MutableInteractionSource()},
                        indication=null){if(tab!=i){haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove);select(i)}},
                    horizontalAlignment=Alignment.CenterHorizontally){
                    Box(Modifier.height(32.dp),contentAlignment=Alignment.Center){
                        val tint=if(filled)c.onSecondaryContainer else c.onSurfaceVariant
                        val mod=Modifier.size(24.dp).graphicsLayer{scaleX=scale;scaleY=scale}
                        if(i==3)Icon(painterResource(if(filled)R.drawable.flux_menu_selected else R.drawable.flux_menu),null,mod,tint)
                        else Icon(if(filled)active[i] else normal[i],null,mod,tint)
                    }
                    Spacer(Modifier.height(4.dp))
                    Box(Modifier.height(22.dp),contentAlignment=Alignment.Center){
                        Text(LocalBudget.current.word(page),fontSize=12.sp,lineHeight=14.4.sp,
                            fontFamily=FontFamily.Default,fontWeight=FontWeight.Bold,letterSpacing=(-.42).sp,
                            maxLines=1,overflow=TextOverflow.Ellipsis,color=if(filled)c.onSurface else c.onSurfaceVariant)
                    }
                }
            }
        }
    }
}

private val toolsList=listOf("wallet","bill","sub","inst","salary","goal","debt","cap","category","settings","backup")
private val toolNames=listOf("Wallets","Bills","Subscriptions","Installments","Recurring income","Savings goals","Debts","Category limits","Categories","Preferences","Backup and export")
private val toolArabic=listOf("المحافظ","الفواتير","الاشتراكات","الأقساط","الدخل المتكرر","أهداف الادخار","الديون","حدود الفئات","الفئات","التفضيلات","النسخ والتصدير")
private val toolIcons=listOf(Icons.Filled.AccountBalanceWallet,Icons.Filled.ReceiptLong,Icons.Filled.Subscriptions,
    Icons.Filled.CalendarMonth,Icons.Filled.Work,Icons.Filled.Savings,Icons.Filled.SwapHoriz,Icons.Filled.Tune,
    Icons.Filled.Category,Icons.Filled.Settings,Icons.Filled.Folder)
private val modes=mapOf("bill" to Type.Bill,"sub" to Type.Subscription,"inst" to Type.Installment,
    "salary" to Type.Salary,"goal" to Type.Goal,"debt" to Type.Owed)
private fun BudgetModel.tool(k:String)=toolsList.indexOf(k).let{tr(toolNames[it],toolArabic[it])}

@Composable private fun RowCard(i:Int,n:Int,title:String,sub:String,icon:ImageVector,click:()->Unit,
                                color:Color=c.secondaryContainer,tail:@Composable ()->Unit={}) {
    Surface(onClick=click,shape=segment(i,n),color=c.surfaceContainer) {
        Row(Modifier.fillMaxWidth().padding(14.dp),verticalAlignment=Alignment.CenterVertically) {
            Box(Modifier.size(44.dp).background(color,CircleShape),contentAlignment=Alignment.Center) {
                Icon(icon,null,tint=if(color.luminance()>.35f)Color(0xFF16211E) else Color.White)
            }
            Column(Modifier.weight(1f).padding(horizontal=10.dp)){
                Text(title,fontWeight=FontWeight.Bold,maxLines=2,overflow=TextOverflow.Ellipsis)
                if(sub.isNotEmpty())Hint(sub)
            }
            tail()
        }
    }
}

@Composable private fun Budget(vm:BudgetModel,quick:Boolean,consume:()->Unit,toggleLock:()->Unit)=with(vm) {
    var tab by rememberSaveable { mutableIntStateOf(0) }
    var period by rememberSaveable { mutableStateOf(YearMonth.now().toString()) }
    var page by rememberSaveable { mutableStateOf("") }
    var sheet by rememberSaveable { mutableStateOf("") }
    var id by rememberSaveable { mutableLongStateOf(0) }
    var category by rememberSaveable {mutableStateOf("")}
    var filter by rememberSaveable {mutableIntStateOf(0)}
    var query by rememberSaveable {mutableStateOf("")}
    val m=YearMonth.parse(period)
    val s=remember(book,m){Summary(book,m)}
    val scroll=rememberLazyListState()
    fun open(k:String,key:Long=0,name:String=""){id=key;category=name;sheet=k}
    fun go(index:Int){tab=index;page=""}
    LaunchedEffect(tab,page,m){scroll.scrollToItem(0)}
    LaunchedEffect(quick,loaded){if(quick && loaded){go(0);period=YearMonth.now().toString();open("entry");consume()}}
    BackHandler(sheet.isEmpty() && tab!=0){if(page.isNotEmpty()) page="" else go(0)}
    val add=tab<=1 || page in modes || page in listOf("wallet","cap","category")
    val haptic=LocalHapticFeedback.current
    Scaffold(containerColor=c.surface,contentColor=c.onSurface,bottomBar={Navigation(tab){go(it)}},
        floatingActionButton={
            if(add && loaded){
                val caption=if(tab<=1)tr("Add entry","إضافة حركة") else tr("Add","إضافة")
                val radius by animateDpAsState(if(scroll.canScrollBackward)28.dp else 18.dp,label="Button corners")
                FloatingActionButton({haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove);open(if(tab<=1)"entry" else page)},
                    shape=RoundedCornerShape(radius),containerColor=c.primary,contentColor=c.onPrimary){
                    Row(Modifier.animateContentSize().padding(horizontal=16.dp),verticalAlignment=Alignment.CenterVertically){
                        Icon(Icons.Filled.Add,caption)
                        if(!scroll.canScrollBackward)Text("  "+caption,fontWeight=FontWeight.Bold)
                    }
                }
            }
        }){pad->
        Column(Modifier.fillMaxSize().padding(pad).padding(horizontal=14.dp)){
            Row(Modifier.height(66.dp),verticalAlignment=Alignment.CenterVertically){
                if(page.isEmpty())Image(painterResource(R.drawable.budget),null,Modifier.size(38.dp))
                else FilledTonalIconButton({page=""}){Icon(if(arabic)Icons.Filled.ChevronRight else Icons.Filled.ChevronLeft,tr("Back","رجوع"))}
                Text(if(page.isNotEmpty())tool(page) else if(tab==0)"flux budget" else word(pages[tab]),
                    Modifier.weight(1f).padding(horizontal=8.dp),fontSize=25.sp,fontWeight=FontWeight.Black,letterSpacing=(-.6).sp)
                FilledTonalIconButton({hidden=!hidden;settings()}){
                    Icon(if(hidden)Icons.Filled.VisibilityOff else Icons.Filled.Visibility,tr("Hide or show amounts","إخفاء أو إظهار المبالغ"))
                }
            }
            if(tab!=3 || page in modes || page=="cap") {
                Row(Modifier.fillMaxWidth().padding(bottom=10.dp).background(c.surfaceContainer,CircleShape),verticalAlignment=Alignment.CenterVertically){
                    IconButton({period=m.minusMonths(1).toString()}){Icon(if(arabic)Icons.Filled.ChevronRight else Icons.Filled.ChevronLeft,tr("Previous month","الشهر السابق"))}
                    Box(Modifier.weight(1f).clickable {period=YearMonth.now().toString()}.padding(vertical=10.dp),contentAlignment=Alignment.Center){
                        Text(month(m),fontWeight=FontWeight.Bold)
                    }
                    IconButton({period=m.plusMonths(1).toString()}){Icon(if(arabic)Icons.Filled.ChevronLeft else Icons.Filled.ChevronRight,tr("Next month","الشهر التالي"))}
                }
            }
            if(!loaded)LinearProgressIndicator(Modifier.fillMaxWidth())
            else LazyColumn(Modifier.fillMaxSize(),state=scroll,verticalArrangement=Arrangement.spacedBy(3.dp),
                contentPadding=PaddingValues(bottom=110.dp)){
                if(tab==0){
                    item{Overview(vm,s){open("limit")}}
                    if(s.pending>0)item{ TextButton({go(3);page="bill"}){Text(tr("Scheduled unpaid","مستحقات غير مدفوعة")+" · "+show(s.pending)+" IQD")} }
                    item{WalletDeck(vm){go(3);page="wallet"}}
                    item{TransferShortcut(vm){if(book.wallets.size>1)open("transfer") else {go(3);page="wallet";open("wallet")}}}
                    if(m==YearMonth.from(today))item{ForecastCard(vm)}
                    item{Row(verticalAlignment=Alignment.CenterVertically){
                        Title(tr("Recent activity","آخر الحركات"))
                        Spacer(Modifier.weight(1f))
                        TextButton({query="";filter=0;go(1)}){Text(tr("See all","عرض الكل"))}
                    }}
                }
                if(tab==1)item{
                    OutlinedTextField(query,{query=it},Modifier.fillMaxWidth(),singleLine=true,shape=CircleShape,
                        placeholder={Text(tr("Search entries","البحث في الحركات"))},leadingIcon={Icon(Icons.Filled.Search,null)})
                    Spacer(Modifier.height(10.dp))
                    Choices(listOf(tr("All","الكل"),tr("Expenses","المصاريف"),word("Income"),tr("Moves","التحويلات")),filter){filter=it}
                    TransferShortcut(vm){if(book.wallets.size>1)open("transfer") else {go(3);page="wallet";open("wallet")}}
                    Spacer(Modifier.height(10.dp))
                }
                if(tab<=1){
                    val rows=if(tab==0)s.rows.take(5) else s.rows.filter{
                        (filter==0 || (filter==1 && it.type==Type.Expense) || (filter==2 && it.type==Type.Income) ||
                            (filter==3 && it.type in movements)) &&
                        (it.title+" "+cat(it.category)+" "+book.wallets.first{w->w.id==it.wallet}.name+" "+
                            book.wallets.firstOrNull{w->w.id==it.destination}?.name.orEmpty()).contains(query.trim(),true)
                    }
                    if(rows.isEmpty())item{Empty(tr("No entries here yet. Tap + to add one.","لا توجد حركات هنا. اضغط + لإضافة حركة."))}
                    itemsIndexed(rows,key={_,e->e.id}){i,e->
                        val inc=e.type.inflow()
                        val wallet=book.wallets.first{it.id==e.wallet}
                        val custom=book.custom.firstOrNull{it.name==e.category}
                        val linked=e.type in planMovements
                        val transfer=e.type==Type.Transfer
                        val name=when {
                            transfer->tr("Wallet transfer","تحويل بين المحافظ")
                            linked->book.items.find{it.id==e.tracker}?.title?:e.title
                            e.title==e.category->cat(e.title)
                            else->e.title
                        }
                        val detail=when {
                            transfer->word(wallet.name)+" → "+word(book.wallets.first{it.id==e.destination}.name)
                            linked->word(e.type.name)+" · "+word(wallet.name)
                            else->word(wallet.name)
                        }
                        val icon=when {transfer->Icons.Filled.SwapHoriz;linked->Icons.Filled.Savings;else->book.icon(e.category)}
                        RowCard(i,rows.size,name,date(e.day())+" · "+detail,icon,
                            {open(if(e.type in movements)"movement" else "entry",e.id)},
                            custom?.let{accents[it.color]}?:if(inc)c.primaryContainer else c.secondaryContainer){
                            Column(horizontalAlignment=Alignment.End,modifier=Modifier.widthIn(max=145.dp)){
                                Text((if(transfer)"↔ " else if(inc)"+" else "−")+show(e.amount),fontWeight=FontWeight.Bold,color=if(inc)c.primary else c.onSurface)
                                Hint(if(!hidden && e.currency!="IQD")e.original+" "+e.currency else "IQD")
                            }
                        }
                    }
                }
                if(tab==2)item{Charts(vm,s){period=it.toString()}}
                if(tab==3 && page.isEmpty()){
                    itemsIndexed(toolsList){i,k->
                        RowCard(i,toolsList.size,tool(k),"",toolIcons[i],{page=k}){
                            Icon(if(arabic)Icons.Filled.ChevronLeft else Icons.Filled.ChevronRight,null)
                        }
                    }
                }
                if(page=="wallet"){
                    item{WalletDeck(vm){open("wallet")}}
                    item{TransferShortcut(vm){if(book.wallets.size>1)open("transfer") else open("wallet")}}
                    itemsIndexed(book.wallets){i,w->
                        RowCard(i,book.wallets.size,word(w.name),w.code,toolIcons[0],{open("wallet",w.id)},accents[w.color]){
                            Text(show(book.balance(w,today))+" IQD")
                        }
                    }
                }
                if(page=="settings")item{Preferences(vm,toggleLock)}
                if(page=="backup")item{Backups(vm)}
                if(page=="category"){
                    val names=categories.keys+book.custom.map{it.name}
                    itemsIndexed(names.toList()){i,k->
                        val entry=book.custom.firstOrNull{it.name==k}
                        RowCard(i,names.size,cat(k),if(entry==null)tr("Default","افتراضي") else tr("Custom","مخصص"),
                            book.icon(k),{open("category",name=k)},entry?.let{accents[it.color]}?:c.secondaryContainer)
                    }
                }
                if(page=="cap"){
                    val names=(categories.keys+book.custom.map{it.name}).distinct()
                    itemsIndexed(names){i,k->
                        val cap=book.limits["$m|$k"]
                        val spent=s.byCategory[k]?:0L
                        RowCard(i,names.size,cat(k),show(spent)+" / "+(cap?.let{show(it)}?:"—")+" IQD",book.icon(k),{open("cap",name=k)}){
                            if(cap!=null)Text(if(hidden)"••" else ((100.0*spent/cap).toLong()).toString()+"%",color=if(spent>cap)c.error else c.primary)
                        }
                    }
                }
                if(page in modes){
                    val type=modes.getValue(page)
                    val rows=if(type in trackers)book.items.filter{it.type==type || (type==Type.Owed && it.type==Type.Lent)}
                        else s.plans.filter{it.type==type}
                    if(rows.isEmpty()) item {Empty(tr("Tap + to create a plan.","اضغط + لإنشاء خطة."))}
                    itemsIndexed(rows,key={_,e->e.id}){i,e->
                        val paid=s.paid(e)
                        val done=book.items.count{it.parent==e.id}
                        val tracked=if(e.type in trackers)book.planProgress(e) else 0L
                        val sub=when(e.type){
                            Type.Goal,Type.Lent,Type.Owed->word(e.type.name)+" · "+show(tracked)+" / "+show(e.amount)
                            Type.Installment->date(e.due(m))+" · "+done+"/"+e.count+"\n"+tr("Remaining ","المتبقي ")+show((e.count-done).coerceAtLeast(0)*e.amount)
                            else->date(e.due(m))
                        }
                        RowCard(i,rows.size,e.title,sub+"\n"+show(e.amount)+" IQD",toolIcons[toolsList.indexOf(page)],{open(page,e.id)}){
                            when {
                                e.type in trackers -> Column(horizontalAlignment=Alignment.End) {
                                    Text(if(hidden)"••" else (100*tracked/e.amount).toString()+"%",fontWeight=FontWeight.Bold)
                                    LinearProgressIndicator(progress={if(hidden)0f else tracked.toFloat()/e.amount},
                                        modifier=Modifier.width(64.dp).height(5.dp).clip(CircleShape))
                                    FilledTonalIconButton({open("planMove",e.id)},enabled=e.type==Type.Goal || tracked<e.amount){
                                        Icon(if(e.type==Type.Goal)Icons.Filled.Savings else Icons.Filled.Add,tr("Record movement","تسجيل حركة"))
                                    }
                                }
                                e.type==Type.Salary -> Text(if(paid==null)tr("Scheduled","مجدول") else "✓")
                                paid!=null -> TextButton({open("entry",paid.id)}){Text(tr("Paid ✓","تم ✓"))}
                                else->FilledTonalButton({update{it.put(e.payment(m,today))}}){Text(tr("Mark paid","دفع"))}
                            }
                        }
                    }
                }
            }
        }
    }
    if(sheet in listOf("movement","transfer","planMove"))
        MovementEditor(vm,sheet,id,{sheet=""},{period=it.toString()})
    else if(sheet.isNotEmpty())Editor(vm,s,sheet,id,category,{sheet=""},{period=it.toString()})
    if(message.isNotEmpty())AlertDialog(onDismissRequest={message=""},text={Text(message)},confirmButton={TextButton({message="";if(!loaded)update()}){Text(tr("OK","موافق"))}})
}

@Composable private fun Empty(s:String){Box(Modifier.fillMaxWidth().background(c.surfaceContainer,RoundedCornerShape(24.dp)).padding(22.dp)){Hint(s)}}

@Composable private fun Overview(vm:BudgetModel,s:Summary,edit:()->Unit)=with(vm){
    val has=s.limit>0
    val value=if(has)s.limit-s.spent else s.income-s.spent
    val percent=if(has && !hidden)s.spent.toFloat()/s.limit else 0f
    val progress by animateFloatAsState(percent.coerceAtMost(1f),tween(520),label="Budget")
    val ink=if(value<0)c.error else c.primary
    val track=c.onPrimaryContainer.copy(alpha=.13f)
    Surface(edit,shape=RoundedCornerShape(32.dp,32.dp,6.dp,6.dp),color=c.primaryContainer,contentColor=c.onPrimaryContainer){
        Row(Modifier.fillMaxWidth().padding(19.dp),verticalAlignment=Alignment.CenterVertically){
            Column(Modifier.weight(1f)){
                Text(when{!has->tr("Net balance","صافي الرصيد");value<0->tr("Over budget","تجاوز الميزانية");else->tr("Left to spend","المتبقي للإنفاق")}+" · IQD",fontWeight=FontWeight.Bold)
                Money(if(has)abs(value) else value,true)
                Text(if(!has)tr("Set monthly budget","تحديد الميزانية الشهرية") else tr("Per day  ","يومياً  ")+show(s.allowance(today)),fontWeight=FontWeight.Bold,fontSize=14.sp)
                if(has)Text(tr("Limit  ","الحد  ")+show(s.limit),fontSize=13.sp)
            }
            Box(Modifier.size(82.dp),contentAlignment=Alignment.Center){
                Canvas(Modifier.fillMaxSize().padding(6.dp)){
                    val stroke=Stroke(10.dp.toPx(),cap=StrokeCap.Round)
                    drawCircle(track,style=stroke)
                    if(progress>0)drawArc(ink,-90f,360f*progress,false,style=stroke)
                }
                if(has && !hidden)Text((percent*100).toInt().toString()+"%",fontWeight=FontWeight.Black)
                else Icon(Icons.Filled.AccountBalanceWallet,null)
            }
        }
    }
    Spacer(Modifier.height(3.dp))
    Row(horizontalArrangement=Arrangement.spacedBy(3.dp)){
        listOf(word("Income") to s.income,tr("Spent","الإنفاق") to s.spent).forEachIndexed{i,(label,n)->
            Column(Modifier.weight(1f).background(c.surfaceContainer,RoundedCornerShape(6.dp,6.dp,if(i==0)6.dp else 26.dp,if(i==0)26.dp else 6.dp)).padding(14.dp)){
                Hint(label)
                Money(n)
            }
        }
    }
}

@Composable private fun TransferShortcut(vm:BudgetModel,click:()->Unit)=with(vm){
    FilledTonalButton(click,Modifier.fillMaxWidth().padding(vertical=4.dp),shape=RoundedCornerShape(20.dp)){
        Icon(Icons.Filled.SwapHoriz,null)
        Spacer(Modifier.width(8.dp))
        Text(if(book.wallets.size>1)tr("Transfer between wallets","تحويل بين المحافظ") else tr("Add another wallet","إضافة محفظة أخرى"))
    }
}
@Composable private fun ForecastCard(vm:BudgetModel)=with(vm){
    val f=remember(book,today){book.forecast(today)}
    Column(Modifier.fillMaxWidth().background(c.surfaceContainer,RoundedCornerShape(28.dp)).padding(18.dp),
        verticalArrangement=Arrangement.spacedBy(6.dp)){
        Row(verticalAlignment=Alignment.CenterVertically){
            Box(Modifier.size(42.dp).background(c.primaryContainer,CircleShape),contentAlignment=Alignment.Center){
                Icon(Icons.Filled.CalendarMonth,null,tint=c.onPrimaryContainer)
            }
            Column(Modifier.weight(1f).padding(start=12.dp)){
                Text(tr("Safe to spend","المتاح للإنفاق"),fontSize=19.sp,fontWeight=FontWeight.Bold)
                Hint(if(f.payday!=null)tr("Until payday · ","حتى يوم الراتب · ")+date(f.payday)
                    else tr("Through month end · ","حتى نهاية الشهر · ")+date(f.until))
            }
        }
        Row(Modifier.fillMaxWidth(),verticalAlignment=Alignment.Bottom){
            Column(Modifier.weight(1f)){
                Money(f.daily,true,c.primary)
                Hint(tr("IQD per day","دينار يومياً"))
            }
            Column(horizontalAlignment=Alignment.End){
                Money(f.safeTotal)
                Hint(tr("Total · IQD","الإجمالي · دينار"))
            }
        }
        HorizontalDivider(color=c.outlineVariant)
        Row(Modifier.fillMaxWidth()){
            Hint(tr("Wallets now","المحافظ الآن"))
            Spacer(Modifier.weight(1f))
            Text(show(f.cash)+" IQD",fontWeight=FontWeight.Bold)
        }
        Row(Modifier.fillMaxWidth()){
            Hint(tr("Bills & planned expenses","الفواتير والمصاريف المخططة"))
            Spacer(Modifier.weight(1f))
            Text(show(f.pending+f.futureExpenses)+" IQD",fontWeight=FontWeight.Bold)
        }
        Hint(tr("Estimate using current balances, unpaid obligations and monthly limits. Future income is not counted until posted.",
            "تقدير يعتمد على الأرصدة الحالية والمستحقات والحدود الشهرية. لا يُحتسب الدخل المستقبلي قبل تسجيله."))
    }
}

@Composable private fun WalletDeck(vm:BudgetModel,click:()->Unit)=with(vm){
    val pager=rememberPagerState{book.wallets.size}
    Spacer(Modifier.height(10.dp))
    HorizontalPager(pager,pageSpacing=8.dp,contentPadding=PaddingValues(end=if(book.wallets.size>1)28.dp else 0.dp)){i->
        val w=book.wallets[i]
        val sum=book.balance(w,today)
        val converted=if(w.code=="IQD")show(sum) else if(hidden)"••••" else sum.toBigDecimal().divide(number(w.rate)!!,2,RoundingMode.HALF_UP).toPlainString()
        Box(Modifier.fillMaxWidth().clip(RoundedCornerShape(28.dp)).background(colors[w.color]).clickable(onClick=click)){
            Canvas(Modifier.matchParentSize()){
                val center=Offset(if(arabic)0f else size.width,size.height*.3f)
                for(j in 1..7){
                    val radius=j*18.dp.toPx()
                    val tint=Color.White.copy(.12f)
                    when(w.pattern){
                        0->drawCircle(tint,radius,center,style=Stroke(7.dp.toPx()))
                        1->drawRoundRect(tint,center-Offset(radius,radius),androidx.compose.ui.geometry.Size(radius*2,radius*2),
                            androidx.compose.ui.geometry.CornerRadius(18.dp.toPx()),style=Stroke(6.dp.toPx()))
                        else->rotate(j*24f,center){drawLine(tint,center-Offset(170.dp.toPx(),0f),center+Offset(170.dp.toPx(),0f),8.dp.toPx())}
                    }
                }
            }
            Column(Modifier.padding(18.dp)){
                Row(verticalAlignment=Alignment.CenterVertically){
                    Icon(Icons.Filled.AccountBalanceWallet,null,tint=Color.White)
                    Text("  "+word(w.name),Modifier.weight(1f),color=Color.White,fontWeight=FontWeight.Bold)
                    Text((i+1).toString()+" / "+book.wallets.size,color=Color.White)
                }
                Spacer(Modifier.height(12.dp))
                Text(converted+" "+w.code,color=Color.White,fontWeight=FontWeight.ExtraBold,fontSize=23.sp)
                Text(if(w.code=="IQD")tr("Balance today","رصيد اليوم") else "≈ "+show(sum)+" IQD",color=Color.White,fontSize=13.sp)
            }
        }
    }
}

@Composable private fun Charts(vm:BudgetModel,s:Summary,select:(YearMonth)->Unit)=with(vm){
    val parts=s.byCategory.toList().sortedByDescending{it.second}
    var focus by remember(s){mutableIntStateOf(-1)}
    val anchor=remember{ s.month }
    val months=remember(anchor,s.month){ val end=maxOf(anchor,s.month,YearMonth.now()); (5 downTo 0).map{end.minusMonths(it.toLong())} }
    val totals=remember(book,months){months.map{Summary(book,it).spent}}
    val peak=totals.maxOrNull()?.coerceAtLeast(1)?:1L
    val previous=Summary(book,s.month.minusMonths(1)).spent
    val diff=s.spent-previous
    if(hidden){Empty(tr("Show amounts to view charts.","أظهر المبالغ لعرض الرسوم."));return@with}
    Column(Modifier.background(c.surfaceContainer,RoundedCornerShape(28.dp)).padding(18.dp)){
        Text(tr("Monthly spending","الإنفاق الشهري"),fontSize=19.sp,fontWeight=FontWeight.Bold)
        Hint((if(diff>0)"+" else "")+diff.fmt()+" IQD · "+tr("vs previous month","مقارنة بالشهر السابق"))
        Row(Modifier.fillMaxWidth().height(136.dp),verticalAlignment=Alignment.Bottom){
            months.forEachIndexed{i,m->
                val height by animateFloatAsState(totals[i].toFloat()/peak,tween(400),label="Month")
                Column(Modifier.weight(1f).clickable{select(m)},horizontalAlignment=Alignment.CenterHorizontally){
                    Box(Modifier.width(27.dp).height((6+95*height).dp).background(if(m==s.month)c.primary else c.outline,CircleShape))
                    Text(m.monthValue.toString(),fontWeight=if(m==s.month)FontWeight.Black else FontWeight.Normal)
                }
            }
        }
    }
    Title(tr("Daily spending","الصرف اليومي"))
    val daily=s.rows.filter{it.type==Type.Expense}.groupBy{it.day().dayOfMonth}.mapValues{it.value.sumOf{e->e.amount}}
    var chosen by remember(s){mutableIntStateOf(daily.maxByOrNull{it.value}?.key?:1)}
    val high=daily.values.maxOrNull()?:1L
    Row(Modifier.fillMaxWidth().height(82.dp),verticalAlignment=Alignment.Bottom){
        for(i in 1..s.month.lengthOfMonth()){
            Box(Modifier.weight(1f).fillMaxHeight().clickable{chosen=i},contentAlignment=Alignment.BottomCenter){
                Box(Modifier.fillMaxWidth(.72f).height((4+72f*(daily[i]?:0L)/high).dp).background(if(chosen==i)c.primary else c.outline,CircleShape))
            }
        }
    }
    Hint(date(s.month.atDay(chosen))+" · "+(daily[chosen]?:0L).fmt()+" IQD")
    Title(tr("Spending by category","الإنفاق حسب الفئة"))
    if(parts.isEmpty())Empty(tr("No expenses this month.","لا توجد مصاريف هذا الشهر."))
    else{
        var drawn by remember(s){mutableStateOf(false)}
        LaunchedEffect(s){drawn=true}
        val arc by animateFloatAsState(if(drawn)360f else 0f,tween(600),label="Ring")
        Box(Modifier.fillMaxWidth().height(200.dp),contentAlignment=Alignment.Center){
            Canvas(Modifier.size(156.dp)){
                var start=-90f
                parts.forEachIndexed{i,p->
                    val sweep=arc*p.second/s.spent
                    drawArc(accents[i%6],start,sweep*.985f,false,style=Stroke(if(i==focus)31.dp.toPx() else 21.dp.toPx()))
                    start+=sweep
                }
            }
            Column(horizontalAlignment=Alignment.CenterHorizontally){
                Hint(if(focus<0)tr("Total","المجموع") else cat(parts[focus].first).take(12))
                Text((parts.getOrNull(focus)?.second?:s.spent).fmt(),fontWeight=FontWeight.Bold)
                Hint("IQD")
            }
        }
        parts.forEachIndexed{i,(name,n)->
            val limit=book.limits[s.month.toString()+"|"+name]
            RowCard(i,parts.size,cat(name),n.fmt()+" IQD",book.icon(name),{focus=if(focus==i)-1 else i},accents[i%6]){
                Text(if(limit==null)((100.0*n/s.spent).toLong()).toString()+"%" else "/ "+limit.fmt(),color=if(limit!=null && n>limit)c.error else c.onSurface)
            }
            Spacer(Modifier.height(3.dp))
        }
    }
}
@Composable private fun Field(value:String,label:String,numeric:Boolean=false,edit:(String)->Unit){
    OutlinedTextField(value,{edit(it.take(if(numeric)22 else 40))},Modifier.fillMaxWidth(),label={Text(label)},
        shape=RoundedCornerShape(18.dp),singleLine=true,keyboardOptions=KeyboardOptions(keyboardType=if(numeric)KeyboardType.Decimal else KeyboardType.Text))
}
@Composable private fun Chips(names:List<String>,selected:Int,onPick:(Int)->Unit){
    val state=rememberLazyListState()
    LaunchedEffect(names.size){if(selected in names.indices)state.scrollToItem(selected)}
    LazyRow(Modifier.fillMaxWidth(),state=state,horizontalArrangement=Arrangement.spacedBy(5.dp)){
        itemsIndexed(names){i,n->FilterChip(selected==i,{onPick(i)},{Text(n)},shape=CircleShape)}
    }
}
@OptIn(ExperimentalMaterial3Api::class)
@Composable private fun Editor(vm:BudgetModel,s:Summary,mode:String,id:Long,key:String,close:()->Unit,jump:(YearMonth)->Unit)=with(vm){
    val ctx=LocalContext.current
    val wallet=mode=="wallet"
    val category=mode=="category"
    val cap=mode=="cap"
    val limit=mode=="limit" || cap
    val old=if(id==0L || wallet)null else book.items.find{it.id==id}
    val account=book.wallets.find{it.id==id}
    val custom=book.custom.find{it.name==key}
    val first=old?.type?:modes[mode]?:Type.Expense
    val defaultDate=if(s.month==YearMonth.now())today else s.month.atDay(1)
    var type by rememberSaveable{mutableStateOf(first)}
    var title by rememberSaveable{mutableStateOf(old?.title?:account?.name?:key)}
    var day by rememberSaveable{mutableStateOf(old?.date?:defaultDate.toString())}
    var selected by rememberSaveable{mutableLongStateOf(old?.wallet?:book.wallets.first().id)}
    val w=book.wallets.first{it.id==selected}
    var code by rememberSaveable{mutableStateOf(account?.code?:old?.currency?:w.code)}
    var rate by rememberSaveable{mutableStateOf(account?.rate?:old?.rate?:w.rate)}
    var color by rememberSaveable{mutableIntStateOf(account?.color?:custom?.color?:0)}
    var style by rememberSaveable{mutableIntStateOf(account?.pattern?:custom?.icon?:0)}
    var tag by rememberSaveable{mutableStateOf(old?.category?:key.ifEmpty{when(first){
        Type.Expense->"Food";Type.Salary->"Salary";else->"Bills"}})}
    val limitKey=s.month.toString()+if(cap)"|"+tag else ""
    val categoriesList=if(type==Type.Income || type==Type.Salary)incomes.keys.toList()+book.custom.map{it.name}
        else (categories.keys.toList()+book.custom.map{it.name}).distinct()
    var raw by rememberSaveable{mutableStateOf(when{
        limit->book.limits[limitKey]?.toString().orEmpty()
        wallet->account?.opening?.toString().orEmpty()
        old==null->""
        else->old.original.ifEmpty{old.amount.toString()}
    })}
    var calc by rememberSaveable{mutableStateOf(false)}
    var operand by rememberSaveable{mutableStateOf("")}
    var op by rememberSaveable{mutableIntStateOf(0)}
    var count by rememberSaveable{mutableStateOf(old?.count?.toString()?:"1")}
    var progress by rememberSaveable{mutableStateOf(old?.progress?.toString()?:"0")}
    var confirm by rememberSaveable{mutableStateOf(false)}
    val tracker=type in trackers
    val linkedEntries=if(old!=null && old.type in trackers)book.items.filter{it.tracker==old?.id} else emptyList()
    val linkedDelta=linkedEntries.sumOf{it.planDelta()}
    val foreign=!limit && !wallet && !tracker && code!="IQD"
    val amount=if(wallet && (raw.isBlank()||raw=="0"))0L else convert(raw,if(foreign)rate else "1",!foreign)
    val steps=digits(count).toIntOrNull()
    val done=digits(progress).toLongOrNull()
    val valid=when{
        category->title.isNotBlank() && (key.isNotEmpty() || (categories.keys+incomes.keys+book.custom.map{it.name}).none{it.equals(title.trim(),true)})
        wallet->title.isNotBlank() && amount!=null && (code=="IQD" || number(rate)?.signum()==1)
        limit->amount!=null
        else->amount!=null && (title.isNotBlank() || type in transactions) &&
            (!tracker || (done!=null && done in 0..amount && done+linkedDelta in 0..amount)) &&
            (type!=Type.Installment || (steps!=null && steps in 1..600))
    }
    val unit=if(foreign)code else "IQD"
    val canDelete=when{
        limit->limitKey in book.limits
        wallet->account!=null && book.wallets.size>1 && id!=1L && book.items.none{it.wallet==id || it.destination==id}
        else->old!=null && linkedEntries.isEmpty() && !(old.parent!=0L && old.type==Type.Income)
    }
    ModalBottomSheet(close,sheetState=rememberModalBottomSheetState(skipPartiallyExpanded=true),containerColor=c.surfaceContainerLow,contentColor=c.onSurface,tonalElevation=0.dp){
        Column(Modifier.fillMaxWidth().imePadding().verticalScroll(rememberScrollState()).padding(horizontal=20.dp).padding(bottom=24.dp),
            verticalArrangement=Arrangement.spacedBy(10.dp)){
            Text(when(mode){
                "entry"->if(old==null)tr("New entry","حركة جديدة") else tr("Edit entry","تعديل الحركة")
                "limit"->month(s.month)+" · "+tr("Budget","الميزانية")
                else->tool(mode)
            },fontSize=24.sp,fontWeight=FontWeight.Black)
            if(mode=="entry" && old?.parent.let{it==null || it==0L})
                Choices(listOf(word("Expense"),word("Income")),if(type==Type.Income)1 else 0){
                    type=if(it==0)Type.Expense else Type.Income;tag=if(it==0)"Food" else "Salary"
                }
            if(mode=="debt" && linkedEntries.isEmpty())Choices(listOf(tr("I owe","عليّ"),tr("Owed to me","لي")),if(type==Type.Owed)0 else 1){
                type=if(it==0)Type.Owed else Type.Lent
            }
            if(!wallet && !limit && !category && !tracker){
                Chips(book.wallets.map{word(it.name)+" · "+it.code},book.wallets.indexOf(w)){
                    val next=book.wallets[it];selected=next.id;code=next.code;rate=next.rate
                }
            }
            if(wallet){
                Field(title,tr("Wallet name","اسم المحفظة")){title=it}
                val units=listOf("IQD","USD","EUR")
                Choices(units,units.indexOf(code)){code=units[it];rate=if(it==0)"1" else ""}
                if(code!="IQD")Field(rate,tr("IQD per ","دينار لكل ")+code,true){rate=it}
            }
            if(!category){
                Field(raw,when{
                    wallet->tr("Opening balance in IQD","الرصيد الأولي بالدينار")
                    type==Type.Installment->tr("Monthly payment","القسط الشهري")+" · "+unit
                    else->tr("Amount in ","المبلغ بـ ")+unit
                },true){raw=it}
                if(!wallet)Row(verticalAlignment=Alignment.CenterVertically){
                    Text(if(amount!=null)amount.fmt()+" IQD" else tr("Enter a positive amount","أدخل مبلغاً موجباً"),Modifier.weight(1f),fontSize=14.sp)
                    IconButton({calc=!calc}){Icon(Icons.Filled.Calculate,tr("Calculator","الحاسبة"))}
                }
                if(foreign)Hint("1 "+code+" = "+rate+" IQD")
                if(calc){
                    val ops=listOf("+","−","×","÷")
                    Choices(ops,op){op=it}
                    Field(operand,tr("Second amount","المبلغ الثاني"),true){operand=it}
                    val value=calculate(raw,operand,ops[op],!foreign)
                    OutlinedButton({raw=value!!;calc=false;operand=""},enabled=value!=null){Text("= "+(value?:"—"))}
                }
            }
            if(!wallet && !limit) {
                if(category && key.isNotEmpty())Text(cat(key),fontWeight=FontWeight.Bold)
                else Field(title,when{
                    category->tr("Category name","اسم الفئة")
                    type in transactions->tr("Description (optional)","الوصف (اختياري)")
                    else->tr("Name","الاسم")
                }){title=it}
            }
            if(wallet || category){
                Row(Modifier.fillMaxWidth(),horizontalArrangement=Arrangement.SpaceBetween){
                    accents.forEachIndexed{i,tone->
                        Box(Modifier.size(42.dp).background(tone,CircleShape).clickable{color=i},contentAlignment=Alignment.Center){
                            if(color==i) Icon(Icons.Filled.Check,null,tint=Color.Black)
                        }
                    }
                }
                if(wallet)Choices(listOf(tr("Rings","دوائر"),tr("Tiles","مربعات"),tr("Rays","أشعة")),style){style=it}
                else Row(Modifier.horizontalScroll(rememberScrollState())){
                    glyphs.forEachIndexed{i,icon->
                        IconButton({style=i},Modifier.background(if(style==i)c.primaryContainer else Color.Transparent,CircleShape)){
                            Icon(icon,cat(categories.keys.elementAt(i)))
                        }
                    }
                }
            }
            if(cap || (!limit && !tracker && !wallet && !category)){
                Chips(categoriesList.map{cat(it)},categoriesList.indexOf(tag)){
                    tag=categoriesList[it]
                    if(cap)raw=book.limits[s.month.toString()+"|"+tag]?.toString().orEmpty()
                }
            }
            if(tracker) {
                Field(progress,if(type==Type.Goal)tr("Opening savings · IQD","المدخرات الأولية") else tr("Previously settled · IQD","المسدد سابقاً"),true){progress=it}
                Hint(tr("Opening progress does not change wallet balances. Record new contributions or repayments from the plan.","الرصيد الأولي لا يغيّر أرصدة المحافظ. سجّل الإيداعات أو الدفعات الجديدة من الخطة."))
                if(linkedEntries.isNotEmpty()){
                    Text(tr("Linked progress","التقدم المرتبط")+" · "+show((done?:0)+linkedDelta)+" IQD",fontWeight=FontWeight.Bold)
                    Hint(tr("Remove linked movements from Activity before deleting this plan.","احذف الحركات المرتبطة من الحركات قبل حذف الخطة."))
                }
            }
            if(type==Type.Installment)Field(count,tr("Number of payments (1–600)","عدد الأقساط (١–٦٠٠)"),true){count=it}
            if(!limit && !category && !wallet && (old==null || old.parent==0L)){
                val d=LocalDate.parse(day)
                OutlinedButton({
                    DatePickerDialog(ctx,
                        {_,y,m,n->day=LocalDate.of(y,m+1,n).toString()},d.year,d.monthValue-1,d.dayOfMonth).show()
                },Modifier.fillMaxWidth()){Text((if(type in recurring)tr("First due  ","الاستحقاق الأول  ") else if(tracker)tr("Target date  ","التاريخ المستهدف  ") else "")+date(d))}
                if(type==Type.Salary)Hint(tr("Monthly income posts automatically from this date, including past months.","يُسجّل الدخل تلقائياً من هذا التاريخ بما فيه الأشهر الماضية."))
            }
            Button({
                val name=title.trim()
                val base=amount?:0L
                when{
                    category->{
                        val k=key.ifEmpty{name}
                        update{b->b.copy(custom=b.custom.filterNot{it.name==k}+Category(k,style,color))}
                    }
                    wallet->{
                        val record=Wallet(account?.id?:newId(),name,code,rate,base,color,style)
                        update{b->b.copy(wallets=if(account==null)b.wallets+record else b.wallets.map{if(it.id==id)record else it})}
                    }
                    limit->update{it.copy(limits=it.limits+(limitKey to base))}
                    else->{
                        val record=Item(old?.id?:newId(),type,name.ifEmpty{tag},base,day,tag,selected,old?.parent?:0,
                            steps?:1,done?:0,if(foreign)raw else "",unit,old?.stopped.orEmpty(),if(foreign)rate else "1")
                        update{it.put(record)}
                        if(type in transactions || YearMonth.from(record.day())>s.month)jump(YearMonth.from(record.day()))
                    }
                }
                close()
            },Modifier.fillMaxWidth().heightIn(min=50.dp),enabled=valid){
                Text(if(mode=="limit")tr("Save budget","حفظ الميزانية") else tr("Save","حفظ"))
            }
            if(canDelete) TextButton({confirm=true},Modifier.fillMaxWidth()){
                Text(if(type in recurring)tr("Stop from this month","إيقاف من هذا الشهر") else tr("Delete","حذف"),color=c.error)
            }
        }
    }
    if(confirm)AlertDialog({confirm=false},title={Text(tr("Confirm change","تأكيد التغيير"))},
        text={Text(tr("This cannot be undone. Stopping a schedule keeps recorded payments.","لا يمكن التراجع. تبقى الدفعات المسجلة عند إيقاف الجدول."))},
        confirmButton={TextButton({
            update{b->when{
                wallet->b.copy(wallets=b.wallets.filterNot{it.id==id})
                limit->b.copy(limits=b.limits-limitKey)
                type in recurring->b.put(old!!.copy(stopped=s.month.toString()))
                else->b.copy(items=b.items.filterNot{it.id==id})
            }}
            close()
        }){Text(tr("Confirm","تأكيد"))}},dismissButton={TextButton({confirm=false}){Text(tr("Cancel","إلغاء"))}})
}
@OptIn(ExperimentalMaterial3Api::class)
@Composable private fun MovementEditor(vm:BudgetModel,mode:String,id:Long,close:()->Unit,jump:(YearMonth)->Unit)=with(vm){
    val ctx=LocalContext.current
    val old=if(mode=="movement")book.items.firstOrNull{it.id==id && it.type in movements} else null
    val transfer=mode=="transfer" || old?.type==Type.Transfer
    val plan=if(transfer)null else book.items.firstOrNull{it.id==(if(mode=="planMove")id else old?.tracker) && it.type in trackers}
    if((transfer && book.wallets.size<2) || (!transfer && plan==null)){return@with}
    var selected by rememberSaveable{mutableLongStateOf(old?.wallet?:book.wallets.first().id)}
    val source=book.wallets.first{it.id==selected}
    var dest by rememberSaveable{mutableLongStateOf(old?.destination?.takeIf{it!=0L}?:book.wallets.firstOrNull{it.id!=selected}?.id?:0L)}
    var rate by rememberSaveable{mutableStateOf(old?.rate?:source.rate)}
    var unit by rememberSaveable{mutableStateOf(old?.currency?:source.code)}
    var raw by rememberSaveable{mutableStateOf(old?.let{it.original.ifEmpty{it.amount.toString()}}?:"")}
    var day by rememberSaveable{mutableStateOf(old?.date?:today.toString())}
    var withdraw by rememberSaveable{mutableStateOf(old?.type==Type.SavingsWithdrawal)}
    var confirm by rememberSaveable{mutableStateOf(false)}
    val kind=when{
        transfer->Type.Transfer
        plan?.type==Type.Goal && withdraw->Type.SavingsWithdrawal
        plan?.type==Type.Goal->Type.Saved
        plan?.type==Type.Owed->Type.Repaid
        else->Type.Collected
    }
    val amount=convert(raw,if(unit=="IQD")"1" else rate,unit=="IQD")
    val before=plan?.let{book.planProgress(it,old?.id?:0)}?:0L
    val after=before+(if(kind==Type.SavingsWithdrawal)-(amount?:0) else amount?:0)
    val valid=amount!=null && LocalDate.parse(day)<=today && (if(transfer)dest!=0L && dest!=selected else after in 0..plan!!.amount)
    val destination=book.wallets.firstOrNull{it.id==dest}
    val label=when(kind){
        Type.Transfer->tr("Wallet transfer","تحويل بين المحافظ")
        Type.Saved->tr("Save contribution","إيداع للادخار")
        Type.SavingsWithdrawal->tr("Withdraw savings","سحب المدخرات")
        Type.Repaid->tr("Record repayment","تسجيل السداد")
        else->tr("Record money received","تسجيل المبلغ المستلم")
    }
    ModalBottomSheet(close,sheetState=rememberModalBottomSheetState(skipPartiallyExpanded=true),containerColor=c.surfaceContainerLow,contentColor=c.onSurface,tonalElevation=0.dp){
        Column(Modifier.fillMaxWidth().imePadding().verticalScroll(rememberScrollState()).padding(horizontal=20.dp).padding(bottom=24.dp),
            verticalArrangement=Arrangement.spacedBy(10.dp)){
            Text(label,fontSize=24.sp,fontWeight=FontWeight.Black)
            if(plan!=null){
                Text(plan.title,fontSize=19.sp,fontWeight=FontWeight.Bold)
                Hint(tr("Current progress","التقدم الحالي")+" · "+show(book.planProgress(plan))+" / "+show(plan.amount)+" IQD")
                if(plan.type==Type.Goal)Choices(listOf(tr("Contribute","إيداع"),tr("Withdraw","سحب")),if(withdraw)1 else 0){withdraw=it==1}
            }
            Text(if(transfer || !kind.inflow())tr("From wallet","من المحفظة") else tr("To wallet","إلى المحفظة"),fontWeight=FontWeight.Bold)
            Chips(book.wallets.map{word(it.name)+" · "+it.code},book.wallets.indexOf(source)){
                val next=book.wallets[it]
                if(next.id!=selected){
                    if(next.code!=unit)raw=""
                    selected=next.id;unit=next.code;rate=next.rate
                    if(transfer && dest==selected)dest=book.wallets.first{w->w.id!=selected}.id
                }
            }
            if(transfer){
                val targets=book.wallets.filter{it.id!=selected}
                Text(tr("To wallet","إلى المحفظة"),fontWeight=FontWeight.Bold)
                Chips(targets.map{word(it.name)+" · "+it.code},targets.indexOfFirst{it.id==dest}){dest=targets[it].id}
            }
            Field(raw,tr("Amount in ","المبلغ بـ ")+unit,true){raw=it}
            if(unit!="IQD")Field(rate,tr("IQD per ","دينار لكل ")+unit,true){rate=it}
            Hint(if(amount==null)tr("Enter a positive amount","أدخل مبلغاً موجباً") else show(amount)+" IQD")
            if(transfer && amount!=null && destination!=null && destination.code!="IQD" && !hidden){
                val converted=amount.toBigDecimal().divide(number(destination.rate)!!,2,RoundingMode.HALF_UP)
                Hint(tr("Destination estimate: ","تقدير المحفظة المستلمة: ")+converted.toPlainString()+" "+destination.code)
            }
            if(plan!=null && amount!=null){
                Text(tr("Progress after movement","التقدم بعد الحركة")+" · "+show(after)+" / "+show(plan.amount)+" IQD",
                    color=if(after in 0..plan.amount)c.primary else c.error,fontWeight=FontWeight.Bold)
            }
            val d=LocalDate.parse(day)
            OutlinedButton({
                DatePickerDialog(ctx,{_,y,m,n->day=LocalDate.of(y,m+1,n).toString()},d.year,d.monthValue-1,d.dayOfMonth)
                    .apply{datePicker.maxDate=today.atStartOfDay(ZoneId.systemDefault()).toInstant().toEpochMilli()}.show()
            },Modifier.fillMaxWidth()){Text(date(d))}
            Hint(if(transfer)tr("One movement updates both wallets. Income and spending totals are unchanged. Record any fee separately.",
                "تحدّث حركة واحدة المحفظتين دون تغيير الدخل أو الإنفاق. سجّل الرسوم بشكل منفصل.")
                else tr("This changes wallet balance and plan progress together, without creating ordinary income or spending.",
                    "تحدّث هذه الحركة رصيد المحفظة وتقدم الخطة معاً دون احتسابها كدخل أو إنفاق اعتيادي."))
            Button({
                val record=Item(old?.id?:newId(),kind,plan?.title?:kind.name,amount!!,day,kind.name,
                    wallet=selected,original=if(unit=="IQD")"" else raw,currency=unit,rate=if(unit=="IQD")"1" else rate,
                    destination=if(transfer)dest else 0,tracker=plan?.id?:0)
                update{it.put(record)}
                jump(YearMonth.from(record.day()));close()
            },Modifier.fillMaxWidth().heightIn(min=50.dp),enabled=valid){Text(tr("Save movement","حفظ الحركة"))}
            if(old!=null)TextButton({confirm=true},Modifier.fillMaxWidth()){Text(tr("Delete movement","حذف الحركة"),color=c.error)}
        }
    }
    if(confirm && old!=null)AlertDialog({confirm=false},title={Text(tr("Delete movement?","حذف الحركة؟"))},
        text={Text(tr("This reverses the changes to wallets and linked progress.","سيتم عكس التغييرات في المحافظ والتقدم المرتبط."))},
        confirmButton={TextButton({
            update{b->b.copy(items=b.items.filterNot{it.id==old.id})};close()
        },enabled=plan==null || before in 0..plan.amount){Text(tr("Delete","حذف"))}},
        dismissButton={TextButton({confirm=false}){Text(tr("Cancel","إلغاء"))}})
}
@Composable private fun Preferences(vm:BudgetModel,toggle:()->Unit)=with(vm){
    val ctx=LocalContext.current
    val request=androidx.activity.compose.rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()){
        reminders=it;settings()
    }
    Title(tr("Appearance","المظهر"))
    Choices(if(arabic)listOf("النظام","فاتح","داكن","OLED") else listOf("System","Light","Dark","OLED"),theme){theme=it;settings()}
    if(Build.VERSION.SDK_INT>=31)SwitchLine(tr("Wallpaper colors","ألوان الخلفية"),dynamic){dynamic=it;settings()}
    Choices(listOf("English","العربية"),if(arabic)1 else 0){arabic=it==1;settings()}
    SwitchLine(tr("Hide balances","إخفاء الأرصدة"),hidden){hidden=it;settings()}
    SwitchLine(tr("Biometric or device lock","البصمة أو قفل الجهاز"),locked){toggle()}
    Hint(tr("Locks when the app leaves the screen. Widgets hide amounts while enabled.","يُقفل عند المغادرة وتُخفى المبالغ في الويدجت."))
    SwitchLine(tr("Payment reminders","تذكيرات الدفع"),reminders){
        if(it && Build.VERSION.SDK_INT>=33)request.launch(android.Manifest.permission.POST_NOTIFICATIONS)
        else {reminders=it;settings()}
    }
    Hint(tr("Checks for unpaid bills due today or tomorrow. Android may delay reminders.","يتحقق من دفعات اليوم والغد. قد يؤخر النظام التنبيهات."))
}
@Composable private fun SwitchLine(label:String,value:Boolean,onChange:(Boolean)->Unit) {
    Row(Modifier.fillMaxWidth().padding(vertical=6.dp),verticalAlignment=Alignment.CenterVertically){
        Text(label,Modifier.weight(1f));Switch(value,onChange)
    }
}
@Composable private fun Backups(vm:BudgetModel)=with(vm){
    val json=androidx.activity.compose.rememberLauncherForActivityResult(ActivityResultContracts.CreateDocument("application/json")){uri->uri?.let{write(it,false)}}
    val csv=androidx.activity.compose.rememberLauncherForActivityResult(ActivityResultContracts.CreateDocument("text/csv")){uri->uri?.let{write(it,true)}}
    val picker=androidx.activity.compose.rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()){uri->uri?.let{read(it)}}
    Hint(tr("Exports are unencrypted. Keep these files private. Only JSON restores a full ledger.","الملفات غير مشفرة. احتفظ بها بسرية. الاستعادة الكاملة من JSON فقط."))
    Button({json.launch("FluxBudget-$today.json")},Modifier.fillMaxWidth()){Text(tr("Save JSON backup","حفظ نسخة JSON"))}
    FilledTonalButton({csv.launch("Transactions-$today.csv")},Modifier.fillMaxWidth()){Text(tr("Export transactions to CSV","تصدير الحركات CSV"))}
    OutlinedButton({picker.launch(arrayOf("*/*"))},Modifier.fillMaxWidth()){Text(tr("Restore backup","استعادة نسخة"))}
    pending?.let { snapshot->
        AlertDialog({pending=null},title={Text(tr("Replace current records?","استبدال السجلات الحالية؟"))},
            text={Text(snapshot.items.size.toString()+tr(" records. Current wallets, limits and entries will be replaced."," سجل. سيتم استبدال المحافظ والحدود والحركات."))},
            confirmButton={TextButton({pending=null;update{snapshot}}){Text(tr("Replace","استبدال"))}},
            dismissButton={TextButton({pending=null}){Text(tr("Cancel","إلغاء"))}})
    }
}
