package com.example.data.remote

import com.squareup.moshi.Moshi
import com.squareup.moshi.kotlin.reflect.KotlinJsonAdapterFactory
import okhttp3.OkHttpClient
import okhttp3.logging.HttpLoggingInterceptor
import retrofit2.Response
import retrofit2.Retrofit
import retrofit2.converter.moshi.MoshiConverterFactory
import retrofit2.http.Body
import retrofit2.http.GET
import retrofit2.http.POST
import retrofit2.http.Path
import retrofit2.http.Query
import java.util.concurrent.TimeUnit

interface CivicNexusApi {

    @GET("health")
    suspend fun healthCheck(): Response<HealthResponse>

    @GET("api/panchayats")
    suspend fun getPanchayats(): Response<List<PanchayatDto>>

    @GET("api/panchayats/{id}")
    suspend fun getPanchayatById(@Path("id") id: String): Response<PanchayatDto>

    @GET("api/issues")
    suspend fun getIssues(@Query("panchayat_id") panchayatId: String? = null): Response<List<IssueDto>>

    @POST("api/issues")
    suspend fun createIssue(@Body body: CreateIssueRequest): Response<IssueDto>

    @GET("api/priority")
    suspend fun getPriorityQueue(@Query("panchayat_id") panchayatId: String): Response<List<Map<String, Any>>>

    @GET("api/recurring-problems")
    suspend fun getRecurringProblems(@Query("panchayat_id") panchayatId: String): Response<List<Map<String, Any>>>

    @GET("api/hotspots")
    suspend fun getHotspots(@Query("panchayat_id") panchayatId: String): Response<List<Map<String, Any>>>

    @GET("api/predictions")
    suspend fun getPredictions(@Query("panchayat_id") panchayatId: String): Response<List<Map<String, Any>>>

    @GET("api/works")
    suspend fun getGovernmentWorks(@Query("panchayat_id") panchayatId: String): Response<List<Map<String, Any>>>

    @POST("api/resolver-match")
    suspend fun matchResolvers(@Body body: ResolverMatchRequest): Response<List<Map<String, Any>>>

    @POST("api/evidence")
    suspend fun uploadEvidence(@Body body: EvidenceAnalyseRequest): Response<Map<String, Any>>

    @POST("api/evidence/analyse")
    suspend fun analyseEvidence(@Body body: EvidenceAnalyseRequest): Response<Map<String, Any>>

    @POST("api/verification")
    suspend fun submitVerification(@Body body: VerificationSubmitRequest): Response<Map<String, Any>>

    @POST("api/decisionlab/simulate")
    suspend fun simulateDecisionLab(@Body body: DecisionLabSimulateRequest): Response<DecisionLabSimulateResponse>

    @GET("api/decisionlab/scenarios")
    suspend fun getDecisionScenarios(): Response<List<Map<String, Any>>>

    @GET("api/decisionlab/scenarios/{id}")
    suspend fun getDecisionScenarioById(@Path("id") id: String): Response<Map<String, Any>>

    @GET("api/reports/village-priority")
    suspend fun getVillagePriorityReport(@Query("panchayat_id") panchayatId: String): Response<VillagePriorityReportDto>

    @GET("api/data-sources")
    suspend fun getDataSources(): Response<List<Map<String, Any>>>

    @GET("api/emergency-contacts")
    suspend fun getEmergencyContacts(): Response<List<Map<String, Any>>>

    @POST("api/auth/login-password")
    suspend fun loginWithPassword(@Body body: Map<String, String>): Response<Map<String, Any>>

    @POST("api/auth/register")
    suspend fun registerUser(@Body body: Map<String, Any>): Response<Map<String, Any>>

    @POST("api/auth/request-otp")
    suspend fun requestOtp(@Body body: Map<String, String>): Response<Map<String, Any>>

    @POST("api/auth/verify-otp")
    suspend fun verifyOtp(@Body body: Map<String, String>): Response<Map<String, Any>>

    @POST("api/auth/logout")
    suspend fun logoutSession(): Response<Map<String, Any>>

    @GET("api/gram-sabha")
    suspend fun getGramSabha(@Query("panchayat_id") panchayatId: String): Response<List<Map<String, Any>>>

    @GET("api/gpdp-suggestions")
    suspend fun getGpdpSuggestions(@Query("panchayat_id") panchayatId: String): Response<List<Map<String, Any>>>

    @POST("api/gpdp-suggestions")
    suspend fun createGpdpSuggestion(@Body body: Map<String, String>): Response<Map<String, Any>>

    @GET("api/announcements")
    suspend fun getAnnouncements(@Query("panchayat_id") panchayatId: String): Response<List<Map<String, Any>>>

    companion object {
        fun create(baseUrlInterceptor: DynamicBaseUrlInterceptor): CivicNexusApi {
            val logging = HttpLoggingInterceptor().apply {
                level = HttpLoggingInterceptor.Level.BASIC
            }
            val client = OkHttpClient.Builder()
                .addInterceptor(baseUrlInterceptor)
                .addInterceptor(logging)
                .connectTimeout(4, TimeUnit.SECONDS)
                .readTimeout(6, TimeUnit.SECONDS)
                .writeTimeout(6, TimeUnit.SECONDS)
                .build()

            val moshi = Moshi.Builder()
                .addLast(KotlinJsonAdapterFactory())
                .build()

            return Retrofit.Builder()
                .baseUrl("http://10.0.2.2:8000/")
                .client(client)
                .addConverterFactory(MoshiConverterFactory.create(moshi))
                .build()
                .create(CivicNexusApi::class.java)
        }
    }
}
