package com.apts.gymbuddy.ui.slideshow;

import android.app.AlertDialog;
import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.ArrayAdapter;
import android.widget.Button;
import android.widget.EditText;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.Spinner;
import android.widget.TextView;
import android.widget.Toast;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.fragment.app.Fragment;

import android.content.SharedPreferences;
import android.database.Cursor;
import android.database.sqlite.SQLiteDatabase;

import com.apts.gymbuddy.database.DatabaseHelper;

public class SlideshowFragment extends Fragment {

    private DatabaseHelper databaseHelper;
    private LinearLayout container;

    private int userId;
    private String userRole;

    private final String[] specialties = {
            "Hatha Yoga",
            "Boxing Fundamentals",
            "Zumba Fitness"
    };

    public SlideshowFragment() {
        // Required empty public constructor
    }

    @Nullable
    @Override
    public View onCreateView(
            @NonNull LayoutInflater inflater,
            @Nullable ViewGroup parent,
            @Nullable Bundle savedInstanceState
    ) {
        ScrollView scrollView = new ScrollView(requireContext());

        container = new LinearLayout(requireContext());
        container.setOrientation(LinearLayout.VERTICAL);
        container.setPadding(24, 24, 24, 24);

        scrollView.addView(container);

        databaseHelper = new DatabaseHelper(requireContext());

        SharedPreferences preferences = requireActivity()
                .getSharedPreferences("GymBuddyPrefs", 0);

        userId = preferences.getInt("userId", -1);
        userRole = preferences.getString("role", "");

        loadDashboard();

        return scrollView;
    }

    private void loadDashboard() {
        if (container == null) return;

        container.removeAllViews();

        addTitle("GymBuddy Dashboard");

        if (userRole.equalsIgnoreCase("Admin")) {
            showAdminDashboard();
        } else if (userRole.equalsIgnoreCase("Trainer")) {
            showTrainerDashboard();
        } else if (userRole.equalsIgnoreCase("Member")) {
            showMemberDashboard();
        } else {
            addText("Unable to identify your account role.");
        }
    }

    // ---------------------------------------------------------
    // GENERAL UI HELPERS
    // ---------------------------------------------------------

    private void addTitle(String value) {
        TextView textView = new TextView(requireContext());
        textView.setText(value);
        textView.setTextSize(24);
        textView.setPadding(0, 12, 0, 18);
        textView.setTypeface(null, android.graphics.Typeface.BOLD);
        container.addView(textView);
    }

    private void addSection(String value) {
        TextView textView = new TextView(requireContext());
        textView.setText(value);
        textView.setTextSize(19);
        textView.setTypeface(null, android.graphics.Typeface.BOLD);
        textView.setPadding(0, 22, 0, 10);
        container.addView(textView);
    }

    private void addText(String value) {
        TextView textView = new TextView(requireContext());
        textView.setText(value);
        textView.setTextSize(15);
        textView.setPadding(0, 5, 0, 5);
        container.addView(textView);
    }

    private Button addButton(String label, Runnable action) {
        Button button = new Button(requireContext());
        button.setText(label);
        button.setAllCaps(false);
        button.setOnClickListener(view -> action.run());

        LinearLayout.LayoutParams params =
                new LinearLayout.LayoutParams(
                        ViewGroup.LayoutParams.MATCH_PARENT,
                        ViewGroup.LayoutParams.WRAP_CONTENT
                );

        params.setMargins(0, 6, 0, 6);
        container.addView(button, params);

        return button;
    }

    private EditText createInput(String hint) {
        EditText input = new EditText(requireContext());
        input.setHint(hint);
        input.setSingleLine(true);
        return input;
    }

    private Spinner createSpinner(String[] options) {
        Spinner spinner = new Spinner(requireContext());

        ArrayAdapter<String> adapter = new ArrayAdapter<>(
                requireContext(),
                android.R.layout.simple_spinner_item,
                options
        );

        adapter.setDropDownViewResource(
                android.R.layout.simple_spinner_dropdown_item
        );

        spinner.setAdapter(adapter);
        return spinner;
    }

    private void showMessage(String message) {
        if (isAdded()) {
            Toast.makeText(
                    requireContext(),
                    message,
                    Toast.LENGTH_LONG
            ).show();
        }
    }

    // ---------------------------------------------------------
    // MEMBER DASHBOARD
    // ---------------------------------------------------------

    private void showMemberDashboard() {

        addSection("My Points");

        int points = databaseHelper.getPoints(userId);
        addText("Current Balance: " + points + " points");

        addSection("My Enrolled Classes");

        Cursor cursor = databaseHelper.getMemberEnrollments(userId);

        if (cursor != null) {

            if (cursor.getCount() == 0) {
                addText("You have no enrolled classes yet.");
            }

            while (cursor.moveToNext()) {

                String className = cursor.getString(
                        cursor.getColumnIndexOrThrow("class_name")
                );

                int cost = cursor.getInt(
                        cursor.getColumnIndexOrThrow("cost")
                );

                String status = cursor.getString(
                        cursor.getColumnIndexOrThrow("status")
                );

                int sessions = cursor.getInt(
                        cursor.getColumnIndexOrThrow("session_count")
                );

                addText(
                        className +
                                "\nEnrollment Cost: " + cost + " points" +
                                "\nClass Status: " + status +
                                "\nCompleted Sessions: " +
                                sessions + "/6"
                );
            }

            cursor.close();
        }

        addSection("Attendance History");

        Cursor history = databaseHelper.getAttendanceHistory(userId);

        if (history != null) {

            if (history.getCount() == 0) {
                addText("No attendance records yet.");
            }

            while (history.moveToNext()) {

                String className = history.getString(
                        history.getColumnIndexOrThrow("class_name")
                );

                int sessionNumber = history.getInt(
                        history.getColumnIndexOrThrow("session_number")
                );

                String status = history.getString(
                        history.getColumnIndexOrThrow("status")
                );

                String date = history.getString(
                        history.getColumnIndexOrThrow("attendance_date")
                );

                addText(
                        className +
                                "\nSession: " + sessionNumber +
                                "\nAttendance: " + status +
                                "\nDate: " + date
                );
            }

            history.close();
        }

        addButton("Refresh Dashboard", this::loadDashboard);
    }

    // ---------------------------------------------------------
    // TRAINER DASHBOARD
    // ---------------------------------------------------------

    private void showTrainerDashboard() {

        addSection("Trainer Points");

        addText(
                "Current Balance: " +
                        databaseHelper.getPoints(userId) +
                        " points"
        );

        addSection("My Assigned Classes");

        Cursor cursor = databaseHelper.getClassesByTrainer(userId);

        if (cursor == null) {
            addText("Unable to load assigned classes.");
            return;
        }

        if (cursor.getCount() == 0) {
            addText("No classes are currently assigned to you.");
        }

        while (cursor.moveToNext()) {

            int classId = cursor.getInt(
                    cursor.getColumnIndexOrThrow("id")
            );

            String className = cursor.getString(
                    cursor.getColumnIndexOrThrow("class_name")
            );

            String status = cursor.getString(
                    cursor.getColumnIndexOrThrow("status")
            );

            int sessions = cursor.getInt(
                    cursor.getColumnIndexOrThrow("session_count")
            );

            int enrollmentCount =
                    databaseHelper.getClassEnrollmentCount(classId);

            addText(
                    className +
                            "\nStatus: " + status +
                            "\nSessions Completed: " + sessions + "/6" +
                            "\nActive Members: " + enrollmentCount
            );

            addButton(
                    "View Members of " + className,
                    () -> showMembersDialog(classId, className)
            );

            if (!"Completed".equalsIgnoreCase(status)) {

                addButton(
                        "Manage " + className,
                        () -> manageTrainerClass(classId, className)
                );
            }
        }

        cursor.close();

        addButton("Refresh Dashboard", this::loadDashboard);
    }

    private void showMembersDialog(int classId, String className) {

        SQLiteDatabase db = databaseHelper.getReadableDatabase();

        Cursor c = db.rawQuery(
                "SELECT u.full_name, u.phone " +
                        "FROM enrollments e " +
                        "INNER JOIN users u ON e.member_id = u.id " +
                        "WHERE e.class_id = ? AND e.active = 1",
                new String[]{String.valueOf(classId)}
        );

        StringBuilder list = new StringBuilder();

        while (c.moveToNext()) {
            list.append("• ").append(c.getString(0));

            if (c.getString(1) != null) {
                list.append("  (").append(c.getString(1)).append(")");
            }

            list.append("\n");
        }

        c.close();

        if (list.length() == 0) {
            list.append("No active members yet.");
        }

        new AlertDialog.Builder(requireContext())
                .setTitle(className + " - Members")
                .setMessage(list.toString())
                .setPositiveButton("Close", null)
                .show();
    }

    private void manageTrainerClass(int classId, String className) {

        SQLiteDatabase db = databaseHelper.getReadableDatabase();

        Cursor sessionCursor = db.rawQuery(
                "SELECT id, session_number FROM class_sessions " +
                        "WHERE class_id = ? AND completed = 0 " +
                        "ORDER BY session_number DESC LIMIT 1",
                new String[]{String.valueOf(classId)}
        );

        int sessionId = -1;
        int sessionNumber = 0;

        if (sessionCursor.moveToFirst()) {
            sessionId = sessionCursor.getInt(0);
            sessionNumber = sessionCursor.getInt(1);
        }

        sessionCursor.close();

        if (sessionId == -1) {

            sessionId = databaseHelper.startNextSession(
                    classId,
                    userId
            );

            if (sessionId == -1) {
                showMessage(
                        "Unable to start session. Make sure at least " +
                                "3 members are actively enrolled."
                );
                return;
            }

            sessionCursor = db.rawQuery(
                    "SELECT session_number FROM class_sessions WHERE id = ?",
                    new String[]{String.valueOf(sessionId)}
            );

            if (sessionCursor.moveToFirst()) {
                sessionNumber = sessionCursor.getInt(0);
            }

            sessionCursor.close();
        }

        showAttendanceDialog(
                classId,
                className,
                sessionId,
                sessionNumber
        );
    }

    private void showAttendanceDialog(
            int classId,
            String className,
            int sessionId,
            int sessionNumber
    ) {

        LinearLayout layout = new LinearLayout(requireContext());
        layout.setOrientation(LinearLayout.VERTICAL);
        layout.setPadding(30, 15, 30, 15);

        TextView heading = new TextView(requireContext());
        heading.setText(
                className + "\nSession " + sessionNumber + " of 6"
        );
        heading.setTextSize(18);
        heading.setTypeface(null, android.graphics.Typeface.BOLD);
        layout.addView(heading);

        SQLiteDatabase db = databaseHelper.getReadableDatabase();

        Cursor members = db.rawQuery(
                "SELECT e.id, u.full_name " +
                        "FROM enrollments e " +
                        "INNER JOIN users u ON e.member_id = u.id " +
                        "WHERE e.class_id = ? AND e.active = 1",
                new String[]{String.valueOf(classId)}
        );

        if (members.getCount() == 0) {
            TextView empty = new TextView(requireContext());
            empty.setText("No active members in this class.");
            layout.addView(empty);
        }

        while (members.moveToNext()) {

            int enrollmentId = members.getInt(0);
            String memberName = members.getString(1);

            TextView memberText = new TextView(requireContext());
            memberText.setText(memberName);
            memberText.setTextSize(16);
            memberText.setPadding(0, 12, 0, 4);
            layout.addView(memberText);

            LinearLayout buttons = new LinearLayout(requireContext());
            buttons.setOrientation(LinearLayout.HORIZONTAL);

            Button presentButton = new Button(requireContext());
            presentButton.setText("Present");

            Button absentButton = new Button(requireContext());
            absentButton.setText("Absent");

            presentButton.setOnClickListener(view -> {

                boolean success = databaseHelper.markAttendance(
                        enrollmentId,
                        sessionId,
                        userId,
                        "Present"
                );

                showMessage(
                        success
                                ? memberName + " marked Present."
                                : "Could not mark attendance. It may already be recorded."
                );
            });

            absentButton.setOnClickListener(view -> {

                boolean success = databaseHelper.markAttendance(
                        enrollmentId,
                        sessionId,
                        userId,
                        "Absent"
                );

                showMessage(
                        success
                                ? memberName + " marked Absent."
                                : "Could not mark attendance. It may already be recorded."
                );
            });

            buttons.addView(
                    presentButton,
                    new LinearLayout.LayoutParams(
                            0,
                            ViewGroup.LayoutParams.WRAP_CONTENT,
                            1
                    )
            );

            buttons.addView(
                    absentButton,
                    new LinearLayout.LayoutParams(
                            0,
                            ViewGroup.LayoutParams.WRAP_CONTENT,
                            1
                    )
            );

            layout.addView(buttons);
        }

        members.close();

        AlertDialog dialog = new AlertDialog.Builder(requireContext())
                .setTitle("Manage Attendance")
                .setView(layout)
                .setPositiveButton("Complete Session", null)
                .setNegativeButton("Close", null)
                .create();

        dialog.setOnShowListener(ignored -> {

            dialog.getButton(AlertDialog.BUTTON_POSITIVE)
                    .setOnClickListener(view -> {

                        boolean completed =
                                databaseHelper.completeSession(
                                        classId,
                                        sessionId,
                                        userId
                                );

                        if (completed) {
                            showMessage("Session completed successfully.");
                            dialog.dismiss();
                            loadDashboard();
                        } else {
                            showMessage(
                                    "Session cannot be completed yet. " +
                                            "Record attendance for every active member first."
                            );
                        }
                    });
        });

        dialog.show();
    }

    // ---------------------------------------------------------
    // ADMIN DASHBOARD
    // ---------------------------------------------------------

    private void showAdminDashboard() {

        addSection("System Overview");

        addText(
                "Total Members: " +
                        databaseHelper.getTotalMembers()
        );

        addText(
                "Total Trainers: " +
                        databaseHelper.getTotalTrainers()
        );

        addButton("Add Trainer", this::showAddTrainerDialog);

        addButton("Add Gym Class", this::showAddClassDialog);

        addSection("Gym Class Management");

        Cursor cursor = databaseHelper.getAvailableClasses();

        if (cursor == null) {
            addText("Unable to load gym classes.");
            return;
        }

        if (cursor.getCount() == 0) {
            addText("No gym classes available.");
        }

        while (cursor.moveToNext()) {

            int classId = cursor.getInt(
                    cursor.getColumnIndexOrThrow("id")
            );

            String className = cursor.getString(
                    cursor.getColumnIndexOrThrow("class_name")
            );

            String description = cursor.getString(
                    cursor.getColumnIndexOrThrow("description")
            );

            int cost = cursor.getInt(
                    cursor.getColumnIndexOrThrow("cost")
            );

            String specialty = cursor.getString(
                    cursor.getColumnIndexOrThrow("specialty")
            );

            String status = cursor.getString(
                    cursor.getColumnIndexOrThrow("status")
            );

            String trainerName = cursor.getString(
                    cursor.getColumnIndexOrThrow("trainer_name")
            );

            if (trainerName == null) {
                trainerName = "Not yet assigned";
            }

            int enrollmentCount =
                    databaseHelper.getClassEnrollmentCount(classId);

            addText(
                    className +
                            "\nDescription: " + description +
                            "\nCost: " + cost + " points" +
                            "\nSpecialty: " + specialty +
                            "\nTrainer: " + trainerName +
                            "\nStatus: " + status +
                            "\nActive Enrollments: " + enrollmentCount
            );

            addButton(
                    "Edit " + className,
                    () -> showEditClassDialog(
                            classId,
                            className,
                            description,
                            cost,
                            specialty
                    )
            );

            addButton(
                    "Cancel " + className,
                    () -> confirmCancelClass(classId, className)
            );
        }

        cursor.close();

        addSection("Trainer Accounts");

        Cursor trainers = databaseHelper.getAllTrainers();

        if (trainers != null) {

            if (trainers.getCount() == 0) {
                addText("No active trainers found.");
            }

            while (trainers.moveToNext()) {

                int trainerId = trainers.getInt(
                        trainers.getColumnIndexOrThrow("id")
                );

                String trainerName = trainers.getString(
                        trainers.getColumnIndexOrThrow("full_name")
                );

                String username = trainers.getString(
                        trainers.getColumnIndexOrThrow("username")
                );

                String specialty = trainers.getString(
                        trainers.getColumnIndexOrThrow("specialty")
                );

                int points = trainers.getInt(
                        trainers.getColumnIndexOrThrow("points")
                );

                addText(
                        trainerName +
                                "\nUsername: " + username +
                                "\nSpecialty: " + specialty +
                                "\nPoints: " + points
                );

                addButton(
                        "Deactivate " + trainerName,
                        () -> confirmDeactivateTrainer(
                                trainerId,
                                trainerName
                        )
                );
            }

            trainers.close();
        }

        addButton("Refresh Dashboard", this::loadDashboard);
    }

    private void showAddTrainerDialog() {

        LinearLayout layout = new LinearLayout(requireContext());
        layout.setOrientation(LinearLayout.VERTICAL);
        layout.setPadding(30, 10, 30, 10);

        EditText nameInput = createInput("Full name");
        EditText usernameInput = createInput("Username");
        EditText passwordInput = createInput("Password (at least 6 characters)");

        Spinner specialtySpinner = createSpinner(specialties);

        layout.addView(nameInput);
        layout.addView(usernameInput);
        layout.addView(passwordInput);
        layout.addView(specialtySpinner);

        new AlertDialog.Builder(requireContext())
                .setTitle("Create Trainer Account")
                .setView(layout)
                .setPositiveButton("Create", (dialog, which) -> {

                    String name = nameInput.getText().toString().trim();
                    String username = usernameInput.getText().toString().trim();
                    String password = passwordInput.getText().toString();

                    boolean success = databaseHelper.addTrainer(
                            name,
                            username,
                            password,
                            specialtySpinner.getSelectedItem().toString()
                    );

                    showMessage(
                            success
                                    ? "Trainer account created."
                                    : "Could not create trainer. Check the details and username."
                    );

                    loadDashboard();
                })
                .setNegativeButton("Cancel", null)
                .show();
    }

    private void showAddClassDialog() {

        LinearLayout layout = new LinearLayout(requireContext());
        layout.setOrientation(LinearLayout.VERTICAL);
        layout.setPadding(30, 10, 30, 10);

        EditText nameInput = createInput("Class name");
        EditText descriptionInput = createInput("Class description");
        EditText costInput = createInput("Point cost");

        costInput.setInputType(
                android.text.InputType.TYPE_CLASS_NUMBER
        );

        Spinner specialtySpinner = createSpinner(specialties);

        layout.addView(nameInput);
        layout.addView(descriptionInput);
        layout.addView(costInput);
        layout.addView(specialtySpinner);

        new AlertDialog.Builder(requireContext())
                .setTitle("Add Gym Class")
                .setView(layout)
                .setPositiveButton("Save", (dialog, which) -> {

                    String name = nameInput.getText().toString().trim();
                    String description =
                            descriptionInput.getText().toString().trim();

                    String costText = costInput.getText().toString().trim();

                    if (name.isEmpty() ||
                            description.isEmpty() ||
                            costText.isEmpty()) {
                        showMessage("Please complete all class fields.");
                        return;
                    }

                    int cost;

                    try {
                        cost = Integer.parseInt(costText);
                    } catch (NumberFormatException e) {
                        showMessage("Enter a valid point cost.");
                        return;
                    }

                    boolean success = databaseHelper.addGymClass(
                            name,
                            description,
                            cost,
                            specialtySpinner.getSelectedItem().toString()
                    );

                    showMessage(
                            success
                                    ? "Gym class added."
                                    : "Unable to add gym class."
                    );

                    loadDashboard();
                })
                .setNegativeButton("Cancel", null)
                .show();
    }

    private void showEditClassDialog(
            int classId,
            String oldName,
            String oldDescription,
            int oldCost,
            String oldSpecialty
    ) {

        LinearLayout layout = new LinearLayout(requireContext());
        layout.setOrientation(LinearLayout.VERTICAL);
        layout.setPadding(30, 10, 30, 10);

        EditText nameInput = createInput("Class name");
        nameInput.setText(oldName);

        EditText descriptionInput = createInput("Description");
        descriptionInput.setText(oldDescription);

        EditText costInput = createInput("Point cost");
        costInput.setInputType(
                android.text.InputType.TYPE_CLASS_NUMBER
        );
        costInput.setText(String.valueOf(oldCost));

        Spinner specialtySpinner = createSpinner(specialties);

        for (int i = 0; i < specialties.length; i++) {
            if (specialties[i].equals(oldSpecialty)) {
                specialtySpinner.setSelection(i);
                break;
            }
        }

        layout.addView(nameInput);
        layout.addView(descriptionInput);
        layout.addView(costInput);
        layout.addView(specialtySpinner);

        new AlertDialog.Builder(requireContext())
                .setTitle("Edit Gym Class")
                .setView(layout)
                .setPositiveButton("Update", (dialog, which) -> {

                    String name = nameInput.getText().toString().trim();
                    String description =
                            descriptionInput.getText().toString().trim();

                    String costText = costInput.getText().toString().trim();

                    if (name.isEmpty() ||
                            description.isEmpty() ||
                            costText.isEmpty()) {
                        showMessage("Please complete all fields.");
                        return;
                    }

                    int cost;

                    try {
                        cost = Integer.parseInt(costText);
                    } catch (NumberFormatException e) {
                        showMessage("Enter a valid point cost.");
                        return;
                    }

                    boolean success = databaseHelper.updateGymClass(
                            classId,
                            name,
                            description,
                            cost,
                            specialtySpinner.getSelectedItem().toString()
                    );

                    showMessage(
                            success
                                    ? "Gym class updated."
                                    : "Unable to update gym class."
                    );

                    loadDashboard();
                })
                .setNegativeButton("Cancel", null)
                .show();
    }

    private void confirmCancelClass(int classId, String className) {

        new AlertDialog.Builder(requireContext())
                .setTitle("Cancel Gym Class")
                .setMessage(
                        "Are you sure you want to cancel " +
                                className + "?"
                )
                .setPositiveButton("Yes, Cancel", (dialog, which) -> {

                    boolean success =
                            databaseHelper.cancelGymClass(classId);

                    showMessage(
                            success
                                    ? "Gym class cancelled."
                                    : "Unable to cancel gym class."
                    );

                    loadDashboard();
                })
                .setNegativeButton("No", null)
                .show();
    }

    private void confirmDeactivateTrainer(
            int trainerId,
            String trainerName
    ) {

        new AlertDialog.Builder(requireContext())
                .setTitle("Deactivate Trainer")
                .setMessage(
                        "Deactivate the account of " +
                                trainerName + "?"
                )
                .setPositiveButton("Deactivate", (dialog, which) -> {

                    boolean success =
                            databaseHelper.deactivateTrainer(trainerId);

                    showMessage(
                            success
                                    ? "Trainer account deactivated."
                                    : "Unable to deactivate trainer."
                    );

                    loadDashboard();
                })
                .setNegativeButton("Cancel", null)
                .show();
    }

    // ---------------------------------------------------------
    // LIFECYCLE
    // ---------------------------------------------------------

    @Override
    public void onResume() {
        super.onResume();

        if (container != null && databaseHelper != null) {
            loadDashboard();
        }
    }

    @Override
    public void onDestroyView() {
        super.onDestroyView();
        container = null;
    }

    @Override
    public void onDestroy() {
        super.onDestroy();

        if (databaseHelper != null) {
            databaseHelper.close();
            databaseHelper = null;
        }
    }
}