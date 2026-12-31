package com.flux.budget

import android.app.*
import android.appwidget.*
import android.content.*
import android.widget.RemoteViews
import android.content.pm.PackageManager
import android.os.Build
import androidx.work.*
import java.time.*
import java.util.concurrent.TimeUnit

class BudgetWidget:AppWidgetProvider() {
    override fun onUpdate(context:Context,manager:AppWidgetManager,ids:IntArray){
        val pending=goAsync()
        Thread { try { redraw(context,Storage.update(context)) } finally {pending.finish()} }.start()
    }
    companion object {
        fun redraw(ctx:Context,book:Book) {
            val manager=AppWidgetManager.getInstance(ctx)
            val ids=manager.getAppWidgetIds(ComponentName(ctx,BudgetWidget::class.java))
            if(ids.isEmpty())return
            val prefs=ctx.preferences()
            val ar=prefs.getBoolean("ar",java.util.Locale.getDefault().language=="ar")
            val hide=prefs.getBoolean("hidden",false)||prefs.getBoolean("lock",false)
            val s=Summary(book,YearMonth.now())
            val rv=RemoteViews(ctx.packageName,R.layout.widget)
            val value=if(s.limit>0)s.limit-s.spent else s.income-s.spent
            val label=if(s.limit>0) (if(ar)"المتبقي" else "Left") else if(ar)"الصافي" else "Net"
            rv.setTextViewText(R.id.remaining,if(hide)"Flux Budget" else label+"  "+value.fmt()+" IQD")
            rv.setTextViewText(R.id.wallets,if(hide)"••••" else book.wallets.joinToString(" · "){
                (if(ar && it.name=="Cash")"نقد" else it.name)+" "+book.balance(it,LocalDate.now()).fmt()
            })
            rv.setTextViewText(R.id.add,if(ar)"＋ إضافة مصروف" else "＋ Add expense")
            rv.setOnClickPendingIntent(R.id.summary,openApp(ctx,false))
            rv.setOnClickPendingIntent(R.id.add,openApp(ctx,true))
            manager.updateAppWidget(ids,rv)
        }
    }
}
private fun openApp(ctx:Context,add:Boolean)=PendingIntent.getActivity(ctx,if(add)1 else 0,
    Intent(ctx,MainActivity::class.java).putExtra("quick",add).addFlags(Intent.FLAG_ACTIVITY_CLEAR_TOP),
    PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT)

class DailyWorker(val ctx:Context,args:WorkerParameters):Worker(ctx,args){
    override fun doWork():Result {
        val prefs=ctx.preferences()
        val today=LocalDate.now()
        val b=try{Storage.update(ctx)}catch(e:Exception){return Result.retry()}
        BudgetWidget.redraw(ctx,b)
        if(!prefs.getBoolean("reminders",false) || prefs.getString("notified","")==today.toString())return Result.success()
        if(Build.VERSION.SDK_INT>=33 && ctx.checkSelfPermission(android.Manifest.permission.POST_NOTIFICATIONS)!=PackageManager.PERMISSION_GRANTED)return Result.success()
        val due=(0L..1L).any { offset->
            val d=today.plusDays(offset)
            val s=Summary(b,YearMonth.from(d))
            s.plans.any{it.type!=Type.Salary && it.due(s.month)==d && s.paid(it)==null}
        }
        if(due){
            val ar=prefs.getBoolean("ar",java.util.Locale.getDefault().language=="ar")
            val manager=ctx.getSystemService(NotificationManager::class.java)
            manager.createNotificationChannel(NotificationChannel("due",if(ar)"التذكيرات" else "Reminders",NotificationManager.IMPORTANCE_DEFAULT))
            manager.notify(101,Notification.Builder(ctx,"due").setSmallIcon(R.drawable.alert)
                .setContentTitle("Flux Budget").setContentText(if(ar)"دفعة مستحقة اليوم أو غداً" else "A payment is due today or tomorrow")
                .setAutoCancel(true).setContentIntent(openApp(ctx,false)).build())
            prefs.edit().putString("notified",today.toString()).apply()
        }
        return Result.success()
    }
}
fun schedule(ctx:Context) {
    WorkManager.getInstance(ctx).enqueueUniquePeriodicWork("paydays",ExistingPeriodicWorkPolicy.KEEP,
        PeriodicWorkRequestBuilder<DailyWorker>(6,TimeUnit.HOURS).build())
}
