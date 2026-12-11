package com.apts.gymbuddy.activities;

import android.content.Intent;
import android.os.Bundle;
import android.widget.Button;
import android.widget.EditText;
import android.widget.TextView;
import android.widget.Toast;

import androidx.appcompat.app.AppCompatActivity;

import com.apts.gymbuddy.R;
import com.apts.gymbuddy.database.DatabaseHelper;

public class RegisterActivity extends AppCompatActivity {

    private EditText fullNameInput;
    private EditText usernameInput;
    private EditText passwordInput;
    private EditText phoneInput;
    private EditText ageInput;

    private DatabaseHelper databaseHelper;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_register);

        databaseHelper = new DatabaseHelper(this);

        fullNameInput = findViewById(R.id.fullNameInput);
        usernameInput = findViewById(R.id.usernameInput);
        passwordInput = findViewById(R.id.passwordInput);
        phoneInput = findViewById(R.id.phoneInput);
        ageInput = findViewById(R.id.ageInput);

        Button registerButton = findViewById(R.id.registerButton);
        TextView loginLink = findViewById(R.id.loginLink);

        registerButton.setOnClickListener(v -> registerMember());

        loginLink.setOnClickListener(v -> finish());
    }

    private void registerMember() {

        String fullName = fullNameInput.getText().toString().trim();
        String username = usernameInput.getText().toString().trim();
        String password = passwordInput.getText().toString();
        String phone = phoneInput.getText().toString().trim();
        String ageText = ageInput.getText().toString().trim();

        if (fullName.isEmpty() || username.isEmpty() ||
                password.isEmpty() || phone.isEmpty() ||
                ageText.isEmpty()) {

            Toast.makeText(this,
                    "Please complete all required fields.",
                    Toast.LENGTH_SHORT).show();
            return;
        }

        if (password.length() < 6) {
            passwordInput.setError("Password must be at least 6 characters.");
            return;
        }

        int age;

        try {
            age = Integer.parseInt(ageText);
        } catch (NumberFormatException e) {
            ageInput.setError("Enter a valid age.");
            return;
        }

        if (age < 18) {
            ageInput.setError("Members must be at least 18 years old.");
            return;
        }

        boolean registered = databaseHelper.registerMember(
                fullName,
                username,
                password,
                phone,
                age
        );

        if (registered) {

            Toast.makeText(this,
                    "Registration successful! You received 6,000 points.",
                    Toast.LENGTH_LONG).show();

            Intent intent = new Intent(this, LoginActivity.class);
            intent.setFlags(Intent.FLAG_ACTIVITY_CLEAR_TOP);
            startActivity(intent);
            finish();

        } else {

            Toast.makeText(this,
                    "Registration failed. Username may already exist.",
                    Toast.LENGTH_LONG).show();
        }
    }

    @Override
    protected void onDestroy() {
        super.onDestroy();

        if (databaseHelper != null) {
            databaseHelper.close();
        }
    }
}