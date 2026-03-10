package com.example.a4_prac1_2

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.KeyboardArrowDown
import androidx.compose.material.icons.filled.KeyboardArrowUp
import androidx.compose.material3.Button
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.compose.viewModel
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import kotlin.random.Random

class Task13ViewModel : ViewModel() {

    private val _rate = MutableStateFlow(90.5)
    val rate = _rate.asStateFlow()

    private val _previousRate = MutableStateFlow(90.5)
    val previousRate = _previousRate.asStateFlow()

    init {
        viewModelScope.launch {
            while (true) {
                delay(5000)
                updateRate()
            }
        }
    }

    fun refreshNow() {
        updateRate()
    }

    private fun updateRate() {
        _previousRate.value = _rate.value
        val newRate = 90.5 + Random.nextDouble(-2.0, 2.0)
        _rate.value = String.format("%.2f", newRate).replace(',', '.').toDouble()
    }
}

@Composable
fun Task13Screen(viewModel: Task13ViewModel = viewModel()) {
    val rate by viewModel.rate.collectAsState()
    val previousRate by viewModel.previousRate.collectAsState()

    val isUp = rate > previousRate
    val isDown = rate < previousRate

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(24.dp, Alignment.CenterVertically),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Text(
            text = "Живой курс валют",
            style = MaterialTheme.typography.headlineSmall,
            fontWeight = FontWeight.Bold
        )

        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Text(
                text = "$rate ₽",
                style = MaterialTheme.typography.displayMedium,
                fontWeight = FontWeight.Bold
            )

            when {
                isUp -> {
                    Icon(
                        imageVector = Icons.Default.KeyboardArrowUp,
                        contentDescription = "Рост",
                        tint = Color(0xFF2E7D32)
                    )
                }

                isDown -> {
                    Icon(
                        imageVector = Icons.Default.KeyboardArrowDown,
                        contentDescription = "Падение",
                        tint = Color(0xFFC62828)
                    )
                }
            }
        }

        Text(
            text = "USD / RUB",
            style = MaterialTheme.typography.titleMedium
        )

        Button(onClick = { viewModel.refreshNow() }) {
            Text("Обновить сейчас")
        }
    }
}