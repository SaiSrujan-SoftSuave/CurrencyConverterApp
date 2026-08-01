package dev.example.currencyconverter.ui.screens

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import dev.example.currencyconverter.data.CurrencyResponse
import dev.example.currencyconverter.domain.GetLatestRateUseCase
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext


class MainViewModel(
    private val getLatestRateUseCase: GetLatestRateUseCase
) : ViewModel() {

    private val _selectedCountryCode: MutableStateFlow<String> = MutableStateFlow("USD")
    val selectedCountryCode: StateFlow<String> = _selectedCountryCode.asStateFlow()
    private val _currencyRateFlow: MutableStateFlow<CurrencyResponse?> = MutableStateFlow(null)
    val currencyRateFlow: StateFlow<CurrencyResponse?> = _currencyRateFlow.asStateFlow()


    fun updateSelectedCountryCode(countryCode: String) {
        val code = countryCode.split("-")
        _selectedCountryCode.value = countryCode
        fetchLatestRates(code[1].trim())
    }

    fun fetchLatestRates(countryCode: String) {
        viewModelScope.launch {
            withContext(Dispatchers.IO) {
                try {
                    getLatestRateUseCase(countryCode).onSuccess { response ->
                        _currencyRateFlow.value = response
                    }.onFailure { error ->
                        // Handle error (e.g., log it, show a message, etc.)
                        println("Error fetching rates: ${error.message}")
                    }
                } catch (e: Exception) {
                    // Handle any unexpected exceptions
                    println("Unexpected error: ${e.message}")
                }
            }
        }
    }



}