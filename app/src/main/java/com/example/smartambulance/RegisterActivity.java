package com.example.smartambulance;

import android.os.Bundle;
import android.widget.Button;
import android.widget.EditText;
import android.widget.ImageView;
import android.widget.Toast;

import androidx.activity.EdgeToEdge;
import androidx.appcompat.app.AppCompatActivity;
import androidx.core.graphics.Insets;
import androidx.core.view.ViewCompat;
import androidx.core.view.WindowInsetsCompat;

public class RegisterActivity extends AppCompatActivity {

    // 1. Declare UI Elements
    private ImageView imagePatientPhoto;
    private EditText inputName, inputCondition, inputHospitalNeeds;
    private Button btnStatusCritical, btnStatusUrgent, btnStatusStable, btnSubmit;

    // Variable to track the selected triage status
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

        // 2. Initialize UI Elements from XML
        imagePatientPhoto = findViewById(R.id.image_patient_photo);
        inputName = findViewById(R.id.input_name);
        inputCondition = findViewById(R.id.input_condition);
        inputHospitalNeeds = findViewById(R.id.input_hospital_needs);

        btnStatusCritical = findViewById(R.id.btn_status_critical);
        btnStatusUrgent = findViewById(R.id.btn_status_urgent);
        btnStatusStable = findViewById(R.id.btn_status_stable);
        btnSubmit = findViewById(R.id.button_submit_registration);

        // 3. Set up Triage Button Listeners
        btnStatusCritical.setOnClickListener(v -> selectStatus("CRITICAL", btnStatusCritical));
        btnStatusUrgent.setOnClickListener(v -> selectStatus("URGENT", btnStatusUrgent));
        btnStatusStable.setOnClickListener(v -> selectStatus("STABLE", btnStatusStable));

        // 4. Set up Camera/Image Placeholder Click
        imagePatientPhoto.setOnClickListener(v -> {
            Toast.makeText(RegisterActivity.this, "Opening Camera...", Toast.LENGTH_SHORT).show();
        });

        // 5. Set up Submit Button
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

            // Fix for warnings: actually using the 'name' and 'needs' variables
            String displayName = name.isEmpty() ? "Unknown" : name;
            String displayNeeds = needs.isEmpty() ? "None" : needs;

            // Simulate sending data to the hospital
            String summary = "Sending: " + selectedStatus + ". Name: " + displayName + ". Condition: " + condition + ". Needs: " + displayNeeds;
            Toast.makeText(RegisterActivity.this, summary, Toast.LENGTH_LONG).show();

        });
    } // <-- CRITICAL: onCreate() safely closes here!

    /**
     * HCI FEATURE: Visual State Management
     * Safely outside of onCreate(), but inside the RegisterActivity class.
     */
    private void selectStatus(String status, Button clickedButton) {
        selectedStatus = status;

        // Dim all buttons slightly (Alpha 0.4)
        btnStatusCritical.setAlpha(0.4f);
        btnStatusUrgent.setAlpha(0.4f);
        btnStatusStable.setAlpha(0.4f);

        // Make the clicked button fully visible (Alpha 1.0)
        clickedButton.setAlpha(1.0f);
    }

} // <-- CRITICAL: RegisterActivity class closes here!