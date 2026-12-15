package com.antamxe.motioncues.sensor

import android.content.Context
import android.hardware.Sensor
import android.hardware.SensorEvent
import android.hardware.SensorEventListener
import android.hardware.SensorManager
import kotlin.math.abs
import kotlin.math.sign

/**
 * Đọc cảm biến Linear Acceleration (loại bỏ trọng lực) và Gyroscope để ước lượng
 * chuyển động của xe theo phương ngang (cua trái/phải) và dọc (tăng ga/phanh).
 * Có cơ chế tự dự phòng sang Accelerometer + High-Pass Filter nếu máy không có cảm biến ảo.
 */
class MotionSensorEngine(
    context: Context,
    private val onMotionSample: (offsetX: Float, offsetY: Float, rawAx: Float, rawAy: Float, yaw: Float) -> Unit
) : SensorEventListener {

    private val sensorManager = context.getSystemService(Context.SENSOR_SERVICE) as SensorManager
    private val linearAccelSensor: Sensor? = sensorManager.getDefaultSensor(Sensor.TYPE_LINEAR_ACCELERATION)
    private val rawAccelSensor: Sensor? = sensorManager.getDefaultSensor(Sensor.TYPE_ACCELEROMETER)
    private val gyroSensor: Sensor? = sensorManager.getDefaultSensor(Sensor.TYPE_GYROSCOPE)

    private var usingFallbackAccel = false
    private val gravity = FloatArray(3)

    private var filteredAx = 0f
    private var filteredAy = 0f
    private var yawRate = 0f

    // Vị trí dịch chuyển tích hợp cho các chấm (đơn vị chuẩn hóa -1f..1f)
    private var cueOffsetX = 0f
    private var cueOffsetY = 0f
    private var lastTimestampNs = 0L

    @Volatile var sensitivity: Float = 1.25f
    @Volatile var smoothing: Float = 0.16f
    @Volatile var deadzone: Float = 0.22f

    fun start() {
        lastTimestampNs = 0L
        if (linearAccelSensor != null) {
            usingFallbackAccel = false
            sensorManager.registerListener(this, linearAccelSensor, SensorManager.SENSOR_DELAY_GAME)
        } else if (rawAccelSensor != null) {
            usingFallbackAccel = true
            sensorManager.registerListener(this, rawAccelSensor, SensorManager.SENSOR_DELAY_GAME)
        }

        gyroSensor?.let {
            sensorManager.registerListener(this, it, SensorManager.SENSOR_DELAY_GAME)
        }
    }

    fun stop() {
        sensorManager.unregisterListener(this)
        filteredAx = 0f
        filteredAy = 0f
        yawRate = 0f
        cueOffsetX = 0f
        cueOffsetY = 0f
    }

    override fun onSensorChanged(event: SensorEvent) {
        when (event.sensor.type) {
            Sensor.TYPE_LINEAR_ACCELERATION -> {
                processLinearAcceleration(event.values[0], event.values[1], event.values[2], event.timestamp)
            }
            Sensor.TYPE_ACCELEROMETER -> {
                if (!usingFallbackAccel) return
                // Bộ lọc thông thấp tách trọng lực khỏi gia tốc xe
                val alpha = 0.85f
                gravity[0] = alpha * gravity[0] + (1f - alpha) * event.values[0]
                gravity[1] = alpha * gravity[1] + (1f - alpha) * event.values[1]
                gravity[2] = alpha * gravity[2] + (1f - alpha) * event.values[2]
                val linX = event.values[0] - gravity[0]
                val linY = event.values[1] - gravity[1]
                val linZ = event.values[2] - gravity[2]
                processLinearAcceleration(linX, linY, linZ, event.timestamp)
            }
            Sensor.TYPE_GYROSCOPE -> {
                // Xoay quanh trục dọc màn hình / yaw xe
                yawRate = yawRate * 0.75f + event.values[2] * 0.25f
            }
        }
    }

    private fun processLinearAcceleration(x: Float, y: Float, z: Float, timestampNs: Long) {
        if (lastTimestampNs == 0L) {
            lastTimestampNs = timestampNs
            return
        }
        val dt = ((timestampNs - lastTimestampNs) / 1_000_000_000f).coerceIn(0.001f, 0.05f)
        lastTimestampNs = timestampNs

        // Khi cầm điện thoại dọc hơi nghiêng (~45 độ), gia tốc tiến/lùi của xe tác động vào cả trục Y và Z
        val longitudinal = (y * 0.45f - z * 0.85f)
        val lateral = x

        val cleanX = applyDeadzone(lateral, deadzone)
        val cleanY = applyDeadzone(longitudinal, deadzone)

        val alpha = smoothing.coerceIn(0.05f, 0.45f)
        filteredAx += (cleanX - filteredAx) * alpha
        filteredAy += (cleanY - filteredAy) * alpha

        // Kết hợp thêm tốc độ xoay góc (cua xe) để chấm phản hồi mượt khi xe vào cua dài
        val combinedLateral = -filteredAx + (yawRate * 1.4f)
        val combinedLongitudinal = -filteredAy

        // Tích hợp vận tốc bù trừ + lực lò xo hồi tâm nhẹ khi xe đi đều
        val springReturn = 2.6f
        cueOffsetX += (combinedLateral * sensitivity * 0.42f - cueOffsetX * springReturn) * dt
        cueOffsetY += (combinedLongitudinal * sensitivity * 0.42f - cueOffsetY * springReturn) * dt

        cueOffsetX = cueOffsetX.coerceIn(-1.4f, 1.4f)
        cueOffsetY = cueOffsetY.coerceIn(-1.4f, 1.4f)

        onMotionSample(cueOffsetX, cueOffsetY, filteredAx, filteredAy, yawRate)
    }

    private fun applyDeadzone(value: Float, threshold: Float): Float {
        val magnitude = abs(value)
        return if (magnitude < threshold) 0f else (magnitude - threshold) * sign(value)
    }

    override fun onAccuracyChanged(sensor: Sensor?, accuracy: Int) = Unit
}
