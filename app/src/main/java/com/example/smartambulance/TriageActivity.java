package com.example.smartambulance;

import android.content.Intent;
import android.graphics.Color;
import android.graphics.drawable.GradientDrawable;
import android.os.Bundle;
import android.view.View;
import android.view.ViewGroup;
import android.widget.Button;
import android.widget.LinearLayout;
import android.widget.TextView;
import android.widget.Toast;

import androidx.appcompat.app.AppCompatActivity;

import com.google.android.material.card.MaterialCardView;

import java.util.List;

public class TriageActivity extends AppCompatActivity implements EmergencyRepository.RepositoryListener {

    private Button triageLogoutBtn, btnAcceptTriage, btnDeclineTriage;
    private LinearLayout casesContainer;
    private TextView triagePatientName, triageTriageBadge, triageCondition, triageNeeds;
    private TextView triageConditionLabel, triageNeedsLabel;
    private View triageDivider;
    
    private LinearLayout currentStatusLayout, responseButtonsLayout, admitButtonLayout;
    private Button btnAdmitPatient;
    private TextView currentStatusIcon, currentStatusText;
    private android.widget.ImageView themeToggleBtn;
    private MaterialCardView triageDetailCard;

    // New Views
    private android.widget.ImageView triagePatientPhoto;
    private MaterialCardView cardTriagePatientPhoto;
    private LinearLayout layoutTriageRouting;
    private TextView triageAssignedHospital, triageTravelDetails;

    private String selectedCaseId = "";

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_triage);

        // Bind views
        triageLogoutBtn = findViewById(R.id.triageLogoutBtn);
        btnAcceptTriage = findViewById(R.id.btnAcceptTriage);
        btnDeclineTriage = findViewById(R.id.btnDeclineTriage);
        casesContainer = findViewById(R.id.casesContainer);
        
        triagePatientName = findViewById(R.id.triagePatientName);
        triageTriageBadge = findViewById(R.id.triageTriageBadge);
        triageCondition = findViewById(R.id.triageCondition);
        triageNeeds = findViewById(R.id.triageNeeds);
        
        triageConditionLabel = findViewById(R.id.triageConditionLabel);
        triageNeedsLabel = findViewById(R.id.triageNeedsLabel);
        triageDivider = findViewById(R.id.triageDivider);
        
        currentStatusLayout = findViewById(R.id.currentStatusLayout);
        responseButtonsLayout = findViewById(R.id.responseButtonsLayout);
        admitButtonLayout = findViewById(R.id.admitButtonLayout);
        btnAdmitPatient = findViewById(R.id.btnAdmitPatient);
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

        currentStatusIcon = findViewById(R.id.currentStatusIcon);
        currentStatusText = findViewById(R.id.currentStatusText);
        triageDetailCard = findViewById(R.id.triageDetailCard);

        // Bind new views
        triagePatientPhoto = findViewById(R.id.triagePatientPhoto);
        cardTriagePatientPhoto = findViewById(R.id.cardTriagePatientPhoto);
        layoutTriageRouting = findViewById(R.id.layoutTriageRouting);
        triageAssignedHospital = findViewById(R.id.triageAssignedHospital);
        triageTravelDetails = findViewById(R.id.triageTravelDetails);

        // Initialize repository
        EmergencyRepository.init(getApplicationContext());

        // Setup logout
        triageLogoutBtn.setOnClickListener(v -> {
            Intent intent = new Intent(TriageActivity.this, LoginActivity.class);
            startActivity(intent);
            finish();
        });

        // Set decision button click actions (HCI: high contrast, fast responses)
        btnAcceptTriage.setOnClickListener(v -> {
            if (!selectedCaseId.isEmpty()) {
                EmergencyRepository.updateCaseStatus(this, selectedCaseId, "PREPARED");
                Toast.makeText(this, "Response Transmitted: Hospital PREPARED & EQUIPPED!", Toast.LENGTH_SHORT).show();
            }
        });

        btnDeclineTriage.setOnClickListener(v -> {
            if (!selectedCaseId.isEmpty()) {
                EmergencyRepository.updateCaseStatus(this, selectedCaseId, "NOT_PREPARED");
                Toast.makeText(this, "Response Transmitted: Ambulance DIVERTED!", Toast.LENGTH_SHORT).show();
            }
        });

        btnAdmitPatient.setOnClickListener(v -> {
            if (!selectedCaseId.isEmpty()) {
                EmergencyRepository.updateCaseStatus(this, selectedCaseId, "COMPLETED");
                Toast.makeText(this, "Patient Admitted & Case Completed!", Toast.LENGTH_SHORT).show();
            }
        });

        // Register repository listener
        EmergencyRepository.registerListener(this);

        // Initial populate
        populateCasesList();
    }

    @Override
    protected void onResume() {
        super.onResume();
        populateCasesList();
    }

    @Override
    protected void onDestroy() {
        super.onDestroy();
        EmergencyRepository.unregisterListener(this);
    }

    @Override
    public void onDataChanged() {
        runOnUiThread(this::populateCasesList);
    }

    private void populateCasesList() {
        casesContainer.removeAllViews();
        List<EmergencyCase> cases = EmergencyRepository.getCases(this);

        if (cases.isEmpty()) {
            TextView emptyText = new TextView(this);
            emptyText.setText("No inbound cases reported");
            emptyText.setPadding(20, 20, 20, 20);
            emptyText.setTextColor(Color.GRAY);
            casesContainer.addView(emptyText);
            
            // Clear details
            showEmptyDetails();
            return;
        }

        // If nothing is selected, pre-select the first item
        if (selectedCaseId.isEmpty() || EmergencyRepository.getCaseById(this, selectedCaseId) == null) {
            selectedCaseId = cases.get(0).getId();
        }

        for (EmergencyCase c : cases) {
            boolean isSelected = c.getId().equals(selectedCaseId);
            
            // Create a MaterialCardView programmatically (HCI: tactile cards, easy to select)
            MaterialCardView card = new MaterialCardView(this);
            card.setRadius(24f); // Rounded corners
            card.setCardElevation(isSelected ? 6f : 2f);
            card.setStrokeColor(isSelected ? androidx.core.content.ContextCompat.getColor(this, R.color.colorHighlightStroke) : androidx.core.content.ContextCompat.getColor(this, R.color.colorUnselectedStroke));
            card.setStrokeWidth(isSelected ? 6 : 2);
            card.setCardBackgroundColor(isSelected ? androidx.core.content.ContextCompat.getColor(this, R.color.colorHighlightBg) : androidx.core.content.ContextCompat.getColor(this, R.color.colorNavyMid));
            
            LinearLayout.LayoutParams params = new LinearLayout.LayoutParams(
                    ViewGroup.LayoutParams.MATCH_PARENT,
                    ViewGroup.LayoutParams.WRAP_CONTENT
            );
            params.setMargins(0, 0, 0, 20);
            card.setLayoutParams(params);
            
            // Inner layout
            LinearLayout layout = new LinearLayout(this);
            layout.setOrientation(LinearLayout.VERTICAL);
            layout.setPadding(32, 24, 32, 24);
            
            // Header Row: Patient Name & Triage Indicator dot
            LinearLayout header = new LinearLayout(this);
            header.setOrientation(LinearLayout.HORIZONTAL);
            header.setGravity(android.view.Gravity.CENTER_VERTICAL);
            
            TextView nameText = new TextView(this);
            nameText.setText(c.getPatientName().isEmpty() ? "Unknown Patient" : c.getPatientName());
            nameText.setTextSize(18);
            nameText.setTypeface(null, android.graphics.Typeface.BOLD);
            nameText.setTextColor(androidx.core.content.ContextCompat.getColor(this, R.color.colorDarkText));
            
            LinearLayout.LayoutParams nameParams = new LinearLayout.LayoutParams(
                    0, ViewGroup.LayoutParams.WRAP_CONTENT, 1.0f
            );
            nameText.setLayoutParams(nameParams);
            header.addView(nameText);
            
            // Triage Dot
            View triageDot = new View(this);
            int size = (int) (16 * getResources().getDisplayMetrics().density);
            LinearLayout.LayoutParams dotParams = new LinearLayout.LayoutParams(size, size);
            triageDot.setLayoutParams(dotParams);
            triageDot.setBackground(createDotDrawable(c.getTriageLevel()));
            header.addView(triageDot);
            
            layout.addView(header);
            
            // Subtitle status row
            TextView statusText = new TextView(this);
            statusText.setTextSize(14);
            statusText.setPadding(0, 8, 0, 0);
            
            String status = c.getStatus();
            if ("PENDING".equals(status)) {
                statusText.setText("⏳ Awaiting response decision");
                statusText.setTextColor(androidx.core.content.ContextCompat.getColor(this, R.color.colorTextMuted));
            } else if ("PREPARED".equals(status)) {
                statusText.setText("🟢 EQUIPPED & READY");
                statusText.setTextColor(androidx.core.content.ContextCompat.getColor(this, R.color.colorGreen));
            } else if ("NOT_PREPARED".equals(status)) {
                statusText.setText("🔴 DIVERTED (NOT EQUIPPED)");
                statusText.setTextColor(androidx.core.content.ContextCompat.getColor(this, R.color.colorRedDark));
            } else if ("COMPLETED".equals(status)) {
                statusText.setText("✅ ADMITTED & COMPLETED");
                statusText.setTextColor(androidx.core.content.ContextCompat.getColor(this, R.color.colorGreen));
            }
            
            layout.addView(statusText);
            
            // Add click listener
            card.setOnClickListener(v -> {
                selectedCaseId = c.getId();
                populateCasesList(); // Redraw selection outline
            });
            
            card.addView(layout);
            casesContainer.addView(card);
            
            // If this is the selected case, populate the detail panel
            if (isSelected) {
                showCaseDetails(c);
            }
        }
    }

    private void showCaseDetails(EmergencyCase c) {
        // Labels visibility
        triageConditionLabel.setVisibility(View.VISIBLE);
        triageNeedsLabel.setVisibility(View.VISIBLE);
        triageDivider.setVisibility(View.VISIBLE);
        currentStatusLayout.setVisibility(View.VISIBLE);
        responseButtonsLayout.setVisibility(View.VISIBLE);

        triagePatientName.setText(c.getPatientName().isEmpty() ? "Unknown Patient" : c.getPatientName());
        
        // Setup Triage level badge
        triageTriageBadge.setVisibility(View.VISIBLE);
        triageTriageBadge.setText(c.getTriageLevel());
        styleTriageBadge(triageTriageBadge, c.getTriageLevel());

        triageCondition.setText(c.getCondition());
        triageNeeds.setText(c.getHospitalNeeds().isEmpty() ? "None specified" : c.getHospitalNeeds());

        // Display patient photo
        if (c.getImagePath() != null) {
            android.graphics.Bitmap bitmap = android.graphics.BitmapFactory.decodeFile(c.getImagePath());
            if (bitmap != null) {
                triagePatientPhoto.setImageBitmap(bitmap);
                cardTriagePatientPhoto.setVisibility(View.VISIBLE);
            } else {
                cardTriagePatientPhoto.setVisibility(View.GONE);
            }
        } else {
            cardTriagePatientPhoto.setVisibility(View.GONE);
        }

        // Display routing details
        triageAssignedHospital.setText("Destination: " + c.getAssignedHospital());
        triageTravelDetails.setText(String.format(java.util.Locale.US, "Distance: %.1f km | Traffic: %s", c.getDistance(), c.getTrafficLevel()));
        layoutTriageRouting.setVisibility(View.VISIBLE);

        // Update border indicator card based on triage priority
        if ("CRITICAL".equals(c.getTriageLevel())) {
            triageDetailCard.setStrokeColor(androidx.core.content.ContextCompat.getColor(this, R.color.colorRed));
            triageDetailCard.setStrokeWidth(4);
        } else if ("URGENT".equals(c.getTriageLevel())) {
            triageDetailCard.setStrokeColor(androidx.core.content.ContextCompat.getColor(this, R.color.colorAmber));
            triageDetailCard.setStrokeWidth(4);
        } else {
            triageDetailCard.setStrokeColor(androidx.core.content.ContextCompat.getColor(this, R.color.colorGreen));
            triageDetailCard.setStrokeWidth(4);
        }

        // Decision status
        String status = c.getStatus();
        if ("PENDING".equals(status)) {
            currentStatusIcon.setText("⏳");
            currentStatusText.setText("Status: Awaiting review response");
            currentStatusText.setTextColor(androidx.core.content.ContextCompat.getColor(this, R.color.colorTextMuted));
            responseButtonsLayout.setVisibility(View.VISIBLE);
            admitButtonLayout.setVisibility(View.GONE);
        } else {
            responseButtonsLayout.setVisibility(View.GONE);
            if ("PREPARED".equals(status)) {
                currentStatusIcon.setText("🟢");
                currentStatusText.setText("Status: Hospital Ready & Equipped");
                currentStatusText.setTextColor(androidx.core.content.ContextCompat.getColor(this, R.color.colorGreen));
                admitButtonLayout.setVisibility(View.VISIBLE);
            } else if ("NOT_PREPARED".equals(status)) {
                currentStatusIcon.setText("🔴");
                currentStatusText.setText("Status: DIVERTED - Not Equipped");
                currentStatusText.setTextColor(androidx.core.content.ContextCompat.getColor(this, R.color.colorRedDark));
            } else if ("COMPLETED".equals(status)) {
                currentStatusIcon.setText("✅");
                currentStatusText.setText("Status: Patient Admitted & Completed");
                currentStatusText.setTextColor(androidx.core.content.ContextCompat.getColor(this, R.color.colorGreen));
                admitButtonLayout.setVisibility(View.GONE);
            }
        }
    }

    private void showEmptyDetails() {
        triagePatientName.setText("Select a case from the left list");
        triageTriageBadge.setVisibility(View.GONE);
        triageCondition.setText("No case currently loaded.");
        triageNeeds.setText("");
        
        triageConditionLabel.setVisibility(View.GONE);
        triageNeedsLabel.setVisibility(View.GONE);
        triageDivider.setVisibility(View.GONE);
        currentStatusLayout.setVisibility(View.GONE);
        responseButtonsLayout.setVisibility(View.GONE);
        admitButtonLayout.setVisibility(View.GONE);
        
        cardTriagePatientPhoto.setVisibility(View.GONE);
        layoutTriageRouting.setVisibility(View.GONE);

        triageDetailCard.setStrokeColor(androidx.core.content.ContextCompat.getColor(this, R.color.colorUnselectedStroke));
        triageDetailCard.setStrokeWidth(2);
    }

    private void styleTriageBadge(TextView textView, String level) {
        GradientDrawable badge = new GradientDrawable();
        badge.setCornerRadius(16);
        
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

    private GradientDrawable createDotDrawable(String level) {
        GradientDrawable dot = new GradientDrawable();
        dot.setShape(GradientDrawable.OVAL);
        
        if ("CRITICAL".equals(level)) {
            dot.setColor(androidx.core.content.ContextCompat.getColor(this, R.color.colorRedDark));
        } else if ("URGENT".equals(level)) {
            dot.setColor(androidx.core.content.ContextCompat.getColor(this, R.color.colorAmber));
        } else {
            dot.setColor(androidx.core.content.ContextCompat.getColor(this, R.color.colorGreen));
        }
        return dot;
    }
}