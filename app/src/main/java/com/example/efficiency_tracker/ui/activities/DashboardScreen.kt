package com.example.efficiency_tracker.ui.activities

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import kotlinx.coroutines.launch
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import com.example.efficiency_tracker.network.EfficiencyApi
import com.example.efficiency_tracker.network.TaskData
import com.example.efficiency_tracker.network.EfficiencyData
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import android.util.Log
import com.example.efficiency_tracker.network.RetrofitClient
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.KeyboardArrowDown
import androidx.compose.material.icons.filled.KeyboardArrowUp
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.foundation.layout.imePadding
import com.example.efficiency_tracker.logic.*
import com.google.firebase.auth.FirebaseAuth
import com.example.efficiency_tracker.ui.theme.EfficiencyTrackerTheme

data class Task(
    var importance: String = "",
    var quality: String = "",
    var plannedHours: String = "",
    var achievedHours: String = ""
)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun DashboardScreen(onLogout: () -> Unit = {}) {
    var dayType by remember { mutableStateOf("Workday") }
    var tasks by remember { mutableStateOf(listOf<Task>()) }
    var efficiency by remember { mutableDoubleStateOf(0.0) }

    val listState = rememberLazyListState()
    val coroutineScope = rememberCoroutineScope()

    // 🌈 Gradient background
    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(
                Brush.verticalGradient(
                    colors = listOf(
                        Color(0xFF90CAF9), // light blue
                        Color(0xFF673AB7)  // deep purple
                    )
                )
            )
    ) {
        Scaffold(
            modifier = Modifier
                .fillMaxSize()
                .imePadding(),
            containerColor = Color.Transparent, // Gradient visible behind content
            topBar = {
                TopAppBar(
                    title = { Text("Efficiency Dashboard") },
                    colors = TopAppBarDefaults.topAppBarColors(
                        containerColor = MaterialTheme.colorScheme.primary
                    ),
                    actions = {
                        TextButton(onClick = {
                            FirebaseAuth.getInstance().signOut()
                            onLogout()  // ✅ Go back to LoginScreen
                        }) {
                            Text("Logout", color = Color.White)
                        }
                    }
                )
            },
            floatingActionButton = {
                FloatingActionButton(
                    onClick = {
                        tasks = tasks + Task()
                        coroutineScope.launch {
                            listState.animateScrollToItem(tasks.size)
                        }
                    },
                    containerColor = MaterialTheme.colorScheme.primary
                ) {
                    Icon(Icons.Default.Add, contentDescription = "Add Task")
                }
            }
        ) { innerPadding ->
            DashboardContent(
                innerPadding = innerPadding,
                dayType = dayType,
                onDayTypeChange = { dayType = it },
                tasks = tasks,
                onTasksChange = { tasks = it },
                efficiency = efficiency,
                onEfficiencyChange = { efficiency = it },
                listState = listState
            )
        }
    }
}

@Composable
fun DashboardContent(
    innerPadding: PaddingValues,
    dayType: String,
    onDayTypeChange: (String) -> Unit,
    tasks: List<Task>,
    onTasksChange: (List<Task>) -> Unit,
    efficiency: Double,
    onEfficiencyChange: (Double) -> Unit,
    listState: LazyListState
) {
    LazyColumn(
        state = listState,
        contentPadding = PaddingValues(bottom = 120.dp),
        modifier = Modifier
            .fillMaxSize()
            .padding(innerPadding)
            .padding(16.dp)
    ) {
        // Header Card
        item {
            Card(
                modifier = Modifier.fillMaxWidth(),
                colors = CardDefaults.cardColors(containerColor = Color.White.copy(alpha = 0.85f)),
                elevation = CardDefaults.cardElevation(8.dp)
            ) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Text(
                        "Efficiency Tracker",
                        style = MaterialTheme.typography.headlineMedium,
                        color = MaterialTheme.colorScheme.primary
                    )
                    Spacer(Modifier.height(4.dp))
                    Text(
                        "Plan smarter. Work better.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = Color.Gray
                    )
                }
            }

            Spacer(Modifier.height(20.dp))
            DayTypeDropdown(dayType, onDayTypeChange)
        }

        // 🧾 Task List
        items(tasks.size) { index ->
            val task = tasks[index]
            TaskInputCard(
                task = task,
                onChange = { updated ->
                    onTasksChange(tasks.toMutableList().also { it[index] = updated })
                }
            )
            Spacer(Modifier.height(12.dp))
        }

        // 🧮 Compute & Display Efficiency
        item {
            Spacer(Modifier.height(24.dp))
            val coroutineScope = rememberCoroutineScope()

            Button(
                onClick = {
                    val params = setDayParams(dayType)
                    val scores = mutableListOf<Double>()
                    val impList = mutableListOf<Double>()
                    val qualList = mutableListOf<Double>()

                    // Compute all task scores
                    val taskDataList = tasks.map { t ->
                        val planned = t.plannedHours.toDoubleOrNull() ?: 0.0
                        val achieved = t.achievedHours.toDoubleOrNull() ?: 0.0
                        val importance = t.importance.toDoubleOrNull() ?: 0.0
                        val quality = t.quality.toDoubleOrNull() ?: 0.0

                        val scaledImportance = importance.coerceIn(0.0, 1.0)
                        val scaledQuality = quality.coerceIn(0.0, 1.0)

                        val taskScore = computeTaskScore(planned, achieved, scaledImportance, scaledQuality, params,dayType)
                        scores.add(taskScore)
                        impList.add(scaledImportance)
                        qualList.add(scaledQuality)

                        TaskData(
                            importance = importance,
                            quality = quality,
                            plannedHours = planned,
                            achievedHours = achieved
                        )
                    }

                    // Compute overall efficiency
                    val dailyEff = computeDailyEfficiency(scores, impList, qualList) * 100
                    onEfficiencyChange(dailyEff)

                    // 🔗 Send data to backend
                    val api = RetrofitClient.instance.create(EfficiencyApi::class.java)
                    val data = EfficiencyData(dayType, dailyEff, taskDataList)

                    coroutineScope.launch(Dispatchers.IO) {
                        try {
                            val response = api.storeEfficiency(data)
                            if (response.isSuccessful) {
                                Log.d("API", "✅ Data uploaded successfully: ${response.body()}")
                            } else {
                                Log.e("API", "❌ Upload failed: ${response.errorBody()?.string()}")
                            }
                        } catch (e: Exception) {
                            Log.e("API", "⚠️ Exception: ${e.localizedMessage}")
                        }
                    }
                }
                ,
                modifier = Modifier.fillMaxWidth(),
                colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF512DA8))
            ) {
                Text("Compute Efficiency", color = Color.White)
            }

            Spacer(Modifier.height(16.dp))

            // 💡 Efficiency Card
            Card(
                modifier = Modifier.fillMaxWidth(),
                colors = CardDefaults.cardColors(containerColor = Color.White.copy(alpha = 0.85f)),
                elevation = CardDefaults.cardElevation(8.dp)
            ) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Text(
                        text = "Today's Efficiency",
                        style = MaterialTheme.typography.titleMedium
                    )
                    Spacer(Modifier.height(4.dp))
                    Text(
                        text = "${"%.2f".format(efficiency)} %",
                        style = MaterialTheme.typography.headlineMedium,
                        color = MaterialTheme.colorScheme.primary
                    )
                }
            }
        }
    }
}

@Composable
fun DayTypeDropdown(dayType: String, onDayTypeChange: (String) -> Unit) {
    var expanded by remember { mutableStateOf(false) }
    val dayTypes = listOf("Efficient", "Normal", "Chill")

    Box(modifier = Modifier.fillMaxWidth()) {
        OutlinedTextField(
            value = dayType,
            onValueChange = {},
            readOnly = true,
            label = { Text("Day Type") },
            trailingIcon = {
                IconButton(onClick = { expanded = !expanded }) {
                    Icon(
                        imageVector = if (expanded)
                            Icons.Default.KeyboardArrowUp
                        else
                            Icons.Default.KeyboardArrowDown,
                        contentDescription = "Expand Day Type Menu"
                    )
                }
            },
            modifier = Modifier
                .fillMaxWidth()
                .clickable { expanded = true }
        )

        DropdownMenu(
            expanded = expanded,
            onDismissRequest = { expanded = false }
        ) {
            dayTypes.forEach { type ->
                DropdownMenuItem(
                    text = { Text(type) },
                    onClick = {
                        onDayTypeChange(type)
                        expanded = false
                    }
                )
            }
        }
    }
}

@Composable
fun TaskInputCard(task: Task, onChange: (Task) -> Unit) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(containerColor = Color.White.copy(alpha = 0.85f)),
        shape = MaterialTheme.shapes.medium,
        elevation = CardDefaults.cardElevation(6.dp)
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Text("Task Details", style = MaterialTheme.typography.titleMedium)

            OutlinedTextField(
                value = task.importance,
                onValueChange = { onChange(task.copy(importance = it)) },
                label = { Text("Importance (1–10)") },
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                modifier = Modifier.fillMaxWidth()
            )
            OutlinedTextField(
                value = task.quality,
                onValueChange = { onChange(task.copy(quality = it)) },
                label = { Text("Quality (1–10)") },
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                modifier = Modifier.fillMaxWidth()
            )
            OutlinedTextField(
                value = task.plannedHours,
                onValueChange = { onChange(task.copy(plannedHours = it)) },
                label = { Text("Planned Hours") },
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                modifier = Modifier.fillMaxWidth()
            )
            OutlinedTextField(
                value = task.achievedHours,
                onValueChange = { onChange(task.copy(achievedHours = it)) },
                label = { Text("Achieved Hours") },
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                modifier = Modifier.fillMaxWidth()
            )
        }
    }
}

@Preview(showBackground = true)
@Composable
fun DashboardPreview() {
    EfficiencyTrackerTheme {
        DashboardScreen()
    }
}