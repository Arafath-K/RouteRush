package com.example.routerush

import com.franmontiel.persistentcookiejar.PersistentCookieJar
import com.franmontiel.persistentcookiejar.cache.SetCookieCache
import com.franmontiel.persistentcookiejar.ClearableCookieJar
import com.franmontiel.persistentcookiejar.persistence.SharedPrefsCookiePersistor
import android.content.Context
import okhttp3.OkHttpClient
import okhttp3.logging.HttpLoggingInterceptor
import retrofit2.Retrofit
import retrofit2.converter.gson.GsonConverterFactory
import retrofit2.http.Body
import retrofit2.http.GET
import retrofit2.http.POST
import retrofit2.http.Path
import retrofit2.http.Query

// ── Retrofit Interface ──────────────────────────────────────────────────────

interface RouteRushApi {
    @POST("/api/login")
    suspend fun login(@Body request: LoginRequest): AuthResponse

    @POST("/api/register")
    suspend fun register(@Body request: RegisterRequest): AuthResponse

    @POST("/api/search")
    suspend fun searchBuses(@Body request: SearchRequest): SearchResponse

    @GET("/api/seats/{bus_id}")
    suspend fun getBookedSeats(
        @Path("bus_id") busId: Int,
        @Query("date") date: String
    ): SeatsResponse

    @POST("/api/payment")
    suspend fun processPayment(@Body request: PaymentRequest): PaymentResponse
}

// ── Network Client Setup ────────────────────────────────────────────────────

object NetworkClient {
    // IMPORTANT: Change this to your computer's local IP address (e.g. "http://192.168.1.100:5000")
    // 10.0.2.2 is the special alias for the host loopback interface in Android Emulator.
    private const val BASE_URL = "http://10.0.2.2:5000"

    private var retrofit: Retrofit? = null

    fun getApi(context: Context): RouteRushApi {
        if (retrofit == null) {
            // CookieJar helps maintain the Flask session (cookies) across requests
            val cookieJar: ClearableCookieJar = PersistentCookieJar(
                SetCookieCache(),
                SharedPrefsCookiePersistor(context.applicationContext)
            )

            // Logging Interceptor for debugging
            val logging = HttpLoggingInterceptor().apply {
                level = HttpLoggingInterceptor.Level.BODY
            }

            val client = OkHttpClient.Builder()
                .cookieJar(cookieJar)
                .addInterceptor(logging)
                .build()

            retrofit = Retrofit.Builder()
                .baseUrl(BASE_URL)
                .client(client)
                .addConverterFactory(GsonConverterFactory.create())
                .build()
        }
        return retrofit!!.create(RouteRushApi::class.java)
    }
}
