package com.example.a4_prac1_2

import android.content.Context
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import kotlinx.coroutines.*
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json
import kotlin.random.Random

/**
 * Задание 4: Социальная лента с постами, аватарками и комментариями
 */

private val task4Json = Json { ignoreUnknownKeys = true }

@Serializable
data class Post(
    val id: Int,
    val userId: Int,
    val title: String,
    val body: String,
    val avatarUrl: String
)

@Serializable
data class Comment(
    val postId: Int,
    val id: Int,
    val name: String,
    val body: String
)

enum class LoadStatus { Loading, Ready, Error }

sealed class SectionResult<out T> {
    data class Success<T>(val data: T) : SectionResult<T>()
    data class Failure(val message: String) : SectionResult<Nothing>()
}

data class PostState(
    val post: Post,
    val avatarUrl: String? = null,
    val comments: List<Comment> = emptyList(),
    val avatarStatus: LoadStatus = LoadStatus.Loading,
    val commentsStatus: LoadStatus = LoadStatus.Loading
)

@Composable
fun Task4Screen() {
    val posts = remember { mutableStateListOf<PostState>() }
    var isRefreshing by remember { mutableStateOf(false) }
    val scope = rememberCoroutineScope()
    val context = LocalContext.current
    var loadJob by remember { mutableStateOf<Job?>(null) }

    fun replaceState(newState: PostState) {
        val index = posts.indexOfFirst { it.post.id == newState.post.id }
        if (index >= 0) {
            posts[index] = newState
        } else {
            posts.add(newState)
        }
    }

    fun startLoading() {
        loadJob?.cancel()
        isRefreshing = true
        posts.clear()
        loadJob = loadPosts(
            context = context,
            scope = scope,
            onInitial = { replaceState(it) },
            onUpdate = { replaceState(it) },
            onFinished = { isRefreshing = false }
        )
    }

    LaunchedEffect(Unit) {
        startLoading()
    }

    Column(modifier = Modifier.fillMaxSize()) {
        Surface(modifier = Modifier.fillMaxWidth(), shadowElevation = 4.dp) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(16.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(text = "Социальная лента", style = MaterialTheme.typography.titleLarge)
                Button(onClick = { startLoading() }, enabled = !isRefreshing) {
                    Text(if (isRefreshing) "Обновление..." else "Обновить")
                }
            }
        }

        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            items(posts, key = { it.post.id }) { postState ->
                PostCard(postState)
            }
        }
    }
}

@Composable
fun PostCard(postState: PostState) {
    Card(modifier = Modifier.fillMaxWidth()) {
        Column(modifier = Modifier.padding(16.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                when (postState.avatarStatus) {
                    LoadStatus.Loading -> LoadingAvatarPlaceholder()
                    LoadStatus.Error -> ErrorAvatarPlaceholder()
                    LoadStatus.Ready -> AsyncImage(
                        model = postState.avatarUrl,
                        contentDescription = "Avatar",
                        modifier = Modifier
                            .size(50.dp)
                            .clip(CircleShape)
                    )
                }

                Column(modifier = Modifier.weight(1f)) {
                    Text(text = postState.post.title, style = MaterialTheme.typography.titleMedium)
                    Text(
                        text = postState.post.body,
                        style = MaterialTheme.typography.bodySmall,
                        modifier = Modifier.padding(top = 4.dp)
                    )
                }
            }

            Spacer(modifier = Modifier.height(12.dp))

            when (postState.commentsStatus) {
                LoadStatus.Loading -> Text("Загрузка комментариев...", style = MaterialTheme.typography.bodySmall)
                LoadStatus.Error -> Text("Не удалось загрузить комментарии", style = MaterialTheme.typography.bodySmall)
                LoadStatus.Ready -> {
                    Text(
                        text = "Комментарии (${postState.comments.size}):",
                        style = MaterialTheme.typography.labelLarge,
                        modifier = Modifier.padding(bottom = 8.dp)
                    )
                    postState.comments.forEach { comment ->
                        Text(
                            text = "${comment.name}: ${comment.body}",
                            style = MaterialTheme.typography.bodySmall,
                            modifier = Modifier.padding(start = 8.dp, bottom = 4.dp)
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun LoadingAvatarPlaceholder() {
    Box(
        modifier = Modifier
            .size(50.dp)
            .clip(CircleShape)
            .background(Color.LightGray),
        contentAlignment = Alignment.Center
    ) {
        CircularProgressIndicator(modifier = Modifier.size(24.dp), strokeWidth = 2.dp)
    }
}

@Composable
private fun ErrorAvatarPlaceholder() {
    Box(
        modifier = Modifier
            .size(50.dp)
            .clip(CircleShape)
            .background(Color.Gray),
        contentAlignment = Alignment.Center
    ) {
        Text("!", color = Color.White)
    }
}

fun loadPosts(
    context: Context,
    scope: CoroutineScope,
    onInitial: (PostState) -> Unit,
    onUpdate: (PostState) -> Unit,
    onFinished: () -> Unit
): Job {
    return scope.launch {
        try {
            val allPosts = withContext(Dispatchers.IO) {
                val jsonString = context.assets.open("social_posts.json").bufferedReader().use { it.readText() }
                task4Json.decodeFromString<List<Post>>(jsonString)
            }.take(10)

            val allComments = withContext(Dispatchers.IO) {
                val jsonString = context.assets.open("comments.json").bufferedReader().use { it.readText() }
                task4Json.decodeFromString<List<Comment>>(jsonString)
            }

            allPosts.forEach { post ->
                onInitial(PostState(post = post))

                launch {
                    supervisorScope {
                        val avatarDeferred = async {
                            try {
                                SectionResult.Success(loadAvatarUrl(post.avatarUrl))
                            } catch (e: Exception) {
                                SectionResult.Failure(e.message ?: "Ошибка загрузки аватара")
                            }
                        }

                        val commentsDeferred = async {
                            try {
                                SectionResult.Success(loadCommentsForPost(post.id, allComments))
                            } catch (e: Exception) {
                                SectionResult.Failure(e.message ?: "Ошибка загрузки комментариев")
                            }
                        }

                        val avatarResult = avatarDeferred.await()
                        val commentsResult = commentsDeferred.await()

                        val avatarUrl = when (avatarResult) {
                            is SectionResult.Success -> avatarResult.data
                            is SectionResult.Failure -> null
                        }
                        val comments = when (commentsResult) {
                            is SectionResult.Success -> commentsResult.data
                            is SectionResult.Failure -> emptyList()
                        }

                        onUpdate(
                            PostState(
                                post = post,
                                avatarUrl = avatarUrl,
                                comments = comments,
                                avatarStatus = if (avatarResult is SectionResult.Success) LoadStatus.Ready else LoadStatus.Error,
                                commentsStatus = if (commentsResult is SectionResult.Success) LoadStatus.Ready else LoadStatus.Error
                            )
                        )
                    }
                }
            }
        } finally {
            onFinished()
        }
    }
}

suspend fun loadAvatarUrl(url: String): String {
    delay(500L + Random.nextLong(500L))
    if (Random.nextInt(10) == 0) throw IllegalStateException("Ошибка загрузки аватара")
    return url
}

suspend fun loadCommentsForPost(postId: Int, allComments: List<Comment>): List<Comment> {
    delay(700L + Random.nextLong(300L))
    if (Random.nextInt(15) == 0) throw IllegalStateException("Ошибка загрузки комментариев")
    return allComments.filter { it.postId == postId }
}
