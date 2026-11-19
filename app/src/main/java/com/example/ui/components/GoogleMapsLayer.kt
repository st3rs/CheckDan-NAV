package com.example.ui.components

import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import com.example.data.model.AlertSeverity
import com.example.data.model.CheckpointAlert
import com.example.data.model.LatLngPoint
import com.example.data.model.RoutePreset
import com.google.android.gms.maps.CameraUpdateFactory
import com.google.android.gms.maps.model.BitmapDescriptorFactory
import com.google.android.gms.maps.model.CameraPosition
import com.google.android.gms.maps.model.LatLng
import com.google.android.gms.maps.model.MapStyleOptions
import com.google.maps.android.compose.GoogleMap
import com.google.maps.android.compose.MapProperties
import com.google.maps.android.compose.MapUiSettings
import com.google.maps.android.compose.Marker
import com.google.maps.android.compose.MarkerState
import com.google.maps.android.compose.Polyline
import com.google.maps.android.compose.rememberCameraPositionState

private const val NIGHT_DRIVE_MAP_STYLE_JSON = """
[
  {"elementType": "geometry", "stylers": [{"color": "#0b132b"}]},
  {"elementType": "labels.text.fill", "stylers": [{"color": "#94a3b8"}]},
  {"elementType": "labels.text.stroke", "stylers": [{"color": "#0b132b"}]},
  {"featureType": "road", "elementType": "geometry", "stylers": [{"color": "#1e2b4d"}]},
  {"featureType": "road.highway", "elementType": "geometry", "stylers": [{"color": "#2b3e6b"}]},
  {"featureType": "water", "elementType": "geometry", "stylers": [{"color": "#071a34"}]}
]
"""

@Composable
fun GoogleMapsLayer(
    preset: RoutePreset,
    useDetourRoute: Boolean,
    vehiclePosition: LatLngPoint,
    checkpoints: List<CheckpointAlert>,
    showTrafficLayer: Boolean,
    isDarkTheme: Boolean,
    hasLocationPermission: Boolean,
    onCheckpointTapped: (CheckpointAlert) -> Unit,
    modifier: Modifier = Modifier
) {
    val startLatLng = remember(preset.id) {
        val p = preset.detourRoute.waypoints.first()
        LatLng(p.lat, p.lng)
    }
    val cameraPositionState = rememberCameraPositionState {
        position = CameraPosition.fromLatLngZoom(startLatLng, 12.8f)
    }

    LaunchedEffect(vehiclePosition) {
        cameraPositionState.animate(
            CameraUpdateFactory.newLatLng(LatLng(vehiclePosition.lat, vehiclePosition.lng)),
            durationMs = 700
        )
    }

    val mapStyle = remember(isDarkTheme) {
        if (isDarkTheme) MapStyleOptions(NIGHT_DRIVE_MAP_STYLE_JSON) else null
    }

    val properties = remember(showTrafficLayer, hasLocationPermission, mapStyle) {
        MapProperties(
            isTrafficEnabled = showTrafficLayer,
            isMyLocationEnabled = hasLocationPermission,
            mapStyleOptions = mapStyle
        )
    }

    val uiSettings = remember {
        MapUiSettings(
            zoomControlsEnabled = false,
            compassEnabled = true,
            myLocationButtonEnabled = false
        )
    }

    GoogleMap(
        modifier = modifier.fillMaxSize(),
        cameraPositionState = cameraPositionState,
        properties = properties,
        uiSettings = uiSettings
    ) {
        // Primary route polyline
        Polyline(
            points = preset.primaryRoute.waypoints.map { LatLng(it.lat, it.lng) },
            color = if (useDetourRoute) Color(0x99FFB020) else Color(0xFFFFB020),
            width = if (useDetourRoute) 10f else 16f
        )

        // Detour bypass route polyline
        Polyline(
            points = preset.detourRoute.waypoints.map { LatLng(it.lat, it.lng) },
            color = if (useDetourRoute) Color(0xFF00E5A0) else Color(0x8800E5A0),
            width = if (useDetourRoute) 18f else 10f
        )

        // Active checkpoint markers
        checkpoints.forEach { cp ->
            val hue = when (cp.severityEnum()) {
                AlertSeverity.HIGH -> BitmapDescriptorFactory.HUE_RED
                AlertSeverity.MEDIUM -> BitmapDescriptorFactory.HUE_ORANGE
                AlertSeverity.LOW -> BitmapDescriptorFactory.HUE_AZURE
            }
            Marker(
                state = MarkerState(position = LatLng(cp.lat, cp.lng)),
                title = cp.title,
                snippet = "${cp.roadName} • ยืนยัน ${cp.confirmCount}",
                icon = BitmapDescriptorFactory.defaultMarker(hue),
                onClick = {
                    onCheckpointTapped(cp)
                    false
                }
            )
        }
    }
}
