package com.example.efficiency_tracker
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import com.chaquo.python.Python
import com.chaquo.python.android.AndroidPlatform
import android.util.Log
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.tooling.preview.Preview
import com.example.efficiency_tracker.ui.activities.DashboardScreen
import com.example.efficiency_tracker.ui.theme.EfficiencyTrackerTheme

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        if (!Python.isStarted()) {
            Python.start(AndroidPlatform(this))

            Log.d("Chaquopy", "Python environment initialized.")
        }

        enableEdgeToEdge()
        enableEdgeToEdge()
        setContent {
            EfficiencyTrackerTheme {
                DashboardScreen()
                }
            }
        }
    }


@Composable
fun Greeting(name: String, modifier: Modifier = Modifier) {
    Text(
        text = "Hello $name!",
        modifier = modifier
    )
}

@Preview(showBackground = true)
@Composable
fun GreetingPreview() {
    EfficiencyTrackerTheme {
        Greeting("Android")
    }
}