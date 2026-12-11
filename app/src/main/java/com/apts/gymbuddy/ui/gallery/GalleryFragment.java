package com.apts.gymbuddy.ui.gallery;

import android.database.Cursor;
import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.Button;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.TextView;
import android.widget.Toast;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.fragment.app.Fragment;

import com.apts.gymbuddy.R;
import com.apts.gymbuddy.MainActivity;
import com.apts.gymbuddy.database.DatabaseHelper;

public class GalleryFragment extends Fragment {

    private DatabaseHelper databaseHelper;
    private LinearLayout galleryContainer;
    private int userId;
    private String userRole;

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater,
                             @Nullable ViewGroup container,
                             @Nullable Bundle savedInstanceState) {

        View view = inflater.inflate(
                R.layout.fragment_gallery, container, false);

        galleryContainer = view.findViewById(R.id.galleryContainer);
        databaseHelper = new DatabaseHelper(requireContext());

        MainActivity activity = (MainActivity) requireActivity();
        userId = activity.getLoggedInUserId();
        userRole = activity.getLoggedInUserRole();

        loadScreen();

        return view;
    }

    @Override
    public void onResume() {
        super.onResume();

        if (databaseHelper != null && galleryContainer != null) {
            loadScreen();
        }
    }

    private void loadScreen() {
        galleryContainer.removeAllViews();

        if ("Member".equalsIgnoreCase(userRole)) {
            addHeading("Available Gym Classes");
            addDescription("Browse available classes and enroll using your credit points.");
            loadAvailableClasses();

        } else if ("Trainer".equalsIgnoreCase(userRole)) {
            addHeading("My Assigned Classes");
            addDescription("View the gym classes assigned to your trainer account.");
            loadTrainerClasses();

        } else if ("Admin".equalsIgnoreCase(userRole)) {
            addHeading("Gym Classes");
            addDescription("Review the classes registered in GymBuddy.");
            loadAdminClasses();

        } else {
            addHeading("Unavailable");
            addDescription("Your account role could not be identified.");
        }
    }

    private void loadAvailableClasses() {
        Cursor cursor = databaseHelper.getAvailableClasses();

        if (cursor == null || cursor.getCount() == 0) {
            addMessage("There are currently no available classes.");

            if (cursor != null) {
                cursor.close();
            }
            return;
        }

        while (cursor.moveToNext()) {
            final int classId = cursor.getInt(
                    cursor.getColumnIndexOrThrow("id"));

            String className = cursor.getString(
                    cursor.getColumnIndexOrThrow("class_name"));

            String specialty = cursor.getString(
                    cursor.getColumnIndexOrThrow("specialty"));

            String description = cursor.getString(
                    cursor.getColumnIndexOrThrow("description"));

            int cost = cursor.getInt(
                    cursor.getColumnIndexOrThrow("cost"));

            String status = cursor.getString(
                    cursor.getColumnIndexOrThrow("status"));

            int trainerIndex = cursor.getColumnIndex("trainer_name");

            String trainerName = "Not yet assigned";

            if (trainerIndex >= 0 && !cursor.isNull(trainerIndex)) {
                trainerName = cursor.getString(trainerIndex);
            }

            LinearLayout card = createCard();
            addCardImage(card, specialty);

            addCardText(card, className, 20);
            addCardText(card, description, 14);
            addCardText(card, "Enrollment Cost: " + cost + " points", 15);
            addCardText(card, "Trainer: " + trainerName, 14);
            addCardText(card, "Class Status: " + status, 14);

            Button enrollButton = new Button(requireContext());
            enrollButton.setText("Enroll in This Class");

            enrollButton.setOnClickListener(v -> {
                String result = databaseHelper.enrollMember(userId, classId);

                Toast.makeText(
                        requireContext(),
                        result,
                        Toast.LENGTH_LONG
                ).show();

                loadScreen();
            });

            card.addView(enrollButton);
            galleryContainer.addView(card);
        }

        cursor.close();
    }

    private void loadTrainerClasses() {
        Cursor cursor = databaseHelper.getClassesByTrainer(userId);

        if (cursor == null || cursor.getCount() == 0) {
            addMessage("No classes are currently assigned to you.");

            if (cursor != null) {
                cursor.close();
            }
            return;
        }

        while (cursor.moveToNext()) {
            String className = cursor.getString(
                    cursor.getColumnIndexOrThrow("class_name"));

            String specialty = cursor.getString(
                    cursor.getColumnIndexOrThrow("specialty"));

            String description = cursor.getString(
                    cursor.getColumnIndexOrThrow("description"));

            int cost = cursor.getInt(
                    cursor.getColumnIndexOrThrow("cost"));

            String status = cursor.getString(
                    cursor.getColumnIndexOrThrow("status"));

            int sessions = cursor.getInt(
                    cursor.getColumnIndexOrThrow("session_count"));

            LinearLayout card = createCard();
            addCardImage(card, specialty);

            addCardText(card, className, 20);
            addCardText(card, description, 14);
            addCardText(card, "Class Fee: " + cost + " points", 14);
            addCardText(card, "Status: " + status, 14);
            addCardText(card, "Completed Sessions: " + sessions + " / 6", 14);

            galleryContainer.addView(card);
        }

        cursor.close();
    }

    private void loadAdminClasses() {
        Cursor cursor = databaseHelper.getAvailableClasses();

        if (cursor == null || cursor.getCount() == 0) {
            addMessage("No gym classes have been added yet.");

            if (cursor != null) {
                cursor.close();
            }
            return;
        }

        while (cursor.moveToNext()) {
            String className = cursor.getString(
                    cursor.getColumnIndexOrThrow("class_name"));

            String specialty = cursor.getString(
                    cursor.getColumnIndexOrThrow("specialty"));

            String description = cursor.getString(
                    cursor.getColumnIndexOrThrow("description"));

            int cost = cursor.getInt(
                    cursor.getColumnIndexOrThrow("cost"));

            String status = cursor.getString(
                    cursor.getColumnIndexOrThrow("status"));

            int trainerIndex = cursor.getColumnIndex("trainer_name");

            String trainerName = "Not yet assigned";

            if (trainerIndex >= 0 && !cursor.isNull(trainerIndex)) {
                trainerName = cursor.getString(trainerIndex);
            }

            LinearLayout card = createCard();
            addCardImage(card, specialty);

            addCardText(card, className, 20);
            addCardText(card, description, 14);
            addCardText(card, "Cost: " + cost + " points", 14);
            addCardText(card, "Assigned Trainer: " + trainerName, 14);
            addCardText(card, "Status: " + status, 14);

            galleryContainer.addView(card);
        }

        cursor.close();
    }

    private LinearLayout createCard() {
        LinearLayout card = new LinearLayout(requireContext());
        card.setOrientation(LinearLayout.VERTICAL);
        card.setPadding(28, 24, 28, 24);

        LinearLayout.LayoutParams params =
                new LinearLayout.LayoutParams(
                        ViewGroup.LayoutParams.MATCH_PARENT,
                        ViewGroup.LayoutParams.WRAP_CONTENT
                );

        params.setMargins(0, 0, 0, 24);
        card.setLayoutParams(params);

        card.setBackgroundResource(
                android.R.drawable.dialog_holo_light_frame);

        return card;
    }

    private void addCardImage(LinearLayout card, String specialty) {

        int resId;

        if ("Hatha Yoga".equals(specialty)) {
            resId = R.drawable.hatha_yoga;
        } else if ("Boxing Fundamentals".equals(specialty)) {
            resId = R.drawable.boxing_fundamentals;
        } else if ("Zumba Fitness".equals(specialty)) {
            resId = R.drawable.zumba_fitness;
        } else {
            return;
        }

        ImageView image = new ImageView(requireContext());
        image.setImageResource(resId);
        image.setScaleType(ImageView.ScaleType.CENTER_CROP);

        int height = (int) (160 * getResources().getDisplayMetrics().density);

        card.addView(image, new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, height));
    }

    private void addCardText(LinearLayout card,
                             String text,
                             int size) {

        TextView textView = new TextView(requireContext());
        textView.setText(text);
        textView.setTextSize(size);
        textView.setPadding(0, 6, 0, 6);

        card.addView(textView);
    }

    private void addHeading(String text) {
        TextView heading = new TextView(requireContext());
        heading.setText(text);
        heading.setTextSize(24);
        heading.setPadding(0, 8, 0, 12);

        galleryContainer.addView(heading);
    }

    private void addDescription(String text) {
        TextView description = new TextView(requireContext());
        description.setText(text);
        description.setTextSize(14);
        description.setPadding(0, 0, 0, 24);

        galleryContainer.addView(description);
    }

    private void addMessage(String text) {
        TextView message = new TextView(requireContext());
        message.setText(text);
        message.setTextSize(16);
        message.setPadding(0, 20, 0, 20);

        galleryContainer.addView(message);
    }

    @Override
    public void onDestroyView() {
        super.onDestroyView();
        galleryContainer = null;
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