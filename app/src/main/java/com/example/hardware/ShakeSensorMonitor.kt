package com.example.hardware

import android.content.Context
import android.hardware.Sensor
import android.hardware.SensorEvent
import android.hardware.SensorEventListener
import android.hardware.SensorManager
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.callbackFlow
import kotlin.math.sqrt

class ShakeSensorMonitor(context: Context) {
    private val sensorManager =
        context.applicationContext.getSystemService(Context.SENSOR_SERVICE) as? SensorManager

    fun observeDeviceShakeEvents(): Flow<Float> = callbackFlow {
        val manager = sensorManager
        val accelerometer = manager?.getDefaultSensor(Sensor.TYPE_ACCELEROMETER)
        if (manager == null || accelerometer == null) {
            close()
            return@callbackFlow
        }

        val gravity = FloatArray(3)
        var initialized = false
        var lastEmitTime = 0L

        val listener = object : SensorEventListener {
            override fun onSensorChanged(event: SensorEvent) {
                val x = event.values[0]
                val y = event.values[1]
                val z = event.values[2]
                if (!initialized) {
                    gravity[0] = x
                    gravity[1] = y
                    gravity[2] = z
                    initialized = true
                    return
                }
                val alpha = 0.8f
                gravity[0] = alpha * gravity[0] + (1 - alpha) * x
                gravity[1] = alpha * gravity[1] + (1 - alpha) * y
                gravity[2] = alpha * gravity[2] + (1 - alpha) * z

                val lx = x - gravity[0]
                val ly = y - gravity[1]
                val lz = z - gravity[2]
                val linearMag = sqrt(lx * lx + ly * ly + lz * lz)

                val now = System.currentTimeMillis()
                if (linearMag > 8.5f && now - lastEmitTime > 120L) {
                    lastEmitTime = now
                    trySend(linearMag)
                }
            }

            override fun onAccuracyChanged(sensor: Sensor?, accuracy: Int) = Unit
        }

        manager.registerListener(listener, accelerometer, SensorManager.SENSOR_DELAY_GAME)
        awaitClose {
            manager.unregisterListener(listener)
        }
    }
}
