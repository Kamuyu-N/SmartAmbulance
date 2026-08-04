package com.example.smartambulance;

import android.Manifest;
import android.content.Intent;
import android.content.pm.PackageManager;
import android.graphics.Color;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.speech.RecognitionListener;
import android.speech.RecognizerIntent;
import android.speech.SpeechRecognizer;
import android.widget.Button;
import android.widget.ImageView;
import android.widget.TextView;
import android.widget.Toast;

import androidx.annotation.NonNull;
import androidx.appcompat.app.AppCompatActivity;
import androidx.core.app.ActivityCompat;
import androidx.core.content.ContextCompat;

import com.google.android.material.card.MaterialCardView;
import com.google.android.material.textfield.TextInputEditText;

import java.util.ArrayList;
import java.util.UUID;

public class VoiceInputActivity extends AppCompatActivity {

    private static final int REQUEST_RECORD_AUDIO_PERMISSION = 200;
    private static final int REQ_CODE_CAMERA = 401;
    private static final int REQ_CODE_SELECT_HOSPITAL = 502;

    private Button backBtn, btnVoiceCritical, btnVoiceUrgent, btnVoiceStable, btnVoiceSubmit, btnVoiceAddPhoto;
    private MaterialCardView micCard, cardVoicePhoto;
    private ImageView imageVoicePatientPhoto;
    private TextView micIconText, micLabel, listeningStatus;
    private TextInputEditText voiceInputName, voiceInputCondition, voiceInputNeeds;

    private SpeechRecognizer speechRecognizer;
    private boolean isListening = false;
    private String selectedTriage = "STABLE"; // Default
    private String currentPhotoPath = null;

    // Simulator presets in case of emulator / no Google Speech Services
    private int simulationIndex = 0;
    private final String[] simulatedTranscripts = {
            "Patient John Doe, fifty five male. Severe chest pain radiating to left arm. Difficult breathing. Heavy sweating. Critical cardiac event.",
            "Patient Jane Smith, fracture in left leg from motor vehicle accident. Moderate bleeding. Conscious but in severe pain. Urgent ortho assistance needed.",
            "Unknown male found unconscious. Slow respiration. Strong pulse. Stable vitals but unresponsive. Requesting trauma bay setup.",
            "Patient Michael Johnson, thirty two male. Deep laceration on right forearm from industrial accident. Heavy bleeding controlled with tourniquet. Urgent surgical intervention required.",
            "Elderly female patient, eighty years old. Sudden onset of weakness on left side, slurred speech, and facial droop. Suspected critical stroke.",
            "Patient Emily Davis, twenty four female. Experiencing severe allergic reaction. Swelling of face and throat, difficulty breathing. Administered epi-pen. Urgent anaphylaxis protocol needed.",
            "Pediatric patient, six year old male. Fell from a height of approximately eight feet. Complaining of severe back pain. Stable vitals, immobilized on backboard.",
            "Patient Robert Wilson, forty five male. Involved in high-speed collision. Blunt force trauma to the abdomen. Pale, hypotensive. Critical internal bleeding suspected.",
            "Adult female, late twenties. Found wandering and disoriented. Superficial abrasions on face and hands. Vitals stable. Requesting psychiatric evaluation and observation.",
            "Patient David Miller, sixty years old. Complaining of severe abdominal pain radiating to the back. Nausea and vomiting. Urgent evaluation for suspected ruptured aortic aneurysm.",
            "Teenage male, seventeen years old. Sports injury on the field. Suspected dislocation of right shoulder. Intense pain but hemodynamically stable. Ortho consult required.",
            "Patient Susan White, fifty years old. Second-degree burns over twenty percent of body from house fire. Airway appears clear but requires urgent burn center evaluation.",
            "Adult male, approx forty years old. Victim of assault. Laceration to the scalp, conscious but confused. Urgent CT scan required to rule out intracranial hemorrhage.",
            "Patient Sarah Brown, thirty eight female. Asthma exacerbation, unresponsive to inhaler. Severe wheezing and shortness of breath. Critical respiratory distress.",
            "Elderly male, seventy five years old. Slipped on ice, suspected hip fracture. Cannot bear weight, severe pain in right hip. Stable vitals, needs orthopedic assessment.",
            "Patient Chris Taylor, twenty nine male. Puncture wound to the chest. Breathing is shallow and rapid. Suspected tension pneumothorax. Critical immediate intervention needed.",
            "Female patient, fifty two years old. Diabetic emergency. Found unresponsive with blood glucose level of thirty. Administered glucagon. Urgent endocrinology support.",
            "Patient Alex Green, forty one male. Near drowning incident. Coughing up frothy sputum, breathing labored but conscious. Urgent respiratory monitoring required."
    };

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_voice_input);

        // Bind views
        backBtn = findViewById(R.id.backBtn);
        btnVoiceCritical = findViewById(R.id.btnVoiceCritical);
        btnVoiceUrgent = findViewById(R.id.btnVoiceUrgent);
        btnVoiceStable = findViewById(R.id.btnVoiceStable);
        btnVoiceSubmit = findViewById(R.id.btnVoiceSubmit);
        btnVoiceAddPhoto = findViewById(R.id.btnVoiceAddPhoto);
        micCard = findViewById(R.id.micCard);
        cardVoicePhoto = findViewById(R.id.cardVoicePhoto);
        imageVoicePatientPhoto = findViewById(R.id.imageVoicePatientPhoto);
        micIconText = findViewById(R.id.micIconText);
        micLabel = findViewById(R.id.micLabel);
        listeningStatus = findViewById(R.id.listeningStatus);
        voiceInputName = findViewById(R.id.voiceInputName);
        voiceInputCondition = findViewById(R.id.voiceInputCondition);
        voiceInputNeeds = findViewById(R.id.voiceInputNeeds);

        // Pre-select STABLE
        selectTriage("STABLE");

        // Set listeners
        backBtn.setOnClickListener(v -> finish());

        btnVoiceCritical.setOnClickListener(v -> selectTriage("CRITICAL"));
        btnVoiceUrgent.setOnClickListener(v -> selectTriage("URGENT"));
        btnVoiceStable.setOnClickListener(v -> selectTriage("STABLE"));

        micCard.setOnClickListener(v -> {
            if (isListening) {
                stopListening();
            } else {
                checkPermissionAndStart();
            }
        });

        btnVoiceAddPhoto.setOnClickListener(v -> {
            checkCameraPermissionAndCapture();
        });

        btnVoiceSubmit.setOnClickListener(v -> {
            String name = voiceInputName.getText().toString().trim();
            String condition = voiceInputCondition.getText().toString().trim();
            String needs = voiceInputNeeds.getText().toString().trim();

            if (condition.isEmpty()) {
                voiceInputCondition.setError("Please speak or type the patient's condition");
                voiceInputCondition.requestFocus();
                return;
            }

            // Route to Hospital Selection screen before dispatching
            Intent intent = new Intent(VoiceInputActivity.this, HospitalSelectionActivity.class);
            intent.putExtra("patientName", name.isEmpty() ? "Unknown Patient" : name);
            intent.putExtra("triageLevel", selectedTriage);
            intent.putExtra("condition", condition);
            intent.putExtra("hospitalNeeds", needs.isEmpty() ? "None specified" : needs);
            intent.putExtra("imagePath", currentPhotoPath);
            startActivityForResult(intent, REQ_CODE_SELECT_HOSPITAL);
        });

        // Initialize Speech Recognizer if available
        initializeSpeechRecognizer();
    }

    private void selectTriage(String level) {
        selectedTriage = level;

        // Reset alphas
        btnVoiceCritical.setAlpha(0.4f);
        btnVoiceUrgent.setAlpha(0.4f);
        btnVoiceStable.setAlpha(0.4f);

        // Highlight selected
        if ("CRITICAL".equals(level)) {
            btnVoiceCritical.setAlpha(1.0f);
        } else if ("URGENT".equals(level)) {
            btnVoiceUrgent.setAlpha(1.0f);
        } else {
            btnVoiceStable.setAlpha(1.0f);
        }
    }

    private void initializeSpeechRecognizer() {
        if (SpeechRecognizer.isRecognitionAvailable(this)) {
            speechRecognizer = SpeechRecognizer.createSpeechRecognizer(this);
            speechRecognizer.setRecognitionListener(new RecognitionListener() {
                @Override
                public void onReadyForSpeech(Bundle params) {
                    listeningStatus.setText("Listening... Speak now");
                }

                @Override
                public void onBeginningOfSpeech() {
                }

                @Override
                public void onRmsChanged(float rmsdB) {
                }

                @Override
                public void onBufferReceived(byte[] buffer) {
                }

                @Override
                public void onEndOfSpeech() {
                    listeningStatus.setText("Processing speech...");
                }

                @Override
                public void onError(int error) {
                    isListening = false;
                    resetMicButton();
                    triggerFallbackSimulation();
                }

                @Override
                public void onResults(Bundle results) {
                    ArrayList<String> matches = results.getStringArrayList(SpeechRecognizer.RESULTS_RECOGNITION);
                    if (matches != null && !matches.isEmpty()) {
                        String transcribedText = matches.get(0);
                        voiceInputCondition.setText(transcribedText);
                        processTranscriptNLP(transcribedText);
                    }
                    isListening = false;
                    resetMicButton();
                }

                @Override
                public void onPartialResults(Bundle partialResults) {
                }

                @Override
                public void onEvent(int eventType, Bundle params) {
                }
            });
        }
    }

    private void checkPermissionAndStart() {
        if (ContextCompat.checkSelfPermission(this,
                Manifest.permission.RECORD_AUDIO) != PackageManager.PERMISSION_GRANTED) {
            ActivityCompat.requestPermissions(this, new String[] { Manifest.permission.RECORD_AUDIO },
                    REQUEST_RECORD_AUDIO_PERMISSION);
        } else {
            startListening();
        }
    }

    private void startListening() {
        isListening = true;

        micCard.setCardBackgroundColor(Color.parseColor("#E53935"));
        micIconText.setText("🛑");
        micLabel.setText("STOP");
        listeningStatus.setText("Initializing Microphone...");

        if (speechRecognizer != null) {
            Intent intent = new Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH);
            intent.putExtra(RecognizerIntent.EXTRA_LANGUAGE_MODEL, RecognizerIntent.LANGUAGE_MODEL_FREE_FORM);
            intent.putExtra(RecognizerIntent.EXTRA_MAX_RESULTS, 1);
            speechRecognizer.startListening(intent);
        } else {
            new Handler(Looper.getMainLooper()).postDelayed(this::triggerFallbackSimulation, 1500);
        }
    }

    private void stopListening() {
        isListening = false;
        resetMicButton();
        if (speechRecognizer != null) {
            speechRecognizer.stopListening();
        }
    }

    private void resetMicButton() {
        micCard.setCardBackgroundColor(Color.parseColor("#D32F2F"));
        micIconText.setText("🎙️");
        micLabel.setText("START");
        listeningStatus.setText("Tap Microphone to Dictate");
    }

    private void triggerFallbackSimulation() {
        resetMicButton();
        Toast.makeText(this, "Speech Recognition Simulator Active", Toast.LENGTH_SHORT).show();

        String mockReport = simulatedTranscripts[simulationIndex];
        simulationIndex = (simulationIndex + 1) % simulatedTranscripts.length;

        voiceInputCondition.setText(mockReport);
        processTranscriptNLP(mockReport);
    }

    private void processTranscriptNLP(String text) {
        String lowerText = text.toLowerCase();

        if (lowerText.contains("critical") || lowerText.contains("cardiac") || lowerText.contains("heart attack")
                || lowerText.contains("unconscious")) {
            selectTriage("CRITICAL");
        } else if (lowerText.contains("urgent") || lowerText.contains("fracture") || lowerText.contains("bleeding")
                || lowerText.contains("accident")) {
            selectTriage("URGENT");
        } else {
            selectTriage("STABLE");
        }

        if (lowerText.contains("patient")) {
            int index = lowerText.indexOf("patient");
            String sub = text.substring(index + 7).trim();
            String[] words = sub.split("\\s+");
            if (words.length >= 2) {
                String name = words[0] + " " + words[1].replace(".", "").replace(",", "");
                voiceInputName.setText(name);
            }
        }

        StringBuilder needsBuilder = new StringBuilder();
        if (lowerText.contains("cardiac") || lowerText.contains("chest pain") || lowerText.contains("heart")) {
            needsBuilder.append("Cardiology team, ECG, Oxygen setup. ");
        }
        if (lowerText.contains("fracture") || lowerText.contains("ortho")) {
            needsBuilder.append("Orthopedic trauma team, sterile prep. ");
        }
        if (lowerText.contains("bleeding")) {
            needsBuilder.append("Blood supply ready, pressure dress. ");
        }
        if (lowerText.contains("trauma") || lowerText.contains("unconscious")) {
            needsBuilder.append("Trauma bay setup, airway management. ");
        }

        voiceInputNeeds.setText(needsBuilder.toString().trim());
    }

    private void checkCameraPermissionAndCapture() {
        if (ContextCompat.checkSelfPermission(this, Manifest.permission.CAMERA) != PackageManager.PERMISSION_GRANTED) {
            ActivityCompat.requestPermissions(this, new String[] { Manifest.permission.CAMERA }, 402);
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
            android.graphics.Bitmap bitmap = android.graphics.Bitmap.createBitmap(300, 200,
                    android.graphics.Bitmap.Config.ARGB_8888);
            android.graphics.Canvas canvas = new android.graphics.Canvas(bitmap);
            android.graphics.Paint paint = new android.graphics.Paint();
            paint.setColor(android.graphics.Color.parseColor("#1565C0"));
            canvas.drawRect(0, 0, 300, 200, paint);

            paint.setColor(android.graphics.Color.WHITE);
            paint.setTextSize(22);
            paint.setTextAlign(android.graphics.Paint.Align.CENTER);
            paint.setAntiAlias(true);
            canvas.drawText("PATIENT PHOTO", 150, 90, paint);
            canvas.drawText("(CAMERA SIMULATOR)", 150, 130, paint);

            currentPhotoPath = saveToCache(bitmap);
            if (currentPhotoPath != null) {
                imageVoicePatientPhoto.setImageBitmap(bitmap);
                cardVoicePhoto.setVisibility(android.view.View.VISIBLE);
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
    public void onRequestPermissionsResult(int requestCode, @NonNull String[] permissions,
            @NonNull int[] grantResults) {
        super.onRequestPermissionsResult(requestCode, permissions, grantResults);
        if (requestCode == REQUEST_RECORD_AUDIO_PERMISSION) {
            if (grantResults.length > 0 && grantResults[0] == PackageManager.PERMISSION_GRANTED) {
                startListening();
            } else {
                Toast.makeText(this, "Microphone permission denied. Using simulator mode.", Toast.LENGTH_LONG).show();
                startListening();
            }
        } else if (requestCode == 402) {
            if (grantResults.length > 0 && grantResults[0] == PackageManager.PERMISSION_GRANTED) {
                launchCamera();
            } else {
                Toast.makeText(this, "Camera permission denied. Using simulator photo.", Toast.LENGTH_SHORT).show();
                simulateCapturedPhoto();
            }
        }
    }

    @Override
    protected void onActivityResult(int requestCode, int resultCode, Intent data) {
        super.onActivityResult(requestCode, resultCode, data);
        if (requestCode == REQ_CODE_SELECT_HOSPITAL) {
            if (resultCode == RESULT_OK) {
                finish();
            }
            return;
        }
        if (resultCode == RESULT_OK && requestCode == REQ_CODE_CAMERA) {
            if (data != null && data.getExtras() != null && data.getExtras().get("data") != null) {
                android.graphics.Bitmap imageBitmap = (android.graphics.Bitmap) data.getExtras().get("data");
                currentPhotoPath = saveToCache(imageBitmap);
                if (currentPhotoPath != null) {
                    imageVoicePatientPhoto.setImageBitmap(imageBitmap);
                    cardVoicePhoto.setVisibility(android.view.View.VISIBLE);
                }
            } else {
                simulateCapturedPhoto();
            }
        }
    }

    @Override
    protected void onDestroy() {
        super.onDestroy();
        if (speechRecognizer != null) {
            speechRecognizer.destroy();
        }
    }
}
