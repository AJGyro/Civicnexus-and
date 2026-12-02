package com.example.data.remote

import okhttp3.HttpUrl.Companion.toHttpUrlOrNull
import okhttp3.Interceptor
import okhttp3.Response
import java.util.concurrent.atomic.AtomicReference

class DynamicBaseUrlInterceptor(initialUrl: String) : Interceptor {

    private val currentBaseUrl = AtomicReference(initialUrl.trim().trimEnd('/'))

    fun setBaseUrl(newUrl: String) {
        val cleaned = newUrl.trim().trimEnd('/')
        if (cleaned.isNotEmpty()) {
            currentBaseUrl.set(cleaned)
        }
    }

    fun getBaseUrl(): String = currentBaseUrl.get()

    override fun intercept(chain: Interceptor.Chain): Response {
        val original = chain.request()
        val targetBase = currentBaseUrl.get().toHttpUrlOrNull()
        if (targetBase != null) {
            val newUrl = original.url.newBuilder()
                .scheme(targetBase.scheme)
                .host(targetBase.host)
                .port(targetBase.port)
                .build()
            val updatedRequest = original.newBuilder().url(newUrl).build()
            return chain.proceed(updatedRequest)
        }
        return chain.proceed(original)
    }
}
