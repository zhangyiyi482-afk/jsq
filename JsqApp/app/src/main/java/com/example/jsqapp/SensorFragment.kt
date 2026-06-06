package com.example.jsqapp

import android.hardware.Sensor
import android.hardware.SensorEvent
import android.hardware.SensorEventListener
import android.hardware.SensorManager
import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.TextView
import androidx.fragment.app.Fragment
import kotlin.math.roundToInt

class SensorFragment : Fragment(), SensorEventListener {

    private var sensorManager: SensorManager? = null
    private var compassNeedle: View? = null

    private var accelerometerValues = FloatArray(3)
    private var magneticValues = FloatArray(3)
    private var gravityValues = FloatArray(3)
    private var orientationValues = FloatArray(3)
    private var hasAccelerometer = false
    private var hasMagnetic = false

    override fun onCreateView(
        inflater: LayoutInflater,
        container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View? {
        return inflater.inflate(R.layout.fragment_sensor, container, false)
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)
        compassNeedle = view.findViewById(R.id.compassNeedle)
        sensorManager = requireContext().getSystemService(SensorManager::class.java)
    }

    override fun onResume() {
        super.onResume()
        registerSensors()
    }

    override fun onPause() {
        super.onPause()
        sensorManager?.unregisterListener(this)
    }

    private fun registerSensors() {
        val manager = sensorManager ?: return
        manager.getDefaultSensor(Sensor.TYPE_ACCELEROMETER)?.let {
            manager.registerListener(this, it, SensorManager.SENSOR_DELAY_UI)
        }
        manager.getDefaultSensor(Sensor.TYPE_MAGNETIC_FIELD)?.let {
            manager.registerListener(this, it, SensorManager.SENSOR_DELAY_UI)
        }
        manager.getDefaultSensor(Sensor.TYPE_GRAVITY)?.let {
            manager.registerListener(this, it, SensorManager.SENSOR_DELAY_UI)
        } ?: manager.getDefaultSensor(Sensor.TYPE_ACCELEROMETER)?.let {
            // 部分设备无重力传感器，用加速度计近似
        }
        manager.getDefaultSensor(Sensor.TYPE_ORIENTATION)?.let {
            manager.registerListener(this, it, SensorManager.SENSOR_DELAY_UI)
        }
        manager.getDefaultSensor(Sensor.TYPE_PRESSURE)?.let {
            manager.registerListener(this, it, SensorManager.SENSOR_DELAY_UI)
        }
        manager.getDefaultSensor(Sensor.TYPE_GYROSCOPE)?.let {
            manager.registerListener(this, it, SensorManager.SENSOR_DELAY_UI)
        }
    }

    override fun onSensorChanged(event: SensorEvent) {
        val view = view ?: return
        when (event.sensor.type) {
            Sensor.TYPE_ACCELEROMETER -> {
                accelerometerValues = event.values.clone()
                hasAccelerometer = true
                view.findViewById<TextView>(R.id.tvAccelerometer).text =
                    formatAxis("加速度传感器", event.values, "m/s²")
                updateCompass(view)
            }

            Sensor.TYPE_MAGNETIC_FIELD -> {
                magneticValues = event.values.clone()
                hasMagnetic = true
                updateCompass(view)
            }

            Sensor.TYPE_GRAVITY -> {
                gravityValues = event.values.clone()
                view.findViewById<TextView>(R.id.tvGravity).text =
                    formatAxis("重力传感器", event.values, "m/s²")
            }

            Sensor.TYPE_ORIENTATION -> {
                orientationValues = event.values.clone()
                val azimuth = event.values[0]
                val pitch = event.values[1]
                val roll = event.values[2]
                view.findViewById<TextView>(R.id.tvOrientation).text =
                    "方位角：${azimuth.roundToInt()}°\n" +
                    "俯仰角：${pitch.roundToInt()}°\n" +
                    "横滚角：${roll.roundToInt()}°"
                compassNeedle?.rotation = -azimuth
                view.findViewById<TextView>(R.id.tvCompassDirection).text =
                    directionText(azimuth)
            }

            Sensor.TYPE_PRESSURE -> {
                val pressure = event.values[0]
                val altitude = SensorManager.getAltitude(
                    SensorManager.PRESSURE_STANDARD_ATMOSPHERE,
                    pressure
                )
                view.findViewById<TextView>(R.id.tvPressure).text =
                    "气压：${"%.2f".format(pressure)} hPa\n" +
                    "估算海拔：${"%.1f".format(altitude)} m"
            }

            Sensor.TYPE_GYROSCOPE -> {
                view.findViewById<TextView>(R.id.tvGyroscope).text =
                    formatAxis("陀螺仪", event.values, "rad/s")
            }
        }
    }

    private fun updateCompass(view: View) {
        if (!hasAccelerometer || !hasMagnetic) return
        val rotationMatrix = FloatArray(9)
        val orientation = FloatArray(3)
        if (SensorManager.getRotationMatrix(
                rotationMatrix,
                null,
                accelerometerValues,
                magneticValues
            )
        ) {
            SensorManager.getOrientation(rotationMatrix, orientation)
            val azimuth = Math.toDegrees(orientation[0].toDouble()).toFloat()
            val normalized = (azimuth + 360) % 360
            compassNeedle?.rotation = -normalized
            view.findViewById<TextView>(R.id.tvCompassDirection).text =
                directionText(normalized)
        }
    }

    private fun directionText(azimuth: Float): String {
        return when {
            azimuth >= 337.5f || azimuth < 22.5f -> "正北"
            azimuth < 67.5f -> "东北"
            azimuth < 112.5f -> "正东"
            azimuth < 157.5f -> "东南"
            azimuth < 202.5f -> "正南"
            azimuth < 247.5f -> "西南"
            azimuth < 292.5f -> "正西"
            else -> "西北"
        }
    }

    private fun formatAxis(name: String, values: FloatArray, unit: String): String {
        return "X轴：${"%.2f".format(values[0])} $unit\n" +
            "Y轴：${"%.2f".format(values[1])} $unit\n" +
            "Z轴：${"%.2f".format(values[2])} $unit"
    }

    override fun onAccuracyChanged(sensor: Sensor?, accuracy: Int) = Unit
}
