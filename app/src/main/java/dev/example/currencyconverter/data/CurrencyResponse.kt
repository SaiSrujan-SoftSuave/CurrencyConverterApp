package dev.example.currencyconverter.data

data class CurrencyResponse(
    val date: String,
    val rates: Map<String, Double>
)