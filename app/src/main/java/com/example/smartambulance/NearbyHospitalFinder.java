package com.example.smartambulance;

import android.location.Location;
import android.os.Handler;
import android.os.Looper;
import android.util.Log;

import org.json.JSONArray;
import org.json.JSONObject;

import java.io.BufferedReader;
import java.io.InputStreamReader;
import java.net.HttpURLConnection;
import java.net.URL;
import java.net.URLEncoder;
import java.util.ArrayList;
import java.util.Collections;
import java.util.Comparator;
import java.util.List;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

/**
 * Searches for real nearby hospitals using the Overpass API (OpenStreetMap).
 * Falls back to a built-in database of real Nairobi hospitals if the API is unreachable.
 * Completely free, no API key required.
 */
public class NearbyHospitalFinder {

    private static final String TAG = "NearbyHospitalFinder";
    private static final String OVERPASS_URL = "https://overpass-api.de/api/interpreter";
    private static final ExecutorService executor = Executors.newSingleThreadExecutor();
    private static final Handler mainHandler = new Handler(Looper.getMainLooper());

    public interface OnHospitalsFoundListener {
        void onHospitalsFound(List<Hospital> hospitals);
        void onError(String errorMessage);
    }

    /**
     * Searches for hospitals within the given radius (in meters) of the location using Google Places API.
     * Results are returned on the main thread via the listener callback.
     */
    public static void findNearbyHospitals(double latitude, double longitude, int radiusMeters, OnHospitalsFoundListener listener, String apiKey) {
        executor.execute(() -> {
            try {
                Log.d(TAG, "Querying Google Places API at (" + latitude + ", " + longitude + ") radius=" + radiusMeters + "m");
                List<Hospital> hospitals = queryPlacesApi(latitude, longitude, radiusMeters, apiKey);

                if (!hospitals.isEmpty()) {
                    Log.d(TAG, "Places API returned " + hospitals.size() + " hospitals");
                    mainHandler.post(() -> listener.onHospitalsFound(hospitals));
                    return;
                } else {
                    mainHandler.post(() -> listener.onError("No hospitals found nearby."));
                }
            } catch (Exception e) {
                Log.e(TAG, "Places API failed: " + e.getMessage(), e);
                mainHandler.post(() -> listener.onError("Error finding hospitals: " + e.getMessage()));
            }
        });
    }

    private static List<Hospital> queryPlacesApi(double lat, double lon, int radiusMeters, String apiKey) throws Exception {
        String urlStr = "https://maps.googleapis.com/maps/api/place/nearbysearch/json?location=" 
                + lat + "," + lon + "&radius=" + radiusMeters + "&type=hospital&key=" + apiKey;

        URL url = new URL(urlStr);
        HttpURLConnection connection = (HttpURLConnection) url.openConnection();
        connection.setRequestMethod("GET");
        connection.setConnectTimeout(10000);
        connection.setReadTimeout(10000);

        int responseCode = connection.getResponseCode();
        if (responseCode != 200) {
            throw new Exception("Places API returned status " + responseCode);
        }

        BufferedReader reader = new BufferedReader(new InputStreamReader(connection.getInputStream()));
        StringBuilder response = new StringBuilder();
        String line;
        while ((line = reader.readLine()) != null) {
            response.append(line);
        }
        reader.close();
        connection.disconnect();

        return parsePlacesResponse(response.toString(), lat, lon);
    }

    private static List<Hospital> parsePlacesResponse(String jsonStr, double ambulanceLat, double ambulanceLon) throws Exception {
        List<Hospital> hospitals = new ArrayList<>();
        JSONObject root = new JSONObject(jsonStr);

        // Check the API status before accessing results
        String status = root.optString("status", "UNKNOWN");
        if (!"OK".equals(status) && !"ZERO_RESULTS".equals(status)) {
            String errorMsg = root.optString("error_message", "API returned status: " + status);
            throw new Exception("Places API error [" + status + "]: " + errorMsg);
        }

        JSONArray results = root.optJSONArray("results");
        if (results == null) {
            return hospitals; // Return empty list if no results key
        }

        for (int i = 0; i < results.length(); i++) {
            JSONObject place = results.getJSONObject(i);
            
            String name = place.optString("name", "Unknown Hospital");
            JSONObject geometry = place.optJSONObject("geometry");
            if (geometry == null) continue;
            JSONObject location = geometry.optJSONObject("location");
            if (location == null) continue;
            
            double hospLat = location.getDouble("lat");
            double hospLon = location.getDouble("lng");

            double distanceKm = calculateDistanceKm(ambulanceLat, ambulanceLon, hospLat, hospLon);

            hospitals.add(new Hospital(name, hospLat, hospLon, distanceKm));
        }

        // Sort by distance (nearest first)
        Collections.sort(hospitals, Comparator.comparingDouble(Hospital::getDistanceKm));

        // Cap at 5 nearest hospitals
        if (hospitals.size() > 5) {
            hospitals = new ArrayList<>(hospitals.subList(0, 5));
        }

        return hospitals;
    }

    private static double calculateDistanceKm(double lat1, double lon1, double lat2, double lon2) {
        float[] results = new float[1];
        Location.distanceBetween(lat1, lon1, lat2, lon2, results);
        return results[0] / 1000.0;
    }
}
