package com.apts.gymbuddy.ui.points;

import android.database.Cursor;
import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.LinearLayout;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.fragment.app.Fragment;

import com.apts.gymbuddy.R;
import com.apts.gymbuddy.database.DatabaseHelper;

public class PointsHistoryFragment extends Fragment {

    private DatabaseHelper databaseHelper;
    private LinearLayout container;

    private int userId;
    private String role;

    @Nullable
    @Override
    public View onCreateView(
            @NonNull LayoutInflater inflater,
            @Nullable ViewGroup parent,
            @Nullable Bundle savedInstanceState) {

        View view = inflater.inflate(
                R.layout.fragment_points_history,
                parent,
                false);

        container = view.findViewById(R.id.pointsContainer);

        databaseHelper = new DatabaseHelper(requireContext());

        userId = requireActivity()
                .getSharedPreferences("GymBuddyPrefs", 0)
                .getInt("userId", -1);

        role = requireActivity()
                .getSharedPreferences("GymBuddyPrefs", 0)
                .getString("role", "Member");

        loadPointsHistory();

        return view;
    }

    private void loadPointsHistory() {

        container.removeAllViews();

        if (userId == -1) {
            addText("User account not found. Please log in again.");
            return;
        }

        addTitle("My Points");

        int balance = databaseHelper.getPoints(userId);

        addCardTitle("Current Points Balance");

        addLargeBalance(balance + " points");

        addDivider();

        if ("Member".equalsIgnoreCase(role)) {
            showEnrollments();
            addDivider();
        }

        showTransactions();

        addDivider();

        if ("Member".equalsIgnoreCase(role)) {
            showAttendanceHistory();
        }
    }

    // ==========================================
    // ENROLLMENT SUMMARY
    // ==========================================

    private void showEnrollments() {

        addTitle("My Class Enrollments");

        Cursor cursor = databaseHelper.getMemberEnrollments(userId);

        if (cursor == null || cursor.getCount() == 0) {

            addText("You have no class enrollments.");

        } else {

            while (cursor.moveToNext()) {

                String className = cursor.getString(
                        cursor.getColumnIndexOrThrow("class_name"));

                int cost = cursor.getInt(
                        cursor.getColumnIndexOrThrow("cost"));

                String status = cursor.getString(
                        cursor.getColumnIndexOrThrow("status"));

                int sessions = cursor.getInt(
                        cursor.getColumnIndexOrThrow("session_count"));

                addCardTitle(className);

                addText("Enrollment Cost: " + cost + " points");

                addText("Class Status: " + status);

                addText("Progress: " + sessions + " / 6 sessions");

                addDivider();
            }
        }

        if (cursor != null) cursor.close();
    }

    // ==========================================
    // TRANSACTION HISTORY
    // ==========================================

    private void showTransactions() {

        addTitle("Points Transaction History");

        Cursor cursor = databaseHelper.getTransactions(userId);

        if (cursor == null || cursor.getCount() == 0) {

            addText("No points transactions found.");

        } else {

            while (cursor.moveToNext()) {

                String type = cursor.getString(
                        cursor.getColumnIndexOrThrow("transaction_type"));

                String description = cursor.getString(
                        cursor.getColumnIndexOrThrow("description"));

                int amount = cursor.getInt(
                        cursor.getColumnIndexOrThrow("amount"));

                String date = cursor.getString(
                        cursor.getColumnIndexOrThrow("transaction_date"));

                addCardTitle(type);

                addText("Description: " + description);

                addText("Points: " + formatAmount(amount));

                addText("Date: " + date);

                addDivider();
            }
        }

        if (cursor != null) cursor.close();
    }

    // ==========================================
    // ATTENDANCE HISTORY
    // ==========================================

    private void showAttendanceHistory() {

        addTitle("My Attendance History");

        Cursor cursor = databaseHelper.getAttendanceHistory(userId);

        if (cursor == null || cursor.getCount() == 0) {

            addText("No attendance records found.");

        } else {

            while (cursor.moveToNext()) {

                String className = cursor.getString(
                        cursor.getColumnIndexOrThrow("class_name"));

                int sessionNumber = cursor.getInt(
                        cursor.getColumnIndexOrThrow("session_number"));

                String status = cursor.getString(
                        cursor.getColumnIndexOrThrow("status"));

                String date = cursor.getString(
                        cursor.getColumnIndexOrThrow("attendance_date"));

                addCardTitle(className);

                addText("Session: " + sessionNumber);

                addText("Attendance: " + status);

                addText("Date: " + date);

                addDivider();
            }
        }

        if (cursor != null) cursor.close();
    }

    // ==========================================
    // DISPLAY HELPERS
    // ==========================================

    private String formatAmount(int amount) {

        if (amount > 0) {
            return "+" + amount + " points";
        }

        return amount + " points";
    }

    private void addTitle(String text) {

        TextView title = new TextView(requireContext());

        title.setText(text);

        title.setTextSize(22);

        title.setTypeface(null,
                android.graphics.Typeface.BOLD);

        title.setPadding(0, dp(14), 0, dp(10));

        container.addView(title);
    }

    private void addCardTitle(String text) {

        TextView title = new TextView(requireContext());

        title.setText(text);

        title.setTextSize(17);

        title.setTypeface(null,
                android.graphics.Typeface.BOLD);

        title.setPadding(0, dp(8), 0, dp(4));

        container.addView(title);
    }

    private void addLargeBalance(String text) {

        TextView balance = new TextView(requireContext());

        balance.setText(text);

        balance.setTextSize(28);

        balance.setTypeface(null,
                android.graphics.Typeface.BOLD);

        balance.setPadding(0, dp(8), 0, dp(16));

        container.addView(balance);
    }

    private void addText(String text) {

        TextView view = new TextView(requireContext());

        view.setText(text);

        view.setTextSize(15);

        view.setPadding(0, dp(4), 0, dp(4));

        container.addView(view);
    }

    private void addDivider() {

        View divider = new View(requireContext());

        divider.setBackgroundColor(0xFFCCCCCC);

        LinearLayout.LayoutParams params =
                new LinearLayout.LayoutParams(
                        ViewGroup.LayoutParams.MATCH_PARENT,
                        dp(1));

        params.setMargins(0, dp(10), 0, dp(10));

        container.addView(divider, params);
    }

    private int dp(int value) {

        return (int) (value * getResources()
                .getDisplayMetrics().density);
    }

    @Override
    public void onDestroy() {

        super.onDestroy();

        if (databaseHelper != null) {
            databaseHelper.close();
        }
    }
}