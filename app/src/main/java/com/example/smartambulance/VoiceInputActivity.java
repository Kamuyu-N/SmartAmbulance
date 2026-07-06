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

    private Button backBtn, btnVoiceCritical, btnVoiceUrgent, btnVoiceStable, btnVoiceSubmit;
    private MaterialCardView micCard;
    private TextView micIconText, micLabel, listeningStatus;
    private TextInputEditText voiceInputName, voiceInputCondition, voiceInputNeeds;

    private SpeechRecognizer speechRecognizer;
    private boolean isListening = false;
    private String selectedTriage = "STABLE"; // Default

    // Simulator presets in case of emulator / no Google Speech Services
    private int simulationIndex = 0;
    private final String[] simulatedTranscripts = {
        "Patient John Doe, fifty five male. Severe chest pain radiating to left arm. Difficult breathing. Heavy sweating. Critical cardiac event.",
        "Patient Jane Smith, fracture in left leg from motor vehicle accident. Moderate bleeding. Conscious but in severe pain. Urgent ortho assistance needed.",
        "Unknown male found unconscious. Slow respiration. Strong pulse. Stable vitals but unresponsive. Requesting trauma bay setup."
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
        micCard = findViewById(R.id.micCard);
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

        btnVoiceSubmit.setOnClickListener(v -> {
            String name = voiceInputName.getText().toString().trim();
            String condition = voiceInputCondition.getText().toString().trim();
            String needs = voiceInputNeeds.getText().toString().trim();

            if (condition.isEmpty()) {
                voiceInputCondition.setError("Please speak or type the patient's condition");
                voiceInputCondition.requestFocus();
                return;
            }

            // Create new emergency case
            String id = "case_" + UUID.randomUUID().toString().substring(0, 8);
            EmergencyCase newCase = new EmergencyCase(
                    id,
                    name.isEmpty() ? "Unknown Patient" : name,
                    selectedTriage,
                    condition,
                    needs.isEmpty() ? "None specified" : needs,
                    "PENDING",
                    System.currentTimeMillis()
            );

            // Save to repository
            EmergencyRepository.addCase(this, newCase);

            Toast.makeText(this, "Dispatch Transmitted successfully!", Toast.LENGTH_LONG).show();
            finish();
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
                public void onBeginningOfSpeech() {}

                @Override
                public void onRmsChanged(float rmsdB) {}

                @Override
                public void onBufferReceived(byte[] buffer) {}

                @Override
                public void onEndOfSpeech() {
                    listeningStatus.setText("Processing speech...");
                }

                @Override
                public void onError(int error) {
                    // Speech recognition errors (e.g. running on emulator)
                    // We fall back to simulation to keep the app functional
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
                public void onPartialResults(Bundle partialResults) {}

                @Override
                public void onEvent(int eventType, Bundle params) {}
            });
        }
    }

    private void checkPermissionAndStart() {
        if (ContextCompat.checkSelfPermission(this, Manifest.permission.RECORD_AUDIO) != PackageManager.PERMISSION_GRANTED) {
            ActivityCompat.requestPermissions(this, new String[]{Manifest.permission.RECORD_AUDIO}, REQUEST_RECORD_AUDIO_PERMISSION);
        } else {
            startListening();
        }
    }

    private void startListening() {
        isListening = true;
        
        // Visual updates
        micCard.setCardBackgroundColor(Color.parseColor("#E53935")); // brighter pulsing red
        micIconText.setText("🛑");
        micLabel.setText("STOP");
        listeningStatus.setText("Initializing Microphone...");

        if (speechRecognizer != null) {
            Intent intent = new Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH);
            intent.putExtra(RecognizerIntent.EXTRA_LANGUAGE_MODEL, RecognizerIntent.LANGUAGE_MODEL_FREE_FORM);
            intent.putExtra(RecognizerIntent.EXTRA_MAX_RESULTS, 1);
            speechRecognizer.startListening(intent);
        } else {
            // Speech recognizer not available (e.g., emulator) -> Simulate speaking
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
        micCard.setCardBackgroundColor(Color.parseColor("#D32F2F")); // default dark red
        micIconText.setText("🎙️");
        micLabel.setText("START");
        listeningStatus.setText("Tap Microphone to Dictate");
    }

    private void triggerFallbackSimulation() {
        resetMicButton();
        Toast.makeText(this, "Speech Recognition Simulator Active", Toast.LENGTH_SHORT).show();
        
        // Grab one of the mock paramedic reports
        String mockReport = simulatedTranscripts[simulationIndex];
        simulationIndex = (simulationIndex + 1) % simulatedTranscripts.length;

        voiceInputCondition.setText(mockReport);
        processTranscriptNLP(mockReport);
    }

    /**
     * HCI FEATURE: Intelligent NLP Parsing
     * Automatically extracts name, triage priority, and hospital needs from the spoken transcript
     */
    private void processTranscriptNLP(String text) {
        String lowerText = text.toLowerCase();

        // 1. Triage level auto-detection
        if (lowerText.contains("critical") || lowerText.contains("cardiac") || lowerText.contains("heart attack") || lowerText.contains("unconscious")) {
            selectTriage("CRITICAL");
        } else if (lowerText.contains("urgent") || lowerText.contains("fracture") || lowerText.contains("bleeding") || lowerText.contains("accident")) {
            selectTriage("URGENT");
        } else {
            selectTriage("STABLE");
        }

        // 2. Patient name extraction
        if (lowerText.contains("patient")) {
            int index = lowerText.indexOf("patient");
            String sub = text.substring(index + 7).trim();
            String[] words = sub.split("\\s+");
            if (words.length >= 2) {
                // Capitalize and set name
                String name = words[0] + " " + words[1].replace(".", "").replace(",", "");
                voiceInputName.setText(name);
            }
        }

        // 3. Needs auto-fill recommendations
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

    @Override
    public void onRequestPermissionsResult(int requestCode, @NonNull String[] permissions, @NonNull int[] grantResults) {
        super.onRequestPermissionsResult(requestCode, permissions, grantResults);
        if (requestCode == REQUEST_RECORD_AUDIO_PERMISSION) {
            if (grantResults.length > 0 && grantResults[0] == PackageManager.PERMISSION_GRANTED) {
                startListening();
            } else {
                Toast.makeText(this, "Microphone permission denied. Using simulator mode.", Toast.LENGTH_LONG).show();
                startListening(); // Let it fall back to simulator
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
