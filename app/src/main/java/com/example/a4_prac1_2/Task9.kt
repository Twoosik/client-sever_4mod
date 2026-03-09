package com.example.a4_prac1_2

import android.Manifest
import android.app.NotificationChannel
import android.app.NotificationManager
import android.content.Context
import android.content.SharedPreferences
import android.content.pm.PackageManager
import android.content.pm.ServiceInfo
import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.toMutableStateList
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.core.app.NotificationCompat
import androidx.core.content.ContextCompat
import androidx.lifecycle.Observer
import androidx.work.ArrayCreatingInputMerger
import androidx.work.CoroutineWorker
import androidx.work.Data
import androidx.work.ExistingWorkPolicy
import androidx.work.ForegroundInfo
import androidx.work.OneTimeWorkRequestBuilder
import androidx.work.WorkInfo
import androidx.work.WorkManager
import androidx.work.WorkerParameters
import kotlinx.coroutines.delay
import kotlin.math.roundToInt

private const val TASK9_UNIQUE_WORK = "task9_weather_unique_work"
private const val TASK9_CHANNEL_ID = "task9_weather_channel"
private const val TASK9_NOTIFICATION_ID = 9001

private const val KEY_CITY_NAME = "key_city_name"
private const val KEY_CITY_DELAY = "key_city_delay"
private const val KEY_CITY_TEMP = "key_city_temp"

private const val KEY_CITY_NAMES = "key_city_names"
private const val KEY_CITY_TEMPS = "key_city_temps"

private const val KEY_TASK9_RESULT = "task9_result"
private const val KEY_TASK9_ERROR = "task9_error"

private const val PREFS_TASK9 = "prefs_task9"
private const val PREF_DONE_CITIES = "pref_done_cities"

private enum class CityUiStatus {
    WAITING,
    LOADING,
    READY
}

private data class CityUiModel(
    val name: String,
    val status: CityUiStatus = CityUiStatus.WAITING,
    val temperature: Int? = null
)

private val TASK9_CITIES = listOf(
    Triple("Москва", 1400L, 21),
    Triple("Лондон", 2600L, -2),
    Triple("Нью-Йорк", 3200L, -7),
    Triple("Берлин", 2000L, 8)
)

private object Task9NotificationHelper {

    fun createChannel(context: Context) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val channel = NotificationChannel(
                TASK9_CHANNEL_ID,
                "Weather report",
                NotificationManager.IMPORTANCE_HIGH
            )
            val manager = context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
            manager.createNotificationChannel(channel)
        }
    }

    fun createForegroundInfo(
        context: Context,
        text: String,
        progress: Int,
        finished: Boolean
    ): ForegroundInfo {
        val notification = NotificationCompat.Builder(context, TASK9_CHANNEL_ID)
            .setSmallIcon(android.R.drawable.ic_menu_compass)
            .setContentTitle("Сбор прогноза погоды")
            .setContentText(text)
            .setOnlyAlertOnce(true)
            .setOngoing(!finished)
            .setAutoCancel(finished)
            .setPriority(NotificationCompat.PRIORITY_HIGH)
            .setProgress(100, progress.coerceIn(0, 100), false)
            .build()

        return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            ForegroundInfo(
                TASK9_NOTIFICATION_ID,
                notification,
                ServiceInfo.FOREGROUND_SERVICE_TYPE_DATA_SYNC
            )
        } else {
            ForegroundInfo(TASK9_NOTIFICATION_ID, notification)
        }
    }

    fun showNotification(
        context: Context,
        text: String,
        progress: Int,
        finished: Boolean
    ) {
        val notification = NotificationCompat.Builder(context, TASK9_CHANNEL_ID)
            .setSmallIcon(android.R.drawable.ic_menu_compass)
            .setContentTitle("Сбор прогноза погоды")
            .setContentText(text)
            .setOnlyAlertOnce(true)
            .setOngoing(!finished)
            .setAutoCancel(finished)
            .setPriority(NotificationCompat.PRIORITY_HIGH)
            .setProgress(100, progress.coerceIn(0, 100), false)
            .build()

        val manager = context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
        manager.notify(TASK9_NOTIFICATION_ID, notification)
    }
}

private object Task9StateStore {

    private fun prefs(context: Context): SharedPreferences {
        return context.getSharedPreferences(PREFS_TASK9, Context.MODE_PRIVATE)
    }

    fun reset(context: Context) {
        prefs(context).edit().remove(PREF_DONE_CITIES).apply()
    }

    fun markCityDone(context: Context, city: String): List<String> {
        synchronized(this) {
            val current = prefs(context)
                .getStringSet(PREF_DONE_CITIES, emptySet())
                ?.toMutableSet()
                ?: mutableSetOf()

            current.add(city)
            prefs(context).edit().putStringSet(PREF_DONE_CITIES, current).apply()
            return current.toList()
        }
    }
}

class CityWeatherWorker(
    context: Context,
    params: WorkerParameters
) : CoroutineWorker(context, params) {

    override suspend fun doWork(): Result {
        return try {
            Task9NotificationHelper.createChannel(applicationContext)

            val city = inputData.getString(KEY_CITY_NAME)
                ?: return Result.failure(
                    Data.Builder()
                        .putString(KEY_TASK9_ERROR, "Не передано название города")
                        .build()
                )

            val delayMs = inputData.getLong(KEY_CITY_DELAY, 1500L)
            val temperature = inputData.getInt(KEY_CITY_TEMP, 0)

            setForeground(
                Task9NotificationHelper.createForegroundInfo(
                    applicationContext,
                    "Загружаем погоду для ${TASK9_CITIES.size} городов...",
                    10,
                    false
                )
            )

            delay(delayMs)

            val doneCities = Task9StateStore.markCityDone(applicationContext, city)
            val remainingCities = TASK9_CITIES.map { it.first }.filterNot { it in doneCities }

            val text = if (remainingCities.isEmpty()) {
                "Все данные получены, формируем отчёт..."
            } else {
                "Готово: ${doneCities.joinToString(", ")}. В процессе: ${remainingCities.joinToString(", ")}"
            }

            val progress = ((doneCities.size.toFloat() / TASK9_CITIES.size.toFloat()) * 70f).roundToInt()

            Task9NotificationHelper.showNotification(
                applicationContext,
                text,
                progress,
                false
            )

            Result.success(
                Data.Builder()
                    .putStringArray(KEY_CITY_NAMES, arrayOf(city))
                    .putIntArray(KEY_CITY_TEMPS, intArrayOf(temperature))
                    .build()
            )
        } catch (e: Exception) {
            Result.failure(
                Data.Builder()
                    .putString(KEY_TASK9_ERROR, e.message ?: "Ошибка загрузки погоды")
                    .build()
            )
        }
    }
}

class FinalWeatherReportWorker(
    context: Context,
    params: WorkerParameters
) : CoroutineWorker(context, params) {

    override suspend fun doWork(): Result {
        return try {
            Task9NotificationHelper.createChannel(applicationContext)

            setForeground(
                Task9NotificationHelper.createForegroundInfo(
                    applicationContext,
                    "Все данные получены, формируем отчёт...",
                    85,
                    false
                )
            )

            delay(1500)

            val cityNames = inputData.getStringArray(KEY_CITY_NAMES)?.toList().orEmpty()
            val temps = inputData.getIntArray(KEY_CITY_TEMPS)?.toList().orEmpty()

            if (cityNames.isEmpty() || temps.isEmpty()) {
                return Result.failure(
                    Data.Builder()
                        .putString(KEY_TASK9_ERROR, "Не удалось собрать данные по городам")
                        .build()
                )
            }

            val average = temps.average()
            val averageText = "${average.roundToInt()}°C"

            val lines = cityNames.zip(temps).joinToString("\n") { (city, temp) ->
                "$city: ${temp}°C"
            }

            val finalText = "Отчёт готов! Средняя температура $averageText"
            val fullReport = "$lines\n\nСредняя температура: $averageText"

            Task9NotificationHelper.showNotification(
                applicationContext,
                finalText,
                100,
                true
            )

            Result.success(
                Data.Builder()
                    .putString(KEY_TASK9_RESULT, fullReport)
                    .build()
            )
        } catch (e: Exception) {
            Result.failure(
                Data.Builder()
                    .putString(KEY_TASK9_ERROR, e.message ?: "Ошибка формирования отчёта")
                    .build()
            )
        }
    }
}

@Composable
private fun CityWeatherCard(city: CityUiModel) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(14.dp),
        colors = CardDefaults.cardColors()
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(14.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = city.name,
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.SemiBold
                )

                Spacer(modifier = Modifier.height(4.dp))

                when (city.status) {
                    CityUiStatus.WAITING -> {
                        Text(
                            text = "Ожидание",
                            style = MaterialTheme.typography.bodyMedium
                        )
                    }

                    CityUiStatus.LOADING -> {
                        Text(
                            text = "Загружается...",
                            style = MaterialTheme.typography.bodyMedium
                        )
                    }

                    CityUiStatus.READY -> {
                        Text(
                            text = "Готово",
                            style = MaterialTheme.typography.bodyMedium
                        )
                    }
                }
            }

            when (city.status) {
                CityUiStatus.LOADING -> {
                    CircularProgressIndicator()
                }

                CityUiStatus.READY -> {
                    Text(
                        text = "${city.temperature ?: 0}°C",
                        style = MaterialTheme.typography.titleLarge,
                        fontWeight = FontWeight.Bold
                    )
                }

                CityUiStatus.WAITING -> Unit
            }
        }
    }
}

@Composable
fun Task9Screen() {
    val context = LocalContext.current
    val workManager = remember { WorkManager.getInstance(context) }
    val scrollState = rememberScrollState()

    var topStatus by remember { mutableStateOf("Готов начать") }
    var isRunning by remember { mutableStateOf(false) }
    var resultText by remember { mutableStateOf("") }

    val cityUiList = remember {
        TASK9_CITIES.map { CityUiModel(name = it.first) }.toMutableStateList()
    }

    var hasPermission by remember {
        mutableStateOf(
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                ContextCompat.checkSelfPermission(
                    context,
                    Manifest.permission.POST_NOTIFICATIONS
                ) == PackageManager.PERMISSION_GRANTED
            } else {
                true
            }
        )
    }

    val permissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { granted ->
        hasPermission = granted
        if (!granted) {
            topStatus = "Разрешение на уведомления не выдано"
        }
    }

    fun resetUi() {
        resultText = ""
        topStatus = "Готов начать"
        cityUiList.clear()
        cityUiList.addAll(TASK9_CITIES.map { CityUiModel(name = it.first) })
    }

    fun startWeatherWork() {
        Task9StateStore.reset(context)
        resultText = ""
        topStatus = "Загрузка... (${TASK9_CITIES.size} в процессе)"
        isRunning = true

        cityUiList.clear()
        cityUiList.addAll(
            TASK9_CITIES.map { CityUiModel(name = it.first, status = CityUiStatus.LOADING) }
        )

        val cityRequests = TASK9_CITIES.map { (city, delayMs, temp) ->
            OneTimeWorkRequestBuilder<CityWeatherWorker>()
                .addTag("city_worker")
                .addTag("city_$city")
                .setInputData(
                    Data.Builder()
                        .putString(KEY_CITY_NAME, city)
                        .putLong(KEY_CITY_DELAY, delayMs)
                        .putInt(KEY_CITY_TEMP, temp)
                        .build()
                )
                .build()
        }

        val finalRequest = OneTimeWorkRequestBuilder<FinalWeatherReportWorker>()
            .setInputMerger(ArrayCreatingInputMerger::class.java)
            .addTag("final_worker")
            .build()

        workManager
            .beginUniqueWork(
                TASK9_UNIQUE_WORK,
                ExistingWorkPolicy.REPLACE,
                cityRequests
            )
            .then(finalRequest)
            .enqueue()
    }

    DisposableEffect(Unit) {
        val observer = Observer<List<WorkInfo>?> { infos ->
            if (infos.isNullOrEmpty()) return@Observer

            val cityInfos = infos.filter { info -> info.tags.any { it == "city_worker" } }
            val finalInfo = infos.firstOrNull { info -> info.tags.any { it == "final_worker" } }

            cityUiList.clear()
            cityUiList.addAll(
                TASK9_CITIES.map { (cityName, _, defaultTemp) ->
                    val info = cityInfos.firstOrNull { it.tags.any { tag -> tag == "city_$cityName" } }

                    when (info?.state) {
                        WorkInfo.State.SUCCEEDED -> CityUiModel(
                            name = cityName,
                            status = CityUiStatus.READY,
                            temperature = defaultTemp
                        )

                        WorkInfo.State.RUNNING,
                        WorkInfo.State.ENQUEUED -> CityUiModel(
                            name = cityName,
                            status = CityUiStatus.LOADING
                        )

                        else -> CityUiModel(
                            name = cityName,
                            status = CityUiStatus.WAITING
                        )
                    }
                }
            )

            val runningCities = cityInfos.count {
                it.state == WorkInfo.State.RUNNING || it.state == WorkInfo.State.ENQUEUED
            }

            val failedWork = infos.firstOrNull { it.state == WorkInfo.State.FAILED }
            if (failedWork != null) {
                isRunning = false
                topStatus = "Ошибка"
                resultText = failedWork.outputData.getString(KEY_TASK9_ERROR)
                    ?: "Ошибка при сборке прогноза"
                return@Observer
            }

            val finalSucceeded = finalInfo?.state == WorkInfo.State.SUCCEEDED
            val finalRunning = finalInfo?.state == WorkInfo.State.RUNNING || finalInfo?.state == WorkInfo.State.ENQUEUED
            val allCitiesSucceeded = cityInfos.isNotEmpty() && cityInfos.all { it.state == WorkInfo.State.SUCCEEDED }

            when {
                finalSucceeded -> {
                    isRunning = false
                    topStatus = "Все данные получены!"
                    resultText = finalInfo?.outputData?.getString(KEY_TASK9_RESULT).orEmpty()
                }

                finalRunning -> {
                    isRunning = true
                    topStatus = "Все данные получены!"
                }

                runningCities > 0 -> {
                    isRunning = true
                    topStatus = "Загрузка... ($runningCities в процессе)"
                }

                allCitiesSucceeded -> {
                    isRunning = true
                    topStatus = "Все данные получены!"
                }

                else -> {
                    if (resultText.isBlank()) {
                        isRunning = false
                        topStatus = "Готов начать"
                    }
                }
            }
        }

        workManager
            .getWorkInfosForUniqueWorkLiveData(TASK9_UNIQUE_WORK)
            .observeForever(observer)

        onDispose {
            workManager
                .getWorkInfosForUniqueWorkLiveData(TASK9_UNIQUE_WORK)
                .removeObserver(observer)
        }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(scrollState)
            .padding(8.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        Text(
            text = "Прогноз погоды",
            style = MaterialTheme.typography.headlineSmall,
            fontWeight = FontWeight.Bold
        )

        Text(
            text = topStatus,
            style = MaterialTheme.typography.titleMedium
        )

        cityUiList.forEach { city ->
            CityWeatherCard(city)
        }

        if (resultText.isNotBlank()) {
            Card(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(14.dp)
            ) {
                Column(modifier = Modifier.padding(14.dp)) {
                    Text(
                        text = "Итоговый прогноз:",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.SemiBold
                    )
                    Spacer(modifier = Modifier.height(8.dp))
                    Text(
                        text = resultText,
                        style = MaterialTheme.typography.bodyLarge
                    )
                }
            }
        }

        Spacer(modifier = Modifier.height(8.dp))

        if (isRunning) {
            Button(
                onClick = { },
                enabled = false,
                modifier = Modifier.fillMaxWidth()
            ) {
                Text("В процессе...")
            }

            Spacer(modifier = Modifier.height(8.dp))

            OutlinedButton(
                onClick = {
                    workManager.cancelUniqueWork(TASK9_UNIQUE_WORK)
                    resetUi()
                    isRunning = false
                },
                modifier = Modifier.fillMaxWidth()
            ) {
                Text("Отменить")
            }
        } else {
            Button(
                onClick = {
                    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU && !hasPermission) {
                        permissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
                    } else {
                        startWeatherWork()
                    }
                },
                modifier = Modifier.fillMaxWidth()
            ) {
                Text("Собрать прогноз")
            }
        }

        Spacer(modifier = Modifier.height(12.dp))
    }
}