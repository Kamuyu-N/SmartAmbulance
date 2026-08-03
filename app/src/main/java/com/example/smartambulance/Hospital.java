package com.example.smartambulance;

/**
 * Model representing a nearby hospital found via Overpass API.
 */
public class Hospital {
    private String name;
    private double latitude;
    private double longitude;
    private double distanceKm;
    private int estimatedMinutes;
    private String trafficEstimate;
    private String routePolyline;

    public Hospital(String name, double latitude, double longitude, double distanceKm) {
        this.name = name;
        this.latitude = latitude;
        this.longitude = longitude;
        this.distanceKm = distanceKm;
        
        // Default heuristics before Directions API overrides them
        this.estimatedMinutes = Math.max(1, (int) Math.round((distanceKm / 40.0) * 60));
        
        if (distanceKm < 3.0) {
            this.trafficEstimate = "Low";
        } else if (distanceKm < 7.0) {
            this.trafficEstimate = "Moderate";
        } else {
            this.trafficEstimate = "Heavy";
        }
        this.routePolyline = "";
    }

    public String getName() {
        return name;
    }

    public double getLatitude() {
        return latitude;
    }

    public double getLongitude() {
        return longitude;
    }

    public double getDistanceKm() {
        return distanceKm;
    }

    public int getEstimatedMinutes() {
        return estimatedMinutes;
    }

    public void setEstimatedMinutes(int estimatedMinutes) {
        this.estimatedMinutes = estimatedMinutes;
    }

    public String getTrafficEstimate() {
        return trafficEstimate;
    }

    public void setTrafficEstimate(String trafficEstimate) {
        this.trafficEstimate = trafficEstimate;
    }

    public String getRoutePolyline() {
        return routePolyline;
    }

    public void setRoutePolyline(String routePolyline) {
        this.routePolyline = routePolyline;
    }
}
