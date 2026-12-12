package com.lumina.weather

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.lumina.weather.core.model.AppSettings
import com.lumina.weather.core.model.DefaultPlace
import com.lumina.weather.core.model.GlassLevel
import com.lumina.weather.core.model.MotionLevel
import com.lumina.weather.core.model.Place
import com.lumina.weather.core.model.PrecipUnit
import com.lumina.weather.core.model.TempUnit
import com.lumina.weather.core.model.ThemeMode
import com.lumina.weather.core.model.ThemePack
import com.lumina.weather.core.model.WeatherBundle
import com.lumina.weather.core.model.WindUnit
import com.lumina.weather.core.update.InstallResult
import com.lumina.weather.core.update.UpdateState
import com.lumina.weather.di.AppContainer
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import kotlinx.serialization.json.Json

sealed interface WeatherUiState {
    data object Loading : WeatherUiState
    data class Content(
        val bundle: WeatherBundle,
        val fromCache: Boolean,
        val refreshing: Boolean,
        val error: String? = null
    ) : WeatherUiState
    data class Error(val message: String) : WeatherUiState
}

data class SearchUiState(
    val query: String = "",
    val loading: Boolean = false,
    val results: List<Place> = emptyList(),
    val error: String? = null
)

class WeatherViewModel(private val container: AppContainer) : ViewModel() {

    private val json = Json { ignoreUnknownKeys = true; explicitNulls = false }

    val settings: StateFlow<AppSettings> = container.settings.settings.stateIn(
        viewModelScope,
        SharingStarted.Eagerly,
        AppSettings()
    )

    val cities: StateFlow<List<Place>> = container.settings.cities.stateIn(
        viewModelScope,
        SharingStarted.Eagerly,
        emptyList()
    )

    private val _selected = MutableStateFlow(DefaultPlace)
    val selected: StateFlow<Place> = _selected.asStateFlow()

    private val _state = MutableStateFlow<WeatherUiState>(WeatherUiState.Loading)
    val state: StateFlow<WeatherUiState> = _state.asStateFlow()

    private val _refreshing = MutableStateFlow(false)
    val refreshing: StateFlow<Boolean> = _refreshing.asStateFlow()

    private val _locating = MutableStateFlow(false)
    val locating: StateFlow<Boolean> = _locating.asStateFlow()

    private val _search = MutableStateFlow(SearchUiState())
    val search: StateFlow<SearchUiState> = _search.asStateFlow()

    val themePack: StateFlow<ThemePack?> = settings
        .map { settings -> settings.themePackJson?.let { runCatching { json.decodeFromString<ThemePack>(it) }.getOrNull() } }
        .stateIn(viewModelScope, SharingStarted.Eagerly, null)

    private val _updateState = MutableStateFlow<UpdateState>(UpdateState.Idle)
    val updateState: StateFlow<UpdateState> = _updateState.asStateFlow()

    private var loadJob: Job? = null
    private var searchJob: Job? = null
    private var updateJob: Job? = null

    init {
        viewModelScope.launch {
            val saved = container.settings.selectedPlace.first()
            _selected.value = saved ?: DefaultPlace
            val savedCities = container.settings.cities.first()
            if (savedCities.isEmpty()) {
                container.settings.saveCities(listOf(_selected.value))
            }
            load(showCacheFirst = true)
            autoCheckForUpdates()
            autoCheckTheme()
        }
    }

    fun refresh() {
        load(showCacheFirst = false, force = true)
    }

    fun selectPlace(place: Place) {
        if (place.latitude == _selected.value.latitude && place.longitude == _selected.value.longitude) {
            refresh()
            return
        }
        _selected.value = place
        viewModelScope.launch { container.settings.saveSelected(place) }
        load(showCacheFirst = true)
    }

    fun addCity(place: Place) {
        val current = cities.value
        if (current.any { it.id == place.id || (it.latitude == place.latitude && it.longitude == place.longitude) }) {
            selectPlace(place)
            return
        }
        val updated = current + place
        viewModelScope.launch { container.settings.saveCities(updated) }
        selectPlace(place)
    }

    fun removeCity(place: Place) {
        val updated = cities.value.filterNot {
            it.id == place.id || (it.latitude == place.latitude && it.longitude == place.longitude)
        }
        viewModelScope.launch { container.settings.saveCities(updated) }
    }

    fun useCurrentLocation() {
        viewModelScope.launch {
            _locating.value = true
            try {
                val place = container.location.currentPlace()
                if (place != null) {
                    selectPlace(place)
                } else {
                    _state.value = (_state.value as? WeatherUiState.Content)?.copy(
                        error = "没有拿到定位，请检查系统定位开关"
                    ) ?: WeatherUiState.Error("没有拿到定位，请检查系统定位开关")
                }
            } finally {
                _locating.value = false
            }
        }
    }

    fun markLocationAsked() {
        viewModelScope.launch { container.settings.setLocationAsked(true) }
    }

    suspend fun cached(place: Place): WeatherBundle? = container.weather.cached(place)

    fun setThemeMode(value: ThemeMode) = viewModelScope.launch { container.settings.setThemeMode(value) }
    fun setTempUnit(value: TempUnit) = viewModelScope.launch { container.settings.setTempUnit(value) }
    fun setWindUnit(value: WindUnit) = viewModelScope.launch { container.settings.setWindUnit(value) }
    fun setPrecipUnit(value: PrecipUnit) = viewModelScope.launch { container.settings.setPrecipUnit(value) }
    fun setGlassLevel(value: GlassLevel) = viewModelScope.launch { container.settings.setGlassLevel(value) }
    fun setMotionLevel(value: MotionLevel) = viewModelScope.launch { container.settings.setMotionLevel(value) }
    fun setAutoUpdate(value: Boolean) = viewModelScope.launch { container.settings.setAutoUpdate(value) }
    fun setAutoTheme(value: Boolean) = viewModelScope.launch { container.settings.setAutoTheme(value) }
    fun setUpdateUrl(value: String) = viewModelScope.launch { container.settings.setUpdateUrl(value) }

    fun search(query: String) {
        _search.value = _search.value.copy(query = query, error = null)
        searchJob?.cancel()
        if (query.isBlank()) {
            _search.value = SearchUiState(query = query)
            return
        }
        searchJob = viewModelScope.launch {
            delay(350)
            _search.value = _search.value.copy(loading = true)
            runCatching { container.weather.search(query) }
                .onSuccess { results ->
                    _search.value = SearchUiState(query = query, results = results)
                }
                .onFailure { error ->
                    _search.value = _search.value.copy(
                        loading = false,
                        error = error.message ?: "搜索失败"
                    )
                }
        }
    }

    fun clearSearch() {
        searchJob?.cancel()
        _search.value = SearchUiState()
    }

    fun checkForUpdates(silent: Boolean = false) {
        updateJob?.cancel()
        updateJob = viewModelScope.launch {
            _updateState.value = UpdateState.Checking
            val current = settings.value
            val manifest = runCatching { container.update.check(current.updateUrl) }.getOrElse { error ->
                if (!silent) _updateState.value = UpdateState.Failed(error.message ?: "检查更新失败")
                else _updateState.value = UpdateState.Idle
                return@launch
            }
            container.settings.setLastUpdateCheck(System.currentTimeMillis())
            _updateState.value = if (manifest == null) UpdateState.UpToDate else UpdateState.Available(manifest)
        }
    }

    fun downloadUpdate() {
        val manifest = (_updateState.value as? UpdateState.Available)?.manifest ?: return
        updateJob?.cancel()
        updateJob = viewModelScope.launch {
            _updateState.value = UpdateState.Downloading(manifest, 0L, manifest.size)
            runCatching {
                container.update.download(manifest) { read, total ->
                    _updateState.value = UpdateState.Downloading(manifest, read, total)
                }
            }.onSuccess { file ->
                _updateState.value = UpdateState.Ready(manifest, file)
            }.onFailure { error ->
                _updateState.value = UpdateState.Failed(error.message ?: "下载失败")
            }
        }
    }

    fun installUpdate() {
        val ready = _updateState.value as? UpdateState.Ready ?: return
        when (container.update.install(ready.file)) {
            InstallResult.Started -> Unit
            InstallResult.NeedPermission -> Unit
            InstallResult.Failed -> _updateState.value = UpdateState.Failed("无法启动系统安装器")
        }
    }

    fun dismissUpdate() {
        if (_updateState.value is UpdateState.Downloading) return
        _updateState.value = UpdateState.Idle
    }

    fun checkThemeNow() {
        viewModelScope.launch {
            val repo = BuildConfig.GITHUB_REPO
            val pack = runCatching { container.theme.fetch(repo) }.getOrNull() ?: return@launch
            applyTheme(pack)
        }
    }

    fun applyTheme(pack: ThemePack) {
        viewModelScope.launch {
            val raw = json.encodeToString(ThemePack.serializer(), pack)
            container.settings.setThemePackJson(raw)
        }
    }

    fun resetTheme() {
        viewModelScope.launch { container.settings.setThemePackJson(null) }
    }

    private fun autoCheckForUpdates() {
        viewModelScope.launch {
            val current = settings.value
            if (!current.autoCheckUpdate) return@launch
            if (System.currentTimeMillis() - current.lastUpdateCheck < 12 * 60 * 60 * 1000L) return@launch
            updateJob = launch {
                runCatching { container.update.check(current.updateUrl) }
                    .onSuccess { manifest ->
                        if (manifest != null) _updateState.value = UpdateState.Available(manifest)
                    }
                container.settings.setLastUpdateCheck(System.currentTimeMillis())
            }
        }
    }

    private fun autoCheckTheme() {
        viewModelScope.launch {
            if (!settings.value.autoCheckTheme) return@launch
            val repo = BuildConfig.GITHUB_REPO
            if (repo.isBlank()) return@launch
            runCatching { container.theme.fetch(repo) }
                .getOrNull()
                ?.let { pack -> applyTheme(pack) }
        }
    }

    private fun load(showCacheFirst: Boolean, force: Boolean = false) {
        loadJob?.cancel()
        val place = _selected.value
        loadJob = viewModelScope.launch {
            _refreshing.value = true
            if (showCacheFirst) {
                val cached = container.weather.cached(place)
                if (cached != null) {
                    _state.value = WeatherUiState.Content(cached, fromCache = true, refreshing = true)
                } else {
                    _state.value = WeatherUiState.Loading
                }
            }
            val result = runCatching { container.weather.fetch(place) }
            result.onSuccess { bundle ->
                _state.value = WeatherUiState.Content(bundle, fromCache = false, refreshing = false)
            }.onFailure { error ->
                val content = _state.value as? WeatherUiState.Content
                _state.value = if (content != null) {
                    content.copy(
                        refreshing = false,
                        fromCache = true,
                        error = error.message ?: "网络暂时不可用"
                    )
                } else {
                    WeatherUiState.Error(error.message ?: "天气加载失败，请稍后重试")
                }
            }
            _refreshing.value = false
        }
    }

    companion object {
        fun factory(container: AppContainer): ViewModelProvider.Factory =
            object : ViewModelProvider.Factory {
                @Suppress("UNCHECKED_CAST")
                override fun <T : ViewModel> create(modelClass: Class<T>): T {
                    return WeatherViewModel(container) as T
                }
            }
    }
}
