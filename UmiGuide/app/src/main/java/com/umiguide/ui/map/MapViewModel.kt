package com.umiguide.ui.map

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.umiguide.data.model.Place
import com.umiguide.data.remote.NominatimApiService
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

class MapViewModel : ViewModel() {

    private val nominatimService = NominatimApiService.create()

    private val _places = MutableStateFlow<List<Place>>(emptyList())
    val places: StateFlow<List<Place>> = _places.asStateFlow()

    private val _userLocation = MutableStateFlow<Pair<Double, Double>?>(null)
    val userLocation: StateFlow<Pair<Double, Double>?> = _userLocation.asStateFlow()

    private val _searchResults = MutableStateFlow<List<Place>>(emptyList())
    val searchResults: StateFlow<List<Place>> = _searchResults.asStateFlow()

    private val _isSearching = MutableStateFlow(false)
    val isSearching: StateFlow<Boolean> = _isSearching.asStateFlow()

    // Default center: Istanbul
    private val _mapCenter = MutableStateFlow(Pair(41.0082, 28.9784))
    val mapCenter: StateFlow<Pair<Double, Double>> = _mapCenter.asStateFlow()

    fun addPlace(place: Place) {
        _places.value = _places.value + place
        _mapCenter.value = Pair(place.latitude, place.longitude)
    }

    fun updateUserLocation(lat: Double, lng: Double) {
        _userLocation.value = Pair(lat, lng)
    }

    fun searchPlace(query: String) {
        if (query.isBlank()) return
        _isSearching.value = true

        viewModelScope.launch {
            try {
                val results = nominatimService.search(query)
                val places = results.map { result ->
                    Place(
                        name = result.name ?: result.displayName.split(",").first(),
                        latitude = result.lat.toDouble(),
                        longitude = result.lon.toDouble(),
                        description = result.displayName
                    )
                }
                _searchResults.value = places

                if (places.isNotEmpty()) {
                    val first = places.first()
                    _places.value = _places.value + first
                    _mapCenter.value = Pair(first.latitude, first.longitude)
                }
            } catch (e: Exception) {
                _searchResults.value = emptyList()
            } finally {
                _isSearching.value = false
            }
        }
    }

    fun clearSearchResults() {
        _searchResults.value = emptyList()
    }
}
