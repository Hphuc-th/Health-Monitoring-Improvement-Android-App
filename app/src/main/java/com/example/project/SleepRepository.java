// SleepRepository.java
package com.example.project;

import android.content.ContentValues;
import android.content.Context;
import android.database.Cursor;
import android.database.sqlite.SQLiteDatabase;

import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Calendar;
import java.util.Collections;
import java.util.Date;
import java.util.List;
import java.util.Locale;

import com.example.project.SleepDb;
public class SleepRepository {
    private SleepDb dbHelper;

    public SleepRepository(Context context) {
        dbHelper = new SleepDb(context);
    }

    public void upsertSleep(String date, float duration) {
        SQLiteDatabase db = dbHelper.getWritableDatabase();

        // Kiểm xem đã có record cho date này chưa
        Cursor cursor = db.query(
                SleepDb.TABLE_SLEEP,
                new String[]{SleepDb.COLUMN_ID},
                SleepDb.COLUMN_DATE + " = ?",
                new String[]{date},
                null, null, null
        );

        ContentValues values = new ContentValues();
        values.put(SleepDb.COLUMN_DATE, date);
        values.put(SleepDb.COLUMN_DURATION, duration);

        if (cursor.moveToFirst()) {
            int id = cursor.getInt(cursor.getColumnIndexOrThrow(SleepDb.COLUMN_ID));
            db.update(
                    SleepDb.TABLE_SLEEP,
                    values,
                    SleepDb.COLUMN_ID + " = ?",
                    new String[]{String.valueOf(id)}
            );
        } else {
            db.insert(SleepDb.TABLE_SLEEP, null, values);
        }
        cursor.close();
        db.close();
    }

    public List<SleepEntry> getThisWeekSleep() {
        List<SleepEntry> result = new ArrayList<>();
        SQLiteDatabase db = dbHelper.getReadableDatabase();

        // Xác định ngày đầu tuần (thứ 2)
        Calendar cal = Calendar.getInstance();
        cal.set(Calendar.DAY_OF_WEEK, Calendar.MONDAY);
        SimpleDateFormat sdf = new SimpleDateFormat("yyyy-MM-dd", Locale.getDefault());

        // Duyệt qua 7 ngày từ thứ 2 → CN
        for (int i = 0; i < 7; i++) {
            String date = sdf.format(cal.getTime());

            Cursor c = db.rawQuery(
                    "SELECT duration FROM sleep WHERE date = ?",
                    new String[]{date}
            );

            float duration = 0f;
            if (c.moveToFirst()) {
                duration = (float) c.getDouble(0);
            }
            c.close();

            result.add(new SleepEntry(date, duration));
            cal.add(Calendar.DATE, 1); // ngày tiếp theo
        }

        db.close();
        return result;
    }


    public static class SleepEntry {
        public long sleepTime;  // <--- thêm dòng này
        public long wakeTime;   // <--- thêm dòng này

        public String date;
        public float duration;
        public SleepEntry(String date, float duration) {
            this.date = date;
            this.duration = duration;
        }
        // Constructor dùng trong getTodaySleep()
        public SleepEntry(long sleepTime, long wakeTime, float duration) {
            this.sleepTime = sleepTime;
            this.wakeTime = wakeTime;
            this.duration = duration;
        }
    }
    public float getSleepHoursToday() {
        SQLiteDatabase db = dbHelper.getReadableDatabase();
        Calendar todayStart = Calendar.getInstance();
        todayStart.set(Calendar.HOUR_OF_DAY, 0);
        todayStart.set(Calendar.MINUTE, 0);
        todayStart.set(Calendar.SECOND, 0);
        todayStart.set(Calendar.MILLISECOND, 0);

        long startTime = todayStart.getTimeInMillis();
        long endTime = System.currentTimeMillis();

        Cursor cursor = db.rawQuery("SELECT SUM(duration) FROM sleep_schedule WHERE sleep_time >= ? AND sleep_time <= ?",
                new String[]{String.valueOf(startTime), String.valueOf(endTime)});

        float totalHours = 0;
        if (cursor.moveToFirst()) {
            totalHours = cursor.getFloat(0) / (1000f * 60 * 60); // millis to hours
        }
        cursor.close();
        return totalHours;
    }
    public void insertSleepRecord(long sleepTs, long wakeTs, float durationHours) {
        SQLiteDatabase db = dbHelper.getWritableDatabase();
        ContentValues values = new ContentValues();
        values.put("sleep_time", sleepTs);
        values.put("wake_time", wakeTs);
        values.put("duration", durationHours);
        db.insert("sleep_schedule", null, values);
    }
    public SleepEntry getTodaySleep() {
        SQLiteDatabase db = dbHelper.getReadableDatabase();

        Calendar start = Calendar.getInstance();
        start.set(Calendar.HOUR_OF_DAY, 0);
        start.set(Calendar.MINUTE, 0);
        start.set(Calendar.SECOND, 0);
        start.set(Calendar.MILLISECOND, 0);

        long startOfDay = start.getTimeInMillis();
        long now = System.currentTimeMillis();

        Cursor cursor = db.rawQuery(
                "SELECT sleep_time, wake_time, duration FROM sleep_schedule WHERE sleep_time >= ? AND sleep_time <= ? ORDER BY sleep_time DESC LIMIT 1",
                new String[]{String.valueOf(startOfDay), String.valueOf(now)}
        );

        SleepEntry entry = null;
        if (cursor.moveToFirst()) {
            long sleepTs = cursor.getLong(0);
            long wakeTs = cursor.getLong(1);
            float duration = cursor.getFloat(2);
            entry = new SleepEntry(sleepTs, wakeTs, duration);
        }
        cursor.close();
        return entry;
    }
    public void insertMockSleepThisWeek() {
        SQLiteDatabase db = dbHelper.getWritableDatabase();
        db.beginTransaction();

        try {
            Calendar cal = Calendar.getInstance();
            cal.set(Calendar.DAY_OF_WEEK, Calendar.MONDAY); // Bắt đầu từ thứ Hai

            Calendar today = Calendar.getInstance(); // Ngày hiện tại
            SimpleDateFormat sdf = new SimpleDateFormat("yyyy-MM-dd", Locale.getDefault());

            while (!cal.after(today)) {
                String date = sdf.format(cal.getTime());

                // 🔥 XÓA dữ liệu cũ trong ngày đó (nếu có)
                db.delete("sleep", "date = ?", new String[]{date});

                // 👨‍🔬 Chèn dữ liệu giả
                float duration = 6.5f + (float) (Math.random() * 2.0f); // 6.5h đến 8.5h

                ContentValues values = new ContentValues();
                values.put("date", date);
                values.put("duration", duration);

                db.insert("sleep", null, values); // chèn dữ liệu mới
                cal.add(Calendar.DATE, 1);
            }

            db.setTransactionSuccessful();
        } finally {
            db.endTransaction();
            db.close();
        }
    }


}
