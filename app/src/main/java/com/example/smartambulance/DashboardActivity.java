package com.example.smartambulance;

import android.content.Intent;
import android.graphics.Color;
import android.graphics.drawable.GradientDrawable;
import android.os.Bundle;
import android.view.View;
import android.widget.Button;
import android.widget.TextView;
import android.widget.Toast;

import androidx.appcompat.app.AppCompatActivity;
import com.google.android.material.card.MaterialCardView;

public class DashboardActivity extends AppCompatActivity implements EmergencyRepository.RepositoryListener {

    private Button registerPatientBtn, voiceEmergencyBtn, logoutBtn;
    private TextView statusText, activePatient, activeTriageLevel, activeDescription, activeNeeds;
    private TextView hospitalResponseIcon, hospitalResponseText;
    private MaterialCardView activeCaseCard;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_dashboard);

        // Initialize UI Elements
        registerPatientBtn = findViewById(R.id.registerPatientBtn);
        voiceEmergencyBtn = findViewById(R.id.voiceEmergencyBtn);
        logoutBtn = findViewById(R.id.logoutBtn);
        statusText = findViewById(R.id.statusText);
        activePatient = findViewById(R.id.activePatient);
        activeTriageLevel = findViewById(R.id.activeTriageLevel);
        activeDescription = findViewById(R.id.activeDescription);
        activeNeeds = findViewById(R.id.activeNeeds);
        hospitalResponseIcon = findViewById(R.id.hospitalResponseIcon);
        hospitalResponseText = findViewById(R.id.hospitalResponseText);
        activeCaseCard = findViewById(R.id.activeCaseCard);

        // 1. Navigation setup
        registerPatientBtn.setOnClickListener(view -> {
            Intent intent = new Intent(DashboardActivity.this, RegisterActivity.class);
            startActivity(intent);
        });

        voiceEmergencyBtn.setOnClickListener(view -> {
            Intent intent = new Intent(DashboardActivity.this, VoiceInputActivity.class);
            startActivity(intent);
        });

        logoutBtn.setOnClickListener(view -> {
            Intent intent = new Intent(DashboardActivity.this, LoginActivity.class);
            startActivity(intent);
            finish();
        });

        // 2. Register repository listener
        EmergencyRepository.registerListener(this);

        // 3. Load initial data
        updateDashboardUI();
    }

    @Override
    protected void onResume() {
        super.onResume();
        updateDashboardUI();
    }

    @Override
    protected void onDestroy() {
        super.onDestroy();
        // Prevent memory leak
        EmergencyRepository.unregisterListener(this);
    }

    @Override
    public void onDataChanged() {
        // Run on UI thread
        runOnUiThread(this::updateDashboardUI);
    }

    private void updateDashboardUI() {
        EmergencyCase activeCase = EmergencyRepository.getLatestCase(this);

        if (activeCase == null) {
            // Default empty state
            activePatient.setText("No Active Patient");
            activeTriageLevel.setVisibility(View.GONE);
            activeDescription.setText("No patient data transmitted yet. Use voice dispatch or register manually.");
            activeNeeds.setText("N/A");
            hospitalResponseIcon.setText("⏳");
            hospitalResponseText.setText("Awaiting dispatch transmission...");
            hospitalResponseText.setTextColor(Color.parseColor("#777777"));
            statusText.setText("🟢 Available");
            statusText.setTextColor(Color.parseColor("#2E7D32"));
            
            activeCaseCard.setStrokeColor(Color.parseColor("#CCCCCC"));
        } else {
            // Populate data
            activePatient.setText(activeCase.getPatientName().isEmpty() ? "Unknown Patient" : activeCase.getPatientName());
            
            // Show & Style Triage level badge
            activeTriageLevel.setVisibility(View.VISIBLE);
            activeTriageLevel.setText(activeCase.getTriageLevel());
            styleTriageBadge(activeTriageLevel, activeCase.getTriageLevel());

            activeDescription.setText(activeCase.getCondition());
            activeNeeds.setText(activeCase.getHospitalNeeds().isEmpty() ? "None specified" : activeCase.getHospitalNeeds());

            // Status indicator
            statusText.setText("🔴 En Route to Hospital");
            statusText.setTextColor(Color.parseColor("#D32F2F"));

            // Triage Hospital Response Status (HCI Feedback Loop)
            String status = activeCase.getStatus();
            if ("PENDING".equals(status)) {
                hospitalResponseIcon.setText("⏳");
                hospitalResponseText.setText("Sent. Hospital review in progress...");
                hospitalResponseText.setTextColor(Color.parseColor("#757575"));
                activeCaseCard.setStrokeColor(Color.parseColor("#FFD54F")); // Amber warning color
            } else if ("PREPARED".equals(status)) {
                hospitalResponseIcon.setText("🟢");
                hospitalResponseText.setText("YES - Hospital is prepared & equipped!");
                hospitalResponseText.setTextColor(Color.parseColor("#2E7D32")); // Green success
                activeCaseCard.setStrokeColor(Color.parseColor("#4CAF50")); // Green border
            } else if ("NOT_PREPARED".equals(status)) {
                hospitalResponseIcon.setText("🔴");
                hospitalResponseText.setText("DIVERT! Hospital NOT equipped for this case!");
                hospitalResponseText.setTextColor(Color.parseColor("#C62828")); // Red danger
                activeCaseCard.setStrokeColor(Color.parseColor("#E53935")); // Red border
            }
        }
    }

    private void styleTriageBadge(TextView textView, String level) {
        GradientDrawable badge = new GradientDrawable();
        badge.setCornerRadius(16); // Round corners
        
        if ("CRITICAL".equals(level)) {
            badge.setColor(Color.parseColor("#B71C1C"));
            textView.setTextColor(Color.WHITE);
        } else if ("URGENT".equals(level)) {
            badge.setColor(Color.parseColor("#FBC02D"));
            textView.setTextColor(Color.BLACK);
        } else {
            badge.setColor(Color.parseColor("#2E7D32"));
            textView.setTextColor(Color.WHITE);
        }
        textView.setBackground(badge);
    }
}