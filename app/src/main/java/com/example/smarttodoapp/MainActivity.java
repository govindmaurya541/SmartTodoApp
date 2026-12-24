
package com.example.smarttodoapp;

import android.content.Intent;
import android.content.SharedPreferences;
import android.database.Cursor;
import android.graphics.Paint;
import android.graphics.Typeface;
import android.content.res.ColorStateList;
import android.graphics.Color;
import android.os.Bundle;
import android.view.Gravity;
import android.view.View;
import android.widget.Button;
import android.widget.CheckBox;
import android.widget.EditText;
import android.widget.LinearLayout;
import android.widget.TextView;
import android.widget.Toast;

import androidx.appcompat.app.AlertDialog;
import androidx.appcompat.app.AppCompatActivity;

public class MainActivity extends AppCompatActivity {

    private TextView tvWelcome, tvTotalTasks;
    private TextView tvPendingTasks, tvCompletedTasks;
    private TextView btnAddTask, btnLogout;

    private LinearLayout tvEmpty, taskContainer;

    private DatabaseHelper databaseHelper;
    private int userId;

    private final int DARK_TEXT = Color.rgb(40, 48, 67);
    private final int MUTED_TEXT = Color.rgb(125, 132, 148);
    private final int PURPLE = Color.rgb(100, 79, 205);

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_main);

        SharedPreferences preferences =
                getSharedPreferences("UserSession", MODE_PRIVATE);

        userId = preferences.getInt("userId", -1);

        if (userId == -1) {
            openLogin();
            return;
        }

        databaseHelper = new DatabaseHelper(this);

        initializeViews();
        setupClickListeners();
        loadUser();
        loadTasks();
    }

    private void initializeViews() {

        tvWelcome = findViewById(R.id.tvWelcome);

        tvTotalTasks = findViewById(R.id.tvTotalTasks);
        tvPendingTasks = findViewById(R.id.tvPendingTasks);
        tvCompletedTasks = findViewById(R.id.tvCompletedTasks);

        btnAddTask = findViewById(R.id.btnAddTask);
        btnLogout = findViewById(R.id.btnLogout);

        tvEmpty = findViewById(R.id.tvEmpty);
        taskContainer = findViewById(R.id.taskContainer);
    }

    private void setupClickListeners() {

        btnAddTask.setOnClickListener(v -> showAddTaskDialog());

        btnLogout.setOnClickListener(v -> {

            new AlertDialog.Builder(this)
                    .setTitle("Logout")
                    .setMessage("Are you sure you want to logout?")
                    .setNegativeButton("Cancel", null)
                    .setPositiveButton("Logout", (dialog, which) -> {

                        getSharedPreferences(
                                "UserSession", MODE_PRIVATE)
                                .edit()
                                .clear()
                                .apply();

                        openLogin();
                    })
                    .show();
        });
    }

    private void loadUser() {

        String name = databaseHelper.getUserName(userId);

        if (name == null || name.trim().isEmpty()) {
            name = "User";
        }

        tvWelcome.setText("Welcome, " + name + "!");
    }

    private void showAddTaskDialog() {

        LinearLayout layout = new LinearLayout(this);
        layout.setOrientation(LinearLayout.VERTICAL);
        layout.setPadding(24, 12, 24, 4);

        EditText etTitle = new EditText(this);
        etTitle.setHint("Enter task title");
        etTitle.setSingleLine(true);

        EditText etNotes = new EditText(this);
        etNotes.setHint("Add notes (optional)");
        etNotes.setMinLines(2);
        etNotes.setGravity(Gravity.TOP);

        layout.addView(etTitle);
        layout.addView(etNotes);

        AlertDialog dialog = new AlertDialog.Builder(this)
                .setTitle("Add New Task")
                .setView(layout)
                .setNegativeButton("Cancel", null)
                .setPositiveButton("Add Task", null)
                .create();

        dialog.setOnShowListener(d -> {

            Button addButton =
                    dialog.getButton(AlertDialog.BUTTON_POSITIVE);

            addButton.setOnClickListener(v -> {

                String title = etTitle.getText().toString().trim();
                String notes = etNotes.getText().toString().trim();

                if (title.isEmpty()) {
                    etTitle.setError("Please enter task title");
                    etTitle.requestFocus();
                    return;
                }

                boolean inserted =
                        databaseHelper.addTask(userId, title, notes);

                if (inserted) {
                    Toast.makeText(
                            this,
                            "Task added successfully!",
                            Toast.LENGTH_SHORT
                    ).show();

                    dialog.dismiss();
                    loadTasks();

                } else {
                    Toast.makeText(
                            this,
                            "Unable to add task",
                            Toast.LENGTH_SHORT
                    ).show();
                }
            });
        });

        dialog.show();
    }

    private void loadTasks() {

        taskContainer.removeAllViews();

        int total = 0;
        int completed = 0;

        Cursor cursor = databaseHelper.getTasks(userId);

        if (cursor != null) {

            try {
                while (cursor.moveToNext()) {

                    int taskId = cursor.getInt(
                            cursor.getColumnIndexOrThrow("id"));

                    String title = cursor.getString(
                            cursor.getColumnIndexOrThrow("title"));

                    String notes = cursor.getString(
                            cursor.getColumnIndexOrThrow("notes"));

                    boolean isCompleted = cursor.getInt(
                            cursor.getColumnIndexOrThrow("completed")) == 1;

                    total++;

                    if (isCompleted) {
                        completed++;
                    }

                    addTaskCard(taskId, title, notes, isCompleted);
                }

            } finally {
                cursor.close();
            }
        }

        int pending = total - completed;

        tvTotalTasks.setText(String.valueOf(total));
        tvPendingTasks.setText(String.valueOf(pending));
        tvCompletedTasks.setText(String.valueOf(completed));

        if (total == 0) {
            tvEmpty.setVisibility(View.VISIBLE);
            taskContainer.setVisibility(View.GONE);
        } else {
            tvEmpty.setVisibility(View.GONE);
            taskContainer.setVisibility(View.VISIBLE);
        }
    }

    private void addTaskCard(
            int taskId,
            String title,
            String notes,
            boolean isCompleted) {

        LinearLayout card = new LinearLayout(this);
        card.setOrientation(LinearLayout.VERTICAL);
        card.setPadding(16, 14, 16, 14);
        card.setBackgroundResource(R.drawable.bg_white_card);

        LinearLayout.LayoutParams cardParams =
                new LinearLayout.LayoutParams(
                        LinearLayout.LayoutParams.MATCH_PARENT,
                        LinearLayout.LayoutParams.WRAP_CONTENT);

        cardParams.bottomMargin = dp(12);
        card.setLayoutParams(cardParams);

        LinearLayout topRow = new LinearLayout(this);
        topRow.setGravity(Gravity.CENTER_VERTICAL);
        topRow.setOrientation(LinearLayout.HORIZONTAL);

        CheckBox checkBox = new CheckBox(this);
        checkBox.setButtonTintList(
                ColorStateList.valueOf(PURPLE));
        checkBox.setChecked(isCompleted);

        TextView tvTitle = new TextView(this);
        tvTitle.setText(title);
        tvTitle.setTextSize(16);
        tvTitle.setTypeface(null, Typeface.BOLD);
        tvTitle.setTextColor(
                isCompleted ? MUTED_TEXT : DARK_TEXT);

        tvTitle.setPaintFlags(
                isCompleted
                        ? tvTitle.getPaintFlags()
                          | Paint.STRIKE_THRU_TEXT_FLAG
                        : tvTitle.getPaintFlags()
                          & ~Paint.STRIKE_THRU_TEXT_FLAG);

        LinearLayout.LayoutParams titleParams =
                new LinearLayout.LayoutParams(
                        0,
                        LinearLayout.LayoutParams.WRAP_CONTENT,
                        1);

        topRow.addView(checkBox);
        topRow.addView(tvTitle, titleParams);

        TextView deleteButton = new TextView(this);
        deleteButton.setText("Delete");
        deleteButton.setTextColor(Color.rgb(220, 65, 80));
        deleteButton.setTextSize(13);
        deleteButton.setTypeface(null, Typeface.BOLD);
        deleteButton.setPadding(dp(8), dp(8), dp(4), dp(8));

        topRow.addView(deleteButton);
        card.addView(topRow);

        if (notes != null && !notes.trim().isEmpty()) {

            TextView tvNotes = new TextView(this);
            tvNotes.setText(notes);
            tvNotes.setTextColor(MUTED_TEXT);
            tvNotes.setTextSize(13);
            tvNotes.setPadding(dp(42), dp(3), dp(5), dp(5));

            card.addView(tvNotes);
        }

        checkBox.setOnCheckedChangeListener((buttonView, checked) -> {

            boolean updated = databaseHelper.updateTaskStatus(
                    taskId, userId, checked);

            if (updated) {
                loadTasks();
            } else {
                Toast.makeText(
                        this,
                        "Unable to update task",
                        Toast.LENGTH_SHORT
                ).show();
                loadTasks();
            }
        });

        deleteButton.setOnClickListener(v -> {

            new AlertDialog.Builder(this)
                    .setTitle("Delete Task")
                    .setMessage("Do you want to permanently delete this task?")
                    .setNegativeButton("Cancel", null)
                    .setPositiveButton("Delete", (dialog, which) -> {

                        boolean deleted =
                                databaseHelper.deleteTask(taskId, userId);

                        if (deleted) {
                            Toast.makeText(
                                    this,
                                    "Task deleted",
                                    Toast.LENGTH_SHORT
                            ).show();
                            loadTasks();
                        } else {
                            Toast.makeText(
                                    this,
                                    "Unable to delete task",
                                    Toast.LENGTH_SHORT
                            ).show();
                        }
                    })
                    .show();
        });

        taskContainer.addView(card);
    }

    private int dp(int value) {
        return (int) (value *
                getResources().getDisplayMetrics().density + 0.5f);
    }

    private void openLogin() {

        Intent intent = new Intent(
                MainActivity.this,
                Login.class);

        intent.setFlags(
                Intent.FLAG_ACTIVITY_NEW_TASK |
                        Intent.FLAG_ACTIVITY_CLEAR_TASK);

        startActivity(intent);
        finish();
    }
}
