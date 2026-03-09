package com.example.a4_prac1_2

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.layout.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContent {
            MaterialTheme {
                MainScreen()
            }
        }
    }
}

@Composable
fun MainScreen() {
    var selectedTask by remember { mutableStateOf(0) }
    
    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(16.dp)
    ) {
        Text(
            text = "Практические задания 1-4",
            style = MaterialTheme.typography.headlineMedium,
            modifier = Modifier.padding(bottom = 16.dp)
        )
        
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Button(
                onClick = { selectedTask = 1 },
                modifier = Modifier.weight(1f)
            ) {
                Text("Задание 1")
            }
            Button(
                onClick = { selectedTask = 2 },
                modifier = Modifier.weight(1f)
            ) {
                Text("Задание 2")
            }
        }
        
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Button(
                onClick = { selectedTask = 3 },
                modifier = Modifier.weight(1f)
            ) {
                Text("Задание 3")
            }
            Button(
                onClick = { selectedTask = 4 },
                modifier = Modifier.weight(1f)
            ) {
                Text("Задание 4")
            }
        }
        
        Spacer(modifier = Modifier.height(24.dp))
        
        when (selectedTask) {
            1 -> Task1Screen()
            2 -> Task2Screen()
            3 -> Task3Screen()
            4 -> Task4Screen()
            else -> {
                Text("Выберите задание")
            }
        }
    }
}
