package com.example.smartambulance;

import android.content.Intent;
import android.os.Bundle;
import android.widget.Button;
import android.widget.CheckBox;
import android.widget.Toast;

import androidx.appcompat.app.AppCompatActivity;

import com.google.android.material.textfield.TextInputEditText;

public class LoginActivity extends AppCompatActivity {

    private TextInputEditText email, password;
    private CheckBox rememberMe;
    private Button loginBtn;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_login);

        email = findViewById(R.id.email);
        password = findViewById(R.id.password);
        rememberMe = findViewById(R.id.rememberMe);
        loginBtn = findViewById(R.id.loginBtn);

        loginBtn.setOnClickListener(view -> {

            String userEmail = email.getText().toString().trim();
            String userPassword = password.getText().toString().trim();

            if(userEmail.isEmpty() || userPassword.isEmpty()){

                Toast.makeText(LoginActivity.this,
                        "Please fill in all fields",
                        Toast.LENGTH_SHORT).show();

            }else{

                Intent intent = new Intent(LoginActivity.this, DashboardActivity.class);

                startActivity(intent);
                finish();

            }

        });

    }
}