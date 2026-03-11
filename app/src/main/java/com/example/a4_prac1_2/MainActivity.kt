package com.example.a4_prac1_2

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Button
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContent {
            MaterialTheme {
                Surface(modifier = Modifier.fillMaxSize()) {
                    MainScreen()
                }
            }
        }
    }
}

@Composable
fun MainScreen() {
    var currentTask by rememberSaveable { mutableIntStateOf(1) }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(12.dp)
    ) {
        Text(
            text = "Модуль 4. Практические задания",
            style = MaterialTheme.typography.headlineSmall,
            modifier = Modifier.padding(bottom = 12.dp)
        )

        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(bottom = 8.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Button(onClick = { currentTask = 1 }) { Text("1") }
            Button(onClick = { currentTask = 2 }) { Text("2") }
            Button(onClick = { currentTask = 3 }) { Text("3") }
            Button(onClick = { currentTask = 4 }) { Text("4") }
            Button(onClick = { currentTask = 5 }) { Text("5") }
        }

        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(bottom = 8.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Button(onClick = { currentTask = 6 }) { Text("6") }
            Button(onClick = { currentTask = 7 }) { Text("7") }
            Button(onClick = { currentTask = 8 }) { Text("8") }
            Button(onClick = { currentTask = 9 }) { Text("9") }
            Button(onClick = { currentTask = 10 }) { Text("10") }
        }
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(bottom = 8.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {

            Button(onClick = { currentTask = 11 }) { Text("11") }
            Button(onClick = { currentTask = 12 }) { Text("12") }
            Button(onClick = { currentTask = 13 }) { Text("13") }
            Button(onClick = { currentTask = 14 }) { Text("14") }
        }


        Surface(
            modifier = Modifier
                .fillMaxWidth()
                .weight(1f)
        ) {
            when (currentTask) {
                1 -> Task1Screen()
                2 -> Task2Screen()
                3 -> Task3Screen()
                4 -> Task4Screen()
                5 -> Task5Screen()
                6 -> Task6Screen()
                7 -> Task7Screen()
                8 -> Task8Screen()
                9 -> Task9Screen()
                10 -> Task10Screen()
                11 -> Task11Screen()
                12 -> Task12Screen()
                13 -> Task13Screen()
                14 -> Task14Screen()
            }
        }
    }
}