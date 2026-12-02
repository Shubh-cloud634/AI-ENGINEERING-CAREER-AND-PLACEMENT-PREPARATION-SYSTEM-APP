package com.placementstudio.app.network

import okhttp3.Cookie
import okhttp3.CookieJar
import okhttp3.HttpUrl
import okhttp3.MultipartBody
import okhttp3.OkHttpClient
import org.json.JSONObject
import retrofit2.HttpException
import retrofit2.Retrofit
import retrofit2.converter.gson.GsonConverterFactory
import retrofit2.http.*
import java.util.concurrent.TimeUnit

interface PlacementApiService {

    // Auth
    @POST("api/auth/login")
    suspend fun login(@Body body: LoginRequest): AuthResponse

    @POST("api/auth/register")
    suspend fun register(@Body body: RegisterRequest): AuthResponse

    @GET("api/auth/me")
    suspend fun me(): AuthResponse

    @POST("api/auth/logout")
    suspend fun logout(): Map<String, Boolean>

    // Profile & Dashboard
    @GET("api/dashboard")
    suspend fun dashboard(): DashboardDto

    @PUT("api/profile")
    suspend fun updateProfile(@Body body: ProfileUpdateRequest): UserProfileDto

    // Resumes
    @GET("api/resumes")
    suspend fun listResumes(): List<ResumeRecordDto>

    @POST("api/resumes/analyze")
    suspend fun analyzeResume(@Body body: ResumeAnalyzeRequest): ResumeRecordDto

    @Multipart
    @POST("api/resumes/parse")
    suspend fun parseResumeFile(@Part file: MultipartBody.Part): ResumeParseResponse

    // Mock Interviews
    @GET("api/interviews/status")
    suspend fun interviewStatus(): InterviewStatusDto

    @GET("api/interviews")
    suspend fun listInterviews(): List<InterviewSessionDto>

    @POST("api/interviews/start")
    suspend fun startInterview(@Body body: StartInterviewRequest): InterviewSessionDto

    @POST("api/interviews/{sessionId}/answer")
    suspend fun submitAnswer(
        @Path("sessionId") sessionId: Int,
        @Body body: AnswerRequest
    ): InterviewSessionDto

    // Quizzes
    @GET("api/quizzes/topics")
    suspend fun quizTopics(): List<String>

    @POST("api/quizzes/start")
    suspend fun startQuiz(@Body body: QuizStartRequest): QuizSessionDto

    @POST("api/quizzes/{quizId}/submit")
    suspend fun submitQuiz(
        @Path("quizId") quizId: Int,
        @Body body: QuizSubmitRequest
    ): QuizResultDto

    // Coding
    @GET("api/coding")
    suspend fun codingProblems(): List<CodingProblemDto>

    // AI Coach & Models
    @POST("api/coach")
    suspend fun askCoach(@Body body: CoachRequest): CoachResponse

    @GET("api/models")
    suspend fun listModels(): ModelsListDto
}

object ApiClient {
    private const val BASE_URL = "https://placementstudio-api.onrender.com/"

    @Volatile
    var csrfToken: String = ""

    private val cookieStore = mutableMapOf<String, List<Cookie>>()

    private val cookieJar = object : CookieJar {
        override fun saveFromResponse(url: HttpUrl, cookies: List<Cookie>) {
            val existing = cookieStore[url.host]?.toMutableList() ?: mutableListOf()
            for (c in cookies) {
                existing.removeAll { it.name == c.name }
                if (c.value.isNotEmpty()) existing.add(c)
            }
            cookieStore[url.host] = existing
        }

        override fun loadForRequest(url: HttpUrl): List<Cookie> {
            return cookieStore[url.host] ?: emptyList()
        }
    }

    fun clearSession() {
        csrfToken = ""
        cookieStore.clear()
    }

    private val okHttp = OkHttpClient.Builder()
        .cookieJar(cookieJar)
        .connectTimeout(35, TimeUnit.SECONDS)
        .readTimeout(120, TimeUnit.SECONDS)
        .writeTimeout(60, TimeUnit.SECONDS)
        .addInterceptor { chain ->
            val req = chain.request()
            val builder = req.newBuilder()
            if (req.method != "GET" && csrfToken.isNotEmpty()) {
                builder.addHeader("X-CSRF-Token", csrfToken)
            }
            chain.proceed(builder.build())
        }
        .build()

    val api: PlacementApiService by lazy {
        Retrofit.Builder()
            .baseUrl(BASE_URL)
            .client(okHttp)
            .addConverterFactory(GsonConverterFactory.create())
            .build()
            .create(PlacementApiService::class.java)
    }

    fun readableError(t: Throwable): String {
        if (t is HttpException) {
            val raw = t.response()?.errorBody()?.string()
            if (!raw.isNullOrBlank()) {
                try {
                    val obj = JSONObject(raw)
                    val detail = obj.opt("detail")
                    if (detail is String) return detail
                } catch (_: Exception) {
                }
            }
            return "Server error (${t.code()})"
        }
        return t.message ?: "Network error. Please check your connection."
    }
}
