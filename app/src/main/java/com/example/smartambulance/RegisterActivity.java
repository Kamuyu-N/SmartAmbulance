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
    private static final int REQ_CODE_CAMERA = 401;
    private static final int REQ_CODE_SELECT_HOSPITAL = 502;

    private ImageView imagePatientPhoto;
    private EditText inputName, inputCondition, inputHospitalNeeds;
    private TextInputLayout layoutName, layoutCondition, layoutHospitalNeeds;
    private Button btnStatusCritical, btnStatusUrgent, btnStatusStable, btnSubmit;

    private String selectedStatus = "";
    private String currentPhotoPath = null;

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

        // Setup Camera click - not going to work ( wshould just bring upa  glitchy image )
        imagePatientPhoto.setOnClickListener(v -> {
            checkCameraPermissionAndCapture();
        });

        // Setup Submit Button
        btnSubmit.setOnClickListener(v -> {
            String name = inputName.getText().toString().trim(); // change it to string then remove the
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

            // Route to Hospital Selection Activity before final dispatch
            Intent intent = new Intent(RegisterActivity.this, HospitalSelectionActivity.class);
            intent.putExtra("patientName", displayName);
            intent.putExtra("triageLevel", selectedStatus);
            intent.putExtra("condition", condition);
            intent.putExtra("hospitalNeeds", displayNeeds);
            intent.putExtra("imagePath", currentPhotoPath);
            startActivityForResult(intent, REQ_CODE_SELECT_HOSPITAL);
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

    private void checkCameraPermissionAndCapture() {
        if (androidx.core.content.ContextCompat.checkSelfPermission(this, android.Manifest.permission.CAMERA) != android.content.pm.PackageManager.PERMISSION_GRANTED) {
            androidx.core.app.ActivityCompat.requestPermissions(this, new String[]{android.Manifest.permission.CAMERA}, 402);
        } else {
            launchCamera();
        }
    }

    private void launchCamera() {
        Intent takePictureIntent = new Intent(android.provider.MediaStore.ACTION_IMAGE_CAPTURE);
        try {
            startActivityForResult(takePictureIntent, REQ_CODE_CAMERA);
        } catch (Exception e) {
            Toast.makeText(this, "Camera app not responsive. Using simulator photo.", Toast.LENGTH_LONG).show();
            simulateCapturedPhoto();
        }
    }

    private void simulateCapturedPhoto() {
        try {
            android.graphics.Bitmap bitmap = android.graphics.Bitmap.createBitmap(300, 200, android.graphics.Bitmap.Config.ARGB_8888);
            android.graphics.Canvas canvas = new android.graphics.Canvas(bitmap);
            android.graphics.Paint paint = new android.graphics.Paint();
            paint.setColor(android.graphics.Color.parseColor("#1565C0")); // dark blue
            canvas.drawRect(0, 0, 300, 200, paint);
            
            paint.setColor(android.graphics.Color.WHITE);
            paint.setTextSize(22);
            paint.setTextAlign(android.graphics.Paint.Align.CENTER);
            paint.setAntiAlias(true);
            canvas.drawText("PATIENT PHOTO", 150, 90, paint);
            canvas.drawText("(CAMERA SIMULATOR)", 150, 130, paint);
            
            currentPhotoPath = saveToCache(bitmap);
            if (currentPhotoPath != null) {
                imagePatientPhoto.setImageBitmap(bitmap);
                imagePatientPhoto.setScaleType(ImageView.ScaleType.CENTER_CROP);
            }
        } catch (Exception e) {
            e.printStackTrace();
        }
    }

    private String saveToCache(android.graphics.Bitmap bitmap) {
        try {
            java.io.File cachePath = new java.io.File(getCacheDir(), "patient_photos");
            cachePath.mkdirs();
            java.io.File file = new java.io.File(cachePath, "photo_" + System.currentTimeMillis() + ".jpg");
            java.io.FileOutputStream stream = new java.io.FileOutputStream(file);
            bitmap.compress(android.graphics.Bitmap.CompressFormat.JPEG, 90, stream);
            stream.close();
            return file.getAbsolutePath();
        } catch (Exception e) {
            e.printStackTrace();
            return null;
        }
    }

    @Override
    public void onRequestPermissionsResult(int requestCode, @androidx.annotation.NonNull String[] permissions, @androidx.annotation.NonNull int[] grantResults) {
        super.onRequestPermissionsResult(requestCode, permissions, grantResults);
        if (requestCode == 402) {
            if (grantResults.length > 0 && grantResults[0] == android.content.pm.PackageManager.PERMISSION_GRANTED) {
                launchCamera();
            } else {
                Toast.makeText(this, "Camera permission denied. Using simulator photo.", Toast.LENGTH_SHORT).show();
                simulateCapturedPhoto();
            }
        }
    }

    @Override
    protected void onActivityResult(int requestCode, int resultCode, @Nullable Intent data) {
        super.onActivityResult(requestCode, resultCode, data);

        if (requestCode == REQ_CODE_SELECT_HOSPITAL) {
            if (resultCode == RESULT_OK) {
                finish();
            }
            return;
        }

        if (resultCode == RESULT_OK) {
            if (requestCode == REQ_CODE_CAMERA) {
                if (data != null && data.getExtras() != null && data.getExtras().get("data") != null) {
                    android.graphics.Bitmap imageBitmap = (android.graphics.Bitmap) data.getExtras().get("data");
                    currentPhotoPath = saveToCache(imageBitmap);
                    if (currentPhotoPath != null) {
                        imagePatientPhoto.setImageBitmap(imageBitmap);
                        imagePatientPhoto.setScaleType(ImageView.ScaleType.CENTER_CROP);
                    }
                } else {
                    simulateCapturedPhoto();
                }
            } else if (data != null) {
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
}

