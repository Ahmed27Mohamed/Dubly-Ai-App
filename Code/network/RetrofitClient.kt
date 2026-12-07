object RetrofitClient {
    private const val BASE_URL = ""

    private val okHttpClient by lazy {
        OkHttpClient.Builder()
            .connectTimeout(5, TimeUnit.MINUTES)
            .readTimeout(5, TimeUnit.MINUTES)
            .writeTimeout(5, TimeUnit.MINUTES)
            .build()
    }

    val apiService: StudioAiApiService by lazy {
        RetrofitClient.create()
    }

    fun create(): StudioAiApiService {
        return Retrofit.Builder()
            .baseUrl(BASE_URL)
            .client(okHttpClient)
            .addConverterFactory(GsonConverterFactory.create())
            .build()
            .create(StudioAiApiService::class.java)
    }
}