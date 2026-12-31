package com.flux.budget

import android.app.Application
import android.content.Context
import android.database.sqlite.SQLiteDatabase
import android.net.Uri
import android.util.AtomicFile
import androidx.compose.runtime.*
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.*
import java.io.File
import java.time.*

fun Context.preferences()=getSharedPreferences("appearance",Context.MODE_PRIVATE)

object Storage {
    private fun migrate(ctx:Context):Book {
        val file=ctx.getDatabasePath("budget.db")
        if(!file.exists())return Book()
        val items=mutableListOf<Item>()
        val caps=mutableMapOf<String,Long>()
        SQLiteDatabase.openDatabase(file.path,null,SQLiteDatabase.OPEN_READONLY).use{db->
            db.rawQuery("SELECT id,kind,name,amount,day,category,bill FROM entries",null).use {
                while(it.moveToNext())items.add(Item(it.getLong(0),Type.valueOf(it.getString(1)),it.getString(2),
                    it.getLong(3),it.getString(4),it.getString(5),parent=if(it.isNull(6))0 else it.getLong(6)))
            }
            db.rawQuery("SELECT month,amount FROM limits",null).use {
                while(it.moveToNext())caps[it.getString(0)]=it.getLong(1)
            }
        }
        return Book(items=items,limits=caps)
    }

    @Synchronized fun update(ctx:Context,change:(Book)->Book={it}):Book {
        val path=File(ctx.filesDir,"ledger-v2.json")
        val file=AtomicFile(path)
        val before=if(path.exists())restore(file.readFully().decodeToString()) else migrate(ctx)
        val after=change(before).accruals(LocalDate.now()).validate()
        if(!path.exists() || after!=before) {
            val bytes=after.backup().encodeToByteArray()
            require(bytes.size<=32_000_000)
            val out=file.startWrite()
            try { out.write(bytes);file.finishWrite(out) }
            catch(e:Exception){file.failWrite(out);throw e}
        }
        return after
    }
}

class BudgetModel(val app:Application):AndroidViewModel(app) {
    private val prefs=app.preferences()
    var book by mutableStateOf(Book())
        private set
    var loaded by mutableStateOf(false)
    var theme by mutableIntStateOf(prefs.getInt("theme",0))
    var dynamic by mutableStateOf(prefs.getBoolean("dynamic",android.os.Build.VERSION.SDK_INT>=31))
    var arabic by mutableStateOf(prefs.getBoolean("ar",java.util.Locale.getDefault().language=="ar"))
    var hidden by mutableStateOf(prefs.getBoolean("hidden",false))
    var locked by mutableStateOf(prefs.getBoolean("lock",false))
    var reminders by mutableStateOf(prefs.getBoolean("reminders",false))
    var pending by mutableStateOf<Book?>(null)
    var message by mutableStateOf("")
    var today by mutableStateOf(LocalDate.now())
    private val io=java.util.concurrent.Executors.newSingleThreadExecutor().asCoroutineDispatcher()
    override fun onCleared(){io.close()}
    fun settings(){
        prefs.edit().putInt("theme",theme).putBoolean("dynamic",dynamic).putBoolean("ar",arabic)
            .putBoolean("hidden",hidden).putBoolean("lock",locked).putBoolean("reminders",reminders).apply()
        BudgetWidget.redraw(app,book)
    }
    fun update(change:(Book)->Book={it}) {
        today=LocalDate.now()
        viewModelScope.launch {
            try {
                book=withContext(io){Storage.update(app,change)}
                loaded=true
                BudgetWidget.redraw(app,book)
            } catch(e:Exception){message=tr("Could not save or load data","تعذر حفظ البيانات أو تحميلها")}
        }
    }
    fun tr(en:String,ar:String)=if(arabic) ar else en
    fun write(uri:Uri,csv:Boolean) {
        val snapshot=book
        viewModelScope.launch {
            message=try {
                withContext(io){
                    app.contentResolver.openOutputStream(uri,"wt")!!.bufferedWriter().use{
                        it.write(if(csv)snapshot.csv() else snapshot.backup())
                    }
                }
                tr("File saved","تم حفظ الملف")
            } catch(e:Exception){tr("Export failed","فشل التصدير")}
        }
    }
    fun read(uri:Uri){
        viewModelScope.launch {
            try {
                pending=withContext(io){
                    val text=StringBuilder()
                    app.contentResolver.openInputStream(uri)!!.bufferedReader().use { r->
                        val buffer=CharArray(8192)
                        while(true){
                            val n=r.read(buffer)
                            if(n<0)break
                            require(text.length+n<=32_000_000)
                            text.append(buffer,0,n)
                        }
                    }
                    restore(text.toString())
                }
            } catch(e:Exception){message=tr("Invalid or unreadable backup","ملف غير صالح أو غير قابل للقراءة")}
        }
    }
}
