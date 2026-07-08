package dev.example.currencyconverter.domain

import dev.example.currencyconverter.data.CurrencyRepository
import dev.example.currencyconverter.data.CurrencyResponse

class GetLatestRateUseCase(
    private val repository: CurrencyRepository
) {
    suspend operator fun invoke(countryCode: String): Result<CurrencyResponse> {
        return repository.getLatestRates(countryCode)
    }
}