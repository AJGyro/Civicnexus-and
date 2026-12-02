package com.example

import android.app.Application
import com.example.data.local.CivicNexusDatabase
import com.example.data.local.SettingsDataStore
import com.example.data.remote.CivicNexusApi
import com.example.data.remote.DynamicBaseUrlInterceptor
import com.example.data.repository.CivicNexusRepository
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch

class AppContainer(application: Application) {
    val database: CivicNexusDatabase = CivicNexusDatabase.getInstance(application)
    val settings: SettingsDataStore = SettingsDataStore(application)
    val baseUrlInterceptor: DynamicBaseUrlInterceptor =
        DynamicBaseUrlInterceptor(SettingsDataStore.DEFAULT_SERVER_URL)
    val api: CivicNexusApi = CivicNexusApi.create(baseUrlInterceptor)
    val repository: CivicNexusRepository = CivicNexusRepository(
        dao = database.dao(),
        settings = settings,
        api = api,
        baseUrlInterceptor = baseUrlInterceptor,
        appContext = application.applicationContext
    )
}

class CivicNexusApp : Application() {
    lateinit var container: AppContainer
        private set

    private val appScope = CoroutineScope(SupervisorJob() + Dispatchers.IO)

    override fun onCreate() {
        super.onCreate()
        container = AppContainer(this)
        appScope.launch {
            container.repository.initialize()
        }
    }
}
