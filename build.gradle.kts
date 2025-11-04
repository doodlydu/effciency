// ✅ Project-level build.gradle.kts

plugins {
    id("com.google.gms.google-services") version "4.4.2" apply false
    id("com.chaquo.python") version "15.0.1" apply false
    alias(libs.plugins.android.application) apply false
    alias(libs.plugins.kotlin.android) apply false
    alias(libs.plugins.kotlin.compose) apply false
}
