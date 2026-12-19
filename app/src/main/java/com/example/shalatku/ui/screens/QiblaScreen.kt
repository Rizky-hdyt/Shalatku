package com.example.shalatku.ui.screens

import android.content.Context
import android.hardware.Sensor
import android.hardware.SensorEvent
import android.hardware.SensorEventListener
import android.hardware.SensorManager
import android.view.Surface
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.State
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.example.shalatku.R
import kotlin.math.roundToInt

@Composable
fun QiblaScreen(
    qiblaDirection: Double?,
    isLoading: Boolean,
    errorMessage: String?,
    onLoad: () -> Unit,
    modifier: Modifier = Modifier
) {
    LaunchedEffect(Unit) { onLoad() }

    Column(
        modifier = modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(16.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(16.dp, Alignment.CenterVertically)
    ) {
        Text("Qibla Finder", style = MaterialTheme.typography.headlineMedium)

        if (qiblaDirection != null) {
            Text(
                "Qibla direction: ${qiblaDirection.roundToInt()}° from true North",
                style = MaterialTheme.typography.titleMedium
            )
            QiblaCompass(qiblaDirection)
        } else if (isLoading) {
            CircularProgressIndicator()
        }

        if (errorMessage != null) {
            Text(
                text = errorMessage,
                color = MaterialTheme.colorScheme.error,
                textAlign = TextAlign.Center
            )
            Button(onClick = onLoad) { Text("Retry") }
        }
    }
}

@Composable
private fun QiblaCompass(qiblaDirection: Double) {
    val context = LocalContext.current
    val sensorManager = remember(context) {
        context.getSystemService(Context.SENSOR_SERVICE) as SensorManager
    }
    val rotationSensor = remember(sensorManager) {
        sensorManager.getDefaultSensor(Sensor.TYPE_ROTATION_VECTOR)
    }

    if (rotationSensor == null) return

    val heading by rememberHeading(sensorManager, rotationSensor)
    val currentHeading = heading ?: return

    val relativeAngle = ((qiblaDirection - currentHeading + 360) % 360).toFloat()

    Icon(
        painter = painterResource(R.drawable.ic_qibla_arrow),
        contentDescription = "Qibla direction",
        tint = MaterialTheme.colorScheme.primary,
        modifier = Modifier
            .size(200.dp)
            .graphicsLayer { rotationZ = relativeAngle }
    )
}

@Composable
private fun rememberHeading(sensorManager: SensorManager, sensor: Sensor): State<Float?> {
    val view = LocalView.current
    val heading = remember { mutableStateOf<Float?>(null) }

    DisposableEffect(sensorManager, sensor, view) {
        val listener = object : SensorEventListener {
            private val rotationMatrix = FloatArray(9)
            private val orientation = FloatArray(3)

            override fun onSensorChanged(event: SensorEvent) {
                SensorManager.getRotationMatrixFromVector(rotationMatrix, event.values)
                SensorManager.getOrientation(rotationMatrix, orientation)
                val azimuth = Math.toDegrees(orientation[0].toDouble()).toFloat()
                val screenRotation = when (view.display?.rotation) {
                    Surface.ROTATION_90 -> 90f
                    Surface.ROTATION_180 -> 180f
                    Surface.ROTATION_270 -> 270f
                    else -> 0f
                }
                heading.value = (azimuth + screenRotation + 360) % 360
            }

            override fun onAccuracyChanged(sensor: Sensor?, accuracy: Int) = Unit
        }
        sensorManager.registerListener(listener, sensor, SensorManager.SENSOR_DELAY_UI)
        onDispose { sensorManager.unregisterListener(listener) }
    }
    return heading
}
