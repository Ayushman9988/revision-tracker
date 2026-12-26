package com.study.revisiontracker;

import android.app.Activity;
import android.app.TimePickerDialog;
import android.content.pm.PackageManager;
import android.graphics.Color;
import android.os.Build;
import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.BaseAdapter;
import android.widget.Button;
import android.widget.EditText;
import android.widget.ListView;
import android.widget.TextView;
import android.widget.Toast;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

public class MainActivity extends Activity {

    private EditText etSubject;
    private EditText etTopic;
    private Button btnReminderTime;
    private Button btnTabDue;
    private Button btnTabAll;
    private TextView tvEmpty;
    private ListView lvTopics;

    private boolean showOnlyDue = true;
    private List<TopicStore.Topic> displayedList = new ArrayList<>();
    private TopicAdapter adapter;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_main);

        etSubject = findViewById(R.id.etSubject);
        etTopic = findViewById(R.id.etTopic);
        Button btnAdd = findViewById(R.id.btnAdd);
        btnReminderTime = findViewById(R.id.btnReminderTime);
        btnTabDue = findViewById(R.id.btnTabDue);
        btnTabAll = findViewById(R.id.btnTabAll);
        tvEmpty = findViewById(R.id.tvEmpty);
        lvTopics = findViewById(R.id.lvTopics);

        requestNotificationPermissionIfNeeded();
        updateReminderButtonText();
        ReminderReceiver.scheduleDailyReminder(this);

        adapter = new TopicAdapter();
        lvTopics.setAdapter(adapter);

        btnAdd.setOnClickListener(v -> {
            String subject = etSubject.getText().toString().trim();
            String topic = etTopic.getText().toString().trim();
            if (topic.isEmpty()) {
                Toast.makeText(this, "Topic ka naam likho pehle!", Toast.LENGTH_SHORT).show();
                return;
            }
            TopicStore.addTopic(this, subject, topic);
            etTopic.setText("");
            Toast.makeText(this, "Saved! 1st revision kal (Day 1) ko hoga.", Toast.LENGTH_SHORT).show();
            refreshList();
        });

        btnReminderTime.setOnClickListener(v -> {
            int h = TopicStore.getReminderHour(this);
            int m = TopicStore.getReminderMinute(this);
            new TimePickerDialog(this, (view, hourOfDay, minute) -> {
                TopicStore.saveReminderTime(this, hourOfDay, minute);
                ReminderReceiver.scheduleDailyReminder(this);
                updateReminderButtonText();
                Toast.makeText(this, "Daily reminder time updated!", Toast.LENGTH_SHORT).show();
            }, h, m, false).show();
        });

        btnTabDue.setOnClickListener(v -> {
            showOnlyDue = true;
            refreshList();
        });

        btnTabAll.setOnClickListener(v -> {
            showOnlyDue = false;
            refreshList();
        });

        refreshList();
    }

    @Override
    protected void onResume() {
        super.onResume();
        refreshList();
    }

    private void updateReminderButtonText() {
        int h = TopicStore.getReminderHour(this);
        int m = TopicStore.getReminderMinute(this);
        String amPm = h >= 12 ? "PM" : "AM";
        int displayH = h % 12;
        if (displayH == 0) displayH = 12;
        btnReminderTime.setText(String.format(Locale.getDefault(), "⏰ %02d:%02d %s", displayH, m, amPm));
    }

    private void refreshList() {
        List<TopicStore.Topic> all = TopicStore.loadTopics(this);
        List<TopicStore.Topic> due = new ArrayList<>();
        for (TopicStore.Topic t : all) {
            if (t.isDueToday()) {
                due.add(t);
            }
        }

        btnTabDue.setText("Due Today (" + due.size() + ")");
        btnTabAll.setText("All Topics (" + all.size() + ")");

        if (showOnlyDue) {
            btnTabDue.getBackground().setTint(Color.parseColor("#1A237E"));
            btnTabAll.getBackground().setTint(Color.parseColor("#757575"));
            displayedList = due;
            tvEmpty.setText("Aaj koi revision pending nahi hai!\nNaya topic add karo ya 'All Topics' dekho.");
        } else {
            btnTabDue.getBackground().setTint(Color.parseColor("#757575"));
            btnTabAll.getBackground().setTint(Color.parseColor("#1A237E"));
            displayedList = all;
            tvEmpty.setText("Abhi koi topic add nahi kiya hai.");
        }

        tvEmpty.setVisibility(displayedList.isEmpty() ? View.VISIBLE : View.GONE);
        adapter.notifyDataSetChanged();
    }

    private void requestNotificationPermissionIfNeeded() {
        if (Build.VERSION.SDK_INT >= 33) {
            if (checkSelfPermission("android.permission.POST_NOTIFICATIONS") != PackageManager.PERMISSION_GRANTED) {
                requestPermissions(new String[]{"android.permission.POST_NOTIFICATIONS"}, 201);
            }
        }
    }

    private class TopicAdapter extends BaseAdapter {

        @Override
        public int getCount() {
            return displayedList.size();
        }

        @Override
        public Object getItem(int position) {
            return displayedList.get(position);
        }

        @Override
        public long getItemId(int position) {
            return displayedList.get(position).id;
        }

        @Override
        public View getView(int position, View convertView, ViewGroup parent) {
            if (convertView == null) {
                convertView = LayoutInflater.from(MainActivity.this).inflate(R.layout.item_topic, parent, false);
            }

            TopicStore.Topic t = displayedList.get(position);
            TextView tvSub = convertView.findViewById(R.id.tvItemSubject);
            TextView tvTitle = convertView.findViewById(R.id.tvItemTopic);
            TextView tvMeta = convertView.findViewById(R.id.tvItemMeta);
            Button btnRev = convertView.findViewById(R.id.btnMarkRevised);
            Button btnDel = convertView.findViewById(R.id.btnDelete);

            tvSub.setText(t.subject.toUpperCase());
            tvTitle.setText(t.title);
            tvMeta.setText(t.getStageLabel());

            if (t.stage >= TopicStore.INTERVALS.length) {
                btnRev.setVisibility(View.GONE);
            } else {
                btnRev.setVisibility(View.VISIBLE);
                btnRev.setOnClickListener(v -> {
                    TopicStore.markRevised(MainActivity.this, t.id);
                    Toast.makeText(MainActivity.this, "Great! Next revision scheduled.", Toast.LENGTH_SHORT).show();
                    refreshList();
                });
            }

            btnDel.setOnClickListener(v -> {
                TopicStore.deleteTopic(MainActivity.this, t.id);
                refreshList();
            });

            return convertView;
        }
    }
}
