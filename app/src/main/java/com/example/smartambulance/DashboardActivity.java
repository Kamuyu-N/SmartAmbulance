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
    private Button btnCompleteMission, btnUpdateCase;
    private TextView statusText, activePatient, activeTriageLevel, activeDescription, activeNeeds;
    private TextView hospitalResponseIcon, hospitalResponseText;
    private MaterialCardView activeCaseCard;
    
    // New Views
    private android.widget.ImageView activePatientPhoto, themeToggleBtn;
    private MaterialCardView cardActivePatientPhoto;
    private TextView activeAssignedHospital, activeTravelDetails;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_dashboard);

        // Initialize UI Elements
        registerPatientBtn = findViewById(R.id.registerPatientBtn);
        voiceEmergencyBtn = findViewById(R.id.voiceEmergencyBtn);
        logoutBtn = findViewById(R.id.logoutBtn);
        btnCompleteMission = findViewById(R.id.btnCompleteMission);
        btnUpdateCase = findViewById(R.id.btnUpdateCase);
        statusText = findViewById(R.id.statusText);
        activePatient = findViewById(R.id.activePatient);
        activeTriageLevel = findViewById(R.id.activeTriageLevel);
        activeDescription = findViewById(R.id.activeDescription);
        activeNeeds = findViewById(R.id.activeNeeds);
        hospitalResponseIcon = findViewById(R.id.hospitalResponseIcon);
        hospitalResponseText = findViewById(R.id.hospitalResponseText);
        activeCaseCard = findViewById(R.id.activeCaseCard);
        
        // Bind new views
        activePatientPhoto = findViewById(R.id.activePatientPhoto);
        cardActivePatientPhoto = findViewById(R.id.cardActivePatientPhoto);
        activeAssignedHospital = findViewById(R.id.activeAssignedHospital);
        activeTravelDetails = findViewById(R.id.activeTravelDetails);
        themeToggleBtn = findViewById(R.id.themeToggleBtn);

        // Theme Toggle
        themeToggleBtn.setOnClickListener(v -> {
            int currentMode = androidx.appcompat.app.AppCompatDelegate.getDefaultNightMode();
            if (currentMode == androidx.appcompat.app.AppCompatDelegate.MODE_NIGHT_YES) {
                androidx.appcompat.app.AppCompatDelegate.setDefaultNightMode(androidx.appcompat.app.AppCompatDelegate.MODE_NIGHT_NO);
            } else {
                androidx.appcompat.app.AppCompatDelegate.setDefaultNightMode(androidx.appcompat.app.AppCompatDelegate.MODE_NIGHT_YES);
            }
        });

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

        // 2. Complete Mission setup
        btnCompleteMission.setOnClickListener(v -> {
            EmergencyCase activeCase = EmergencyRepository.getLatestCase(this);
            if (activeCase != null) {
                EmergencyRepository.updateCaseStatus(this, activeCase.getId(), "COMPLETED");
                Toast.makeText(this, "Mission Completed! Ambulance is now Available.", Toast.LENGTH_LONG).show();
            }
        });

        btnUpdateCase.setOnClickListener(v -> {
            EmergencyCase activeCase = EmergencyRepository.getLatestCase(this);
            if (activeCase != null) {
                showUpdateDialog(activeCase);
            }
        });

        // 3. Register repository listener
        EmergencyRepository.registerListener(this);

        // 4. Load initial data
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
            hospitalResponseText.setTextColor(androidx.core.content.ContextCompat.getColor(this, R.color.colorTextMuted));
            statusText.setText("🟢 Available");
            statusText.setTextColor(androidx.core.content.ContextCompat.getColor(this, R.color.colorGreen));
            
            activeCaseCard.setStrokeColor(androidx.core.content.ContextCompat.getColor(this, R.color.colorNavyBorder));

            cardActivePatientPhoto.setVisibility(View.GONE);
            activeAssignedHospital.setText("Not Assigned");
            activeTravelDetails.setText("Distance: -- | Traffic: --");
            btnCompleteMission.setVisibility(View.GONE);
            btnUpdateCase.setVisibility(View.GONE);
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
            statusText.setTextColor(androidx.core.content.ContextCompat.getColor(this, R.color.colorRedDark));

            // Load and display patient photo
            if (activeCase.getImagePath() != null) {
                android.graphics.Bitmap bitmap = android.graphics.BitmapFactory.decodeFile(activeCase.getImagePath());
                if (bitmap != null) {
                    activePatientPhoto.setImageBitmap(bitmap);
                    cardActivePatientPhoto.setVisibility(View.VISIBLE);
                } else {
                    cardActivePatientPhoto.setVisibility(View.GONE);
                }
            } else {
                cardActivePatientPhoto.setVisibility(View.GONE);
            }

            // Display routing details
            activeAssignedHospital.setText(activeCase.getAssignedHospital());
            activeTravelDetails.setText(String.format(java.util.Locale.US, "Distance: %.1f km | Traffic: %s", activeCase.getDistance(), activeCase.getTrafficLevel()));

            // Triage Hospital Response Status (HCI Feedback Loop)
            String status = activeCase.getStatus();
            if ("PENDING".equals(status)) {
                hospitalResponseIcon.setText("⏳");
                hospitalResponseText.setText("Sent. Hospital review in progress...");
                hospitalResponseText.setTextColor(androidx.core.content.ContextCompat.getColor(this, R.color.colorTextMuted));
                activeCaseCard.setStrokeColor(androidx.core.content.ContextCompat.getColor(this, R.color.colorAmber)); // Amber warning color
                btnCompleteMission.setVisibility(View.GONE);
            } else if ("PREPARED".equals(status)) {
                hospitalResponseIcon.setText("🟢");
                hospitalResponseText.setText("YES - Hospital is prepared & equipped!");
                hospitalResponseText.setTextColor(androidx.core.content.ContextCompat.getColor(this, R.color.colorGreen)); // Green success
                activeCaseCard.setStrokeColor(androidx.core.content.ContextCompat.getColor(this, R.color.colorGreen)); // Green border
                btnCompleteMission.setVisibility(View.VISIBLE);
            } else if ("NOT_PREPARED".equals(status)) {
                hospitalResponseIcon.setText("🔴");
                hospitalResponseText.setText("DIVERT! Hospital NOT equipped for this case!");
                hospitalResponseText.setTextColor(androidx.core.content.ContextCompat.getColor(this, R.color.colorRedDark)); // Red danger
                activeCaseCard.setStrokeColor(androidx.core.content.ContextCompat.getColor(this, R.color.colorRed)); // Red border
                btnCompleteMission.setVisibility(View.VISIBLE);
            } else {
                btnCompleteMission.setVisibility(View.GONE);
            }
            
            // Allow updates if the case is active (Pending, Prepared, or Not Prepared)
            if (!"COMPLETED".equals(status)) {
                btnUpdateCase.setVisibility(View.VISIBLE);
            } else {
                btnUpdateCase.setVisibility(View.GONE);
            }
        }
    }

    private void showUpdateDialog(EmergencyCase activeCase) {
        android.app.AlertDialog.Builder builder = new android.app.AlertDialog.Builder(this);
        builder.setTitle("Update Patient Status");

        android.widget.LinearLayout layout = new android.widget.LinearLayout(this);
        layout.setOrientation(android.widget.LinearLayout.VERTICAL);
        layout.setPadding(50, 40, 50, 10);

        // Triage Level Spinner
        TextView triageLabel = new TextView(this);
        triageLabel.setText("Severity / Triage Level:");
        triageLabel.setPadding(0, 0, 0, 10);
        layout.addView(triageLabel);

        android.widget.Spinner triageSpinner = new android.widget.Spinner(this);
        String[] levels = new String[]{"CRITICAL", "URGENT", "STABLE"};
        android.widget.ArrayAdapter<String> adapter = new android.widget.ArrayAdapter<>(this, android.R.layout.simple_spinner_dropdown_item, levels);
        triageSpinner.setAdapter(adapter);
        
        int currentSelection = 0;
        if ("URGENT".equals(activeCase.getTriageLevel())) currentSelection = 1;
        else if ("STABLE".equals(activeCase.getTriageLevel())) currentSelection = 2;
        triageSpinner.setSelection(currentSelection);
        layout.addView(triageSpinner);

        // Condition Details
        TextView conditionLabel = new TextView(this);
        conditionLabel.setText("Patient Condition & Updates:");
        conditionLabel.setPadding(0, 40, 0, 10);
        layout.addView(conditionLabel);

        android.widget.EditText conditionInput = new android.widget.EditText(this);
        conditionInput.setText(activeCase.getCondition());
        conditionInput.setMinLines(3);
        layout.addView(conditionInput);

        builder.setView(layout);

        builder.setPositiveButton("Push Update", (dialog, which) -> {
            String newTriage = levels[triageSpinner.getSelectedItemPosition()];
            String newCondition = conditionInput.getText().toString();
            EmergencyRepository.updateCaseDetails(this, activeCase.getId(), newTriage, newCondition);
            Toast.makeText(this, "Update transmitted to Triage!", Toast.LENGTH_SHORT).show();
        });
        builder.setNegativeButton("Cancel", (dialog, which) -> dialog.cancel());

        builder.show();
    }

    private void styleTriageBadge(TextView textView, String level) {
        GradientDrawable badge = new GradientDrawable();
        badge.setCornerRadius(16); // Round corners
        
        if ("CRITICAL".equals(level)) {
            badge.setColor(androidx.core.content.ContextCompat.getColor(this, R.color.colorRedDark));
            textView.setTextColor(androidx.core.content.ContextCompat.getColor(this, R.color.white));
        } else if ("URGENT".equals(level)) {
            badge.setColor(androidx.core.content.ContextCompat.getColor(this, R.color.colorAmber));
            textView.setTextColor(androidx.core.content.ContextCompat.getColor(this, R.color.black));
        } else {
            badge.setColor(androidx.core.content.ContextCompat.getColor(this, R.color.colorGreen));
            textView.setTextColor(androidx.core.content.ContextCompat.getColor(this, R.color.white));
        }
        textView.setBackground(badge);
    }
}