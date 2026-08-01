package dev.example.currencyconverter.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.KeyboardArrowDown
import androidx.compose.material.icons.filled.KeyboardArrowUp
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.ShapeDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import dev.example.currencyconverter.data.NetworkModule
import dev.example.currencyconverter.domain.GetLatestRateUseCase

@Composable
fun MainScreen(viewModel: MainViewModel) {

    val list = NetworkModule.provideCurrencyList()

    var isExpanded by rememberSaveable {
        mutableStateOf(false)
    }

    val selectedCountryCode by viewModel.selectedCountryCode.collectAsState()

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(androidx.compose.ui.graphics.Color.White)
    ) {

        Column(
            modifier = Modifier
                .fillMaxWidth()
                .background(androidx.compose.ui.graphics.Color.LightGray)
                .padding(16.dp)
        ) {

            OutlinedTextField(
                modifier = Modifier.align(Alignment.End),
                value = selectedCountryCode,
                onValueChange = {},
                readOnly = true,
                label = { Text("Currency") },
                trailingIcon = {
                    IconButton(
                        onClick = {
                            isExpanded = !isExpanded
                        }
                    ) {
                        Icon(
                            imageVector = if (isExpanded)
                                Icons.Default.KeyboardArrowUp
                            else
                                Icons.Default.KeyboardArrowDown,
                            contentDescription = "Dropdown"
                        )
                    }
                }
            )

            DropdownMenu(
                expanded = isExpanded,
                onDismissRequest = {
                    isExpanded = false
                }
            ) {

                list.forEach { currency ->

                    DropdownMenuItem(
                        text = {
                            Text(currency)
                        },
                        onClick = {
                            viewModel.updateSelectedCountryCode(currency)
                            isExpanded = false
                        }
                    )
                }
            }
        }
    }
}
@Composable
fun CurrencyItem(modifier: Modifier = Modifier) {

}


@Preview
@Composable
fun CurrencyItemPreview(modifier: Modifier = Modifier) {
    CurrencyItem()
}

@Preview
@Composable
private fun MainScreenPrev() {
    MainScreen(MainViewModel(GetLatestRateUseCase(NetworkModule.provideCurrencyRepository())))
}