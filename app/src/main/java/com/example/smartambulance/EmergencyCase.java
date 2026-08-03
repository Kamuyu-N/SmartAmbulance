package com.example.smartambulance;

public class EmergencyCase {
    private String id;
    private String patientName;
    private String triageLevel;
    private String condition;
    private String hospitalNeeds;
    private String status; // "PENDING", "PREPARED", "NOT_PREPARED"
    private long timestamp;
    private String imagePath;
    private String assignedHospital;
    private double distance;
    private String trafficLevel;

    public EmergencyCase(String id, String patientName, String triageLevel, String condition, String hospitalNeeds, String status, long timestamp) {
        this(id, patientName, triageLevel, condition, hospitalNeeds, status, timestamp, null, "Not Assigned", 0.0, "Low");
    }

    public EmergencyCase(String id, String patientName, String triageLevel, String condition, String hospitalNeeds, String status, long timestamp, String imagePath, String assignedHospital, double distance, String trafficLevel) {
        this.id = id;
        this.patientName = patientName;
        this.triageLevel = triageLevel;
        this.condition = condition;
        this.hospitalNeeds = hospitalNeeds;
        this.status = status;
        this.timestamp = timestamp;
        this.imagePath = imagePath;
        this.assignedHospital = assignedHospital;
        this.distance = distance;
        this.trafficLevel = trafficLevel;
    }

    public String getId() {
        return id;
    }

    public void setId(String id) {
        this.id = id;
    }

    public String getPatientName() {
        return patientName;
    }

    public void setPatientName(String patientName) {
        this.patientName = patientName;
    }

    public String getTriageLevel() {
        return triageLevel;
    }

    public void setTriageLevel(String triageLevel) {
        this.triageLevel = triageLevel;
    }

    public String getCondition() {
        return condition;
    }

    public void setCondition(String condition) {
        this.condition = condition;
    }

    public String getHospitalNeeds() {
        return hospitalNeeds;
    }

    public void setHospitalNeeds(String hospitalNeeds) {
        this.hospitalNeeds = hospitalNeeds;
    }

    public String getStatus() {
        return status;
    }

    public void setStatus(String status) {
        this.status = status;
    }

    public long getTimestamp() {
        return timestamp;
    }

    public void setTimestamp(long timestamp) {
        this.timestamp = timestamp;
    }

    public String getImagePath() {
        return imagePath;
    }

    public void setImagePath(String imagePath) {
        this.imagePath = imagePath;
    }

    public String getAssignedHospital() {
        return assignedHospital;
    }

    public void setAssignedHospital(String assignedHospital) {
        this.assignedHospital = assignedHospital;
    }

    public double getDistance() {
        return distance;
    }

    public void setDistance(double distance) {
        this.distance = distance;
    }

    public String getTrafficLevel() {
        return trafficLevel;
    }

    public void setTrafficLevel(String trafficLevel) {
        this.trafficLevel = trafficLevel;
    }
}

