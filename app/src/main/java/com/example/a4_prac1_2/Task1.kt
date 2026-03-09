package com.example.a4_prac1_2

import android.content.Context
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.*
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json
import kotlin.random.Random
import kotlin.system.measureTimeMillis

/**
 * Задание 1: Параллельная загрузка и обработка нескольких источников данных
 */

private val task1Json = Json { ignoreUnknownKeys = true }

@Serializable
data class User(val id: Int, val name: String)

@Serializable
data class SaleItem(val product: String, val qty: Int, val revenue: Int)

@Serializable
data class SalesData(val today: String, val items: List<SaleItem>)

@Serializable
data class WeatherData(val city: String, val temp: Int, val condition: String)

sealed class LoadResult<out T> {
    data class Success<T>(val data: T) : LoadResult<T>()
    data class Failure(val message: String) : LoadResult<Nothing>()
}

@Composable
fun Task1Screen() {
    var result by remember { mutableStateOf("Нажмите кнопку для запуска") }
    var isLoading by remember { mutableStateOf(false) }
    val scope = rememberCoroutineScope()
    val context = LocalContext.current

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(16.dp)
    ) {
        Text(
            text = "Задание 1: Параллельная загрузка данных",
            style = MaterialTheme.typography.titleLarge,
            modifier = Modifier.padding(bottom = 16.dp)
        )

        Button(
            onClick = {
                isLoading = true
                scope.launch {
                    result = try {
                        runTask1(context)
                    } catch (e: Exception) {
                        "Не удалось выполнить задание: ${e.message ?: "неизвестная ошибка"}"
                    } finally {
                        isLoading = false
                    }
                }
            },
            enabled = !isLoading
        ) {
            Text(if (isLoading) "Загрузка..." else "Запустить задание 1")
        }

        Spacer(modifier = Modifier.height(16.dp))

        if (isLoading) {
            CircularProgressIndicator()
            Spacer(modifier = Modifier.height(16.dp))
        }

        Text(text = result, style = MaterialTheme.typography.bodyMedium)
    }
}

suspend fun runTask1(context: Context): String {
    val output = StringBuilder()
    val elapsed = measureTimeMillis {
        supervisorScope {
            val usersTask = async { loadUsersSafely(context) }
            val salesTask = async { loadSalesSafely(context) }
            val weatherTask = async { loadWeatherSafely(context) }

            val usersResult = usersTask.await()
            val salesResult = salesTask.await()
            val weatherResult = weatherTask.await()

            output.append("=== Результаты загрузки данных ===\n\n")

            when (usersResult) {
                is LoadResult.Success -> {
                    output.append("Пользователи:\n")
                    usersResult.data.forEach { output.append("  - $it\n") }
                    output.append("\n")
                }
                is LoadResult.Failure -> output.append("Пользователи: ${usersResult.message}\n\n")
            }

            when (salesResult) {
                is LoadResult.Success -> {
                    output.append("Статистика продаж:\n")
                    salesResult.data.forEach { (product, revenue) ->
                        output.append("  $product: $revenue руб.\n")
                    }
                    output.append("\n")
                }
                is LoadResult.Failure -> output.append("Статистика продаж: ${salesResult.message}\n\n")
            }

            when (weatherResult) {
                is LoadResult.Success -> {
                    output.append("Погода в городах:\n")
                    weatherResult.data.forEach { output.append("  $it\n") }
                }
                is LoadResult.Failure -> output.append("Погода: ${weatherResult.message}\n")
            }
        }
    }

    output.append("\n\nВремя выполнения: ${"%.2f".format(elapsed / 1000.0)} секунд")
    return output.toString()
}

private suspend fun loadUsersSafely(context: Context): LoadResult<List<String>> =
    try {
        LoadResult.Success(loadUsers(context))
    } catch (e: Exception) {
        LoadResult.Failure(e.message ?: "не удалось загрузить пользователей")
    }

private suspend fun loadSalesSafely(context: Context): LoadResult<Map<String, Int>> =
    try {
        LoadResult.Success(loadSales(context))
    } catch (e: Exception) {
        LoadResult.Failure(e.message ?: "не удалось загрузить статистику продаж")
    }

private suspend fun loadWeatherSafely(context: Context): LoadResult<List<String>> =
    try {
        LoadResult.Success(loadWeather(context))
    } catch (e: Exception) {
        LoadResult.Failure(e.message ?: "не удалось загрузить погоду")
    }

suspend fun loadUsers(context: Context): List<String> = withContext(Dispatchers.IO) {
    delay(1800)
    maybeFail("Ошибка при загрузке пользователей")

    val jsonString = context.assets.open("users.json").bufferedReader().use { it.readText() }
    task1Json.decodeFromString<List<User>>(jsonString).map { it.name }
}

suspend fun loadSales(context: Context): Map<String, Int> = withContext(Dispatchers.IO) {
    delay(1200)
    maybeFail("Ошибка при загрузке статистики продаж")

    val jsonString = context.assets.open("sales.json").bufferedReader().use { it.readText() }
    val salesData = task1Json.decodeFromString<SalesData>(jsonString)
    salesData.items.associate { it.product to it.revenue }
}

suspend fun loadWeather(context: Context): List<String> = withContext(Dispatchers.IO) {
    delay(2500)
    maybeFail("Ошибка при загрузке погоды")

    val jsonString = context.assets.open("weather.json").bufferedReader().use { it.readText() }
    task1Json.decodeFromString<List<WeatherData>>(jsonString).map { "${it.city}: ${it.temp}°C" }
}

private fun maybeFail(message: String) {
    if (Random.nextInt(10) == 0) {
        throw IllegalStateException(message)
    }
}
