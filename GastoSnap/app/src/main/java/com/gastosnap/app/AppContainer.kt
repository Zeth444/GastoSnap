package com.gastosnap.app

import android.content.Context
import com.gastosnap.app.data.local.SessionStore
import com.gastosnap.app.data.remote.NetworkModule
import com.gastosnap.app.data.repository.AuthRepository
import com.gastosnap.app.data.repository.GastoRepository
import java.io.File
import java.util.concurrent.TimeUnit

class AppContainer(context: Context) {
    private val appContext = context.applicationContext

    val sessionStore = SessionStore(appContext)
    private val api = NetworkModule.createApi(sessionStore)

    val authRepository = AuthRepository(api, sessionStore)
    val gastoRepository = GastoRepository(api, sessionStore)

    val capturasDir: File = File(appContext.cacheDir, "capturas").apply { mkdirs() }

    init {
        val limite = System.currentTimeMillis() - TimeUnit.DAYS.toMillis(1)
        capturasDir.listFiles()?.filter { it.lastModified() < limite }?.forEach { it.delete() }
    }
}
