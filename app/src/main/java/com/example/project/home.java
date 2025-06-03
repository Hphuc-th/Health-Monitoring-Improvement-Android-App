package com.example.project;

import android.graphics.Color;
import android.graphics.drawable.TransitionDrawable;
import android.media.AudioManager;
import android.media.MediaPlayer;
import android.os.Bundle;
import android.os.Handler;
import android.text.Editable;
import android.text.TextWatcher;
import android.widget.Button;
import android.widget.EditText;
import android.widget.FrameLayout;
import android.widget.ImageView;
import android.widget.SeekBar;
import android.widget.TextView;
import android.widget.Toast;

import androidx.appcompat.app.AppCompatActivity;
import androidx.cardview.widget.CardView;
import androidx.core.content.ContextCompat;

import com.bumptech.glide.Glide;
import com.example.project.JamendoApi;
import com.example.project.Track;
import com.github.mikephil.charting.charts.BarChart;
import com.github.mikephil.charting.charts.PieChart;
import com.github.mikephil.charting.data.BarData;
import com.github.mikephil.charting.data.BarDataSet;
import com.github.mikephil.charting.data.BarEntry;
import com.github.mikephil.charting.data.PieData;
import com.github.mikephil.charting.data.PieDataSet;
import com.github.mikephil.charting.data.PieEntry;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

public class home extends AppCompatActivity {
    private int currentTrackIndex = 0;
    private boolean isPlaying = true;
    private MediaPlayer mediaPlayer;
    private SeekBar seekBar;
    private TextView tvCurrentTime, tvTotalDuration;
    private List<Track> trackList = new ArrayList<>(); // ✅ lưu danh sách bài hát

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_home);

        // Load ảnh tĩnh
        loadImage(R.id.rcx11dlm7acp, "https://figma-alpha-api.s3.us-west-2.amazonaws.com/images/757fbe1d-dbe0-42c5-b235-f05c070e2a29");
        loadImage(R.id.rowsxmfom8m9, "https://figma-alpha-api.s3.us-west-2.amazonaws.com/images/50b84095-1b43-43f4-9d07-f0191ea8a231");
        loadImage(R.id.r6o3g3kmue9p, "https://figma-alpha-api.s3.us-west-2.amazonaws.com/images/9fd92ea3-6821-4365-910b-0fdf7136423f");
        loadImage(R.id.rcsf7132kocp, "https://figma-alpha-api.s3.us-west-2.amazonaws.com/images/56c717fd-0ebb-4ecd-887e-9e5703a547dc");
        loadImage(R.id.r87jxozk86sd, "https://figma-alpha-api.s3.us-west-2.amazonaws.com/images/19a02c38-fc9e-4c71-9786-3725db697ba5");

        // Text input
        EditText editText1 = findViewById(R.id.rx419djg29l8);
        editText1.addTextChangedListener(new TextWatcher() {
            @Override public void beforeTextChanged(CharSequence s, int start, int count, int after) {}
            @Override public void onTextChanged(CharSequence s, int start, int before, int count) {}
            @Override public void afterTextChanged(Editable s) {}
        });

        setupBarChart();
        setupPieChart();

        findViewById(R.id.NotificationButton).setOnClickListener(v -> System.out.println("Pressed"));
        findViewById(R.id.Viewmore).setOnClickListener(v -> System.out.println("Pressed"));

        FrameLayout container = findViewById(R.id.musicCardContainer);
        TransitionDrawable transition = (TransitionDrawable) ContextCompat.getDrawable(this, R.drawable.transient_background);
        if (transition != null) {
            container.setBackground(transition);

            int duration = 1500;
            Handler handler = new Handler();
            Runnable colorLoop = new Runnable() {
                boolean reversed = false;

                @Override
                public void run() {
                    if (!reversed) {
                        transition.startTransition(duration);
                    } else {
                        transition.reverseTransition(duration);
                    }
                    reversed = !reversed;
                    handler.postDelayed(this, duration);
                }
            };
            handler.post(colorLoop);
        }

        // Init
        seekBar = findViewById(R.id.seekBar);
        tvCurrentTime = findViewById(R.id.tvCurrentTime);
        tvTotalDuration = findViewById(R.id.tvTotalDuration);

        // Media player
        AudioManager audioManager = (AudioManager) getSystemService(AUDIO_SERVICE);
        if (audioManager != null) {
            audioManager.setStreamVolume(AudioManager.STREAM_MUSIC,
                    audioManager.getStreamMaxVolume(AudioManager.STREAM_MUSIC), 0);
        }
        mediaPlayer = new MediaPlayer();

        // Nút chọn bài hát
        Button btnChooseSong = findViewById(R.id.btnChooseSong);
        btnChooseSong.setOnClickListener(v -> showPlaylistDialog());
        ImageView btnPlayPause = findViewById(R.id.btnPlayPause);
        ImageView btnNext = findViewById(R.id.btnNext);
        ImageView btnPrev = findViewById(R.id.btnPrev);

// Nút Play/Pause
        btnPlayPause.setOnClickListener(v -> {
            if (mediaPlayer.isPlaying()) {
                mediaPlayer.pause();
                btnPlayPause.setBackgroundResource(R.drawable.play_song); // ✅ icon dạng PNG tròn
                isPlaying = false;
            } else {
                mediaPlayer.start();
                btnPlayPause.setBackgroundResource(R.drawable.pause_song); // ✅ trở lại ảnh gốc XML
                isPlaying = true;
            }
        });

// Nút Next
        btnNext.setOnClickListener(v -> {
            if (trackList != null && !trackList.isEmpty()) {
                currentTrackIndex = (currentTrackIndex + 1) % trackList.size();
                playTrack(trackList.get(currentTrackIndex));
                isPlaying = true;
            }
        });

// Nút Previous
        btnPrev.setOnClickListener(v -> {
            if (trackList != null && !trackList.isEmpty()) {
                currentTrackIndex = (currentTrackIndex - 1 + trackList.size()) % trackList.size();
                playTrack(trackList.get(currentTrackIndex));
                isPlaying = true;
            }
        });

        // Tải và phát bài đầu tiên
        if (!trackList.isEmpty()) {
            playTrack(trackList.get(currentTrackIndex));
        } else {
            loadSongFromJamendo();
        }

    }

    private void loadImage(int imageViewId, String url) {
        Glide.with(this).load(url).into((ImageView) findViewById(imageViewId));
    }

    private void setupBarChart() {
        BarChart barChart = findViewById(R.id.singleBarChart);
        List<BarEntry> entries = new ArrayList<>();
        entries.add(new BarEntry(0f, 70f));
        BarDataSet dataSet = new BarDataSet(entries, "");
        dataSet.setColor(Color.parseColor("#BF72EF"));
        dataSet.setValueTextColor(Color.WHITE);
        dataSet.setValueTextSize(14f);
        BarData barData = new BarData(dataSet);
        barData.setBarWidth(0.5f);
        barChart.setData(barData);
        barChart.getDescription().setEnabled(false);
        barChart.getLegend().setEnabled(false);
        barChart.getXAxis().setEnabled(false);
        barChart.getAxisLeft().setEnabled(false);
        barChart.getAxisRight().setEnabled(false);
        barChart.setScaleEnabled(false);
        barChart.setTouchEnabled(false);
        barChart.invalidate();
    }

    private void setupPieChart() {
        PieChart pieChart = findViewById(R.id.bmiPieChart);
        float value = 20.1f;
        float remaining = 100f - value;
        List<PieEntry> entries = new ArrayList<>();
        entries.add(new PieEntry(value, ""));
        entries.add(new PieEntry(remaining, ""));
        PieDataSet dataSet = new PieDataSet(entries, "");
        dataSet.setColors(Color.parseColor("#BF72EF"), Color.parseColor("#FFFFFF"));
        dataSet.setValueTextColor(android.R.color.white);
        dataSet.setValueTextSize(18f);
        PieData data = new PieData(dataSet);
        pieChart.setData(data);
        pieChart.getDescription().setEnabled(false);
        pieChart.setDrawHoleEnabled(false);
        pieChart.getLegend().setEnabled(false);
        pieChart.invalidate();
    }

    private void loadSongFromJamendo() {
        JamendoApi.fetchTracks(new JamendoApi.Callback() {
            @Override
            public void onSuccess(List<Track> tracks) {
                if (tracks == null || tracks.isEmpty()) return;

                trackList.clear();
                trackList.addAll(tracks);

                playTrack(trackList.get(0));
            }

            @Override
            public void onFailure(Exception e) {
                Toast.makeText(home.this, "Không thể tải danh sách bài hát", Toast.LENGTH_SHORT).show();
            }
        });
    }

    private void showPlaylistDialog() {
        if (trackList == null || trackList.isEmpty()) {
            Toast.makeText(this, "Danh sách bài hát đang tải...", Toast.LENGTH_SHORT).show();
            return;
        }

        String[] songTitles = new String[trackList.size()];
        for (int i = 0; i < trackList.size(); i++) {
            songTitles[i] = trackList.get(i).name + " - " + trackList.get(i).artist;
        }

        new androidx.appcompat.app.AlertDialog.Builder(this)
                .setTitle("Chọn bài hát")
                .setItems(songTitles, (dialog, which) -> playTrack(trackList.get(which)))
                .setNegativeButton("Huỷ", null)
                .show();
    }

    private void playTrack(Track track) {
        try {
            ((TextView) findViewById(R.id.tvSongName)).setText(track.name);
            ((TextView) findViewById(R.id.tvSongSinger)).setText(track.artist);
            Glide.with(this).load(track.albumImage).into((ImageView) findViewById(R.id.ivAlbumArt));

            mediaPlayer.reset();
            mediaPlayer.setDataSource(track.audioUrl);
            mediaPlayer.prepareAsync();
            mediaPlayer.setOnPreparedListener(mp -> {
                mp.start();
                seekBar.setMax(mp.getDuration());
                tvTotalDuration.setText(formatTime(mp.getDuration()));
                updateSeekBar();
            });

            mediaPlayer.setVolume(1.0f, 1.0f);
            seekBar.setMax(mediaPlayer.getDuration());
            tvTotalDuration.setText(formatTime(mediaPlayer.getDuration()));
            updateSeekBar();

            seekBar.setOnSeekBarChangeListener(new SeekBar.OnSeekBarChangeListener() {
                @Override public void onProgressChanged(SeekBar seekBar, int progress, boolean fromUser) {
                    if (fromUser) {
                        mediaPlayer.seekTo(progress);
                        tvCurrentTime.setText(formatTime(progress));
                    }
                }
                @Override public void onStartTrackingTouch(SeekBar seekBar) {}
                @Override public void onStopTrackingTouch(SeekBar seekBar) {}
            });

        } catch (Exception e) {
            e.printStackTrace();
            Toast.makeText(this, "Không thể phát bài hát", Toast.LENGTH_SHORT).show();
        }
    }

    private void updateSeekBar() {
        Handler handler = new Handler();
        Runnable runnable = new Runnable() {
            @Override
            public void run() {
                if (mediaPlayer != null && mediaPlayer.isPlaying()) {
                    int pos = mediaPlayer.getCurrentPosition();
                    seekBar.setProgress(pos);
                    tvCurrentTime.setText(formatTime(pos));
                    handler.postDelayed(this, 500);
                }
            }
        };
        handler.post(runnable);
    }

    private String formatTime(int millis) {
        int minutes = (millis / 1000) / 60;
        int seconds = (millis / 1000) % 60;
        return String.format(Locale.getDefault(), "%02d:%02d", minutes, seconds);
    }

    @Override
    protected void onDestroy() {
        if (mediaPlayer != null) {
            mediaPlayer.release();
            mediaPlayer = null;
        }
        super.onDestroy();
    }
}
