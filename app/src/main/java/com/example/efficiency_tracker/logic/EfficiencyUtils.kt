package com.example.efficiency_tracker.logic

import android.util.Log
import kotlin.math.min
import kotlin.math.pow

// --------------------------------------------------------------------
// 1️⃣  Equivalent of set_day_params()
// --------------------------------------------------------------------
fun setDayParams(dayType: String): Map<String, Double> {
    val lower = dayType.lowercase()
    val params = mapOf(
        "efficient" to mapOf("gamma" to 1.20, "delta" to 1.00, "alpha" to 0.70, "cap" to 1.50),
        "normal" to mapOf("gamma" to 1.00, "delta" to 0.80, "alpha" to 0.50, "cap" to 1.40),
        "chill" to mapOf("gamma" to 0.60, "delta" to 0.50, "alpha" to 0.30, "cap" to 1.20)
    )

    return params[lower]
        ?: throw IllegalArgumentException("Invalid day type. Choose from: Efficient, Normal, Chill")
}

// --------------------------------------------------------------------
// 2️⃣  Equivalent of compute_AR()
// --------------------------------------------------------------------
fun computeAR(
    a: Double,
    pt: Double,
    dayParams: Map<String, Double>,
    tRef: Double = 2.0,
    k: Double = 0.8
): Double {
    if (pt <= 0) return 0.0

    val r = a / pt
    val alpha = dayParams["alpha"] ?: 0.5
    val cap = dayParams["cap"] ?: 1.4

    val ar = if (r < 1) {
        val beta = 1 + k * (tRef / (tRef + pt))
        r * beta
    } else {
        min(1 + alpha * (r - 1), cap)
    }

    Log.d("EFFICIENCY_DEBUG", "AR computed: r=$r alpha=$alpha cap=$cap -> AR=$ar")
    return ar
}

// --------------------------------------------------------------------
// 3️⃣  Equivalent of shape_ar()
// --------------------------------------------------------------------
fun shapeAR(ar: Double, params: Map<String, Double>): Double {
    val gamma = 1 + ((params["gamma"] ?: 1.0) - 1) * 0.5   // reduce penalty
    val delta = 1 + ((params["delta"] ?: 1.0) - 1) * 0.5   // reduce generosity

    val shaped = if (ar <= 1) ar.pow(gamma) else 1 + delta * (ar - 1)
    Log.d("EFFICIENCY_DEBUG", "shapeAR: gamma=$gamma delta=$delta -> shaped=$shaped")
    return shaped
}

// --------------------------------------------------------------------
// 4️⃣  Equivalent of compute_task_score()
// --------------------------------------------------------------------
fun computeTaskScore(
    plannedTime: Double,
    achievedTime: Double,
    importance: Double,
    quality: Double,
    params: Map<String, Double>,
    dayType: String = "None"
): Double {
    val ar = if (plannedTime > 0) achievedTime / plannedTime else 0.0

    // --- Softer AR shaping (dominant factor)
    val arShaped = when {
        ar < 0.5 -> 0.2 + 0.4 * ar
        ar <= 1 -> 0.35 + 0.6 * ar
        else -> 1 + 0.8 * (ar - 1)
    }

    // --- Softer importance & quality factor
    val iqFactor = 0.3 + 0.7 * ((0.7 * importance) + (0.4 * quality))

    // --- Small effect of day type (uses cap)
    val dayFactor = 1.5 - 0.4 * (params["cap"] ?: 1.0)

    // --- Final task score
    val taskScore = arShaped * iqFactor * dayFactor

    Log.d(
        "EFFICIENCY_DEBUG",
        "TaskScore: ar=$ar arShaped=$arShaped iqFactor=$iqFactor dayFactor=$dayFactor -> taskScore=$taskScore"
    )

    return taskScore
}

// --------------------------------------------------------------------
// 5️⃣  Equivalent of compute_daily_efficiency()
// --------------------------------------------------------------------
fun computeDailyEfficiency(
    taskScores: List<Double>,
    importanceList: List<Double>,
    qualityList: List<Double>,
    w1: Double = 0.5,
    w2: Double = 0.5
): Double {
    val numerator = taskScores.sum()
    val denominator = importanceList.zip(qualityList).sumOf { (i, q) -> w1 * i + w2 * q }

    val result = if (denominator > 0) numerator / denominator else 0.0
    Log.d("EFFICIENCY_DEBUG", "Efficiency: num=$numerator denom=$denominator -> eff=$result")
    return result
}
