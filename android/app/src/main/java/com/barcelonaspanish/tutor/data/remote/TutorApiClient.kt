package com.barcelonaspanish.tutor.data.remote

import com.barcelonaspanish.tutor.data.local.SettingsRepository
import kotlinx.serialization.json.Json
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import retrofit2.HttpException
import retrofit2.Retrofit
import retrofit2.converter.kotlinx.serialization.asConverterFactory
import retrofit2.http.Body
import retrofit2.http.GET
import retrofit2.http.Header
import retrofit2.http.POST
import java.io.IOException
import java.net.SocketTimeoutException
import java.util.concurrent.TimeUnit

interface TutorApiService {
    @GET("api/health")
    suspend fun getHealth(): HealthResponse

    @POST("api/lesson/generate")
    suspend fun generateLesson(
        @Header("Authorization") authorization: String?,
        @Body request: GenerateLessonRequest
    ): GeneratedLessonResponse

    @POST("api/lesson/mark")
    suspend fun markAnswer(
        @Header("Authorization") authorization: String?,
        @Body request: MarkAnswerRequest
    ): MarkingResultResponse

    @POST("api/lesson/summary")
    suspend fun generateSummary(
        @Header("Authorization") authorization: String?,
        @Body request: LessonSummaryRequest
    ): LessonSummaryResponse
}

class BackendRequestException(
    message: String,
    val retryable: Boolean
) : Exception(message)

object TutorApiClient {
    val json: Json = Json {
        ignoreUnknownKeys = true
        encodeDefaults = true
        prettyPrint = true
    }

    private val okHttpClient: OkHttpClient = OkHttpClient.Builder()
        .connectTimeout(15, TimeUnit.SECONDS)
        .readTimeout(35, TimeUnit.SECONDS)
        .writeTimeout(20, TimeUnit.SECONDS)
        .build()

    fun createService(rawBaseUrl: String): TutorApiService {
        val baseUrl = SettingsRepository.normalizeUrl(rawBaseUrl)
        val contentType = "application/json".toMediaType()
        return Retrofit.Builder()
            .baseUrl(baseUrl)
            .client(okHttpClient)
            .addConverterFactory(json.asConverterFactory(contentType))
            .build()
            .create(TutorApiService::class.java)
    }

    fun formatAuthHeader(bearerToken: String): String? {
        val trimmed = bearerToken.trim()
        return if (trimmed.isEmpty()) null else "Bearer $trimmed"
    }

    fun mapException(throwable: Throwable): BackendRequestException {
        return when (throwable) {
            is BackendRequestException -> throwable
            is HttpException -> {
                val rawBody = throwable.response()?.errorBody()?.string().orEmpty()
                val parsed = runCatching {
                    json.decodeFromString(ApiErrorResponse.serializer(), rawBody)
                }.getOrNull()
                if (parsed != null) {
                    BackendRequestException(parsed.error, parsed.retryable)
                } else {
                    BackendRequestException(
                        "Server returned error ${throwable.code()}. Please try again.",
                        throwable.code() >= 500
                    )
                }
            }
            is SocketTimeoutException -> BackendRequestException(
                "The AI marking request timed out. Your answer is saved — tap Retry.",
                true
            )
            is IOException -> BackendRequestException(
                "Could not connect to the AI backend. Check your internet or Backend URL in Settings.",
                true
            )
            else -> BackendRequestException(
                throwable.message ?: "Unexpected error while contacting the AI tutor.",
                true
            )
        }
    }
}
