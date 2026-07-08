package dev.example.currencyconverter.data

class CurrencyRepository(
    private val apiService: CurrencyApiService
) {
    suspend fun getLatestRates(countryCode: String): Result<CurrencyResponse> {
        return try {
            val response = apiService.getLatestRates(countryCode)
            if (response.isSuccessful) {
                val body = response.body()
                if (body != null) {
                    val date = body.get("date").asString
                    val ratesJson = body.getAsJsonObject(countryCode)
                    val rates = ratesJson.entrySet().associate { it.key to it.value.asDouble }
                    Result.success(CurrencyResponse(date, rates))
                } else {
                    Result.failure(Exception("Empty response body"))
                }
            } else {
                Result.failure(Exception("API error: ${response.code()}"))
            }
        } catch (e: Exception) {
            Result.failure(e)
        }
    }
}