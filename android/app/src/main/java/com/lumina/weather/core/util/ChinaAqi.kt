package com.lumina.weather.core.util

import kotlin.math.max
import kotlin.math.roundToInt

/**
 * 中国 AQI，按 HJ 633-2012 的 IAQI 分段线性插值。
 * 输入浓度单位：PM2.5/PM10/SO2/NO2/O3 为 μg/m³，CO 为 μg/m³（内部换算 mg/m³）。
 * 数据来自 CAMS 模式，不是国控站实测，仅作参考。
 */
object ChinaAqi {

    data class Result(
        val aqi: Int,
        val category: String,
        val primary: String?,
        val advice: String,
        val colorArgb: Long
    )

    private val iaqi = doubleArrayOf(0.0, 50.0, 100.0, 150.0, 200.0, 300.0, 400.0, 500.0)

    private val pm25 = doubleArrayOf(0.0, 35.0, 75.0, 115.0, 150.0, 250.0, 350.0, 500.0)
    private val pm10 = doubleArrayOf(0.0, 50.0, 150.0, 250.0, 350.0, 420.0, 500.0, 600.0)
    private val so2 = doubleArrayOf(0.0, 50.0, 150.0, 475.0, 800.0, 1600.0, 2100.0, 2620.0)
    private val no2 = doubleArrayOf(0.0, 40.0, 80.0, 180.0, 280.0, 565.0, 750.0, 940.0)
    private val co = doubleArrayOf(0.0, 2.0, 4.0, 14.0, 24.0, 36.0, 48.0, 60.0)
    private val o3 = doubleArrayOf(0.0, 160.0, 200.0, 300.0, 400.0, 800.0, 1000.0, 1200.0)

    fun calculate(
        pm25: Double?,
        pm10: Double?,
        so2: Double?,
        no2: Double?,
        coUg: Double?,
        o3: Double?
    ): Result? {
        val items = buildList {
            pm25?.let { add("PM2.5" to iaqiOf(it, this@ChinaAqi.pm25)) }
            pm10?.let { add("PM10" to iaqiOf(it, this@ChinaAqi.pm10)) }
            so2?.let { add("SO₂" to iaqiOf(it, this@ChinaAqi.so2)) }
            no2?.let { add("NO₂" to iaqiOf(it, this@ChinaAqi.no2)) }
            coUg?.let { add("CO" to iaqiOf(it / 1000.0, this@ChinaAqi.co)) }
            o3?.let { add("O₃" to iaqiOf(it, this@ChinaAqi.o3)) }
        }
        if (items.isEmpty()) return null
        val (primary, value) = items.maxByOrNull { it.second } ?: return null
        val aqi = value.roundToInt().coerceIn(0, 500)
        val category = when {
            aqi <= 50 -> "优"
            aqi <= 100 -> "良"
            aqi <= 150 -> "轻度污染"
            aqi <= 200 -> "中度污染"
            aqi <= 300 -> "重度污染"
            else -> "严重污染"
        }
        val color = when (category) {
            "优" -> 0xFF6FE3C8
            "良" -> 0xFFC9E36F
            "轻度污染" -> 0xFFFFC35A
            "中度污染" -> 0xFFFF926B
            "重度污染" -> 0xFFE06B9A
            else -> 0xFFA46BE0
        }
        return Result(
            aqi = aqi,
            category = category,
            primary = primary.takeIf { aqi > 50 },
            advice = aqiAdvice(category),
            colorArgb = color
        )
    }

    private fun iaqiOf(value: Double, bp: DoubleArray): Double {
        if (value <= 0) return 0.0
        if (value >= bp.last()) return 500.0
        for (i in 1 until bp.size) {
            if (value <= bp[i]) {
                val lowBp = bp[i - 1]
                val highBp = bp[i]
                val lowI = iaqi[i - 1]
                val highI = iaqi[i]
                return lowI + (highI - lowI) * (value - lowBp) / (highBp - lowBp)
            }
        }
        return 500.0
    }

    fun maxOf(vararg values: Int?): Int? = values.filterNotNull().maxOrNull()?.let { max(it, 0) }
}
