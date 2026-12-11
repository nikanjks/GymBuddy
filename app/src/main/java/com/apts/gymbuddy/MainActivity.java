package com.apts.gymbuddy;

import android.content.Intent;
import android.content.SharedPreferences;
import android.database.Cursor;
import android.database.sqlite.SQLiteDatabase;
import android.os.Bundle;
import android.widget.TextView;

import androidx.appcompat.app.AppCompatActivity;
import androidx.core.view.GravityCompat;
import androidx.navigation.NavController;
import androidx.navigation.Navigation;
import androidx.navigation.ui.AppBarConfiguration;
import androidx.navigation.ui.NavigationUI;

import com.apts.gymbuddy.activities.LoginActivity;
import com.apts.gymbuddy.database.DatabaseHelper;
import com.apts.gymbuddy.databinding.ActivityMainBinding;
import com.google.android.material.snackbar.Snackbar;

public class MainActivity extends AppCompatActivity {

    private ActivityMainBinding binding;
    private AppBarConfiguration appBarConfiguration;
    private NavController navController;

    private SharedPreferences preferences;
    private DatabaseHelper databaseHelper;

    private int userId;
    private String userRole;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);

        preferences = getSharedPreferences("GymBuddyPrefs", MODE_PRIVATE);

        userId = preferences.getInt("userId", -1);
        userRole = preferences.getString("role", "");

        if (userRole == null || userRole.trim().isEmpty()) {
            openLoginScreen();
            return;
        }

        binding = ActivityMainBinding.inflate(getLayoutInflater());
        setContentView(binding.getRoot());

        databaseHelper = new DatabaseHelper(this);

        setSupportActionBar(binding.appBarMain.toolbar);

        navController = Navigation.findNavController(
                this,
                R.id.nav_host_fragment_content_main
        );

        appBarConfiguration = new AppBarConfiguration.Builder(
                navController.getGraph()
        ).setOpenableLayout(binding.drawerLayout).build();

        NavigationUI.setupActionBarWithNavController(
                this,
                navController,
                appBarConfiguration
        );

        setupDrawer();
        updateNavigationHeader();

        // Admin has no points, so hide Points History for admin.
        if (userRole.equalsIgnoreCase("Admin")) {
            binding.navView.getMenu()
                    .findItem(R.id.nav_points)
                    .setVisible(false);
        }

        binding.appBarMain.fab.setOnClickListener(view ->
                Snackbar.make(
                        view,
                        "Welcome to GymBuddy!",
                        Snackbar.LENGTH_SHORT
                ).show()
        );
    }

    public int getLoggedInUserId() {
        return userId;
    }

    public String getLoggedInUserRole() {
        return userRole;
    }

    private void setupDrawer() {

        binding.navView.setNavigationItemSelectedListener(item -> {

            int itemId = item.getItemId();

            if (itemId == R.id.nav_logout) {
                logout();
                return true;
            }

            boolean handled = NavigationUI.onNavDestinationSelected(
                    item,
                    navController
            );

            if (handled) {
                binding.drawerLayout.closeDrawer(
                        GravityCompat.START
                );
            }

            return handled;
        });
    }

    private void updateNavigationHeader() {

        if (binding.navView.getHeaderCount() == 0) {
            return;
        }

        TextView nameText = binding.navView
                .getHeaderView(0)
                .findViewById(R.id.navHeaderName);

        TextView roleText = binding.navView
                .getHeaderView(0)
                .findViewById(R.id.navHeaderRole);

        String displayName = "GymBuddy User";

        if (userId == -1 || userRole.equalsIgnoreCase("Admin")) {
            displayName = "Administrator";
        } else {

            SQLiteDatabase db = databaseHelper.getReadableDatabase();

            Cursor cursor = db.rawQuery(
                    "SELECT full_name FROM users WHERE id = ?",
                    new String[]{String.valueOf(userId)}
            );

            if (cursor.moveToFirst()) {
                displayName = cursor.getString(
                        cursor.getColumnIndexOrThrow("full_name")
                );
            }

            cursor.close();
        }

        if (nameText != null) {
            nameText.setText(displayName);
        }

        if (roleText != null) {
            roleText.setText(userRole);
        }
    }

    private void logout() {
        preferences.edit().clear().apply();
        openLoginScreen();
    }

    private void openLoginScreen() {

        Intent intent = new Intent(
                MainActivity.this,
                LoginActivity.class
        );

        intent.setFlags(
                Intent.FLAG_ACTIVITY_NEW_TASK |
                        Intent.FLAG_ACTIVITY_CLEAR_TASK
        );

        startActivity(intent);
        finish();
    }

    @Override
    public boolean onSupportNavigateUp() {

        return NavigationUI.navigateUp(
                navController,
                appBarConfiguration
        ) || super.onSupportNavigateUp();
    }

    @Override
    protected void onDestroy() {
        super.onDestroy();

        if (databaseHelper != null) {
            databaseHelper.close();
            databaseHelper = null;
        }

        binding = null;
    }
}