package com.example.project;

import android.content.BroadcastReceiver;
import android.content.Context;
import android.content.Intent;
import android.content.SharedPreferences;

import java.text.SimpleDateFormat;
import java.util.Calendar;
import java.util.Locale;

public class AlarmReceiver extends BroadcastReceiver {

    @Override
    public void onReceive(Context context, Intent intent) {
        String type = intent.getStringExtra("TYPE");

        SharedPreferences prefs = context.getSharedPreferences("SleepPrefs", Context.MODE_PRIVATE);
        SharedPreferences.Editor editor = prefs.edit();

        if ("BEDTIME".equals(type)) {
            // 1. Ghi timestamp khi đến giờ đi ngủ
            long nowMillis = System.currentTimeMillis();
            editor.putLong("sleep_start_ts", nowMillis);
            editor.apply();

            // 2. Khởi AlarmActivity để phát chuông Bedtime
            Intent alarmIntent = new Intent(context, AlarmActivity.class);
            alarmIntent.putExtra("TYPE", "BEDTIME");
            alarmIntent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_CLEAR_TOP);
            context.startActivity(alarmIntent);

        } else if ("WAKEUP".equals(type)) {
            long sleepTs = prefs.getLong("sleep_start_ts", -1);
            long wakeTs = System.currentTimeMillis();

            if (sleepTs < 0 || wakeTs <= sleepTs) {
                // fallback nếu thiếu dữ liệu
                Intent alarmIntent = new Intent(context, AlarmActivity.class);
                alarmIntent.putExtra("TYPE", "WAKEUP");
                alarmIntent.putExtra("HOURS_SLEPT", 0f);
                alarmIntent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_CLEAR_TOP);
                context.startActivity(alarmIntent);
                return;
            }

            float durationHours = (wakeTs - sleepTs) / (1000f * 60f * 60f); // millis → hours

            // 👉 Ghi record vào SQLite
            SleepRepository repo = new SleepRepository(context);
            repo.insertSleepRecord(sleepTs, wakeTs, durationHours);

            // ✅ Xóa timestamp đi ngủ sau khi đã xử lý
            editor.remove("sleep_start_ts").apply();

            // 👉 Gửi Intent về SleepTracker để cập nhật
            Intent refreshIntent = new Intent(context, SleepTracker.class);
            refreshIntent.putExtra("REFRESH_FROM_WAKEUP", true);
            refreshIntent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_CLEAR_TOP);
            context.startActivity(refreshIntent);

            // 👉 Hiển thị báo thức (chuông)
            Intent alarmIntent = new Intent(context, AlarmActivity.class);
            alarmIntent.putExtra("TYPE", "WAKEUP");
            alarmIntent.putExtra("HOURS_SLEPT", durationHours);
            alarmIntent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_CLEAR_TOP);
            context.startActivity(alarmIntent);
        }
    }
    }
