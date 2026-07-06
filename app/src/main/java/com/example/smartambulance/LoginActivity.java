package com.example.smartambulance;

import android.content.Intent;
import android.graphics.Color;
import android.os.Bundle;
import android.widget.Button;
import android.widget.CheckBox;
import android.widget.Toast;

import androidx.appcompat.app.AppCompatActivity;

import com.google.android.material.card.MaterialCardView;
import com.google.android.material.textfield.TextInputEditText;

public class LoginActivity extends AppCompatActivity {

    private TextInputEditText email, password;
    private CheckBox rememberMe;
    private Button loginBtn;
    
    private MaterialCardView cardParamedic, cardTriage;
    private String selectedRole = "PARAMEDIC"; // Default role

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_login);

        email = findViewById(R.id.email);
        password = findViewById(R.id.password);
        rememberMe = findViewById(R.id.rememberMe);
        loginBtn = findViewById(R.id.loginBtn);
        
        cardParamedic = findViewById(R.id.card_role_paramedic);
        cardTriage = findViewById(R.id.card_role_triage);

        // Pre-initialize repository with context
        EmergencyRepository.init(getApplicationContext());

        // Set up Role Selection card listeners
        cardParamedic.setOnClickListener(v -> {
            selectedRole = "PARAMEDIC";
            updateRoleUI();
        });

        cardTriage.setOnClickListener(v -> {
            selectedRole = "TRIAGE";
            updateRoleUI();
        });

        loginBtn.setOnClickListener(view -> {
            String userEmail = email.getText().toString().trim();
            String userPassword = password.getText().toString().trim();

            if (userEmail.isEmpty() || userPassword.isEmpty()) {
                Toast.makeText(LoginActivity.this,
                        "Please fill in all security fields",
                        Toast.LENGTH_SHORT).show();
            } else {
                Intent intent;
                if ("PARAMEDIC".equals(selectedRole)) {
                    intent = new Intent(LoginActivity.this, DashboardActivity.class);
                } else {
                    intent = new Intent(LoginActivity.this, TriageActivity.class);
                }
                
                Toast.makeText(LoginActivity.this, "Logging in as " + selectedRole, Toast.LENGTH_SHORT).show();
                startActivity(intent);
                finish();
            }
        });
    }

    private void updateRoleUI() {
        int selectedStrokeColor = Color.parseColor("#0D47A1");
        int selectedBgColor = Color.parseColor("#E3F2FD");
        int unselectedStrokeColor = Color.parseColor("#CCCCCC");
        int unselectedBgColor = Color.parseColor("#FFFFFF");

        if ("PARAMEDIC".equals(selectedRole)) {
            cardParamedic.setStrokeColor(selectedStrokeColor);
            cardParamedic.setStrokeWidth(6); // roughly 3dp
            cardParamedic.setCardBackgroundColor(selectedBgColor);

            cardTriage.setStrokeColor(unselectedStrokeColor);
            cardTriage.setStrokeWidth(2); // roughly 1dp
            cardTriage.setCardBackgroundColor(unselectedBgColor);
        } else {
            cardTriage.setStrokeColor(selectedStrokeColor);
            cardTriage.setStrokeWidth(6);
            cardTriage.setCardBackgroundColor(selectedBgColor);

            cardParamedic.setStrokeColor(unselectedStrokeColor);
            cardParamedic.setStrokeWidth(2);
            cardParamedic.setCardBackgroundColor(unselectedBgColor);
        }
    }
}