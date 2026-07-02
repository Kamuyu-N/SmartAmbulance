package com.example.smartambulance;

import android.content.Intent;
import android.os.Bundle;
import android.widget.Button;
import android.widget.TextView;

import androidx.appcompat.app.AppCompatActivity;

public class DashboardActivity extends AppCompatActivity {

    Button registerPatientBtn, logoutBtn;

    TextView statusText;
    TextView currentPatient;
    TextView notificationText;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        registerPatientBtn = findViewById(R.id.registerPatientBtn);

        logoutBtn = findViewById(R.id.logoutBtn);

        statusText = findViewById(R.id.statusText);

        currentPatient = findViewById(R.id.currentPatient);

        notificationText = findViewById(R.id.notificationText);

        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_dashboard);

        registerPatientBtn = findViewById(R.id.registerPatientBtn);

        registerPatientBtn.setOnClickListener(view -> {

            Intent intent = new Intent(
                    DashboardActivity.this,
                    RegisterActivity.class);

            startActivity(intent);

        });

    }
}