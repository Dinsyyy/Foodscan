package com.dinsy.foodscan.data

import android.content.Context
import android.hardware.Sensor
import android.hardware.SensorEvent
import android.hardware.SensorEventListener
import android.hardware.SensorManager
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.State
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.ui.platform.LocalContext
import com.dinsy.foodscan.domain.DeviceOrientation
import kotlin.math.atan2
import kotlin.math.sqrt

@Composable
fun rememberDeviceOrientation(): State<DeviceOrientation> {
    val context = LocalContext.current
    val state = remember { mutableStateOf(DeviceOrientation()) }

    DisposableEffect(context) {
        val manager = context.getSystemService(Context.SENSOR_SERVICE) as SensorManager
        val rotationSensor = manager.getDefaultSensor(Sensor.TYPE_ROTATION_VECTOR)
        val accelSensor = manager.getDefaultSensor(Sensor.TYPE_ACCELEROMETER)
        val sensor = rotationSensor ?: accelSensor

        val listener = object : SensorEventListener {
            override fun onSensorChanged(event: SensorEvent) {
                if (event.sensor.type == Sensor.TYPE_ROTATION_VECTOR) {
                    val rotationMatrix = FloatArray(9)
                    SensorManager.getRotationMatrixFromVector(rotationMatrix, event.values)
                    val angles = FloatArray(3)
                    SensorManager.getOrientation(rotationMatrix, angles)
                    state.value = DeviceOrientation(
                        pitch = Math.toDegrees(angles[1].toDouble()).toFloat(),
                        roll = Math.toDegrees(angles[2].toDouble()).toFloat(),
                    )
                } else {
                    val gx = event.values[0]
                    val gy = event.values[1]
                    val gz = event.values[2]
                    state.value = DeviceOrientation(
                        pitch = Math.toDegrees(atan2(-gx.toDouble(), sqrt((gy * gy + gz * gz).toDouble()))).toFloat(),
                        roll = Math.toDegrees(atan2(gy.toDouble(), gz.toDouble())).toFloat(),
                    )
                }
            }

            override fun onAccuracyChanged(sensor: Sensor?, accuracy: Int) = Unit
        }

        if (sensor != null) manager.registerListener(listener, sensor, SensorManager.SENSOR_DELAY_UI)
        onDispose { manager.unregisterListener(listener) }
    }

    return state
}
