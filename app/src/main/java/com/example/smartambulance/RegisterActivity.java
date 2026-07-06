package com.example.smartambulance;

import android.content.Intent;
import android.os.Bundle;
import android.speech.RecognizerIntent;
import android.widget.Button;
import android.widget.EditText;
import android.widget.ImageView;
import android.widget.Toast;

import androidx.activity.EdgeToEdge;
import androidx.annotation.Nullable;
import androidx.appcompat.app.AppCompatActivity;
import androidx.core.graphics.Insets;
import androidx.core.view.ViewCompat;
import androidx.core.view.WindowInsetsCompat;

import com.google.android.material.textfield.TextInputLayout;

import java.util.ArrayList;
import java.util.UUID;

public class RegisterActivity extends AppCompatActivity {

    private static final int REQ_CODE_SPEECH_NAME = 301;
    private static final int REQ_CODE_SPEECH_CONDITION = 302;
    private static final int REQ_CODE_SPEECH_NEEDS = 303;

    private ImageView imagePatientPhoto;
    private EditText inputName, inputCondition, inputHospitalNeeds;
    private TextInputLayout layoutName, layoutCondition, layoutHospitalNeeds;
    private Button btnStatusCritical, btnStatusUrgent, btnStatusStable, btnSubmit;

    private String selectedStatus = "";

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        EdgeToEdge.enable(this);
        setContentView(R.layout.activity_register);

        // Handle Window Insets (Edge-to-Edge)
        ViewCompat.setOnApplyWindowInsetsListener(findViewById(R.id.main), (v, insets) -> {
            Insets systemBars = insets.getInsets(WindowInsetsCompat.Type.systemBars());
            v.setPadding(systemBars.left, systemBars.top, systemBars.right, systemBars.bottom);
            return insets;
        });

        // Initialize UI Elements
        imagePatientPhoto = findViewById(R.id.image_patient_photo);
        inputName = findViewById(R.id.input_name);
        inputCondition = findViewById(R.id.input_condition);
        inputHospitalNeeds = findViewById(R.id.input_hospital_needs);

        layoutName = findViewById(R.id.layout_name);
        layoutCondition = findViewById(R.id.layout_condition);
        layoutHospitalNeeds = findViewById(R.id.layout_hospital_needs);

        btnStatusCritical = findViewById(R.id.btn_status_critical);
        btnStatusUrgent = findViewById(R.id.btn_status_urgent);
        btnStatusStable = findViewById(R.id.btn_status_stable);
        btnSubmit = findViewById(R.id.button_submit_registration);

        // Setup Triage Button Listeners
        btnStatusCritical.setOnClickListener(v -> selectStatus("CRITICAL", btnStatusCritical));
        btnStatusUrgent.setOnClickListener(v -> selectStatus("URGENT", btnStatusUrgent));
        btnStatusStable.setOnClickListener(v -> selectStatus("STABLE", btnStatusStable));

        // Setup end icon click listeners for voice input
        layoutName.setEndIconOnClickListener(v -> startVoiceRecognition(REQ_CODE_SPEECH_NAME, "Speak Patient Name"));
        layoutCondition.setEndIconOnClickListener(v -> startVoiceRecognition(REQ_CODE_SPEECH_CONDITION, "Speak Chief Complaint / Condition"));
        layoutHospitalNeeds.setEndIconOnClickListener(v -> startVoiceRecognition(REQ_CODE_SPEECH_NEEDS, "Speak Hospital Needs"));

        // Setup Camera click
        imagePatientPhoto.setOnClickListener(v -> {
            Toast.makeText(RegisterActivity.this, "Opening Camera...", Toast.LENGTH_SHORT).show();
        });

        // Setup Submit Button
        btnSubmit.setOnClickListener(v -> {
            String name = inputName.getText().toString().trim();
            String condition = inputCondition.getText().toString().trim();
            String needs = inputHospitalNeeds.getText().toString().trim();

            // Error Prevention: Ensure a status is selected
            if (selectedStatus.isEmpty()) {
                Toast.makeText(RegisterActivity.this, "Please select a Triage Status!", Toast.LENGTH_LONG).show();
                return;
            }

            // Error Prevention: Ensure a condition is entered
            if (condition.isEmpty()) {
                inputCondition.setError("Condition is required");
                inputCondition.requestFocus();
                return;
            }

            String displayName = name.isEmpty() ? "Unknown Patient" : name;
            String displayNeeds = needs.isEmpty() ? "None specified" : needs;

            // Generate Case ID
            String caseId = "case_" + UUID.randomUUID().toString().substring(0, 8);
            
            // Create Case
            EmergencyCase newCase = new EmergencyCase(
                    caseId,
                    displayName,
                    selectedStatus,
                    condition,
                    displayNeeds,
                    "PENDING",
                    System.currentTimeMillis()
            );

            // Save to Repository
            EmergencyRepository.addCase(this, newCase);

            Toast.makeText(RegisterActivity.this, "Manual dispatch sent successfully!", Toast.LENGTH_LONG).show();
            finish();
        });
    }

    private void selectStatus(String status, Button clickedButton) {
        selectedStatus = status;

        // Reset all buttons alpha to 0.4f
        btnStatusCritical.setAlpha(0.4f);
        btnStatusUrgent.setAlpha(0.4f);
        btnStatusStable.setAlpha(0.4f);

        // Make the clicked button fully visible
        clickedButton.setAlpha(1.0f);
    }

    private void startVoiceRecognition(int requestCode, String prompt) {
        Intent intent = new Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH);
        intent.putExtra(RecognizerIntent.EXTRA_LANGUAGE_MODEL, RecognizerIntent.LANGUAGE_MODEL_FREE_FORM);
        intent.putExtra(RecognizerIntent.EXTRA_PROMPT, prompt);
        try {
            startActivityForResult(intent, requestCode);
        } catch (Exception e) {
            Toast.makeText(this, "Voice input not supported on this device.", Toast.LENGTH_SHORT).show();
        }
    }

    @Override
    protected void onActivityResult(int requestCode, int resultCode, @Nullable Intent data) {
        super.onActivityResult(requestCode, resultCode, data);

        if (resultCode == RESULT_OK && data != null) {
            ArrayList<String> result = data.getStringArrayListExtra(RecognizerIntent.EXTRA_RESULTS);
            if (result != null && !result.isEmpty()) {
                String spokenText = result.get(0);
                
                if (requestCode == REQ_CODE_SPEECH_NAME) {
                    inputName.setText(spokenText);
                } else if (requestCode == REQ_CODE_SPEECH_CONDITION) {
                    inputCondition.setText(spokenText);
                    // Smart triage detection based on condition keywords
                    String lower = spokenText.toLowerCase();
                    if (lower.contains("critical") || lower.contains("heart") || lower.contains("unconscious")) {
                        selectStatus("CRITICAL", btnStatusCritical);
                    } else if (lower.contains("urgent") || lower.contains("fracture") || lower.contains("bleed")) {
                        selectStatus("URGENT", btnStatusUrgent);
                    } else {
                        selectStatus("STABLE", btnStatusStable);
                    }
                } else if (requestCode == REQ_CODE_SPEECH_NEEDS) {
                    inputHospitalNeeds.setText(spokenText);
                }
            }
        }
    }
}