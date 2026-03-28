package com.example.todolist;

import android.app.AlarmManager;
import android.app.NotificationChannel;
import android.app.NotificationManager;
import android.app.PendingIntent;
import android.app.TimePickerDialog;
import android.content.Context;
import android.content.Intent;
import android.os.Build;
import android.os.Bundle;
import android.provider.Settings;
import android.widget.ArrayAdapter;
import android.widget.Button;
import android.widget.EditText;
import android.widget.ListView;
import android.widget.Toast;

import androidx.appcompat.app.AppCompatActivity;

import java.util.ArrayList;
import java.util.Calendar;

public class MainActivity extends AppCompatActivity {

    EditText editTask;
    Button btnPickTime, btnOneTime, btnRepeat, btnStop;
    ListView listView;

    ArrayList<Task> taskList;
    ArrayAdapter<Task> adapter;

    Calendar selectedTime;
    int selectedPosition = -1;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_main);

        // 🔹 findViewById
        editTask = findViewById(R.id.editTask);
        btnPickTime = findViewById(R.id.btnPickTime);
        btnOneTime = findViewById(R.id.btnOneTime);
        btnRepeat = findViewById(R.id.btnRepeat);
        btnStop = findViewById(R.id.btnStop);
        listView = findViewById(R.id.taskListView);

        selectedTime = Calendar.getInstance();

        // 🔹 List setup
        taskList = new ArrayList<>();
        adapter = new ArrayAdapter<>(this,
                android.R.layout.simple_list_item_1, taskList);
        listView.setAdapter(adapter);

        createNotificationChannel();

        // 🔹 Select task from list
        listView.setOnItemClickListener((parent, view, position, id) -> {
            selectedPosition = position;
            Toast.makeText(this,
                    "Selected: " + taskList.get(position).title,
                    Toast.LENGTH_SHORT).show();
        });

        // ⏰ Pick time
        btnPickTime.setOnClickListener(v -> {

            Calendar now = Calendar.getInstance();

            TimePickerDialog dialog = new TimePickerDialog(
                    this,
                    (view, hour, minute) -> {
                        selectedTime.set(Calendar.HOUR_OF_DAY, hour);
                        selectedTime.set(Calendar.MINUTE, minute);
                        selectedTime.set(Calendar.SECOND, 0);

                        Toast.makeText(this,
                                "Time selected: " + hour + ":" + minute,
                                Toast.LENGTH_SHORT).show();
                    },
                    now.get(Calendar.HOUR_OF_DAY),
                    now.get(Calendar.MINUTE),
                    true
            );
            dialog.show();
        });

        // 🔔 One-time task
        btnOneTime.setOnClickListener(v -> {

            String taskTitle = editTask.getText().toString().trim();

            if (taskTitle.isEmpty()) {
                Toast.makeText(this, "Enter task name", Toast.LENGTH_SHORT).show();
                return;
            }

            if (selectedTime.before(Calendar.getInstance())) {
                Toast.makeText(this, "Select future time", Toast.LENGTH_SHORT).show();
                return;
            }

            int requestCode = (int) System.currentTimeMillis();

            setOneTimeAlarm(taskTitle,
                    selectedTime.getTimeInMillis(),
                    requestCode);

            taskList.add(new Task("One-time: " + taskTitle, requestCode));
            adapter.notifyDataSetChanged();

            Toast.makeText(this,
                    "One-time reminder set",
                    Toast.LENGTH_SHORT).show();
        });

        // 🔁 Daily repeating task
        btnRepeat.setOnClickListener(v -> {

            String taskTitle = editTask.getText().toString().trim();

            if (taskTitle.isEmpty()) {
                Toast.makeText(this, "Enter task name", Toast.LENGTH_SHORT).show();
                return;
            }

            int requestCode = (int) System.currentTimeMillis();

            setRepeatingAlarm(taskTitle,
                    selectedTime.getTimeInMillis(),
                    requestCode);

            taskList.add(new Task("Daily: " + taskTitle, requestCode));
            adapter.notifyDataSetChanged();

            Toast.makeText(this,
                    "Daily reminder set",
                    Toast.LENGTH_SHORT).show();
        });

        // 🔕 STOP BUTTON (THIS IS THE CODE YOU ASKED)
        btnStop.setOnClickListener(v -> {

            if (selectedPosition == -1) {
                Toast.makeText(this, "Select a task first", Toast.LENGTH_SHORT).show();
                return;
            }

            Task task = taskList.get(selectedPosition);

            cancelAlarm(task.requestCode);   // 🔕 stop notification
            taskList.remove(selectedPosition);
            adapter.notifyDataSetChanged();

            selectedPosition = -1;

            Toast.makeText(this,
                    "Notification stopped",
                    Toast.LENGTH_SHORT).show();
        });
    }

    // 🔔 One-time alarm
    private void setOneTimeAlarm(String title, long time, int requestCode) {

        AlarmManager alarmManager =
                (AlarmManager) getSystemService(Context.ALARM_SERVICE);

        Intent intent = new Intent(this, NotificationReceiver.class);
        intent.putExtra("taskTitle", title);

        PendingIntent pendingIntent = PendingIntent.getBroadcast(
                this,
                requestCode,
                intent,
                PendingIntent.FLAG_UPDATE_CURRENT | PendingIntent.FLAG_IMMUTABLE
        );

        if (alarmManager != null) {

            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S &&
                    !alarmManager.canScheduleExactAlarms()) {
                startActivity(
                        new Intent(Settings.ACTION_REQUEST_SCHEDULE_EXACT_ALARM));
                return;
            }

            alarmManager.setExact(
                    AlarmManager.RTC_WAKEUP,
                    time,
                    pendingIntent
            );
        }
    }

    // 🔁 Repeating daily alarm
    private void setRepeatingAlarm(String title, long time, int requestCode) {

        AlarmManager alarmManager =
                (AlarmManager) getSystemService(Context.ALARM_SERVICE);

        Intent intent = new Intent(this, NotificationReceiver.class);
        intent.putExtra("taskTitle", title);

        PendingIntent pendingIntent = PendingIntent.getBroadcast(
                this,
                requestCode,
                intent,
                PendingIntent.FLAG_UPDATE_CURRENT | PendingIntent.FLAG_IMMUTABLE
        );

        if (alarmManager != null) {
            alarmManager.setRepeating(
                    AlarmManager.RTC_WAKEUP,
                    time,
                    AlarmManager.INTERVAL_DAY,
                    pendingIntent
            );
        }
    }

    // 🔕 Cancel alarm
    private void cancelAlarm(int requestCode) {

        AlarmManager alarmManager =
                (AlarmManager) getSystemService(Context.ALARM_SERVICE);

        Intent intent = new Intent(this, NotificationReceiver.class);

        PendingIntent pendingIntent = PendingIntent.getBroadcast(
                this,
                requestCode,
                intent,
                PendingIntent.FLAG_UPDATE_CURRENT | PendingIntent.FLAG_IMMUTABLE
        );

        if (alarmManager != null) {
            alarmManager.cancel(pendingIntent);
        }
    }

    // 🔊 Notification channel
    private void createNotificationChannel() {

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            NotificationChannel channel = new NotificationChannel(
                    "TASK_CHANNEL",
                    "Task Notifications",
                    NotificationManager.IMPORTANCE_HIGH
            );

            NotificationManager manager =
                    getSystemService(NotificationManager.class);

            if (manager != null) {
                manager.createNotificationChannel(channel);
            }
        }
    }
}