package com.study.revisiontracker;

import android.content.Context;
import android.content.SharedPreferences;

import org.json.JSONArray;
import org.json.JSONObject;

import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.List;

public class TopicStore {

    private static final String PREFS_NAME = "revision_tracker_prefs";
    private static final String KEY_TOPICS = "topics_json";
    private static final String KEY_REMINDER_HOUR = "reminder_hour";
    private static final String KEY_REMINDER_MIN = "reminder_min";

    // Scientific Spaced Repetition intervals (days)
    public static final int[] INTERVALS = {1, 3, 7, 15, 30};

    public static class Topic {
        public long id;
        public String subject;
        public String title;
        public int stage; // 0=1d, 1=3d, 2=7d, 3=15d, 4=30d, 5+=Mastered
        public String nextDate; // yyyy-MM-dd
        public String createdDate;

        public boolean isDueToday() {
            if (stage >= INTERVALS.length) return false;
            try {
                LocalDate due = LocalDate.parse(nextDate);
                return !due.isAfter(LocalDate.now());
            } catch (Exception e) {
                return true;
            }
        }

        public String getStageLabel() {
            if (stage >= INTERVALS.length) {
                return "Mastered! (All 5 revisions done)";
            }
            return "Rev " + (stage + 1) + "/5 (Day " + INTERVALS[stage] + " cycle) • Next: " + formatDate(nextDate);
        }

        private String formatDate(String isoDate) {
            try {
                LocalDate d = LocalDate.parse(isoDate);
                LocalDate today = LocalDate.now();
                if (d.equals(today)) return "Today";
                if (d.equals(today.plusDays(1))) return "Tomorrow";
                if (d.isBefore(today)) return "Overdue (" + d.format(DateTimeFormatter.ofPattern("dd MMM")) + ")";
                return d.format(DateTimeFormatter.ofPattern("dd MMM"));
            } catch (Exception e) {
                return isoDate;
            }
        }
    }

    public static List<Topic> loadTopics(Context context) {
        List<Topic> list = new ArrayList<>();
        SharedPreferences prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE);
        String jsonStr = prefs.getString(KEY_TOPICS, "[]");
        try {
            JSONArray arr = new JSONArray(jsonStr);
            for (int i = 0; i < arr.length(); i++) {
                JSONObject obj = arr.getJSONObject(i);
                Topic t = new Topic();
                t.id = obj.optLong("id", System.currentTimeMillis() + i);
                t.subject = obj.optString("subject", "General");
                t.title = obj.optString("title", "");
                t.stage = obj.optInt("stage", 0);
                t.nextDate = obj.optString("nextDate", LocalDate.now().plusDays(1).toString());
                t.createdDate = obj.optString("createdDate", LocalDate.now().toString());
                list.add(t);
            }
        } catch (Exception ignored) {
        }
        return list;
    }

    public static void saveTopics(Context context, List<Topic> list) {
        JSONArray arr = new JSONArray();
        try {
            for (Topic t : list) {
                JSONObject obj = new JSONObject();
                obj.put("id", t.id);
                obj.put("subject", t.subject);
                obj.put("title", t.title);
                obj.put("stage", t.stage);
                obj.put("nextDate", t.nextDate);
                obj.put("createdDate", t.createdDate);
                arr.put(obj);
            }
        } catch (Exception ignored) {
        }
        SharedPreferences prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE);
        prefs.edit().putString(KEY_TOPICS, arr.toString()).apply();
    }

    public static void addTopic(Context context, String subject, String title) {
        List<Topic> list = loadTopics(context);
        Topic t = new Topic();
        t.id = System.currentTimeMillis();
        t.subject = subject.isEmpty() ? "General" : subject;
        t.title = title;
        t.stage = 0;
        t.createdDate = LocalDate.now().toString();
        t.nextDate = LocalDate.now().plusDays(INTERVALS[0]).toString(); // Tomorrow (Day 1)
        list.add(0, t);
        saveTopics(context, list);
    }

    public static void markRevised(Context context, long topicId) {
        List<Topic> list = loadTopics(context);
        for (Topic t : list) {
            if (t.id == topicId) {
                t.stage += 1;
                if (t.stage < INTERVALS.length) {
                    t.nextDate = LocalDate.now().plusDays(INTERVALS[t.stage]).toString();
                } else {
                    t.nextDate = "Done";
                }
                break;
            }
        }
        saveTopics(context, list);
    }

    public static void deleteTopic(Context context, long topicId) {
        List<Topic> list = loadTopics(context);
        list.removeIf(t -> t.id == topicId);
        saveTopics(context, list);
    }

    public static int getDueCount(Context context) {
        int count = 0;
        for (Topic t : loadTopics(context)) {
            if (t.isDueToday()) count++;
        }
        return count;
    }

    public static int getReminderHour(Context context) {
        return context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE).getInt(KEY_REMINDER_HOUR, 8);
    }

    public static int getReminderMinute(Context context) {
        return context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE).getInt(KEY_REMINDER_MIN, 0);
    }

    public static void saveReminderTime(Context context, int hour, int minute) {
        context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
                .edit()
                .putInt(KEY_REMINDER_HOUR, hour)
                .putInt(KEY_REMINDER_MIN, minute)
                .apply();
    }
}
