package com.example.a4_prac1_2

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.compose.viewModel
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.launch
import kotlin.random.Random

class Task12ViewModel : ViewModel() {

    private val facts = listOf(
        "У осьминога три сердца.",
        "Слоны умеют узнавать себя в зеркале.",
        "Коалы спят до 20 часов в сутки.",
        "У жирафа язык может быть длиной до 45 см.",
        "Пингвины делают предложения с помощью камешков.",
        "Дельфины дают друг другу имена с помощью звуков.",
        "Ленивцы спускаются на землю примерно раз в неделю.",
        "У коровы почти панорамное зрение.",
        "Тигры имеют полосы не только на шерсти, но и на коже.",
        "Кошки могут поворачивать уши почти на 180 градусов.",
        "Акулы существовали раньше деревьев.",
        "У улитки может быть тысячи маленьких зубов.",
        "Крокодилы не умеют высовывать язык.",
        "Выдры держатся за лапы во сне, чтобы не уплыть.",
        "Некоторые лягушки могут замерзать зимой и оживать весной."
    )

    private val _isLoading = MutableStateFlow(false)
    val isLoading = _isLoading.asStateFlow()

    private val _currentFact = MutableStateFlow("")
    val currentFact = _currentFact.asStateFlow()

    private val _showCard = MutableStateFlow(false)
    val showCard = _showCard.asStateFlow()

    fun getRandomFact(): Flow<String> = flow {
        delay(Random.nextLong(1500L, 3001L))
        emit(facts.random())
    }

    fun loadNewFact() {
        viewModelScope.launch {
            _isLoading.value = true
            _showCard.value = false

            getRandomFact().collect { fact ->
                _currentFact.value = fact
                _isLoading.value = false
                _showCard.value = true
            }
        }
    }
}

@Composable
fun Task12Screen(viewModel: Task12ViewModel = viewModel()) {
    val isLoading by viewModel.isLoading.collectAsState()
    val currentFact by viewModel.currentFact.collectAsState()
    val showCard by viewModel.showCard.collectAsState()

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(20.dp, Alignment.CenterVertically),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Text(
            text = "Случайный факт о животных",
            style = MaterialTheme.typography.headlineSmall,
            fontWeight = FontWeight.Bold
        )

        Button(onClick = { viewModel.loadNewFact() }) {
            Text("Новый факт!")
        }

        if (isLoading) {
            CircularProgressIndicator()
            Text("Загрузка факта...")
        }

        AnimatedVisibility(
            visible = showCard,
            enter = fadeIn(),
            exit = fadeOut()
        ) {
            Card(
                modifier = Modifier.fillMaxWidth(),
                colors = CardDefaults.cardColors()
            ) {
                Text(
                    text = currentFact,
                    modifier = Modifier.padding(16.dp),
                    style = MaterialTheme.typography.bodyLarge
                )
            }
        }
    }
}