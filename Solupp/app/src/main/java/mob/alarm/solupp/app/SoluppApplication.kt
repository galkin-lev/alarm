package mob.alarm.solupp.app


import android.app.Application
import android.util.Log
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.cancel
import kotlinx.coroutines.launch
import org.koin.android.ext.koin.androidContext
import org.koin.core.context.startKoin
import org.koin.java.KoinJavaComponent.get
import mob.alarm.solupp.core.di.appModule
import mob.alarm.solupp.features.common.data.DefaultDataInitializer

class SoluppApplication : Application() {
    private val applicationScope = CoroutineScope(Dispatchers.IO)

    override fun onCreate() {
        super.onCreate()

        startKoin {
            androidContext(this@SoluppApplication)
            modules(appModule)
        }

        // ✅ Initialize default data
        applicationScope.launch {
            try {
                val initializer: DefaultDataInitializer = get(DefaultDataInitializer::class.java)
                initializer.initialize()
            } catch (e: Exception) {
                Log.d("Initialize", "catch - initialization failed, e:" + e.cause + e.message + e.toString())
                e.printStackTrace()
            }
        }
    }

    override fun onTerminate() {
        super.onTerminate()
        applicationScope.cancel()
    }
}