package com.example.wildlifecheckin

import android.Manifest
import android.annotation.SuppressLint
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Bundle
import android.util.Log
import android.widget.ArrayAdapter
import android.widget.Button
import android.widget.EditText
import android.widget.Spinner
import android.widget.TextView
import androidx.activity.result.contract.ActivityResultContracts
import androidx.appcompat.app.AppCompatActivity
import androidx.core.content.ContextCompat
import androidx.recyclerview.widget.LinearLayoutManager
import androidx.recyclerview.widget.RecyclerView
import com.google.android.gms.location.LocationServices
import com.google.android.gms.location.Priority
import com.google.android.gms.tasks.CancellationTokenSource
import com.google.android.material.dialog.MaterialAlertDialogBuilder
import org.json.JSONObject
import java.time.Instant
import java.util.UUID

class MainActivity : AppCompatActivity() {

    private lateinit var session: SessionManager
    private lateinit var adapter: SightingAdapter

    private lateinit var tvSessionInfo: TextView
    private lateinit var btnLogout: Button
    private lateinit var etResearcherName: EditText
    private lateinit var spObservationType: Spinner
    private lateinit var etSpeciesNotes: EditText
    private lateinit var tvGpsCoords: TextView
    private lateinit var btnRefreshGps: Button
    private lateinit var btnSubmitCheckIn: Button
    private lateinit var tvStatus: TextView
    private lateinit var rvSightings: RecyclerView

    private var currentLat: Double? = null
    private var currentLng: Double? = null

    // Temporary sample data until your API Integration teammate hooks up GET /api/sightings
    private val allSightings = mutableListOf(
        Sighting(
            id = "1",
            researcherName = "Aina",
            passportMasked = "",
            observationType = "Wildlife Sighting",
            speciesOrHabitat = "Hornbill near river canopy",
            latitude = 6.4431,
            longitude = 100.4272,
            checkedInAt = "2026-12-21T08:15:00Z"
        ),
        Sighting(
            id = "2",
            researcherName = "Farid",
            passportMasked = "",
            observationType = "Habitat / Water Check",
            speciesOrHabitat = "Clear stream, normal pH",
            latitude = 6.4490,
            longitude = 100.4310,
            checkedInAt = "2026-12-21T09:40:00Z"
        )
    )

    private val fusedLocationClient by lazy {
        LocationServices.getFusedLocationProviderClient(this)
    }

    private val locationPermissionLauncher = registerForActivityResult(
        ActivityResultContracts.RequestMultiplePermissions()
    ) { permissions ->
        val granted = permissions[Manifest.permission.ACCESS_FINE_LOCATION] == true ||
                permissions[Manifest.permission.ACCESS_COARSE_LOCATION] == true
        if (granted) {
            fetchGpsLocation()
        } else {
            tvGpsCoords.text = "GPS: Location permission denied"
        }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        session = SessionManager(this)
        if (!session.isLoggedIn()) {
            goToLogin()
            return
        }

        setContentView(R.layout.activity_main)

        tvSessionInfo = findViewById(R.id.tvSessionInfo)
        btnLogout = findViewById(R.id.btnLogout)
        etResearcherName = findViewById(R.id.etResearcherName)
        spObservationType = findViewById(R.id.spObservationType)
        etSpeciesNotes = findViewById(R.id.etSpeciesNotes)
        tvGpsCoords = findViewById(R.id.tvGpsCoords)
        btnRefreshGps = findViewById(R.id.btnRefreshGps)
        btnSubmitCheckIn = findViewById(R.id.btnSubmitCheckIn)
        tvStatus = findViewById(R.id.tvStatus)
        rvSightings = findViewById(R.id.rvSightings)

        val currentName = session.getName()
        val isAdmin = session.getRole() == UserRole.ADMIN
        tvSessionInfo.text = "Signed in: $currentName (${session.getRole().name})"
        etResearcherName.setText(currentName)

        btnLogout.setOnClickListener {
            session.clear()
            goToLogin()
        }

        val types = listOf("Wildlife Sighting", "Habitat / Water Check", "Trail / Transect Log")
        spObservationType.adapter = ArrayAdapter(this, android.R.layout.simple_spinner_dropdown_item, types)

        adapter = SightingAdapter(isAdmin) { sighting -> showEditDialog(sighting) }
        rvSightings.layoutManager = LinearLayoutManager(this)
        rvSightings.adapter = adapter

        btnRefreshGps.setOnClickListener { checkPermissionAndFetchGps() }
        btnSubmitCheckIn.setOnClickListener { handleSubmit() }

        refreshFeed()
        checkPermissionAndFetchGps()
    }

    private fun goToLogin() {
        val intent = Intent(this, LoginActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TASK
        }
        startActivity(intent)
        finish()
    }

    private fun checkPermissionAndFetchGps() {
        val hasFine = ContextCompat.checkSelfPermission(this, Manifest.permission.ACCESS_FINE_LOCATION) == PackageManager.PERMISSION_GRANTED
        val hasCoarse = ContextCompat.checkSelfPermission(this, Manifest.permission.ACCESS_COARSE_LOCATION) == PackageManager.PERMISSION_GRANTED

        if (hasFine || hasCoarse) {
            fetchGpsLocation()
        } else {
            locationPermissionLauncher.launch(
                arrayOf(Manifest.permission.ACCESS_FINE_LOCATION, Manifest.permission.ACCESS_COARSE_LOCATION)
            )
        }
    }

    @SuppressLint("MissingPermission")
    private fun fetchGpsLocation() {
        tvGpsCoords.text = "GPS: Acquiring coordinates..."
        val tokenSource = CancellationTokenSource()

        fusedLocationClient.getCurrentLocation(Priority.PRIORITY_HIGH_ACCURACY, tokenSource.token)
            .addOnSuccessListener { location ->
                if (location != null) {
                    currentLat = location.latitude
                    currentLng = location.longitude
                    tvGpsCoords.text = "GPS: %.6f, %.6f".format(currentLat, currentLng)
                } else {
                    tvGpsCoords.text = "GPS: Unavailable (enable Location & retry)"
                }
            }
            .addOnFailureListener { e ->
                tvGpsCoords.text = "GPS Error: ${e.message}"
            }
    }

    private fun handleSubmit() {
        val lat = currentLat
        val lng = currentLng

        if (lat == null || lng == null) {
            tvStatus.text = "Please refresh GPS first."
            return
        }

        val payload = JSONObject().apply {
            put("wildlife_id", 3)
            put("latitude", lat)
            put("longitude", lng)
            put("observation_type", spObservationType.selectedItem.toString())
            put("notes", etSpeciesNotes.text.toString().trim())
        }

        btnSubmitCheckIn.isEnabled = false
        tvStatus.text = "Submitting GPS data..."

        Thread {
            try {
                apiRequest("submit_checkin.php", payload)

                runOnUiThread {
                    refreshFeed("GPS check-in saved successfully!")
                }
            } catch (e: Exception) {
                runOnUiThread {
                    tvStatus.text = "Submission failed: ${e.message}"
                    btnSubmitCheckIn.isEnabled = true
                }
            }
        }.start()
    }

    private fun refreshFeed(message: String? = null) {
        btnSubmitCheckIn.isEnabled = false

        Thread {
            try {
                val result = apiRequest(
                    "get_checkins.php?wildlife_id=3"
                )

                val data = result.getJSONArray("data")
                val items = mutableListOf<Sighting>()

                for (i in 0 until data.length()) {
                    val row = data.getJSONObject(i)

                    items.add(
                        Sighting(
                            id = row.getString("checkin_id"),
                            researcherName = if (row.isNull("researcher_name")) "Not recorded" else row.getString("researcher_name"),
                            passportMasked = "",
                            observationType = if (row.isNull("observation_type")) "GPS Check-in" else row.getString("observation_type"),
                            speciesOrHabitat = if (row.isNull("notes")) "No notes" else row.getString("notes"),
                            latitude = row.getDouble("latitude"),
                            longitude = row.getDouble("longitude"),
                            checkedInAt = row.getString("recorded_at")
                                .replace(" ", "T") + "Z"
                        )
                    )
                }

                runOnUiThread {
                    adapter.submitList(items, false)
                    tvStatus.text = message ?: "Database records loaded"
                    btnSubmitCheckIn.isEnabled = true
                }
            } catch (e: Exception) {
                runOnUiThread {
                    tvStatus.text = if (message != null)
                        "$message Retrieval failed: ${e.message}"
                    else
                        "Retrieval failed: ${e.message}"

                    btnSubmitCheckIn.isEnabled = true
                }
            }
        }.start()
    }

    private fun apiRequest(
        endpoint: String,
        payload: JSONObject? = null
    ): JSONObject {

        val url = java.net.URL(
            "http://100.113.152.62/wildlife_api/$endpoint"
        )

        val connection =
            url.openConnection() as java.net.HttpURLConnection

        try {
            connection.connectTimeout = 10000
            connection.readTimeout = 10000
            session.getToken()?.let {
                connection.setRequestProperty("Authorization", "Bearer $it")
            }
            if (payload != null) {
                connection.requestMethod = "POST"
                connection.doOutput = true
                connection.setRequestProperty(
                    "Content-Type", "application/json"
                )

                connection.outputStream.use {
                    it.write(
                        payload.toString().toByteArray(Charsets.UTF_8)
                    )
                }
            } else {
                connection.requestMethod = "GET"
            }

            val code = connection.responseCode

            if (code !in 200..299) {
                throw Exception("HTTP $code")
            }

            val response = connection.inputStream
                .bufferedReader().use { it.readText() }

            val result = JSONObject(response)

            if (result.optString("status") != "success") {
                throw Exception("API request failed")
            }

            return result

        } finally {
            connection.disconnect()
        }
    }

    private fun showEditDialog(sighting: Sighting) {
        if (session.getRole() != UserRole.ADMIN) return

        val dialogView = layoutInflater.inflate(R.layout.dialog_edit_sighting, null)
        val etType = dialogView.findViewById<EditText>(R.id.etEditType)
        val etNotes = dialogView.findViewById<EditText>(R.id.etEditNotes)
        etType.setText(sighting.observationType)
        etNotes.setText(sighting.speciesOrHabitat)

        MaterialAlertDialogBuilder(this)
            .setTitle("Edit Submission (${sighting.researcherName})")
            .setView(dialogView)
            .setPositiveButton("Save") { _, _ ->
                val updated = sighting.copy(
                    observationType = etType.text.toString().trim().ifEmpty { sighting.observationType },
                    speciesOrHabitat = etNotes.text.toString().trim()
                )
                val idx = allSightings.indexOfFirst { it.id == sighting.id }
                if (idx >= 0) allSightings[idx] = updated
                refreshFeed()
            }
            .setNegativeButton("Cancel", null)
            .show()
    }
}