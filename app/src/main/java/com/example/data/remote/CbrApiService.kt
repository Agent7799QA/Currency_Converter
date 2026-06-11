package com.example.data.remote

import retrofit2.Retrofit
import retrofit2.converter.moshi.MoshiConverterFactory
import retrofit2.http.GET

interface CbrApiService {
    @GET("daily_json.js")
    suspend fun getDailyRates(): CbrResponse

    companion object {
        private const val BASE_URL = "https://www.cbr-xml-daily.ru/"

        fun create(): CbrApiService {
            return Retrofit.Builder()
                .baseUrl(BASE_URL)
                .addConverterFactory(MoshiConverterFactory.create())
                .build()
                .create(CbrApiService::class.java)
        }
    }
}
