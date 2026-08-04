package com.example.smartambulance;

import android.content.Context;
import android.content.SharedPreferences;
import org.json.JSONArray;
import org.json.JSONObject;
import java.util.ArrayList;
import java.util.List;

public class EmergencyRepository {
    private static final String PREF_NAME = "SmartAmbulancePrefs";
    private static final String KEY_CASES = "emergency_cases";
    
    private static List<EmergencyCase> casesList = new ArrayList<>();
    private static final List<RepositoryListener> listeners = new ArrayList<>();

    public interface RepositoryListener {
        void onDataChanged();
    }

    public static void registerListener(RepositoryListener listener) {
        if (!listeners.contains(listener)) {
            listeners.add(listener);
        }
    }

    public static void unregisterListener(RepositoryListener listener) {
        listeners.remove(listener);
    }

    private static void notifyListeners() {
        for (RepositoryListener listener : listeners) {
            listener.onDataChanged();
        }
    }

    public static void init(Context context) {
        if (casesList.isEmpty()) {
            loadFromPrefs(context);
        }
    }

    public static synchronized List<EmergencyCase> getCases(Context context) {
        init(context);
        return new ArrayList<>(casesList);
    }

    public static synchronized void addCase(Context context, EmergencyCase newCase) {
        init(context);
        casesList.add(0, newCase); // Add at the beginning (latest first)
        saveToPrefs(context);
        notifyListeners();
    }

    public static synchronized void updateCaseStatus(Context context, String id, String status) {
        init(context);
        for (EmergencyCase c : casesList) {
            if (c.getId().equals(id)) {
                c.setStatus(status);
                break;
            }
        }
        saveToPrefs(context);
        notifyListeners();
    }

    public static synchronized void updateCaseDetails(Context context, String id, String newTriageLevel, String newCondition) {
        init(context);
        for (EmergencyCase c : casesList) {
            if (c.getId().equals(id)) {
                c.setTriageLevel(newTriageLevel);
                c.setCondition(newCondition);
                break;
            }
        }
        saveToPrefs(context);
        notifyListeners();
    }

    public static synchronized EmergencyCase getLatestCase(Context context) {
        init(context);
        for (EmergencyCase c : casesList) {
            if (!"COMPLETED".equals(c.getStatus())) {
                return c;
            }
        }
        return null;
    }

    public static synchronized EmergencyCase getCaseById(Context context, String id) {
        init(context);
        for (EmergencyCase c : casesList) {
            if (c.getId().equals(id)) {
                return c;
            }
        }
        return null;
    }

    private static void saveToPrefs(Context context) {
        SharedPreferences prefs = context.getSharedPreferences(PREF_NAME, Context.MODE_PRIVATE);
        SharedPreferences.Editor editor = prefs.edit();
        
        try {
            JSONArray jsonArray = new JSONArray();
            for (EmergencyCase c : casesList) {
                JSONObject obj = new JSONObject();
                obj.put("id", c.getId());
                obj.put("patientName", c.getPatientName());
                obj.put("triageLevel", c.getTriageLevel());
                obj.put("condition", c.getCondition());
                obj.put("hospitalNeeds", c.getHospitalNeeds());
                obj.put("status", c.getStatus());
                obj.put("timestamp", c.getTimestamp());
                obj.put("imagePath", c.getImagePath());
                obj.put("assignedHospital", c.getAssignedHospital());
                obj.put("distance", c.getDistance());
                obj.put("trafficLevel", c.getTrafficLevel());
                jsonArray.put(obj);
            }
            editor.putString(KEY_CASES, jsonArray.toString());
            editor.apply();
        } catch (Exception e) {
            e.printStackTrace();
        }
    }

    private static void loadFromPrefs(Context context) {
        SharedPreferences prefs = context.getSharedPreferences(PREF_NAME, Context.MODE_PRIVATE);
        String json = prefs.getString(KEY_CASES, null);
        casesList = new ArrayList<>();
        
        if (json != null) {
            try {
                JSONArray jsonArray = new JSONArray(json);
                for (int i = 0; i < jsonArray.length(); i++) {
                    JSONObject obj = jsonArray.getJSONObject(i);
                    EmergencyCase c = new EmergencyCase(
                        obj.getString("id"),
                        obj.getString("patientName"),
                        obj.getString("triageLevel"),
                        obj.getString("condition"),
                        obj.getString("hospitalNeeds"),
                        obj.getString("status"),
                        obj.getLong("timestamp"),
                        obj.isNull("imagePath") ? null : obj.optString("imagePath", null),
                        obj.optString("assignedHospital", "Not Assigned"),
                        obj.optDouble("distance", 0.0),
                        obj.optString("trafficLevel", "Low")
                    );
                    casesList.add(c);
                }
            } catch (Exception e) {
                e.printStackTrace();
            }
        }
        
        // Add sample items if list is empty for presentation
        if (casesList.isEmpty()) {
            addSampleCases();
            saveToPrefs(context);
        }
    }

    private static void addSampleCases() {
        casesList.add(new EmergencyCase(
                "case_1",
                "John Doe",
                "CRITICAL",
                "Suspected myocardial infarction (heart attack). Patient is experiencing crushing chest pain radiating to left arm. SpO2 is 88%, pulse is 110 bpm.",
                "Cardiology team, oxygen, ECG machine setup in trauma bay 1",
                "PENDING",
                System.currentTimeMillis() - 600000, // 10 mins ago
                null,
                "Kenyatta National Hospital",
                1.8,
                "Low"
        ));

        casesList.add(new EmergencyCase(
                "case_2",
                "Jane Smith",
                "URGENT",
                "Open fracture of the left tibia due to motorcycle accident. Active bleeding controlled with pressure dressing. Pain is severe.",
                "Orthopedic surgeon consult, sterile dressing, pain management",
                "PREPARED",
                System.currentTimeMillis() - 1200000, // 20 mins ago
                null,
                "Nairobi Hospital",
                2.4,
                "Moderate"
        ));
    }
}
