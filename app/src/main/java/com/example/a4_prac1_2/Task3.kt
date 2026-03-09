package com.example.a4_prac1_2

import android.content.Context
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.*
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json

/**
 * Задание 3: Экран поиска репозиториев GitHub с debounce
 */

private val task3Json = Json { ignoreUnknownKeys = true }

@Serializable
data class GitHubRepo(
    val id: Int,
    val full_name: String,
    val description: String? = null,
    val stargazers_count: Int,
    val language: String? = null
)

fun <T> CoroutineScope.debounce(
    waitMs: Long = 500L,
    destinationFunction: suspend (T) -> Unit
): (T) -> Unit {
    var debounceJob: Job? = null

    return { param: T ->
        debounceJob?.cancel()
        debounceJob = launch {
            delay(waitMs)
            destinationFunction(param)
        }
    }
}

@Composable
fun Task3Screen() {
    var searchQuery by remember { mutableStateOf("") }
    var searchResults by remember { mutableStateOf<List<GitHubRepo>>(emptyList()) }
    var isLoading by remember { mutableStateOf(false) }
    val scope = rememberCoroutineScope()
    val context = LocalContext.current

    val debouncedSearch = remember(scope, context) {
        scope.debounce<String>(500L) { query ->
            if (query.isBlank()) {
                searchResults = emptyList()
                isLoading = false
            } else {
                isLoading = true
                searchResults = try {
                    searchRepositories(context, query)
                } finally {
                    isLoading = false
                }
            }
        }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(16.dp)
    ) {
        Text(
            text = "Задание 3: Поиск репозиториев GitHub",
            style = MaterialTheme.typography.titleLarge,
            modifier = Modifier.padding(bottom = 8.dp)
        )

        OutlinedTextField(
            value = searchQuery,
            onValueChange = { query ->
                searchQuery = query
                debouncedSearch(query)
            },
            label = { Text("Поиск репозиториев") },
            modifier = Modifier.fillMaxWidth()
        )

        Spacer(modifier = Modifier.height(16.dp))

        if (isLoading) {
            CircularProgressIndicator()
            Spacer(modifier = Modifier.height(16.dp))
        }

        LazyColumn(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            items(searchResults, key = { it.id }) { repo ->
                Card(modifier = Modifier.fillMaxWidth()) {
                    Column(modifier = Modifier.padding(16.dp)) {
                        Text(text = repo.full_name, style = MaterialTheme.typography.titleMedium)
                        repo.description?.takeIf { it.isNotBlank() }?.let {
                            Text(
                                text = it,
                                style = MaterialTheme.typography.bodySmall,
                                modifier = Modifier.padding(top = 4.dp)
                            )
                        }
                        Row(
                            modifier = Modifier.padding(top = 8.dp),
                            horizontalArrangement = Arrangement.spacedBy(16.dp)
                        ) {
                            Text("⭐ ${repo.stargazers_count}")
                            Text("💻 ${repo.language ?: "Unknown"}")
                        }
                    }
                }
            }
        }
    }
}

suspend fun searchRepositories(context: Context, query: String): List<GitHubRepo> = coroutineScope {
    val reposDeferred = async { loadRepositories(context) }
    val filteredDeferred = async(Dispatchers.Default) {
        delay(800)
        reposDeferred.await().filter { repo ->
            repo.full_name.contains(query, ignoreCase = true) ||
                repo.description?.contains(query, ignoreCase = true) == true ||
                repo.language?.contains(query, ignoreCase = true) == true
        }
    }

    filteredDeferred.await()
}

private suspend fun loadRepositories(context: Context): List<GitHubRepo> = withContext(Dispatchers.IO) {
    val jsonString = context.assets.open("github_repos.json").bufferedReader().use { it.readText() }
    task3Json.decodeFromString<List<GitHubRepo>>(jsonString)
}
