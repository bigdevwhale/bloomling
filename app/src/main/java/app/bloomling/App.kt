package app.bloomling

import android.app.Application
import android.content.Context
import app.bloomling.data.Store
import app.bloomling.domain.Catalog
import app.bloomling.domain.Lang
import app.bloomling.widget.Widget
import app.bloomling.work.Remind
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob

class App : Application() {
    val scope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)
    lateinit var store: Store
        private set

    override fun onCreate() {
        super.onCreate()
        Lang.ru = resources.configuration.locales[0].language == "ru"
        Catalog.load(this)
        store = Store(this, scope)
        store.onChange = { Widget.refresh(this) }
        if (!BuildConfig.DEMO) Remind.schedule(this, store.now())
    }
}

val Context.app: App get() = applicationContext as App
val Context.store: Store get() = app.store
