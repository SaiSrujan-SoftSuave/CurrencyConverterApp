package dev.example.currencyconverter.ui.screens

import android.graphics.Color
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ArrowDropDown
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
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.tooling.preview.Preview

@Composable
fun MainScreen() {
    val list = listOf("USD", "EUR", "GBP", "JPY", "AUD")
    val isExpended by rememberSaveable { mutableStateOf(false) }
    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(color = androidx.compose.ui.graphics.Color.White)
    ) {
        Column(
            modifier = Modifier.fillMaxWidth().background(color = androidx.compose.ui.graphics.Color.LightGray),
        ) {
            OutlinedTextField(
                modifier = Modifier.align(Alignment.End),
                value = "USD",
                onValueChange = {},
                label = { Text("Currency") },
                trailingIcon = {
                    IconButton(
                        onClick = { isExpended != isExpended }
                    ) {
                        Icon(
                            if (isExpended) Icons.Default.KeyboardArrowUp else Icons.Default.KeyboardArrowDown,
                            contentDescription = "DropDown"
                        )
                    }
                },
                shape = ShapeDefaults.Medium
            )

            DropdownMenu(
                expanded = isExpended,
                onDismissRequest = { isExpended != isExpended }
            ) {
                list.forEach {
                    DropdownMenuItem(
                        text = { Text(it) },
                        onClick = { /* Handle currency selection */ }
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
    MainScreen()
}