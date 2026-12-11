package com.apts.gymbuddy.activities;

import android.content.Intent;
import android.content.SharedPreferences;
import android.database.Cursor;
import android.os.Bundle;
import android.widget.Button;
import android.widget.EditText;
import android.widget.TextView;
import android.widget.Toast;

import androidx.appcompat.app.AppCompatActivity;

import com.apts.gymbuddy.MainActivity;
import com.apts.gymbuddy.R;
import com.apts.gymbuddy.database.DatabaseHelper;

public class LoginActivity extends AppCompatActivity {

    private EditText usernameInput, passwordInput;
    private DatabaseHelper databaseHelper;

    private static final String PREFS_NAME = "GymBuddyPrefs";

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_login);

        databaseHelper = new DatabaseHelper(this);

        usernameInput = findViewById(R.id.usernameInput);
        passwordInput = findViewById(R.id.passwordInput);

        Button loginButton = findViewById(R.id.loginButton);
        TextView registerLink = findViewById(R.id.registerLink);

        loginButton.setOnClickListener(v -> loginUser());

        registerLink.setOnClickListener(v -> {
            startActivity(new Intent(this, RegisterActivity.class));
        });
    }

    private void loginUser() {

        String username = usernameInput.getText().toString().trim();
        String password = passwordInput.getText().toString();

        if (username.isEmpty() || password.isEmpty()) {
            Toast.makeText(this,
                    "Please enter your username and password.",
                    Toast.LENGTH_SHORT).show();
            return;
        }

        // Hardcoded Admin account.
        if (username.equals("admin") && password.equals("p@sword")) {

            saveSession(-1, "Admin");

            Toast.makeText(this,
                    "Admin login successful!",
                    Toast.LENGTH_SHORT).show();

            openMainActivity();
            return;
        }

        Cursor cursor = databaseHelper.login(username, password);

        if (cursor != null && cursor.moveToFirst()) {

            int userId = cursor.getInt(
                    cursor.getColumnIndexOrThrow("id"));

            String role = cursor.getString(
                    cursor.getColumnIndexOrThrow("role"));

            cursor.close();

            saveSession(userId, role);

            Toast.makeText(this,
                    "Welcome to GymBuddy!",
                    Toast.LENGTH_SHORT).show();

            openMainActivity();

        } else {

            if (cursor != null) {
                cursor.close();
            }

            Toast.makeText(this,
                    "Invalid username or password.",
                    Toast.LENGTH_SHORT).show();
        }
    }

    private void saveSession(int userId, String role) {

        SharedPreferences preferences =
                getSharedPreferences(PREFS_NAME, MODE_PRIVATE);

        preferences.edit()
                .putInt("userId", userId)
                .putString("role", role)
                .apply();
    }

    private void openMainActivity() {

        Intent intent = new Intent(this, MainActivity.class);
        intent.setFlags(Intent.FLAG_ACTIVITY_NEW_TASK |
                Intent.FLAG_ACTIVITY_CLEAR_TASK);

        startActivity(intent);
        finish();
    }

    @Override
    protected void onDestroy() {
        super.onDestroy();

        if (databaseHelper != null) {
            databaseHelper.close();
        }
    }
}