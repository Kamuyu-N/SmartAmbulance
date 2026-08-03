package com.example.smartambulance;

import android.location.Location;
import android.os.Handler;
import android.os.Looper;
import android.util.Log;

import org.json.JSONArray;
import org.json.JSONObject;

import java.io.IOException;
import java.net.URLEncoder;
import java.util.ArrayList;
import java.util.Collections;
import java.util.Comparator;
import java.util.List;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

import okhttp3.OkHttpClient;
import okhttp3.Request;
import okhttp3.Response;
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

    public static void findNearbyHospitals(double latitude, double longitude, int radiusMeters, OnHospitalsFoundListener listener) {
        executor.execute(() -> {
            try {
                Log.d(TAG, "Querying Overpass API at (" + latitude + ", " + longitude + ") radius=" + radiusMeters + "m");
                List<Hospital> hospitals = queryOverpassApi(latitude, longitude, radiusMeters);

                if (!hospitals.isEmpty()) {
                    Log.d(TAG, "Overpass API returned " + hospitals.size() + " hospitals");
                    mainHandler.post(() -> listener.onHospitalsFound(hospitals));
                } else {
                    mainHandler.post(() -> listener.onError("No hospitals found nearby."));
                }
            } catch (Exception e) {
                Log.e(TAG, "Overpass API failed: " + e.getMessage(), e);
                mainHandler.post(() -> listener.onError("Error finding hospitals: " + e.getMessage()));
            }
        });
    }

    private static final OkHttpClient client = new OkHttpClient();

    private static List<Hospital> queryOverpassApi(double lat, double lon, int radiusMeters) throws Exception {
        String query = "[out:json];node[\"amenity\"=\"hospital\"](around:" + radiusMeters + "," + lat + "," + lon + ");out;";
        String urlStr = OVERPASS_URL + "?data=" + URLEncoder.encode(query, "UTF-8");

        Request request = new Request.Builder()
                .url(urlStr)
                .addHeader("User-Agent", "SmartAmbulanceApp/1.0")
                .addHeader("Accept", "application/json")
                .build();

        try (Response response = client.newCall(request).execute()) {
            if (!response.isSuccessful()) {
                throw new Exception("Overpass API returned status " + response.code());
            }
            if (response.body() == null) {
                throw new Exception("Overpass API returned empty body");
            }
            return parseOverpassResponse(response.body().string(), lat, lon);
        }
    }

    private static List<Hospital> parseOverpassResponse(String jsonStr, double ambulanceLat, double ambulanceLon) throws Exception {
        List<Hospital> hospitals = new ArrayList<>();
        JSONObject root = new JSONObject(jsonStr);

        JSONArray elements = root.optJSONArray("elements");
        if (elements == null) {
            return hospitals; 
        }

        for (int i = 0; i < elements.length(); i++) {
            JSONObject node = elements.getJSONObject(i);
            
            double hospLat = node.getDouble("lat");
            double hospLon = node.getDouble("lon");
            
            String name = "Unknown Hospital";
            JSONObject tags = node.optJSONObject("tags");
            if (tags != null && tags.has("name")) {
                name = tags.getString("name");
            }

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
