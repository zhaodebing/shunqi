# http://developer.android.com/guide/developing/tools/proguard.html

-dontwarn **

# 任务栈监听：接口方法由系统通过 Binder 调过来，R8 看不到调用点，必须整体保留
-keep class li.gkd.app.priv.CompatTaskStackListener { *; }
