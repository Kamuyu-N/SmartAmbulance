package com.example.smartambulance;

public class EmergencyCase {
    private String id;
    private String patientName;
    private String triageLevel;
    private String condition;
    private String hospitalNeeds;
    private String status; // "PENDING", "PREPARED", "NOT_PREPARED"
    private long timestamp;

    public EmergencyCase(String id, String patientName, String triageLevel, String condition, String hospitalNeeds, String status, long timestamp) {
        this.id = id;
        this.patientName = patientName;
        this.triageLevel = triageLevel;
        this.condition = condition;
        this.hospitalNeeds = hospitalNeeds;
        this.status = status;
        this.timestamp = timestamp;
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
}
