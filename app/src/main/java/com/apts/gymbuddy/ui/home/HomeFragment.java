package com.apts.gymbuddy.ui.home;

import android.database.Cursor;
import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.fragment.app.Fragment;

import com.apts.gymbuddy.MainActivity;
import com.apts.gymbuddy.R;
import com.apts.gymbuddy.database.DatabaseHelper;

public class HomeFragment extends Fragment {

    private TextView welcomeText;
    private TextView roleText;
    private TextView balanceText;
    private TextView firstLabel;
    private TextView firstValue;
    private TextView secondLabel;
    private TextView secondValue;
    private TextView thirdLabel;
    private TextView thirdValue;

    private DatabaseHelper databaseHelper;
    private MainActivity mainActivity;

    @Nullable
    @Override
    public View onCreateView(
            @NonNull LayoutInflater inflater,
            @Nullable ViewGroup container,
            @Nullable Bundle savedInstanceState) {

        return inflater.inflate(
                R.layout.fragment_home,
                container,
                false
        );
    }

    @Override
    public void onViewCreated(
            @NonNull View view,
            @Nullable Bundle savedInstanceState) {

        super.onViewCreated(view, savedInstanceState);

        mainActivity = (MainActivity) requireActivity();
        databaseHelper = new DatabaseHelper(requireContext());

        welcomeText = view.findViewById(R.id.dashboardWelcome);
        roleText = view.findViewById(R.id.dashboardRole);
        balanceText = view.findViewById(R.id.dashboardBalance);

        firstLabel = view.findViewById(R.id.dashboardFirstLabel);
        firstValue = view.findViewById(R.id.dashboardFirstValue);

        secondLabel = view.findViewById(R.id.dashboardSecondLabel);
        secondValue = view.findViewById(R.id.dashboardSecondValue);

        thirdLabel = view.findViewById(R.id.dashboardThirdLabel);
        thirdValue = view.findViewById(R.id.dashboardThirdValue);

        loadDashboard();
    }

    private void loadDashboard() {

        String role = mainActivity.getLoggedInUserRole();
        int userId = mainActivity.getLoggedInUserId();

        roleText.setText(role + " Dashboard");

        if (role.equals("Member")) {
            loadMemberDashboard(userId);
        } else if (role.equals("Trainer")) {
            loadTrainerDashboard(userId);
        } else if (role.equals("Admin")) {
            loadAdminDashboard();
        }
    }

    private void loadMemberDashboard(int userId) {

        welcomeText.setText("Welcome to GymBuddy!");

        int points = databaseHelper.getPoints(userId);

        balanceText.setText(
                "Credit Points Balance\n" + points + " points"
        );

        Cursor enrollments =
                databaseHelper.getMemberEnrollments(userId);

        int enrollmentCount = enrollments.getCount();
        enrollments.close();

        firstLabel.setText("Active Enrollments");
        firstValue.setText(String.valueOf(enrollmentCount));

        firstLabel.setVisibility(View.VISIBLE);
        firstValue.setVisibility(View.VISIBLE);

        secondLabel.setText("Starting Balance");
        secondValue.setText("6,000 points");

        thirdLabel.setText("Available Classes");
        thirdValue.setText("Yoga, Boxing, Zumba");

    }

    private void loadTrainerDashboard(int userId) {

        welcomeText.setText("Welcome, Trainer!");

        int points = databaseHelper.getPoints(userId);

        balanceText.setText(
                "Your Trainer Points\n" + points + " points"
        );

        Cursor classes =
                databaseHelper.getClassesByTrainer(userId);

        int classCount = classes.getCount();

        StringBuilder classNames = new StringBuilder();

        while (classes.moveToNext()) {

            if (classNames.length() > 0) {
                classNames.append(", ");
            }

            classNames.append(
                    classes.getString(
                            classes.getColumnIndexOrThrow("class_name")
                    )
            );
        }

        classes.close();

        firstLabel.setText("Assigned Classes");
        firstValue.setText(String.valueOf(classCount));

        secondLabel.setText("Your Specialty");
        secondValue.setText(getTrainerSpecialty(userId));

        thirdLabel.setText("Class List");
        thirdValue.setText(
                classNames.length() > 0
                        ? classNames.toString()
                        : "No assigned classes yet."
        );
    }

    private String getTrainerSpecialty(int userId) {

        Cursor cursor = databaseHelper.getReadableDatabase()
                .rawQuery(
                        "SELECT specialty FROM users WHERE id=?",
                        new String[]{String.valueOf(userId)}
                );

        String specialty = "Not specified";

        if (cursor.moveToFirst()) {
            specialty = cursor.getString(0);
        }

        cursor.close();

        return specialty;
    }

    private void loadAdminDashboard() {

        welcomeText.setText("Welcome, Administrator!");

        balanceText.setText("GymBuddy Management Overview");

        int members = databaseHelper.getTotalMembers();
        int trainers = databaseHelper.getTotalTrainers();

        firstLabel.setText("Registered Members");
        firstValue.setText(String.valueOf(members));

        secondLabel.setText("Registered Trainers");
        secondValue.setText(String.valueOf(trainers));

        Cursor classes = databaseHelper.getAvailableClasses();

        StringBuilder enrollmentSummary = new StringBuilder();

        while (classes.moveToNext()) {

            int classId = classes.getInt(
                    classes.getColumnIndexOrThrow("id")
            );

            String className = classes.getString(
                    classes.getColumnIndexOrThrow("class_name")
            );

            int count =
                    databaseHelper.getClassEnrollmentCount(classId);

            if (enrollmentSummary.length() > 0) {
                enrollmentSummary.append("\n");
            }

            enrollmentSummary.append(className)
                    .append(": ")
                    .append(count);
        }

        classes.close();

        thirdLabel.setText("Class Enrollment Counts");
        thirdValue.setText(enrollmentSummary.toString());
    }

    @Override
    public void onResume() {
        super.onResume();

        if (mainActivity != null && databaseHelper != null) {
            loadDashboard();
        }
    }

    @Override
    public void onDestroyView() {
        super.onDestroyView();

        if (databaseHelper != null) {
            databaseHelper.close();
            databaseHelper = null;
        }
    }
}