package com.example.sensor

import android.content.Context
import android.hardware.Sensor
import android.hardware.SensorEvent
import android.hardware.SensorEventListener
import android.hardware.SensorManager
import androidx.compose.runtime.Immutable
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlin.math.abs

@Immutable
data class CompassState(
    val azimuthDegrees: Float = 0f,
    val qiblaBearing: Float = 0f,
    val isFacingQibla: Boolean = false,
    val hasSensor: Boolean = true
)

class CompassSensorManager(context: Context) : SensorEventListener {

    private val sensorManager = context.getSystemService(Context.SENSOR_SERVICE) as? SensorManager
    private val rotationVectorSensor = sensorManager?.getDefaultSensor(Sensor.TYPE_ROTATION_VECTOR)
    private val accelerometerSensor = sensorManager?.getDefaultSensor(Sensor.TYPE_ACCELEROMETER)
    private val magneticSensor = sensorManager?.getDefaultSensor(Sensor.TYPE_MAGNETIC_FIELD)

    private val _compassState = MutableStateFlow(CompassState())
    val compassState: StateFlow<CompassState> = _compassState.asStateFlow()

    private var targetQiblaBearing: Float = 0f
    private var isListening: Boolean = false
    private val gravity = FloatArray(3)
    private val geomagnetic = FloatArray(3)
    private val rotationMatrix = FloatArray(9)
    private val inclinationMatrix = FloatArray(9)
    private val orientationAngles = FloatArray(3)
    private var smoothedAzimuth = 0f
    private var lastEmittedAzimuth = -999f

    fun updateQiblaBearing(qiblaBearing: Float) {
        targetQiblaBearing = qiblaBearing
        val qiblaDiff = abs((smoothedAzimuth - targetQiblaBearing + 360f) % 360f)
        val isFacing = qiblaDiff < 6f || qiblaDiff > 354f
        _compassState.value = _compassState.value.copy(
            qiblaBearing = qiblaBearing,
            isFacingQibla = isFacing
        )
    }

    fun startListening(qiblaBearing: Float) {
        targetQiblaBearing = qiblaBearing
        val hasRotation = rotationVectorSensor != null
        val hasAccMag = accelerometerSensor != null && magneticSensor != null

        if (!hasRotation && !hasAccMag) {
            _compassState.value = CompassState(
                azimuthDegrees = 0f,
                qiblaBearing = qiblaBearing,
                hasSensor = false
            )
            return
        }

        if (isListening) {
            updateQiblaBearing(qiblaBearing)
            return
        }

        isListening = true
        if (hasRotation) {
            sensorManager?.registerListener(this, rotationVectorSensor, SensorManager.SENSOR_DELAY_UI)
        } else {
            sensorManager?.registerListener(this, accelerometerSensor, SensorManager.SENSOR_DELAY_UI)
            sensorManager?.registerListener(this, magneticSensor, SensorManager.SENSOR_DELAY_UI)
        }
    }

    fun stopListening() {
        if (!isListening) return
        isListening = false
        sensorManager?.unregisterListener(this)
    }

    override fun onSensorChanged(event: SensorEvent?) {
        if (event == null || !isListening) return

        var azimuth = 0f

        if (event.sensor.type == Sensor.TYPE_ROTATION_VECTOR) {
            SensorManager.getRotationMatrixFromVector(rotationMatrix, event.values)
            SensorManager.getOrientation(rotationMatrix, orientationAngles)
            azimuth = Math.toDegrees(orientationAngles[0].toDouble()).toFloat()
        } else {
            if (event.sensor.type == Sensor.TYPE_ACCELEROMETER) {
                System.arraycopy(event.values, 0, gravity, 0, 3)
            } else if (event.sensor.type == Sensor.TYPE_MAGNETIC_FIELD) {
                System.arraycopy(event.values, 0, geomagnetic, 0, 3)
            } else {
                return
            }

            if (SensorManager.getRotationMatrix(rotationMatrix, inclinationMatrix, gravity, geomagnetic)) {
                SensorManager.getOrientation(rotationMatrix, orientationAngles)
                azimuth = Math.toDegrees(orientationAngles[0].toDouble()).toFloat()
            } else {
                return
            }
        }

        azimuth = (azimuth + 360f) % 360f

        // Smooth filtering
        val alpha = 0.25f
        var diff = azimuth - smoothedAzimuth
        while (diff < -180f) diff += 360f
        while (diff > 180f) diff -= 360f
        smoothedAzimuth = (smoothedAzimuth + alpha * diff + 360f) % 360f

        val qiblaDiff = abs((smoothedAzimuth - targetQiblaBearing + 360f) % 360f)
        val isFacing = qiblaDiff < 6f || qiblaDiff > 354f

        var emitDelta = abs(smoothedAzimuth - lastEmittedAzimuth)
        if (emitDelta > 180f) emitDelta = 360f - emitDelta

        val prev = _compassState.value
        if (lastEmittedAzimuth < 0f || emitDelta >= 0.35f || isFacing != prev.isFacingQibla || targetQiblaBearing != prev.qiblaBearing) {
            lastEmittedAzimuth = smoothedAzimuth
            _compassState.value = CompassState(
                azimuthDegrees = smoothedAzimuth,
                qiblaBearing = targetQiblaBearing,
                isFacingQibla = isFacing,
                hasSensor = true
            )
        }
    }

    override fun onAccuracyChanged(sensor: Sensor?, accuracy: Int) {}
}
