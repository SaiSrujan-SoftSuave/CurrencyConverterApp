package dev.example.currencyconverter.data

import com.google.gson.JsonObject
import retrofit2.http.GET

interface CurrencyApiService {

    @GET("currencies/{countryCode}.json")
    suspend fun getLatestRates(countryCode: String): JsonObject
}