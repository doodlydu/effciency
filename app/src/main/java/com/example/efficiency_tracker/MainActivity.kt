package com.example.efficiency_tracker

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.runtime.*
import com.chaquo.python.Python
import com.chaquo.python.android.AndroidPlatform
import android.util.Log
import com.example.efficiency_tracker.ui.activities.DashboardScreen
import com.example.efficiency_tracker.ui.activities.LoginScreen
import com.example.efficiency_tracker.ui.theme.EfficiencyTrackerTheme
import com.google.firebase.auth.FirebaseAuth

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        // ✅ Start Python (for your backend computation)
        if (!Python.isStarted()) {
            Python.start(AndroidPlatform(this))
            Log.d("Chaquopy", "Python environment initialized.")
        }

        enableEdgeToEdge()

        setContent {
            EfficiencyTrackerTheme {
                // ✅ Firebase Authentication instance
                val auth = FirebaseAuth.getInstance()
                var isLoggedIn by remember { mutableStateOf(auth.currentUser != null) }

                // ✅ Check for login or dashboard
                if (isLoggedIn) {
                    DashboardScreen(
                        onLogout = {
                            auth.signOut()
                            isLoggedIn = false
                        }
                    )
                } else {
                    LoginScreen(
                        onLoginSuccess = { isLoggedIn = true }
                    )
                }

            }
        }
    }
}
