package com.example.naturequesthomescreen

import androidx.lifecycle.lifecycleScope
import kotlinx.coroutines.launch
import android.Manifest
import android.content.Intent
import android.content.res.Configuration
import android.content.pm.PackageManager
import android.graphics.Color
import android.os.Bundle
import android.view.View
import android.widget.Button
import android.widget.LinearLayout
import android.widget.TextView
import android.widget.Toast
import androidx.activity.result.contract.ActivityResultContracts
import android.content.res.Configuration
import android.graphics.drawable.GradientDrawable
import androidx.appcompat.app.AppCompatActivity
import androidx.appcompat.app.AppCompatDelegate
import androidx.core.content.ContextCompat
import androidx.core.view.WindowCompat
import com.example.natureobservation.feature.posts.ObservationRepository
import com.example.naturequesthomescreen.ui.theme.appearancePreferences
import com.example.naturequesthomescreen.ui.theme.savedDarkMode
import com.google.android.gms.maps.CameraUpdateFactory
import com.google.android.gms.maps.GoogleMap
import com.google.android.gms.maps.OnMapReadyCallback
import com.google.android.gms.maps.SupportMapFragment
import com.google.android.gms.maps.model.LatLng
import com.google.android.gms.maps.model.MapStyleOptions
import com.google.android.gms.maps.model.Marker
import com.google.android.gms.maps.model.MarkerOptions
import com.google.android.gms.maps.model.MapStyleOptions
import com.google.android.gms.maps.model.TileOverlay
import com.google.android.gms.maps.model.TileOverlayOptions
import com.google.maps.android.heatmaps.Gradient
import com.google.maps.android.heatmaps.HeatmapTileProvider
import com.google.maps.android.heatmaps.WeightedLatLng
import java.util.Locale

class MapActivity : AppCompatActivity(), OnMapReadyCallback {

    companion object {
        const val EXTRA_PICK_LOCATION = "pick_location"
        const val EXTRA_LATITUDE = "observation_latitude"
        const val EXTRA_LONGITUDE = "observation_longitude"

        fun putLocation(intent: Intent, point: LatLng): Intent =
            intent.putExtra(EXTRA_LATITUDE, point.latitude)
                .putExtra(EXTRA_LONGITUDE, point.longitude)

        fun readLocation(intent: Intent?): LatLng? {
            if (intent == null || !intent.hasExtra(EXTRA_LATITUDE) || !intent.hasExtra(EXTRA_LONGITUDE)) {
                return null
            }
            return LatLng(
                intent.getDoubleExtra(EXTRA_LATITUDE, 0.0),
                intent.getDoubleExtra(EXTRA_LONGITUDE, 0.0)
            )
        }
    }

    private lateinit var googleMap: GoogleMap
    private lateinit var placeTitle: TextView
    private lateinit var placeDetail: TextView

    private var pickingLocation = false
    private var selectedLocation: LatLng? = null
    private var selectionMarker: Marker? = null
    private var initialTargetLocation: LatLng? = null

    private val userMarkers = mutableListOf<Marker>()
    private val repository by lazy { ObservationRepository(this) }

    private var selectedPostId: String? = null
    private var isHeatmapEnabled = false
    private var heatmapOverlay: TileOverlay? = null

    // Approximate center of CSU Channel Islands.
    private val campus = LatLng(34.1621, -119.0436)

    private val locationPermissionLauncher = registerForActivityResult(
        ActivityResultContracts.RequestMultiplePermissions()
    ) { permissions ->
        val fineGranted = permissions[Manifest.permission.ACCESS_FINE_LOCATION] ?: false
        val coarseGranted = permissions[Manifest.permission.ACCESS_COARSE_LOCATION] ?: false
        if (fineGranted || coarseGranted) {
            enableMyLocation()
        }
    }

    private fun isMapDark(): Boolean {
        val prefsDark = appearancePreferences(this).savedDarkMode()
        return prefsDark ?: ((resources.configuration.uiMode and Configuration.UI_MODE_NIGHT_MASK) == Configuration.UI_MODE_NIGHT_YES)
    }

    private fun applyAppearanceMode() {
        val isDark = isMapDark()
        val mode = if (isDark) AppCompatDelegate.MODE_NIGHT_YES else AppCompatDelegate.MODE_NIGHT_NO
        if (delegate.localNightMode != mode) {
            delegate.localNightMode = mode
        }
    }

    private fun updateThemeColors() {
        val isDark = isMapDark()
        val rootLayout = findViewById<View>(android.R.id.content)
        rootLayout?.setBackgroundColor(
            if (isDark) Color.parseColor("#1C1B1F") else Color.parseColor("#F5EFFF")
        )

        if (::placeTitle.isInitialized && ::placeDetail.isInitialized) {
            placeTitle.setTextColor(if (isDark) Color.parseColor("#FFFFFF") else Color.parseColor("#33195C"))
            placeDetail.setTextColor(if (isDark) Color.parseColor("#E9D8FD") else Color.parseColor("#5B3E8C"))
        }

        val detailsCard = findViewById<LinearLayout>(R.id.detailsContainer)
        if (isDark) {
            val drawable = GradientDrawable().apply {
                setColor(Color.parseColor("#2C243B"))
                cornerRadius = 16 * resources.displayMetrics.density
                setStroke((1 * resources.displayMetrics.density).toInt(), Color.parseColor("#5B3E8C"))
            }
            detailsCard?.background = drawable
        } else {
            detailsCard?.setBackgroundResource(R.drawable.details_card_bg)
        }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        applyAppearanceMode()
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_maps)
        WindowCompat.getInsetsController(window, window.decorView).apply {
            isAppearanceLightStatusBars = !isMapDark()
            isAppearanceLightNavigationBars = !isMapDark()
        }

        placeTitle = findViewById(R.id.placeTitle)
        placeDetail = findViewById(R.id.placeDetail)

        updateThemeColors()

        val detailsCard = findViewById<LinearLayout>(R.id.detailsContainer)
        detailsCard?.setOnClickListener {
            val postId = selectedPostId
            if (postId != null) {
                val postIntent = Intent(this@MapActivity, PhotoUploadActivity::class.java).apply {
                    putExtra(PhotoUploadActivity.EXTRA_FEED_POST_ID, postId)
                }
                startActivity(postIntent)
            }
        }

        pickingLocation = intent.getBooleanExtra(EXTRA_PICK_LOCATION, false)
        initialTargetLocation = readLocation(intent)

        placeTitle = findViewById(R.id.placeTitle)
        placeDetail = findViewById(R.id.placeDetail)

        val mapFragment = supportFragmentManager
            .findFragmentById(R.id.map) as SupportMapFragment

        mapFragment.getMapAsync(this)
        showCampus()

        val addPinBtn = findViewById<Button>(R.id.addPinButton)
        addPinBtn.text = if (pickingLocation) "Use this location" else "Post Here with Pin"

        addPinBtn.setOnClickListener {
            if (!::googleMap.isInitialized) return@setOnClickListener

            val point = selectedLocation ?: googleMap.cameraPosition.target

            if (pickingLocation) {
                setResult(RESULT_OK, putLocation(Intent(), point))
                finish()
            } else {
                val postIntent = Intent(this@MapActivity, PhotoUploadActivity::class.java)
                startActivity(putLocation(postIntent, point))
            }
        }

        findViewById<Button>(R.id.resetButton).setOnClickListener {
            if (::googleMap.isInitialized) {
                selectionMarker?.remove()
                selectionMarker = null
                selectedLocation = null
                val target = initialTargetLocation ?: campus
                googleMap.animateCamera(
                    CameraUpdateFactory.newLatLngZoom(target, 17f)
                )

                if (initialTargetLocation == null) {
                    showCampus()
                }
            }
        }

        findViewById<Button>(R.id.heatmapToggleButton)?.setOnClickListener {
            toggleHeatmap()
        }

        findViewById<Button>(R.id.zoomInButton)?.setOnClickListener {
            if (::googleMap.isInitialized) {
                googleMap.animateCamera(CameraUpdateFactory.zoomIn())
            }
        }

        findViewById<Button>(R.id.zoomOutButton)?.setOnClickListener {
            if (::googleMap.isInitialized) {
                googleMap.animateCamera(CameraUpdateFactory.zoomOut())
            }
        }

        findViewById<View>(R.id.backToHomeButton)?.setOnClickListener {
            finish()
        }
    }

    override fun onStart() {
        super.onStart()
        applyAppearanceMode()
        updateThemeColors()
    }

    override fun onMapReady(map: GoogleMap) {
        googleMap = map

        if (isMapDark()) {
            try {
                googleMap.setMapStyle(MapStyleOptions.loadRawResourceStyle(this, R.raw.map_style_dark))
            } catch (_: Exception) {
            }
        }

        enableMyLocation()

        val startLocation = initialTargetLocation ?: campus
        googleMap.moveCamera(
            CameraUpdateFactory.newLatLngZoom(startLocation, 17f)
        )

        googleMap.setOnCameraMoveListener {
            updateMarkerVisibilityForZoom()
        }
        googleMap.setOnCameraIdleListener {
            updateMarkerVisibilityForZoom()
        }

        googleMap.setOnMarkerClickListener { marker ->
            marker.showInfoWindow()
            selectedLocation = marker.position
            showPin(marker)
            true
        }

        googleMap.setOnMapClickListener { point ->
            selectedLocation = point
            selectionMarker?.remove()
            selectionMarker = googleMap.addMarker(
                MarkerOptions()
                    .position(point)
                    .title("Selected Pin Location")
                    .snippet(
                        String.format(
                            Locale.US,
                            "%.5f, %.5f",
                            point.latitude,
                            point.longitude
                        )
                    )
            )
            selectionMarker?.showInfoWindow()
            showSelectedLocation(point)
            updateMarkerVisibilityForZoom()
        }

        googleMap.setOnMapLongClickListener { point ->
            selectedLocation = point
            selectionMarker?.remove()
            selectionMarker = googleMap.addMarker(
                MarkerOptions()
                    .position(point)
                    .title("Selected Pin Location")
                    .snippet(
                        String.format(
                            Locale.US,
                            "%.5f, %.5f",
                            point.latitude,
                            point.longitude
                        )
                    )
            )
            selectionMarker?.showInfoWindow()
            showSelectedLocation(point)
            updateMarkerVisibilityForZoom()
        }

        lifecycleScope.launch {
            try {
                repository.ensureSignedIn()
            } catch (e: kotlinx.coroutines.CancellationException) { throw e }
            catch (e: Exception) {
                Toast.makeText(this@MapActivity, "Could not load map posts.", Toast.LENGTH_SHORT).show()
                return@launch
            }
        )

        // Sync feed items to map
        repository.observeFeed(
            onUpdate = { posts ->
                val targetId = intent.getStringExtra("pin_id")
                posts.forEach { post ->
                    val lat = post.latitude
                    val lng = post.longitude
                    if (lat != null && lng != null) {
                        val pos = LatLng(lat, lng)
                        val existingMarker = userMarkers.find {
                            it.position.latitude == lat && it.position.longitude == lng
                        }
                        if (existingMarker != null) {
                            existingMarker.tag = post.id
                            existingMarker.title = post.title
                            if (post.description.isNotBlank()) {
                                existingMarker.snippet = post.description
                            }
                            if (targetId == post.id || (initialTargetLocation != null &&
                                        initialTargetLocation!!.latitude == lat &&
                                        initialTargetLocation!!.longitude == lng)) {
                                existingMarker.showInfoWindow()
                                showPin(existingMarker)
                            }
                        } else {
                            val marker = googleMap.addMarker(
                                MarkerOptions()
                                    .position(pos)
                                    .title(post.title)
                                    .snippet(post.description.ifBlank {
                                        String.format(Locale.US, "%.5f, %.5f", lat, lng)
                                    })
                                    .draggable(true)
                            )
                            if (marker != null) {
                                marker.tag = post.id
                                userMarkers.add(marker)
                                if (targetId == post.id || (initialTargetLocation != null &&
                                            initialTargetLocation!!.latitude == lat &&
                                            initialTargetLocation!!.longitude == lng)) {
                                    existingMarker.showInfoWindow()
                                    showPin(existingMarker)
                                }
                            } else {
                                val marker = googleMap.addMarker(
                                    MarkerOptions()
                                        .position(pos)
                                        .title(post.title)
                                        .snippet(post.description.ifBlank {
                                            String.format(Locale.US, "%.5f, %.5f", lat, lng)
                                        })
                                        .draggable(true)
                                )
                                if (marker != null) {
                                    marker.tag = post.id
                                    userMarkers.add(marker)
                                    if (targetId == post.id || (initialTargetLocation != null &&
                                                initialTargetLocation!!.latitude == lat &&
                                                initialTargetLocation!!.longitude == lng)) {
                                        marker.showInfoWindow()
                                        showPin(marker)
                                    }
                                }
                            }
                        }
                    }
                }
                updateMarkerVisibilityForZoom()
                if (isHeatmapEnabled) {
                    refreshHeatmap()
                }
            },
            onError = {}
        )
    }

    private fun enableMyLocation() {
        if (!::googleMap.isInitialized) return
        if (ContextCompat.checkSelfPermission(
                this,
                Manifest.permission.ACCESS_FINE_LOCATION
            ) == PackageManager.PERMISSION_GRANTED || ContextCompat.checkSelfPermission(
                this,
                Manifest.permission.ACCESS_COARSE_LOCATION
            ) == PackageManager.PERMISSION_GRANTED
        ) {
            try {
                googleMap.isMyLocationEnabled = true
                googleMap.uiSettings.isMyLocationButtonEnabled = true
                googleMap.uiSettings.isZoomControlsEnabled = true
            } catch (_: SecurityException) {
            }
        } else {
            locationPermissionLauncher.launch(
                arrayOf(
                    Manifest.permission.ACCESS_FINE_LOCATION,
                    Manifest.permission.ACCESS_COARSE_LOCATION
                )
            )
        }
    }

    private fun showSelectedLocation(point: LatLng) {
        selectedPostId = null
        findViewById<LinearLayout>(R.id.detailsContainer)?.visibility = View.VISIBLE
        placeTitle.text = "Selected Pin Location"
        placeDetail.text = String.format(
            Locale.US,
            "Latitude %.5f · Longitude %.5f\n(Tap '%s' to create observation post)",
            point.latitude,
            point.longitude,
            if (pickingLocation) "Use this location" else "Post Here with Pin"
        )
    }

    private fun showCampus() {
        selectedPostId = null
        placeTitle.text = ""
        placeDetail.text = ""
        findViewById<LinearLayout>(R.id.detailsContainer)?.visibility = View.GONE
    }

    private fun showPin(marker: Marker) {
        val postId = marker.tag as? String
        selectedPostId = postId

        findViewById<LinearLayout>(R.id.detailsContainer)?.visibility = View.VISIBLE
        placeTitle.text = marker.title ?: "User Pin"

        val descriptionText = marker.snippet
        val locationText = String.format(
            Locale.US,
            "Latitude %.5f · Longitude %.5f (Draggable)",
            marker.position.latitude,
            marker.position.longitude
        )

        val hint = if (postId != null) "\n👉 Tap card to view full post in feed" else ""

        placeDetail.text = if (!descriptionText.isNullOrBlank()) {
            "$descriptionText\n$locationText$hint"
        } else {
            "$locationText$hint"
        }
    }

    private fun updateMarkerVisibilityForZoom() {
        if (!::googleMap.isInitialized) return

        if (isHeatmapEnabled) {
            val showPins = googleMap.cameraPosition.zoom >= 18.0f
            userMarkers.forEach { it.isVisible = showPins }
            selectionMarker?.isVisible = showPins
        } else {
            userMarkers.forEach { it.isVisible = true }
            selectionMarker?.isVisible = true
        }
    }

    private fun toggleHeatmap() {
        if (!::googleMap.isInitialized) return

        if (isHeatmapEnabled) {
            heatmapOverlay?.remove()
            heatmapOverlay = null
            isHeatmapEnabled = false
            updateMarkerVisibilityForZoom()
            updateHeatmapButtonText()
            Toast.makeText(this, "Heatmap View: OFF (Normal Map)", Toast.LENGTH_SHORT).show()
        } else {
            refreshHeatmap()
            if (heatmapOverlay != null) {
                isHeatmapEnabled = true
                updateMarkerVisibilityForZoom()
                updateHeatmapButtonText()
                Toast.makeText(
                    this,
                    "Heatmap View: ON (Zoom in to reveal map pins)",
                    Toast.LENGTH_SHORT
                ).show()
            }
        }
    }

    private fun refreshHeatmap() {
        if (!::googleMap.isInitialized) return
        heatmapOverlay?.remove()
        heatmapOverlay = null

        val weightedPoints = getWeightedHeatmapPoints()
        if (weightedPoints.isNotEmpty()) {
            val colors = intArrayOf(
                Color.argb(0, 102, 204, 255),   // Transparent outer aura edge
                Color.rgb(102, 210, 255),       // Soft Light Blue
                Color.rgb(102, 235, 102),       // Soft Green
                Color.rgb(255, 230, 0),         // Warm Yellow
                Color.rgb(255, 128, 0),         // Bright Orange
                Color.rgb(230, 40, 40)          // Vibrant Red Core
            )
            val startPoints = floatArrayOf(0.0f, 0.2f, 0.45f, 0.68f, 0.85f, 1.0f)
            val gradient = Gradient(colors, startPoints)

            val provider = HeatmapTileProvider.Builder()
                .weightedData(weightedPoints)
                .gradient(gradient)
                .radius(38)
                .opacity(0.72)
                .build()

            heatmapOverlay = googleMap.addTileOverlay(
                TileOverlayOptions().tileProvider(provider)
            )
        }
    }

    private fun updateHeatmapButtonText() {
        if (isHeatmapEnabled) {
            findViewById<Button>(R.id.heatmapToggleButton)?.text = "Hide Wildlife Heatmap"
        } else {
            findViewById<Button>(R.id.heatmapToggleButton)?.text = "Show Wildlife Heatmap"
        }
    }

    private fun getWeightedHeatmapPoints(): List<WeightedLatLng> {
        val list = mutableListOf<WeightedLatLng>()
        val positions = userMarkers.map { it.position }

        positions.forEach { pos ->
            list.add(WeightedLatLng(pos, 2.0))
            repeat(16) {
                val offsetLat = (Math.random() - 0.5) * 0.00025
                val offsetLng = (Math.random() - 0.5) * 0.00025
                list.add(WeightedLatLng(LatLng(pos.latitude + offsetLat, pos.longitude + offsetLng), 1.0))
            }
        }

        return list
    }
}