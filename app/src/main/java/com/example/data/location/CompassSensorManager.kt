package com.example.data.location

import android.content.Context
import android.hardware.Sensor
import android.hardware.SensorEvent
import android.hardware.SensorEventListener
import android.hardware.SensorManager
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.callbackFlow

data class CompassState(
  val azimuthDegrees: Float? = null,
  val isAvailable: Boolean = false,
)

class CompassSensorManager(context: Context) {

  private val sensorManager = context.getSystemService(Context.SENSOR_SERVICE) as? SensorManager

  fun observeAzimuth(): Flow<CompassState> = callbackFlow {
    val sm = sensorManager
    if (sm == null) {
      trySend(CompassState(azimuthDegrees = null, isAvailable = false))
      close()
      return@callbackFlow
    }

    val rotationSensor = sm.getDefaultSensor(Sensor.TYPE_ROTATION_VECTOR)
    val accelSensor = sm.getDefaultSensor(Sensor.TYPE_ACCELEROMETER)
    val magnetSensor = sm.getDefaultSensor(Sensor.TYPE_MAGNETIC_FIELD)

    if (rotationSensor == null && (accelSensor == null || magnetSensor == null)) {
      trySend(CompassState(azimuthDegrees = null, isAvailable = false))
      close()
      return@callbackFlow
    }

    val gravity = FloatArray(3)
    val geomagnetic = FloatArray(3)
    var hasGravity = false
    var hasMagnet = false
    val rotationMatrix = FloatArray(9)
    val orientation = FloatArray(3)
    var smoothedAzimuth: Float? = null

    val listener =
      object : SensorEventListener {
        override fun onSensorChanged(event: SensorEvent) {
          when (event.sensor.type) {
            Sensor.TYPE_ROTATION_VECTOR -> {
              SensorManager.getRotationMatrixFromVector(rotationMatrix, event.values)
              SensorManager.getOrientation(rotationMatrix, orientation)
              val rawDeg = ((Math.toDegrees(orientation[0].toDouble()) + 360.0) % 360.0).toFloat()
              emitSmoothed(rawDeg)
            }
            Sensor.TYPE_ACCELEROMETER -> {
              System.arraycopy(event.values, 0, gravity, 0, 3)
              hasGravity = true
              if (hasMagnet && SensorManager.getRotationMatrix(rotationMatrix, null, gravity, geomagnetic)) {
                SensorManager.getOrientation(rotationMatrix, orientation)
                val rawDeg = ((Math.toDegrees(orientation[0].toDouble()) + 360.0) % 360.0).toFloat()
                emitSmoothed(rawDeg)
              }
            }
            Sensor.TYPE_MAGNETIC_FIELD -> {
              System.arraycopy(event.values, 0, geomagnetic, 0, 3)
              hasMagnet = true
              if (hasGravity && SensorManager.getRotationMatrix(rotationMatrix, null, gravity, geomagnetic)) {
                SensorManager.getOrientation(rotationMatrix, orientation)
                val rawDeg = ((Math.toDegrees(orientation[0].toDouble()) + 360.0) % 360.0).toFloat()
                emitSmoothed(rawDeg)
              }
            }
          }
        }

        private fun emitSmoothed(rawDeg: Float) {
          val prev = smoothedAzimuth
          val next =
            if (prev == null) {
              rawDeg
            } else {
              var diff = rawDeg - prev
              if (diff > 180f) diff -= 360f
              if (diff < -180f) diff += 360f
              (prev + diff * 0.22f + 360f) % 360f
            }
          smoothedAzimuth = next
          trySend(CompassState(azimuthDegrees = next, isAvailable = true))
        }

        override fun onAccuracyChanged(sensor: Sensor?, accuracy: Int) = Unit
      }

    if (rotationSensor != null) {
      sm.registerListener(listener, rotationSensor, SensorManager.SENSOR_DELAY_UI)
    } else {
      sm.registerListener(listener, accelSensor, SensorManager.SENSOR_DELAY_UI)
      sm.registerListener(listener, magnetSensor, SensorManager.SENSOR_DELAY_UI)
    }

    awaitClose { sm.unregisterListener(listener) }
  }
}
