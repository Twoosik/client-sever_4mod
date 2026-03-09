package com.example.a4_prac1_2

import android.content.Context
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Button
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.lifecycle.Observer
import androidx.work.BackoffPolicy
import androidx.work.CoroutineWorker
import androidx.work.Data
import androidx.work.ExistingWorkPolicy
import androidx.work.OneTimeWorkRequestBuilder
import androidx.work.WorkInfo
import androidx.work.WorkManager
import androidx.work.WorkerParameters
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.withContext
import java.util.UUID
import java.util.concurrent.TimeUnit

private const val TASK8_UNIQUE_WORK = "task8_unique_photo_chain"
private const val KEY_FILE_NAME = "file_name"
private const val KEY_STEP_NAME = "step_name"
private const val KEY_STEP_PROGRESS = "step_progress"
private const val KEY_ERROR_MESSAGE = "error_message"

class CompressPhotoWorker(
    context: Context,
    params: WorkerParameters
) : CoroutineWorker(context, params) {

    override suspend fun doWork(): Result = withContext(Dispatchers.Default) {
        try {
            val fileName = inputData.getString(KEY_FILE_NAME) ?: "selected_photo.jpg"

            for (i in 0..100 step 10) {
                setProgress(
                    Data.Builder()
                        .putString(KEY_STEP_NAME, "Сжимаем фото...")
                        .putInt(KEY_STEP_PROGRESS, i)
                        .build()
                )
                delay(180)
            }

            Result.success(
                Data.Builder()
                    .putString(KEY_FILE_NAME, fileName)
                    .build()
            )
        } catch (e: Exception) {
            Result.failure(
                Data.Builder()
                    .putString(KEY_ERROR_MESSAGE, e.message ?: "Ошибка сжатия фото")
                    .build()
            )
        }
    }
}

class WatermarkWorker(
    context: Context,
    params: WorkerParameters
) : CoroutineWorker(context, params) {

    override suspend fun doWork(): Result = withContext(Dispatchers.Default) {
        try {
            val fileName = inputData.getString(KEY_FILE_NAME)
                ?: return@withContext Result.failure(
                    Data.Builder()
                        .putString(KEY_ERROR_MESSAGE, "Файл не найден")
                        .build()
                )

            for (i in 0..100 step 10) {
                setProgress(
                    Data.Builder()
                        .putString(KEY_STEP_NAME, "Добавляем водяной знак...")
                        .putInt(KEY_STEP_PROGRESS, i)
                        .build()
                )
                delay(180)
            }

            Result.success(
                Data.Builder()
                    .putString(KEY_FILE_NAME, fileName)
                    .build()
            )
        } catch (e: Exception) {
            Result.failure(
                Data.Builder()
                    .putString(KEY_ERROR_MESSAGE, e.message ?: "Ошибка добавления водяного знака")
                    .build()
            )
        }
    }
}

class UploadPhotoWorker(
    context: Context,
    params: WorkerParameters
) : CoroutineWorker(context, params) {

    override suspend fun doWork(): Result = withContext(Dispatchers.Default) {
        try {
            val fileName = inputData.getString(KEY_FILE_NAME)
                ?: return@withContext Result.failure(
                    Data.Builder()
                        .putString(KEY_ERROR_MESSAGE, "Файл не найден")
                        .build()
                )

            for (i in 0..100 step 10) {
                setProgress(
                    Data.Builder()
                        .putString(KEY_STEP_NAME, "Загружаем фото в облако...")
                        .putInt(KEY_STEP_PROGRESS, i)
                        .build()
                )
                delay(180)
            }

            Result.success(
                Data.Builder()
                    .putString(KEY_FILE_NAME, fileName)
                    .build()
            )
        } catch (e: Exception) {
            Result.failure(
                Data.Builder()
                    .putString(KEY_ERROR_MESSAGE, e.message ?: "Ошибка загрузки фото")
                    .build()
            )
        }
    }
}

@Composable
fun Task8Screen() {
    val context = LocalContext.current
    val workManager = remember { WorkManager.getInstance(context) }

    var currentStep by remember { mutableStateOf("Ожидание запуска") }
    var progress by remember { mutableFloatStateOf(0f) }
    var isRunning by remember { mutableStateOf(false) }
    var resultText by remember { mutableStateOf("") }
    var errorText by remember { mutableStateOf("") }
    var observedIds by remember { mutableStateOf<List<UUID>>(emptyList()) }

    fun startTask8() {
        resultText = ""
        errorText = ""
        currentStep = "Сжимаем фото..."
        progress = 0f
        isRunning = true

        val compressRequest = OneTimeWorkRequestBuilder<CompressPhotoWorker>()
            .setInputData(
                Data.Builder()
                    .putString(KEY_FILE_NAME, "selected_photo.jpg")
                    .build()
            )
            .setBackoffCriteria(BackoffPolicy.LINEAR, 10, TimeUnit.SECONDS)
            .build()

        val watermarkRequest = OneTimeWorkRequestBuilder<WatermarkWorker>()
            .setBackoffCriteria(BackoffPolicy.LINEAR, 10, TimeUnit.SECONDS)
            .build()

        val uploadRequest = OneTimeWorkRequestBuilder<UploadPhotoWorker>()
            .setBackoffCriteria(BackoffPolicy.LINEAR, 10, TimeUnit.SECONDS)
            .build()

        observedIds = listOf(
            compressRequest.id,
            watermarkRequest.id,
            uploadRequest.id
        )

        workManager
            .beginUniqueWork(
                TASK8_UNIQUE_WORK,
                ExistingWorkPolicy.REPLACE,
                compressRequest
            )
            .then(watermarkRequest)
            .then(uploadRequest)
            .enqueue()
    }

    DisposableEffect(observedIds) {
        val observers = mutableListOf<Pair<UUID, Observer<WorkInfo?>>>()

        observedIds.forEachIndexed { index, id ->
            val observer = Observer<WorkInfo?> { info ->
                if (info != null) {
                    val step = info.progress.getString(KEY_STEP_NAME)
                    val stepProgress = info.progress.getInt(KEY_STEP_PROGRESS, -1)

                    if (!step.isNullOrBlank()) {
                        currentStep = step
                    }

                    if (stepProgress >= 0) {
                        progress = stepProgress / 100f
                    }

                    when (info.state) {
                        WorkInfo.State.RUNNING -> {
                            isRunning = true
                        }

                        WorkInfo.State.SUCCEEDED -> {
                            if (index == observedIds.lastIndex) {
                                isRunning = false
                                progress = 1f
                                currentStep = "Готово!"
                                val finalFile = info.outputData.getString(KEY_FILE_NAME)
                                    ?: "selected_photo.jpg"
                                resultText = "Готово! Фото загружено: $finalFile"
                            }
                        }

                        WorkInfo.State.FAILED -> {
                            isRunning = false
                            val message = info.outputData.getString(KEY_ERROR_MESSAGE)
                                ?: "Ошибка при выполнении цепочки"
                            errorText = message
                            currentStep = "Ошибка"
                            progress = 0f
                            workManager.cancelUniqueWork(TASK8_UNIQUE_WORK)
                        }

                        WorkInfo.State.CANCELLED -> {
                            isRunning = false
                        }

                        else -> Unit
                    }
                }
            }

            workManager.getWorkInfoByIdLiveData(id).observeForever(observer)
            observers.add(id to observer)
        }

        onDispose {
            observers.forEach { (id, observer) ->
                workManager.getWorkInfoByIdLiveData(id).removeObserver(observer)
            }
        }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(18.dp, Alignment.CenterVertically),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Text(
            text = "Задание 8. Обработка фото",
            style = MaterialTheme.typography.headlineSmall
        )

        Text(
            text = currentStep,
            style = MaterialTheme.typography.headlineMedium
        )

        if (isRunning) {
            LinearProgressIndicator(
                progress = { progress },
                modifier = Modifier.fillMaxWidth()
            )
        }

        Button(
            onClick = { startTask8() },
            enabled = !isRunning
        ) {
            Text("Начать обработку и загрузку")
        }

        if (resultText.isNotBlank()) {
            Text(text = resultText)
        }

        if (errorText.isNotBlank()) {
            Text(text = "Ошибка: $errorText")
        }
    }
}