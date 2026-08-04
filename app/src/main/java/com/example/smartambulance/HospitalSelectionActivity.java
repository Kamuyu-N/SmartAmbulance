package com.example.smartambulance;

import android.Manifest;
import android.content.Intent;
import android.content.pm.PackageManager;
import android.graphics.Color;
import android.location.Location;
import android.net.Uri;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.provider.Settings;
import android.view.View;
import android.view.ViewGroup;
import android.widget.Button;
import android.widget.LinearLayout;
import android.widget.TextView;
import android.widget.Toast;

import androidx.annotation.NonNull;
import androidx.appcompat.app.AlertDialog;
import androidx.appcompat.app.AppCompatActivity;
import androidx.core.app.ActivityCompat;
import androidx.core.content.ContextCompat;

import com.google.android.gms.location.FusedLocationProviderClient;
import com.google.android.gms.location.LocationCallback;
import com.google.android.gms.location.LocationRequest;
import com.google.android.gms.location.LocationResult;
import com.google.android.gms.location.LocationServices;
import com.google.android.gms.location.Priority;
import com.google.android.gms.maps.CameraUpdateFactory;
import com.google.android.gms.maps.GoogleMap;
import com.google.android.gms.maps.OnMapReadyCallback;
import com.google.android.gms.maps.SupportMapFragment;
import com.google.android.gms.maps.model.BitmapDescriptorFactory;
import com.google.android.gms.maps.model.LatLng;
import com.google.android.gms.maps.model.LatLngBounds;
import com.google.android.gms.maps.model.MarkerOptions;
import com.google.android.gms.maps.model.PolylineOptions;
import com.google.android.material.card.MaterialCardView;

import java.util.ArrayList;
import java.util.List;
import java.util.UUID;
import java.io.IOException;

import okhttp3.OkHttpClient;
import okhttp3.Request;
import okhttp3.Response;

public class HospitalSelectionActivity extends AppCompatActivity implements OnMapReadyCallback {

    private static final int PERM_LOCATION = 501;

    // ── UI ──
    private Button btnMapBack, btnConfirmDispatch;
    private LinearLayout hospitalsListContainer, loadingContainer;
    private TextView txtHospitalSubtitle;

    // ── Google Map ──
    private GoogleMap googleMap;
    private com.google.android.gms.maps.model.Polyline activePolyline;

    // ── Location ──
    private FusedLocationProviderClient fusedClient;
    private LocationCallback locationCallback;
    private Handler timeoutHandler;
    private boolean locationResolved = false;
    private Location currentLocation;          // always non-null after setup

    // USIU-Africa, Nairobi – used as the fixed fallback when GPS is unavailable (e.g. emulator)
    private static final double USIU_LAT = -1.2196;
    private static final double USIU_LON = 36.8841;

    // ── Case data ──
    private String patientName, triageLevel, condition, hospitalNeeds, imagePath;

    // ── Hospital data ──
    private List<Hospital> nearbyHospitals = new ArrayList<>();
    private int selectedIndex = -1;
    private List<MaterialCardView> hospitalCards = new ArrayList<>();

    // ─────────────────────────────────────────────────────────
    // LIFECYCLE
    // ─────────────────────────────────────────────────────────

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_hospital_selection);

        // Bind views
        btnMapBack             = findViewById(R.id.btnMapBack);
        btnConfirmDispatch     = findViewById(R.id.btnConfirmDispatch);
        hospitalsListContainer = findViewById(R.id.hospitalsListContainer);
        loadingContainer       = findViewById(R.id.loadingContainer);
        txtHospitalSubtitle    = findViewById(R.id.txtHospitalSubtitle);

        // Set up map fragment
        SupportMapFragment mapFragment =
                (SupportMapFragment) getSupportFragmentManager().findFragmentById(R.id.googleMapFragment);
        if (mapFragment != null) mapFragment.getMapAsync(this);

        // Read intent extras
        Intent intent = getIntent();
        patientName   = intent.getStringExtra("patientName");
        triageLevel   = intent.getStringExtra("triageLevel");
        condition     = intent.getStringExtra("condition");
        hospitalNeeds = intent.getStringExtra("hospitalNeeds");
        imagePath     = intent.getStringExtra("imagePath");

        // We no longer set a default Nairobi location here.
        // The map will centre once the real GPS location is acquired.

        fusedClient    = LocationServices.getFusedLocationProviderClient(this);
        timeoutHandler = new Handler(Looper.getMainLooper());

        btnMapBack.setOnClickListener(v -> finish());
        btnConfirmDispatch.setOnClickListener(v -> handleDispatch());

        // Ask for location permission right away
        requestLocationPermission();
    }

    @Override
    protected void onDestroy() {
        super.onDestroy();
        stopLocationUpdates();
    }

    // ─────────────────────────────────────────────────────────
    // GOOGLE MAP READY
    // ─────────────────────────────────────────────────────────

    @Override
    public void onMapReady(@NonNull GoogleMap map) {
        googleMap = map;
        googleMap.getUiSettings().setZoomControlsEnabled(true);
        googleMap.getUiSettings().setMyLocationButtonEnabled(true);

        // Enable blue "My Location" dot if permission already granted
        if (ContextCompat.checkSelfPermission(this, Manifest.permission.ACCESS_FINE_LOCATION)
                == PackageManager.PERMISSION_GRANTED) {
            googleMap.setMyLocationEnabled(true);
        }

        // Centre on current location if already acquired
        if (currentLocation != null) {
            googleMap.moveCamera(CameraUpdateFactory.newLatLngZoom(
                    new LatLng(currentLocation.getLatitude(), currentLocation.getLongitude()), 14f));
        }
    }

    // ─────────────────────────────────────────────────────────
    // PERMISSIONS
    // ─────────────────────────────────────────────────────────

    private void requestLocationPermission() {
        if (ContextCompat.checkSelfPermission(this, Manifest.permission.ACCESS_FINE_LOCATION)
                == PackageManager.PERMISSION_GRANTED) {
            onPermissionGranted();
            return;
        }

        if (ActivityCompat.shouldShowRequestPermissionRationale(
                this, Manifest.permission.ACCESS_FINE_LOCATION)) {
            new AlertDialog.Builder(this)
                    .setTitle("📍 Location Required")
                    .setMessage("SmartAmbulance needs your precise location to find the nearest hospitals and show the route on the map.")
                    .setPositiveButton("Allow", (d, w) -> askForPermission())
                    .setNegativeButton("Use Default", (d, w) -> startLocationAcquisition())
                    .setCancelable(false)
                    .show();
        } else {
            askForPermission();
        }
    }
    private void askForPermission() {
        ActivityCompat.requestPermissions(this,
                new String[]{
                        Manifest.permission.ACCESS_FINE_LOCATION,
                        Manifest.permission.ACCESS_COARSE_LOCATION
                },
                PERM_LOCATION);
    }

    @Override
    public void onRequestPermissionsResult(int requestCode,
                                           @NonNull String[] permissions,
                                           @NonNull int[] grantResults) {
        super.onRequestPermissionsResult(requestCode, permissions, grantResults);
        if (requestCode != PERM_LOCATION) return;

        if (grantResults.length > 0 && grantResults[0] == PackageManager.PERMISSION_GRANTED) {
            onPermissionGranted();
        } else {
            boolean neverAskAgain = !ActivityCompat.shouldShowRequestPermissionRationale(
                    this, Manifest.permission.ACCESS_FINE_LOCATION);
            if (neverAskAgain) {
                new AlertDialog.Builder(this)
                        .setTitle("Location Blocked")
                        .setMessage("Location access is permanently blocked.\n\nGo to App Settings → Permissions → Location → Allow.")
                        .setPositiveButton("Open Settings", (d, w) -> {
                            startActivity(new Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS,
                                    Uri.fromParts("package", getPackageName(), null))
                                    .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK));
                        })
                        .setNegativeButton("Use Default", (d, w) -> startLocationAcquisition())
                        .setCancelable(false)
                        .show();
            } else {
                Toast.makeText(this, "Using default location.", Toast.LENGTH_SHORT).show();
                startLocationAcquisition();
            }
        }
    }

    private void onPermissionGranted() {
        // Enable My Location layer on the map if it's already ready
        if (googleMap != null) {
            try { googleMap.setMyLocationEnabled(true); } catch (SecurityException ignored) {}
        }
        startLocationAcquisition();
    }

    // ─────────────────────────────────────────────────────────
    // LOCATION ACQUISITION
    // ─────────────────────────────────────────────────────────

    /**
     * Layered strategy:
     *   1. Try getLastLocation() — instant if GPS was used in the last 2 min.
     *   2. Start requestLocationUpdates() with HIGH_ACCURACY in parallel.
     *   3. Whichever delivers a fix first wins.
     *   4. 20-second hard timeout → falls back to last-known or default.
     */
    private void startLocationAcquisition() {
        setStatus("📡 Getting your GPS location...");
        loadingContainer.setVisibility(View.VISIBLE);
        locationResolved = false;

        boolean hasPermission =
                ActivityCompat.checkSelfPermission(this, Manifest.permission.ACCESS_FINE_LOCATION)
                        == PackageManager.PERMISSION_GRANTED
                || ActivityCompat.checkSelfPermission(this, Manifest.permission.ACCESS_COARSE_LOCATION)
                        == PackageManager.PERMISSION_GRANTED;

        if (!hasPermission) {
            loadingContainer.setVisibility(View.GONE);
            setStatus("❌ Location permission denied.");
            Toast.makeText(this, "Location permission is required to find hospitals.", Toast.LENGTH_LONG).show();
            return;
        }

        // Fast path: last known fix
        //noinspection MissingPermission
        fusedClient.getLastLocation().addOnSuccessListener(loc -> {
            if (loc != null && !locationResolved) {
                long ageMs = System.currentTimeMillis() - loc.getTime();
                if (ageMs < 2 * 60 * 1000) {           // < 2 minutes old
                    resolveLocation(loc, "last known");
                }
            }
        });

        // Live GPS fix
        LocationRequest req = new LocationRequest.Builder(Priority.PRIORITY_HIGH_ACCURACY, 1500)
                .setMinUpdateIntervalMillis(500)
                .setMaxUpdates(10)
                .build();

        locationCallback = new LocationCallback() {
            @Override
            public void onLocationResult(@NonNull LocationResult result) {
                Location loc = result.getLastLocation();
                if (loc != null && !locationResolved) {
                    setStatus(String.format(java.util.Locale.US,
                            "📡 GPS acquiring… accuracy ±%.0f m", loc.getAccuracy()));
                    // Accept as soon as accuracy is ≤ 100 m
                    if (loc.getAccuracy() <= 100f) {
                        resolveLocation(loc, "GPS");
                    }
                }
            }
        };

        //noinspection MissingPermission
        fusedClient.requestLocationUpdates(req, locationCallback, Looper.getMainLooper());

        // 5-second timeout for location
        timeoutHandler.postDelayed(() -> {
            if (locationResolved) return;
            stopLocationUpdates();
            //noinspection MissingPermission
            fusedClient.getLastLocation().addOnSuccessListener(loc -> {
                if (loc != null) {
                    resolveLocation(loc, "timeout fallback");
                } else {
                    // No GPS available (common on emulators) – fall back to USIU-Africa
                    Location fallback = buildUsiu();
                    resolveLocation(fallback, "📍 USIU-Africa (fixed)");
                }
            }).addOnFailureListener(e -> {
                // API failure – still fall back to USIU-Africa so the app stays functional
                Location fallback = buildUsiu();
                resolveLocation(fallback, "📍 USIU-Africa (fixed)");
            });
        }, 5_000);
    }

    private void resolveLocation(Location loc, String source) {
        if (locationResolved) return;
        locationResolved = true;
        stopLocationUpdates();
        currentLocation = loc;

        // Update blue dot on map
        if (googleMap != null) {
            LatLng myLatLng = new LatLng(loc.getLatitude(), loc.getLongitude());
            googleMap.animateCamera(CameraUpdateFactory.newLatLngZoom(myLatLng, 15f));
            try { googleMap.setMyLocationEnabled(true); } catch (SecurityException ignored) {}
        }

        if (source.contains("USIU")) {
            setStatus("📍 Using USIU-Africa as location (no GPS on emulator)");
        } else {
            setStatus(String.format(java.util.Locale.US,
                    "📍 Located (%.4f, %.4f) via %s",
                    loc.getLatitude(), loc.getLongitude(), source));
        }

        searchForHospitals();
    }

    private void stopLocationUpdates() {
        if (fusedClient != null && locationCallback != null)
            fusedClient.removeLocationUpdates(locationCallback);
        if (timeoutHandler != null)
            timeoutHandler.removeCallbacksAndMessages(null);
    }

    // ─────────────────────────────────────────────────────────
    // HOSPITAL SEARCH (Google Places Nearby Search)
    // ─────────────────────────────────────────────────────────

    private void searchForHospitals() {
        if (currentLocation == null) {
            runOnUiThread(() -> {
                loadingContainer.setVisibility(View.GONE);
                setStatus("❌ Location unavailable.");
                Toast.makeText(this, "Location unavailable", Toast.LENGTH_SHORT).show();
            });
            return;
        }

        runOnUiThread(() -> {
            loadingContainer.setVisibility(View.VISIBLE);
            setStatus("🔍 Searching for hospitals near you...");
            btnConfirmDispatch.setVisibility(View.GONE);

            // Immediately show user location on map
            if (googleMap != null) {
                LatLng myLatLng = new LatLng(
                        currentLocation.getLatitude(), currentLocation.getLongitude());
                googleMap.animateCamera(CameraUpdateFactory.newLatLngZoom(myLatLng, 14f));
                boolean isUsiu = Math.abs(currentLocation.getLatitude() - USIU_LAT) < 0.0001
                        && Math.abs(currentLocation.getLongitude() - USIU_LON) < 0.0001;
                String markerTitle = isUsiu ? "🚑 USIU-Africa (Ambulance)" : "🚑 You (Ambulance)";
                googleMap.addMarker(new MarkerOptions()
                        .position(myLatLng)
                        .title(markerTitle)
                        .snippet(isUsiu ? "United States International University – Africa" : null)
                        .icon(BitmapDescriptorFactory.defaultMarker(BitmapDescriptorFactory.HUE_AZURE)));
            }
        });

        NearbyHospitalFinder.findNearbyHospitals(
                currentLocation.getLatitude(),
                currentLocation.getLongitude(),
                50000,
                new NearbyHospitalFinder.OnHospitalsFoundListener() {
                    @Override
                    public void onHospitalsFound(List<Hospital> hospitals) {
                        runOnUiThread(() -> {
                            loadingContainer.setVisibility(View.GONE);
                            nearbyHospitals = hospitals;
                            if (hospitals.isEmpty()) {
                                setStatus("No hospitals found within 50 km.");
                            } else {
                                setStatus(hospitals.size() + " hospitals found nearby");
                                buildHospitalCards(hospitals);
                                addMarkersToGoogleMap(hospitals);
                                selectHospital(0);
                                fetchAllEtas(hospitals);
                            }
                        });
                    }

                    @Override
                    public void onError(String errorMessage) {
                        runOnUiThread(() -> {
                            loadingContainer.setVisibility(View.GONE);
                            setStatus("Using offline hospital data.");
                            Toast.makeText(HospitalSelectionActivity.this,
                                    errorMessage, Toast.LENGTH_LONG).show();
                        });
                    }
                });
    }

    private void drawRoute(Hospital hospital) {
        fetchDirectionsAndDraw(hospital);
    }

    private void fetchAllEtas(List<Hospital> hospitals) {
        if (currentLocation == null) return;
        String apiKey = BuildConfig.TOMTOM_API_KEY;
        if ("NO_API_KEY_SET".equals(apiKey) || apiKey.isEmpty()) return;

        for (Hospital hospital : hospitals) {
            new Thread(() -> {
                try {
                    String origin = currentLocation.getLatitude() + "," + currentLocation.getLongitude();
                    String dest = hospital.getLatitude() + "," + hospital.getLongitude();
                    String urlStr = "https://api.tomtom.com/routing/1/calculateRoute/" 
                            + origin + ":" + dest + "/json?key=" + apiKey;

                    Request request = new Request.Builder().url(urlStr).build();
                    try (Response response = client.newCall(request).execute()) {
                        if (response.isSuccessful() && response.body() != null) {
                            String responseBodyStr = response.body().string();
                            org.json.JSONObject root = new org.json.JSONObject(responseBodyStr);
                            org.json.JSONArray routes = root.optJSONArray("routes");
                            if (routes != null && routes.length() > 0) {
                                org.json.JSONObject summary = routes.getJSONObject(0).getJSONObject("summary");
                                int travelTimeSeconds = summary.getInt("travelTimeInSeconds");
                                int durationMins = (int) Math.ceil(travelTimeSeconds / 60.0);
                                int noTrafficSeconds = summary.optInt("noTrafficTravelTimeInSeconds", travelTimeSeconds);
                                String trafficState = (travelTimeSeconds > noTrafficSeconds + 300) ? "Heavy" : (travelTimeSeconds > noTrafficSeconds + 60) ? "Moderate" : "Low";
                                
                                hospital.setEstimatedMinutes(durationMins);
                                hospital.setTrafficEstimate(trafficState);
                                
                                runOnUiThread(() -> {
                                    buildHospitalCards(nearbyHospitals);
                                    if (selectedIndex >= 0 && selectedIndex < nearbyHospitals.size()) {
                                        selectHospitalUIOnly(selectedIndex);
                                    }
                                });
                            }
                        }
                    }
                } catch (Exception e) {
                    e.printStackTrace();
                }
            }).start();
        }
    }

    private final OkHttpClient client = new OkHttpClient();

    private void fetchDirectionsAndDraw(Hospital hospital) {
        if (googleMap == null || currentLocation == null) return;
        
        new Thread(() -> {
            try {
                String apiKey = BuildConfig.TOMTOM_API_KEY;
                if ("NO_API_KEY_SET".equals(apiKey) || apiKey.isEmpty()) {
                    runOnUiThread(() -> {
                        Toast.makeText(HospitalSelectionActivity.this, "Please set TOMTOM_API_KEY in local.properties for routing!", Toast.LENGTH_LONG).show();
                        drawStraightLine(hospital);
                    });
                    return;
                }

                String origin = currentLocation.getLatitude() + "," + currentLocation.getLongitude();
                String dest = hospital.getLatitude() + "," + hospital.getLongitude();
                
                String urlStr = "https://api.tomtom.com/routing/1/calculateRoute/" 
                        + origin + ":" + dest + "/json?key=" + apiKey + "&traffic=true";

                Request request = new Request.Builder()
                        .url(urlStr)
                        .build();

                String responseBodyStr = null;
                try (Response response = client.newCall(request).execute()) {
                    if (response.isSuccessful() && response.body() != null) {
                        responseBodyStr = response.body().string();
                    } else {
                        final int code = response.code();
                        runOnUiThread(() -> {
                            Toast.makeText(HospitalSelectionActivity.this, "TomTom Error: " + code + ". Check API key.", Toast.LENGTH_LONG).show();
                        });
                    }
                }
                
                if (responseBodyStr == null) {
                    runOnUiThread(() -> drawStraightLine(hospital));
                    return;
                }

                org.json.JSONObject root = new org.json.JSONObject(responseBodyStr);
                org.json.JSONArray routes = root.optJSONArray("routes");
                if (routes != null && routes.length() > 0) {
                    org.json.JSONObject route = routes.getJSONObject(0);
                    org.json.JSONObject summary = route.getJSONObject("summary");
                    
                    int travelTimeSeconds = summary.getInt("travelTimeInSeconds");
                    int durationMins = (int) Math.ceil(travelTimeSeconds / 60.0);
                    
                    int noTrafficSeconds = summary.optInt("noTrafficTravelTimeInSeconds", travelTimeSeconds);
                    String trafficState;
                    if (travelTimeSeconds > noTrafficSeconds + 300) {
                        trafficState = "Heavy";
                    } else if (travelTimeSeconds > noTrafficSeconds + 60) {
                        trafficState = "Moderate";
                    } else {
                        trafficState = "Low";
                    }
                    
                    hospital.setEstimatedMinutes(durationMins);
                    hospital.setTrafficEstimate(trafficState);
                    
                    org.json.JSONArray legs = route.getJSONArray("legs");
                    org.json.JSONArray points = legs.getJSONObject(0).getJSONArray("points");
                    List<LatLng> decodedPath = new ArrayList<>();
                    for (int i = 0; i < points.length(); i++) {
                        org.json.JSONObject p = points.getJSONObject(i);
                        decodedPath.add(new LatLng(p.getDouble("latitude"), p.getDouble("longitude")));
                    }
                    
                    runOnUiThread(() -> {
                        drawDecodedRoute(hospital, decodedPath);
                        buildHospitalCards(nearbyHospitals);
                        selectHospitalUIOnly(nearbyHospitals.indexOf(hospital));
                    });
                } else {
                    runOnUiThread(() -> drawStraightLine(hospital));
                }
            } catch (Exception e) {
                e.printStackTrace();
                runOnUiThread(() -> drawStraightLine(hospital));
            }
        }).start();
    }

    private void selectHospitalUIOnly(int index) {
        for (int i = 0; i < hospitalCards.size(); i++) {
            MaterialCardView card = hospitalCards.get(i);
            if (i == index) {
                card.setStrokeColor(Color.parseColor("#E53935"));
                card.setStrokeWidth(3);
                card.setCardBackgroundColor(Color.parseColor("#1C2E4A"));
            } else {
                card.setStrokeColor(Color.parseColor("#233554"));
                card.setStrokeWidth(2);
                card.setCardBackgroundColor(Color.parseColor("#112240"));
            }
        }
    }

    private void drawDecodedRoute(Hospital hospital, List<LatLng> path) {
        if (googleMap == null || path == null || path.isEmpty()) return;
        if (activePolyline != null) activePolyline.remove();

        String traffic = hospital.getTrafficEstimate();
        int color = "Low".equals(traffic) ? Color.parseColor("#4CAF50")
                  : "Moderate".equals(traffic) ? Color.parseColor("#FFC107")
                  : Color.parseColor("#F44336");

        activePolyline = googleMap.addPolyline(new PolylineOptions()
                .addAll(path)
                .width(12f)
                .color(color)
                .geodesic(true));

        LatLngBounds.Builder builder = new LatLngBounds.Builder();
        for (LatLng point : path) {
            builder.include(point);
        }
        googleMap.animateCamera(CameraUpdateFactory.newLatLngBounds(builder.build(), 120));
    }

    private void drawStraightLine(Hospital hospital) {
        if (googleMap == null) return;
        if (activePolyline != null) activePolyline.remove();

        LatLng start = new LatLng(currentLocation.getLatitude(), currentLocation.getLongitude());
        LatLng end   = new LatLng(hospital.getLatitude(), hospital.getLongitude());

        activePolyline = googleMap.addPolyline(new PolylineOptions()
                .add(start, end)
                .width(10f)
                .color(Color.GRAY)
                .geodesic(true));

        LatLngBounds bounds = new LatLngBounds.Builder().include(start).include(end).build();
        googleMap.animateCamera(CameraUpdateFactory.newLatLngBounds(bounds, 120));
    }

    private List<LatLng> decodePoly(String encoded) {
        List<LatLng> poly = new ArrayList<>();
        int index = 0, len = encoded.length();
        int lat = 0, lng = 0;

        while (index < len) {
            int b, shift = 0, result = 0;
            do {
                b = encoded.charAt(index++) - 63;
                result |= (b & 0x1f) << shift;
                shift += 5;
            } while (b >= 0x20);
            int dlat = ((result & 1) != 0 ? ~(result >> 1) : (result >> 1));
            lat += dlat;

            shift = 0;
            result = 0;
            do {
                b = encoded.charAt(index++) - 63;
                result |= (b & 0x1f) << shift;
                shift += 5;
            } while (b >= 0x20);
            int dlng = ((result & 1) != 0 ? ~(result >> 1) : (result >> 1));
            lng += dlng;

            LatLng p = new LatLng((((double) lat / 1E5)), (((double) lng / 1E5)));
            poly.add(p);
        }
        return poly;
    }

    // ─────────────────────────────────────────────────────────
    // MAP RENDERING
    // ─────────────────────────────────────────────────────────

    private void addMarkersToGoogleMap(List<Hospital> hospitals) {
        if (googleMap == null) return;
        for (Hospital hosp : hospitals) {
            googleMap.addMarker(new MarkerOptions()
                    .position(new LatLng(hosp.getLatitude(), hosp.getLongitude()))
                    .title("🏥 " + hosp.getName())
                    .snippet(String.format(java.util.Locale.US, "%.1f km away", hosp.getDistanceKm()))
                    .icon(BitmapDescriptorFactory.defaultMarker(BitmapDescriptorFactory.HUE_RED)));
        }
    }

    // ─────────────────────────────────────────────────────────
    // HOSPITAL SELECTION
    // ─────────────────────────────────────────────────────────

    private void selectHospital(int index) {
        if (nearbyHospitals.isEmpty() || index < 0 || index >= nearbyHospitals.size()) return;
        selectedIndex = index;
        Hospital selected = nearbyHospitals.get(index);

        for (int i = 0; i < hospitalCards.size(); i++) {
            MaterialCardView card = hospitalCards.get(i);
            if (i == index) {
                card.setStrokeColor(Color.parseColor("#E53935"));
                card.setStrokeWidth(3);
                card.setCardBackgroundColor(Color.parseColor("#1C2E4A"));
            } else {
                card.setStrokeColor(Color.parseColor("#233554"));
                card.setStrokeWidth(2);
                card.setCardBackgroundColor(Color.parseColor("#112240"));
            }
        }

        String name = selected.getName();
        btnConfirmDispatch.setText("DISPATCH TO " + (name.length() > 25 ? name.substring(0, 22) + "…" : name.toUpperCase()));
        btnConfirmDispatch.setVisibility(View.VISIBLE);

        drawRoute(selected);
    }

    private void buildHospitalCards(List<Hospital> hospitals) {
        hospitalsListContainer.removeAllViews();
        hospitalCards.clear();

        for (int i = 0; i < hospitals.size(); i++) {
            Hospital hosp = hospitals.get(i);
            final int idx = i;

            MaterialCardView card = new MaterialCardView(this);
            card.setRadius(24f);
            card.setCardElevation(0f);
            card.setStrokeWidth(2);
            card.setStrokeColor(Color.parseColor("#233554"));
            card.setCardBackgroundColor(Color.parseColor("#112240"));
            card.setClickable(true);
            card.setFocusable(true);

            LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(
                    ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
            lp.setMargins(0, 0, 0, 20);
            card.setLayoutParams(lp);

            LinearLayout inner = new LinearLayout(this);
            inner.setOrientation(LinearLayout.VERTICAL);
            inner.setPadding(28, 24, 28, 24);

            // Row 1: name + badge
            LinearLayout row1 = new LinearLayout(this);
            row1.setOrientation(LinearLayout.HORIZONTAL);
            row1.setGravity(android.view.Gravity.CENTER_VERTICAL);

            TextView nameTv = new TextView(this);
            nameTv.setText(hosp.getName());
            nameTv.setTextSize(15);
            nameTv.setTypeface(null, android.graphics.Typeface.BOLD);
            nameTv.setTextColor(Color.parseColor("#E8EDF3"));
            nameTv.setLayoutParams(new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));
            row1.addView(nameTv);

            TextView badge = new TextView(this);
            badge.setText("Available");
            badge.setTextSize(11);
            badge.setTextColor(Color.parseColor("#2E7D32"));
            badge.setTypeface(null, android.graphics.Typeface.BOLD);
            badge.setPadding(16, 4, 16, 4);
            badge.setBackgroundColor(Color.parseColor("#1B5E20"));
            row1.addView(badge);
            inner.addView(row1);

            // Row 2: dist
            LinearLayout row2 = new LinearLayout(this);
            row2.setOrientation(LinearLayout.HORIZONTAL);
            row2.setGravity(android.view.Gravity.CENTER_VERTICAL);
            LinearLayout.LayoutParams row2lp = new LinearLayout.LayoutParams(
                    ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
            row2lp.topMargin = 12;
            row2.setLayoutParams(row2lp);

            addLabel(row2, String.format(java.util.Locale.US, "%.1f km", hosp.getDistanceKm()), "#8A99AE");
            addDot(row2);
            addLabel(row2, hosp.getEstimatedMinutes() + " mins", "#8A99AE");
            addDot(row2);
            
            String traffic = hosp.getTrafficEstimate();
            String trafficColor = "Low".equals(traffic) ? "#4CAF50" : "Moderate".equals(traffic) ? "#FFC107" : "#F44336";
            addLabel(row2, traffic + " Traffic", trafficColor);

            inner.addView(row2);
            card.addView(inner);
            card.setOnClickListener(v -> selectHospital(idx));
            hospitalsListContainer.addView(card);
            hospitalCards.add(card);
        }
    }

    private void addLabel(LinearLayout parent, String text, String colorHex) {
        TextView tv = new TextView(this);
        tv.setText(text);
        tv.setTextSize(12);
        tv.setTextColor(Color.parseColor(colorHex));
        parent.addView(tv);
    }

    private void addDot(LinearLayout parent) {
        TextView dot = new TextView(this);
        dot.setText("  ·  ");
        dot.setTextColor(Color.parseColor("#233554"));
        parent.addView(dot);
    }

    // ─────────────────────────────────────────────────────────
    // DISPATCH
    // ─────────────────────────────────────────────────────────

    private void handleDispatch() {
        if (selectedIndex < 0 || selectedIndex >= nearbyHospitals.size()) {
            Toast.makeText(this, "Please select a hospital first.", Toast.LENGTH_SHORT).show();
            return;
        }
        Hospital selected = nearbyHospitals.get(selectedIndex);
        String caseId = "case_" + UUID.randomUUID().toString().substring(0, 8);

        EmergencyCase newCase = new EmergencyCase(
                caseId, patientName, triageLevel, condition, hospitalNeeds,
                "PENDING", System.currentTimeMillis(), imagePath,
                selected.getName(), selected.getDistanceKm(), selected.getTrafficEstimate());

        EmergencyRepository.addCase(this, newCase);
        Toast.makeText(this,
                "Emergency Dispatch Transmitted to " + selected.getName() + "!",
                Toast.LENGTH_LONG).show();
        setResult(RESULT_OK);
        finish();
    }

    // ─────────────────────────────────────────────────────────
    // HELPERS
    // ─────────────────────────────────────────────────────────

    /**
     * Returns a synthetic Location object pinned to United States International
     * University – Africa (USIU-A), Nairobi.  Used only when the device/emulator
     * cannot provide a real GPS fix, so that the real Places and Directions APIs
     * are still called with a meaningful origin.
     */
    private Location buildUsiu() {
        Location loc = new Location("fixed");
        loc.setLatitude(USIU_LAT);
        loc.setLongitude(USIU_LON);
        loc.setAccuracy(10f);
        loc.setTime(System.currentTimeMillis());
        return loc;
    }

    private void setStatus(String msg) {
        runOnUiThread(() -> txtHospitalSubtitle.setText(msg));
    }
}
