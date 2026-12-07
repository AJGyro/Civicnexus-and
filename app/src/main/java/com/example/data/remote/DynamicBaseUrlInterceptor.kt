package com.example.data.remote

import okhttp3.HttpUrl.Companion.toHttpUrlOrNull
import okhttp3.Interceptor
import okhttp3.Response
import java.util.concurrent.atomic.AtomicReference

class DynamicBaseUrlInterceptor(initialUrl: String) : Interceptor {

    private val currentBaseUrl = AtomicReference(initialUrl.trim().trimEnd('/'))
    private val activePanchayatId = AtomicReference<String?>(null)
    private val activeUserRole = AtomicReference<String?>(null)
    private val activeUserId = AtomicReference<String?>(null)
    private val activeAuthToken = AtomicReference<String?>(null)

    fun setBaseUrl(newUrl: String) {
        val cleaned = newUrl.trim().trimEnd('/')
        if (cleaned.isNotEmpty()) {
            currentBaseUrl.set(cleaned)
        }
    }

    fun setGovernanceContext(panchayatId: String?, userRole: String?, userId: String?) {
        activePanchayatId.set(panchayatId?.takeIf { it.isNotBlank() })
        activeUserRole.set(userRole?.takeIf { it.isNotBlank() })
        activeUserId.set(userId?.takeIf { it.isNotBlank() })
    }

    fun setAuthToken(token: String?) {
        activeAuthToken.set(token?.takeIf { it.isNotBlank() })
    }

    fun getBaseUrl(): String = currentBaseUrl.get()

    override fun intercept(chain: Interceptor.Chain): Response {
        val original = chain.request()
        val targetBase = currentBaseUrl.get().toHttpUrlOrNull()
        val reqBuilder = original.newBuilder()
        if (targetBase != null) {
            val newUrl = original.url.newBuilder()
                .scheme(targetBase.scheme)
                .host(targetBase.host)
                .port(targetBase.port)
                .build()
            reqBuilder.url(newUrl)
        }
        activeAuthToken.get()?.let { reqBuilder.header("Authorization", "Bearer $it") }
        activePanchayatId.get()?.let { reqBuilder.header("X-Panchayat-Id", it) }
        activeUserRole.get()?.let { reqBuilder.header("X-User-Role", it) }
        activeUserId.get()?.let { reqBuilder.header("X-User-Id", it) }
        return chain.proceed(reqBuilder.build())
    }
}
