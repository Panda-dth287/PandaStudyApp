package com.example.spacedrepetitionapp.ui.activities;

import android.Manifest;
import android.app.AlarmManager;
import android.app.AlertDialog;
import android.content.Context;
import android.content.Intent;
import android.content.pm.PackageManager;
import android.database.Cursor;
import android.database.sqlite.SQLiteDatabase;
import android.net.Uri;
import android.os.Build;
import android.os.Bundle;
import android.provider.Settings;
import android.view.MenuItem;

import androidx.activity.EdgeToEdge;
import androidx.annotation.NonNull;
import androidx.appcompat.app.AppCompatActivity;
import androidx.core.app.ActivityCompat;
import androidx.core.content.ContextCompat;
import androidx.core.graphics.Insets;
import androidx.core.view.ViewCompat;
import androidx.core.view.WindowInsetsCompat;
import androidx.fragment.app.Fragment;

import com.example.spacedrepetitionapp.R;
import com.example.spacedrepetitionapp.database.DatabaseHelper;
import com.example.spacedrepetitionapp.ui.fragments.HomeFragment;
import com.example.spacedrepetitionapp.ui.fragments.ProfileFragment;
import com.example.spacedrepetitionapp.ui.fragments.SearchFragment;
import com.example.spacedrepetitionapp.ui.fragments.ThongKeFragment;
import com.google.android.material.bottomnavigation.BottomNavigationView;
import com.google.android.material.navigation.NavigationBarView;

import java.io.File;
import java.io.FileOutputStream;
import java.io.InputStream;
import java.net.HttpURLConnection;
import java.net.URL;

public class MainActivity extends AppCompatActivity {
    private BottomNavigationView bottomNav;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        EdgeToEdge.enable(this);
        setContentView(R.layout.activity_main);

        ViewCompat.setOnApplyWindowInsetsListener(findViewById(R.id.main_activity), (v, insets) -> {
            Insets systemBars = insets.getInsets(WindowInsetsCompat.Type.systemBars());
            v.setPadding(systemBars.left, 0, systemBars.right, 0);
            if (bottomNav != null) {
                bottomNav.setPadding(0, 0, 0, systemBars.bottom);
            }
            return insets;
        });

        findViews();
        initData();
        addEvents();
        requestPermissions();

        handleNotificationIntent(getIntent());
        syncMissingAudioFiles();
    }

    private void handleNotificationIntent(Intent intent) {
        if (intent != null && "OPEN_PROFILE".equals(intent.getStringExtra("ACTION"))) {
            bottomNav.setSelectedItemId(R.id.nav_profile);
        }
    }

    @Override
    protected void onNewIntent(Intent intent) {
        super.onNewIntent(intent);
        setIntent(intent);
        handleNotificationIntent(intent);
    }

    private void findViews() {
        bottomNav = findViewById(R.id.bottom_navigation);
    }

    private void initData() {
        getSupportFragmentManager().beginTransaction().replace(R.id.fragment_container, new HomeFragment()).commit();
    }

    private void addEvents() {
        bottomNav.setOnItemSelectedListener(new NavigationBarView.OnItemSelectedListener() {
            @Override
            public boolean onNavigationItemSelected(@NonNull MenuItem item) {
                Fragment selected = null;
                int itemId = item.getItemId();

                if (itemId == R.id.nav_home) {
                    selected = new HomeFragment();
                } else if (itemId == R.id.nav_search) {
                    selected = new SearchFragment();
                } else if (itemId == R.id.nav_profile) {
                    selected = new ProfileFragment();
                } else if (itemId == R.id.nav_thongke) {
                    selected = new ThongKeFragment();
                }

                if (selected != null) {
                    getSupportFragmentManager().beginTransaction().replace(R.id.fragment_container, selected).commit();
                    return true;
                }
                return false;
            }
        });
    }
    private void requestPermissions(){
        if(Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU){
            if(ContextCompat.checkSelfPermission(this, android.Manifest.permission.POST_NOTIFICATIONS)!= PackageManager.PERMISSION_GRANTED){
                ActivityCompat.requestPermissions(this, new String[]{Manifest.permission.POST_NOTIFICATIONS}, 101);
            }
        }
        if(Build.VERSION.SDK_INT >= Build.VERSION_CODES.S){
            AlarmManager am = (AlarmManager) getSystemService(Context.ALARM_SERVICE);
            if(am!=null && !am.canScheduleExactAlarms()){
                new AlertDialog.Builder(this).setTitle("Thiết lập thông báo học tập").
                        setMessage("Để app nhắc học đúng giờ, hãy gạt nút 'Cho phép' ở trang tiếp theo nhé!").
                        setCancelable(false).setPositiveButton("Đi thôi", ((dialog, which) -> {
                            Intent intent = new Intent(Settings.ACTION_REQUEST_SCHEDULE_EXACT_ALARM);
                            intent.setData(Uri.parse("package:" + getPackageName()));
                            startActivity(intent);
                        })).setNegativeButton("Để sau", null).show();
            }
        }
    }
    private void syncMissingAudioFiles() {
        new Thread(() -> {
            try {
                SQLiteDatabase db = DatabaseHelper.getInstance(MainActivity.this).getReadableDatabase();

                Cursor cursor = db.rawQuery(
                        "SELECT cardId, audioUrl FROM Flashcard WHERE audioUrl IS NOT NULL AND audioUrl != ''", null);

                if (cursor.moveToFirst()) {
                    do {
                        String cardId = cursor.getString(0);
                        String audioUrl = cursor.getString(1);
                        File audioFile = new File(getFilesDir(), cardId + ".mp3");

                        if (!audioFile.exists()) {
                            downloadAudioSync(audioUrl, audioFile);
                        }
                    } while (cursor.moveToNext());
                }
                cursor.close();
            } catch (Exception e) {
                e.printStackTrace();
            }
        }).start();
    }

    private void downloadAudioSync(String audioUrl, File audioFile) {
        try {
            String secureUrl = audioUrl.replace("http://", "https://");
            URL url = new URL(secureUrl);
            HttpURLConnection connection = (HttpURLConnection) url.openConnection();
            connection.setConnectTimeout(5000);
            connection.setReadTimeout(5000);
            connection.connect();

            if (connection.getResponseCode() == HttpURLConnection.HTTP_OK) {
                InputStream input = connection.getInputStream();
                FileOutputStream output = new FileOutputStream(audioFile);

                byte[] data = new byte[1024];
                int count;
                while ((count = input.read(data)) != -1) {
                    output.write(data, 0, count);
                }
                output.flush();
                output.close();
                input.close();
            }
        } catch (Exception e) {
            e.printStackTrace();
            if (audioFile.exists()) audioFile.delete();
        }
    }
}