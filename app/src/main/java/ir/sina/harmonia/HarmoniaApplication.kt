package ir.sina.harmonia

import android.app.Application
import ir.sina.harmonia.di.appModule
import org.koin.android.ext.koin.androidContext
import org.koin.core.context.startKoin

class HarmoniaApplication : Application() {
    override fun onCreate() {
        super.onCreate()
        startKoin {
            androidContext(this@HarmoniaApplication)
            modules(appModule)
        }
    }
}
