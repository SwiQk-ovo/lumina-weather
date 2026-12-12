package com.lumina.weather.ui.cities

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.LocationOn
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.produceState
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.lumina.weather.WeatherUiState
import com.lumina.weather.WeatherViewModel
import com.lumina.weather.core.model.Place
import com.lumina.weather.core.model.TempUnit
import com.lumina.weather.core.model.WeatherBundle
import com.lumina.weather.core.model.weatherInfo
import com.lumina.weather.core.util.formatTemp
import com.lumina.weather.ui.components.WeatherGlyph
import com.lumina.weather.ui.theme.GlassIconButton
import com.lumina.weather.ui.theme.GlassSurface
import com.lumina.weather.ui.theme.LocalGlassStyle

@Composable
fun CitiesScreen(
    viewModel: WeatherViewModel,
    onOpenSearch: () -> Unit,
    onOpenWeather: () -> Unit
) {
    val cities by viewModel.cities.collectAsStateWithLifecycle()
    val selected by viewModel.selected.collectAsStateWithLifecycle()
    val settings by viewModel.settings.collectAsStateWithLifecycle()
    val state by viewModel.state.collectAsStateWithLifecycle()
    val currentBundle = (state as? WeatherUiState.Content)?.bundle

    LazyColumn(
        modifier = Modifier.fillMaxWidth(),
        contentPadding = PaddingValues(start = 20.dp, end = 20.dp, top = 14.dp, bottom = 132.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        item {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        "城市",
                        style = MaterialTheme.typography.headlineLarge,
                        color = MaterialTheme.colorScheme.onBackground
                    )
                    Text(
                        "${cities.size} 个地点 · 数据随城市时区",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onBackground.copy(alpha = 0.44f),
                        modifier = Modifier.padding(top = 5.dp, bottom = 12.dp)
                    )
                }
                GlassIconButton(
                    icon = Icons.Outlined.Add,
                    contentDescription = "添加城市",
                    onClick = onOpenSearch,
                    size = 39.dp
                )
            }
        }
        item {
            val bundle = currentBundle
            if (bundle != null) {
                CurrentCityCard(
                    place = bundle.place,
                    bundle = bundle,
                    unit = settings.tempUnit,
                    onClick = onOpenWeather
                )
            }
        }
        if (cities.isEmpty()) {
            item {
                GlassSurface(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(top = 6.dp),
                    shape = RoundedCornerShape(24.dp),
                    contentPadding = PaddingValues(20.dp)
                ) {
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Icon(
                            Icons.Outlined.LocationOn,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary.copy(alpha = 0.62f),
                            modifier = Modifier.size(28.dp)
                        )
                        Text(
                            "还没有收藏城市",
                            style = MaterialTheme.typography.titleMedium,
                            color = MaterialTheme.colorScheme.onBackground.copy(alpha = 0.78f),
                            modifier = Modifier.padding(top = 9.dp)
                        )
                        Text(
                            "搜索并添加城市，出门前一眼看完",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onBackground.copy(alpha = 0.40f),
                            modifier = Modifier.padding(top = 4.dp)
                        )
                    }
                }
            }
        }
        items(cities, key = { "${it.id}-${it.latitude}-${it.longitude}" }) { place ->
            val isSelected = place.id == selected.id &&
                place.latitude == selected.latitude &&
                place.longitude == selected.longitude
            val cached by produceState<WeatherBundle?>(initialValue = null, place) {
                value = viewModel.cached(place)
            }
            CityCard(
                place = place,
                bundle = if (isSelected) currentBundle ?: cached else cached,
                unit = settings.tempUnit,
                isSelected = isSelected,
                onClick = {
                    viewModel.selectPlace(place)
                    onOpenWeather()
                },
                onDelete = { viewModel.removeCity(place) }
            )
        }
        item {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 4.dp)
                    .clickable(onClick = onOpenSearch)
                    .padding(vertical = 12.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.Center
            ) {
                Icon(
                    Icons.Outlined.Search,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary.copy(alpha = 0.72f),
                    modifier = Modifier.size(15.dp)
                )
                Text(
                    " 搜索更多城市",
                    fontSize = 10.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = MaterialTheme.colorScheme.primary.copy(alpha = 0.78f)
                )
            }
        }
    }
}

@Composable
private fun CurrentCityCard(
    place: Place,
    bundle: WeatherBundle,
    unit: TempUnit,
    onClick: () -> Unit
) {
    val glass = LocalGlassStyle.current
    val info = weatherInfo(bundle.current.weatherCode, bundle.current.isDay)
    GlassSurface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(28.dp),
        contentPadding = PaddingValues(18.dp),
        tint = MaterialTheme.colorScheme.primary.copy(alpha = if (glass.isDark) 0.15f else 0.12f),
        onClick = onClick
    ) {
        Column {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Box(
                        modifier = Modifier
                            .size(5.dp)
                            .background(MaterialTheme.colorScheme.primary, CircleShape)
                    )
                    Spacer(Modifier.width(6.dp))
                    Text(
                        if (place.isCurrent) "当前定位" else "正在查看",
                        fontSize = 8.sp,
                        letterSpacing = 0.8.sp,
                        color = MaterialTheme.colorScheme.primary.copy(alpha = 0.82f)
                    )
                }
                Spacer(Modifier.weight(1f))
                Text(
                    "查看详情 →",
                    fontSize = 8.sp,
                    color = MaterialTheme.colorScheme.onBackground.copy(alpha = 0.38f)
                )
            }
            Row(
                modifier = Modifier.padding(top = 8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        place.name,
                        style = MaterialTheme.typography.headlineMedium,
                        color = MaterialTheme.colorScheme.onBackground,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        listOfNotNull(place.admin1, place.country).distinct().joinToString(" · "),
                        fontSize = 9.sp,
                        color = MaterialTheme.colorScheme.onBackground.copy(alpha = 0.42f),
                        modifier = Modifier.padding(top = 2.dp)
                    )
                    Text(
                        info.label,
                        fontSize = 11.sp,
                        color = MaterialTheme.colorScheme.onBackground.copy(alpha = 0.62f),
                        modifier = Modifier.padding(top = 7.dp)
                    )
                }
                Text(
                    formatTemp(bundle.current.temperature, unit),
                    fontSize = 52.sp,
                    lineHeight = 52.sp,
                    fontWeight = FontWeight.Light,
                    letterSpacing = (-3).sp,
                    color = MaterialTheme.colorScheme.onBackground
                )
                WeatherGlyph(
                    code = bundle.current.weatherCode,
                    isDay = bundle.current.isDay,
                    modifier = Modifier
                        .padding(start = 4.dp)
                        .size(46.dp),
                    animated = true,
                    tint = Color.White.copy(alpha = 0.9f)
                )
            }
        }
    }
}

@Composable
private fun CityCard(
    place: Place,
    bundle: WeatherBundle?,
    unit: TempUnit,
    isSelected: Boolean,
    onClick: () -> Unit,
    onDelete: () -> Unit
) {
    val info = bundle?.let { weatherInfo(it.current.weatherCode, it.current.isDay) }
    GlassSurface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(22.dp),
        contentPadding = PaddingValues(14.dp),
        tint = if (isSelected) MaterialTheme.colorScheme.primary.copy(alpha = 0.08f) else null,
        onClick = onClick
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Column(modifier = Modifier.weight(1f)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(
                        place.name,
                        fontSize = 18.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = MaterialTheme.colorScheme.onBackground.copy(alpha = 0.92f),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    if (place.isCurrent) {
                        Text(
                            " 定位",
                            fontSize = 7.sp,
                            color = MaterialTheme.colorScheme.primary.copy(alpha = 0.8f)
                        )
                    }
                }
                Text(
                    listOfNotNull(place.admin1, place.country).distinct().joinToString(" · "),
                    fontSize = 8.sp,
                    color = MaterialTheme.colorScheme.onBackground.copy(alpha = 0.38f),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Row(
                    modifier = Modifier.padding(top = 7.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    WeatherGlyph(
                        code = bundle?.current?.weatherCode ?: 3,
                        isDay = bundle?.current?.isDay ?: true,
                        modifier = Modifier.size(24.dp),
                        animated = false,
                        tint = Color.White.copy(alpha = 0.88f)
                    )
                    Text(
                        info?.label ?: "轻触查看",
                        fontSize = 9.sp,
                        color = MaterialTheme.colorScheme.onBackground.copy(alpha = 0.44f),
                        modifier = Modifier.padding(start = 5.dp)
                    )
                }
            }
            Column(horizontalAlignment = Alignment.End) {
                Text(
                    formatTemp(bundle?.current?.temperature, unit),
                    fontSize = 30.sp,
                    lineHeight = 32.sp,
                    fontWeight = FontWeight.Light,
                    letterSpacing = (-1.5).sp,
                    color = MaterialTheme.colorScheme.onBackground.copy(alpha = 0.92f)
                )
                Text(
                    bundle?.today?.let { "${formatTemp(it.max, unit)} / ${formatTemp(it.min, unit)}" } ?: "—",
                    fontSize = 8.sp,
                    color = MaterialTheme.colorScheme.onBackground.copy(alpha = 0.38f)
                )
            }
            Box(
                modifier = Modifier
                    .padding(start = 9.dp)
                    .size(25.dp)
                    .background(MaterialTheme.colorScheme.onBackground.copy(alpha = 0.05f), CircleShape)
                    .clickable(onClick = onDelete),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    Icons.Outlined.Close,
                    contentDescription = "删除城市",
                    tint = MaterialTheme.colorScheme.onBackground.copy(alpha = 0.36f),
                    modifier = Modifier.size(13.dp)
                )
            }
        }
    }
}
