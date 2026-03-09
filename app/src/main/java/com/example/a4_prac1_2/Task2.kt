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
import java.security.MessageDigest

/**
 * Задание 2: Поиск дубликатов в больших файлах с timeout и отменой
 */

@Composable
fun Task2Screen() {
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
            text = "Задание 2: Поиск дубликатов с SHA-256",
            style = MaterialTheme.typography.titleLarge,
            modifier = Modifier.padding(bottom = 16.dp)
        )

        Button(
            onClick = {
                isLoading = true
                scope.launch {
                    result = try {
                        runTask2(context, rootPath = "test_files", timeoutMillis = 10_000L)
                    } finally {
                        isLoading = false
                    }
                }
            },
            enabled = !isLoading
        ) {
            Text(if (isLoading) "Поиск..." else "Запустить задание 2")
        }

        Spacer(modifier = Modifier.height(16.dp))

        if (isLoading) {
            CircularProgressIndicator()
            Spacer(modifier = Modifier.height(16.dp))
        }

        Text(text = result, style = MaterialTheme.typography.bodyMedium)
    }
}

suspend fun runTask2(
    context: Context,
    rootPath: String = "test_files",
    timeoutMillis: Long = 10_000L
): String {
    val result = withTimeoutOrNull(timeoutMillis) {
        findDuplicatesInAssets(context, rootPath)
    }
    return result ?: "Поиск прерван по таймауту"
}

suspend fun findDuplicatesInAssets(context: Context, rootPath: String): String = coroutineScope {
    val jsonFiles = listJsonAssetsRecursively(context, rootPath).sorted()
    if (jsonFiles.isEmpty()) {
        return@coroutineScope "JSON-файлы не найдены"
    }

    val fileHashes = jsonFiles.map { assetPath ->
        async(Dispatchers.IO) {
            assetPath to calculateSHA256FromAsset(context, assetPath)
        }
    }.awaitAll()

    val duplicates = fileHashes
        .groupBy { it.second }
        .filterValues { sameHashFiles -> sameHashFiles.size > 1 }

    buildString {
        appendLine("Найдено JSON-файлов: ${jsonFiles.size}")
        appendLine()

        if (duplicates.isEmpty()) {
            append("Дубликаты не найдены")
        } else {
            appendLine("=== Найдены дубликаты ===")
            appendLine()
            duplicates.forEach { (hash, files) ->
                appendLine("Группа (SHA-256: ${hash.take(16)}...)")
                files.forEach { (fileName, _) -> appendLine("  - $fileName") }
                appendLine()
            }
        }
    }
}

private fun listJsonAssetsRecursively(context: Context, path: String): List<String> {
    val children = context.assets.list(path)?.toList().orEmpty()

    if (children.isEmpty()) {
        return if (path.endsWith(".json", ignoreCase = true)) listOf(path) else emptyList()
    }

    return children.flatMap { child ->
        val childPath = if (path.isEmpty()) child else "$path/$child"
        listJsonAssetsRecursively(context, childPath)
    }
}

suspend fun calculateSHA256FromAsset(context: Context, assetPath: String): String = withContext(Dispatchers.IO) {
    delay(100)
    val digest = MessageDigest.getInstance("SHA-256")
    val bytes = context.assets.open(assetPath).use { it.readBytes() }
    digest.digest(bytes).joinToString(separator = "") { "%02x".format(it) }
}
