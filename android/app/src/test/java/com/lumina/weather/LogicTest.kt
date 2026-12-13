package com.lumina.weather

import com.lumina.weather.core.model.PrecipUnit
import com.lumina.weather.core.model.TempUnit
import com.lumina.weather.core.model.WeatherKind
import com.lumina.weather.core.model.WindUnit
import com.lumina.weather.core.model.weatherInfo
import com.lumina.weather.core.util.ChinaAqi
import com.lumina.weather.core.util.formatPrecip
import com.lumina.weather.core.util.formatTemp
import com.lumina.weather.core.util.formatWind
import com.lumina.weather.core.util.moonPhase
import com.lumina.weather.core.util.windDirectionLabel
import com.lumina.weather.core.util.windScale
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.LocalDate

class LogicTest {

    @Test
    fun temperatureConversion() {
        assertEquals("-4°", formatTemp(-4.0, TempUnit.C))
        assertEquals("25°", formatTemp(-4.0, TempUnit.F))
        assertEquals("0°C", formatTemp(0.0, TempUnit.C, showUnit = true))
    }

    @Test
    fun windConversion() {
        assertEquals("10.0 km/h", formatWind(10.0, WindUnit.KMH))
        assertEquals("2.8 m/s", formatWind(10.0, WindUnit.MS))
        assertEquals("6.2 mph", formatWind(10.0, WindUnit.MPH))
        assertEquals("3 级", windScale(15.0))
        assertEquals("北", windDirectionLabel(0))
        assertEquals("东", windDirectionLabel(90))
        assertEquals("南", windDirectionLabel(180))
        assertEquals("西", windDirectionLabel(270))
    }

    @Test
    fun precipitationConversion() {
        assertEquals("1.0 mm", formatPrecip(1.0, PrecipUnit.MM))
        assertEquals("0.04 in", formatPrecip(1.0, PrecipUnit.IN))
    }

    @Test
    fun chinaAqiBreakpoints() {
        val good = ChinaAqi.calculate(35.0, 50.0, 50.0, 40.0, 2000.0, 100.0)
        assertNotNull(good)
        assertEquals(50, good!!.aqi)
        assertEquals("优", good.category)

        val polluted = ChinaAqi.calculate(115.0, 150.0, 50.0, 40.0, 2000.0, 100.0)
        assertNotNull(polluted)
        assertEquals(150, polluted!!.aqi)
        assertEquals("轻度污染", polluted.category)
        assertEquals("PM2.5", polluted.primary)
    }

    @Test
    fun weatherCodeMapping() {
        val snow = weatherInfo(73, true)
        assertEquals(WeatherKind.SNOW, snow.kind)
        assertTrue(snow.isSnow)
        assertTrue(snow.isPrecip)

        val storm = weatherInfo(95, true)
        assertTrue(storm.isStorm)
        assertEquals("雷暴", storm.label)

        val nightClear = weatherInfo(0, false)
        assertEquals("晴夜", nightClear.label)
    }

    @Test
    fun moonPhaseIsInRange() {
        val moon = moonPhase(LocalDate.of(2026, 12, 12))
        assertTrue(moon.illumination in 0.0..1.0)
        assertTrue(moon.ageDays in 0.0..29.54)
        assertTrue(moon.name.isNotBlank())
    }
}
