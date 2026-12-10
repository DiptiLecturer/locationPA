package com.example.locationapp_pa

import android.Manifest
import android.annotation.SuppressLint
import android.content.Intent
import android.content.pm.PackageManager
import android.location.Location
import android.os.Bundle
import android.widget.Button
import android.widget.TextView
import android.widget.Toast
import androidx.activity.result.contract.ActivityResultContracts
import androidx.appcompat.app.AppCompatActivity
import androidx.core.content.ContextCompat

import com.google.android.gms.location.LocationServices
import com.google.android.gms.location.Priority
import com.google.android.gms.tasks.CancellationTokenSource

import com.google.android.gms.maps.CameraUpdateFactory
import com.google.android.gms.maps.GoogleMap
import com.google.android.gms.maps.OnMapReadyCallback
import com.google.android.gms.maps.SupportMapFragment
import com.google.android.gms.maps.model.LatLng
import com.google.android.gms.maps.model.MarkerOptions

import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.database.FirebaseDatabase

class MapActivity : AppCompatActivity(), OnMapReadyCallback {

    private lateinit var auth: FirebaseAuth
    private lateinit var database: FirebaseDatabase

    private lateinit var map: GoogleMap

    private lateinit var tvUsername: TextView
    private lateinit var tvEmail: TextView
    private lateinit var tvCoordinates: TextView

    private lateinit var btnGetLocation: Button
    private lateinit var btnLogout: Button

    private var username = ""

    private val fusedLocationClient by lazy {
        LocationServices.getFusedLocationProviderClient(this)
    }

    // Location permission launcher
    private val locationPermissionLauncher =
        registerForActivityResult(
            ActivityResultContracts.RequestMultiplePermissions()
        ) { permissions ->

            val granted =
                permissions[Manifest.permission.ACCESS_FINE_LOCATION] == true ||
                        permissions[Manifest.permission.ACCESS_COARSE_LOCATION] == true

            if (granted) {
                fetchLocation()
            } else {
                Toast.makeText(
                    this,
                    "Location permission required",
                    Toast.LENGTH_SHORT
                ).show()
            }
        }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_map)

        auth = FirebaseAuth.getInstance()
        database = FirebaseDatabase.getInstance()

        tvUsername = findViewById(R.id.tvUsername)
        tvEmail = findViewById(R.id.tvEmail)
        tvCoordinates = findViewById(R.id.tvCoordinates)

        btnGetLocation = findViewById(R.id.btnGetLocation)
        btnLogout = findViewById(R.id.btnLogout)

        // Get Google Map
        val mapFragment = supportFragmentManager
            .findFragmentById(R.id.map) as SupportMapFragment

        mapFragment.getMapAsync(this)

        // Load Firebase user
        loadUserData()

        // Get Location button
        btnGetLocation.setOnClickListener {
            checkLocationPermission()
        }

        // Logout
        btnLogout.setOnClickListener {

            auth.signOut()

            startActivity(
                Intent(this, MainActivity::class.java)
            )

            finish()
        }
    }

    // Load username and email
    private fun loadUserData() {

        val user = auth.currentUser

        if (user == null) {
            goToLogin()
            return
        }

        tvEmail.text = user.email

        database.reference
            .child("Users")
            .child(user.uid)
            .get()
            .addOnSuccessListener { snapshot ->

                if (snapshot.exists()) {

                    username = snapshot.child("username")
                        .getValue(String::class.java) ?: "User"

                    tvUsername.text = "Welcome, $username"

                    val latitude = snapshot.child("latitude")
                        .getValue(Double::class.java) ?: 0.0

                    val longitude = snapshot.child("longitude")
                        .getValue(Double::class.java) ?: 0.0

                    // Display previously saved location
                    if (latitude != 0.0 || longitude != 0.0) {

                        tvCoordinates.text =
                            "Lat: $latitude\nLong: $longitude"

                        if (::map.isInitialized) {
                            showMarker(
                                latitude,
                                longitude
                            )
                        }
                    }

                } else {

                    username = user.email?.substringBefore("@") ?: "User"
                    tvUsername.text = "Welcome, $username"
                }
            }
            .addOnFailureListener {
                Toast.makeText(
                    this,
                    "Failed to load user data",
                    Toast.LENGTH_SHORT
                ).show()
            }
    }

    // Check location permission
    private fun checkLocationPermission() {

        val fineGranted = ContextCompat.checkSelfPermission(
            this,
            Manifest.permission.ACCESS_FINE_LOCATION
        ) == PackageManager.PERMISSION_GRANTED

        val coarseGranted = ContextCompat.checkSelfPermission(
            this,
            Manifest.permission.ACCESS_COARSE_LOCATION
        ) == PackageManager.PERMISSION_GRANTED

        if (fineGranted || coarseGranted) {

            fetchLocation()

        } else {

            locationPermissionLauncher.launch(
                arrayOf(
                    Manifest.permission.ACCESS_FINE_LOCATION,
                    Manifest.permission.ACCESS_COARSE_LOCATION
                )
            )
        }
    }

    // Fetch current location

    @SuppressLint("SetTextI18n")
    private fun fetchLocation() {

        val fineGranted = ContextCompat.checkSelfPermission(
            this,
            Manifest.permission.ACCESS_FINE_LOCATION
        ) == PackageManager.PERMISSION_GRANTED

        val coarseGranted = ContextCompat.checkSelfPermission(
            this,
            Manifest.permission.ACCESS_COARSE_LOCATION
        ) == PackageManager.PERMISSION_GRANTED

        // Explicit permission check
        if (!fineGranted && !coarseGranted) {
            checkLocationPermission()
            return
        }

        btnGetLocation.isEnabled = false
        btnGetLocation.text = "Fetching Location..."

        val cancellationTokenSource = CancellationTokenSource()

        try {

            fusedLocationClient.getCurrentLocation(
                Priority.PRIORITY_HIGH_ACCURACY,
                cancellationTokenSource.token
            ).addOnSuccessListener { location ->

                if (location != null) {

                    updateLocation(location)

                } else {

                    fusedLocationClient.lastLocation
                        .addOnSuccessListener { lastLocation ->

                            if (lastLocation != null) {
                                updateLocation(lastLocation)
                            } else {
                                Toast.makeText(
                                    this,
                                    "Unable to get location. Turn on GPS.",
                                    Toast.LENGTH_LONG
                                ).show()

                                resetButton()
                            }
                        }
                        .addOnFailureListener {
                            resetButton()
                            Toast.makeText(
                                this,
                                "Failed to get last location",
                                Toast.LENGTH_SHORT
                            ).show()
                        }
                }

            }.addOnFailureListener { error ->

                resetButton()

                Toast.makeText(
                    this,
                    error.message ?: "Location request failed",
                    Toast.LENGTH_SHORT
                ).show()
            }

        } catch (e: SecurityException) {

            resetButton()

            Toast.makeText(
                this,
                "Location permission is required",
                Toast.LENGTH_SHORT
            ).show()
        }
    }


    // Update map and Firebase
    private fun updateLocation(location: Location) {

        val latitude = location.latitude
        val longitude = location.longitude

        // Update coordinates
        tvCoordinates.text =
            "Lat: $latitude\nLong: $longitude"

        // Show marker
        showMarker(latitude, longitude)

        // Save to Firebase
        saveLocationToFirebase(latitude, longitude)

        resetButton()
    }

    // Show marker on Google Map
    private fun showMarker(
        latitude: Double,
        longitude: Double
    ) {

        if (!::map.isInitialized) return

        val currentLocation = LatLng(
            latitude,
            longitude
        )

        map.clear()

        map.addMarker(
            MarkerOptions()
                .position(currentLocation)
                .title(username)
                .snippet("My Current Location")
        )

        map.animateCamera(
            CameraUpdateFactory.newLatLngZoom(
                currentLocation,
                16f
            )
        )
    }

    // Save coordinates to Firebase Realtime Database
    private fun saveLocationToFirebase(
        latitude: Double,
        longitude: Double
    ) {

        val user = auth.currentUser ?: return

        val locationMap = hashMapOf<String, Any>(
            "latitude" to latitude,
            "longitude" to longitude
        )

        database.reference
            .child("Users")
            .child(user.uid)
            .updateChildren(locationMap)
            .addOnSuccessListener {

                Toast.makeText(
                    this,
                    "Location saved successfully!",
                    Toast.LENGTH_SHORT
                ).show()
            }
            .addOnFailureListener { error ->

                Toast.makeText(
                    this,
                    "Firebase Error: ${error.message}",
                    Toast.LENGTH_LONG
                ).show()
            }
    }

    private fun resetButton() {

        btnGetLocation.isEnabled = true
        btnGetLocation.text = "Get My Location"
    }

    // Google Map ready callback
    override fun onMapReady(googleMap: GoogleMap) {

        map = googleMap

        map.uiSettings.isZoomControlsEnabled = true

        map.uiSettings.isCompassEnabled = true

        // Display previously saved marker after map loads
        // loadUserData() will also update the marker if map is ready
    }

    private fun goToLogin() {

        auth.signOut()

        startActivity(
            Intent(this, MainActivity::class.java)
        )

        finish()
    }
}
