package dev.example.currencyconverter.data

import com.google.gson.JsonObject
import retrofit2.Response
import retrofit2.http.GET
import retrofit2.http.Path

interface CurrencyApiService {

    @GET("currencies/{countryCode}.json")
    suspend fun getLatestRates(@Path("countryCode") countryCode: String): Response<JsonObject>
}