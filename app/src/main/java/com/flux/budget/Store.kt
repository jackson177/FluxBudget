package com.flux.budget

import android.app.Application
import android.content.ContentValues
import android.database.sqlite.SQLiteDatabase
import android.database.sqlite.SQLiteOpenHelper
import androidx.compose.runtime.*
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.*
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import java.time.LocalDate
import java.time.YearMonth

private class Database(app:Application):SQLiteOpenHelper(app,"budget.db",null,1) {
    override fun onCreate(db:SQLiteDatabase) {
        db.execSQL("""CREATE TABLE entries(id INTEGER PRIMARY KEY AUTOINCREMENT,kind TEXT NOT NULL,
            name TEXT NOT NULL, amount INTEGER NOT NULL CHECK(amount>0),day TEXT NOT NULL,
            category TEXT NOT NULL, bill INTEGER)""")
        db.execSQL("CREATE UNIQUE INDEX paid_once ON entries(bill,substr(day,1,7)) WHERE bill IS NOT NULL")
        db.execSQL("CREATE TABLE limits(month TEXT PRIMARY KEY, amount INTEGER NOT NULL)")
    }
    override fun onUpgrade(db:SQLiteDatabase,old:Int,new:Int) = Unit
}

class BudgetModel(app:Application):AndroidViewModel(app) {
    private val db = Database(app)
    private val prefs = app.getSharedPreferences("appearance",0)
    private val lock = Mutex()
    var theme by mutableIntStateOf(prefs.getInt("theme",0))
        private set
    var dynamic by mutableStateOf(prefs.getBoolean("dynamic",false))
        private set
    var entries by mutableStateOf(emptyList<Entry>())
        private set
    var limits by mutableStateOf(emptyMap<YearMonth,Long>())
        private set
    var loaded by mutableStateOf(false)
    var error by mutableStateOf(false)

    init { refresh() }

    fun appearance(mode:Int,palette:Boolean) {
        theme=mode
        dynamic=palette
        prefs.edit().putInt("theme",mode).putBoolean("dynamic",palette).apply()
    }
    private fun refresh(change:SQLiteDatabase.()->Unit = {}) {
        viewModelScope.launch {
            lock.withLock {
                try {
                    val snapshot = withContext(Dispatchers.IO) {
                        val sql=db.writableDatabase
                        sql.change()
                        val items=mutableListOf<Entry>()
                        sql.rawQuery("SELECT id,kind,name,amount,day,category,bill FROM entries",null).use {
                            while(it.moveToNext()) items.add(Entry(it.getLong(0),Kind.valueOf(it.getString(1)),
                                it.getString(2),it.getLong(3),LocalDate.parse(it.getString(4)),it.getString(5),
                                if(it.isNull(6)) null else it.getLong(6)))
                        }
                        val caps=mutableMapOf<YearMonth,Long>()
                        sql.rawQuery("SELECT month,amount FROM limits",null).use {
                            while(it.moveToNext()) caps[YearMonth.parse(it.getString(0))]=it.getLong(1)
                        }
                        items to caps
                    }
                    entries=snapshot.first
                    limits=snapshot.second
                    loaded=true
                } catch(e:android.database.SQLException) { error=true }
            }
        }
    }
    fun retry() { error=false; refresh() }
    fun setLimit(month:YearMonth,amount:Long) = refresh {
        if(amount==0L) delete("limits","month=?",arrayOf(month.toString()))
        else execSQL("INSERT OR REPLACE INTO limits VALUES (?,?)",arrayOf(month.toString(),amount))
    }
    fun save(e:Entry) = refresh {
        val values=ContentValues().apply {
            put("name",e.name); put("amount",e.amount); put("day",e.date.toString())
            put("kind",e.kind.name); put("category",e.category); put("bill",e.bill)
        }
        if(e.id!=0L) update("entries",values,"id=?",arrayOf(e.id.toString()))
        else if(e.bill!=null) insertWithOnConflict("entries",null,values,SQLiteDatabase.CONFLICT_IGNORE)
        else insertOrThrow("entries",null,values)
    }
    fun remove(e:Entry) = refresh { delete("entries","id=?",arrayOf(e.id.toString())) }
}
