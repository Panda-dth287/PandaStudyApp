package com.example.spacedrepetitionapp.ui.activities;

import android.content.Intent;
import android.os.Bundle;

import androidx.activity.EdgeToEdge;
import androidx.appcompat.app.AppCompatActivity;
import androidx.core.graphics.Insets;
import androidx.core.view.ViewCompat;
import androidx.core.view.WindowInsetsCompat;
import androidx.fragment.app.Fragment;

import com.example.spacedrepetitionapp.R;
import com.example.spacedrepetitionapp.ui.fragments.HomeFragment;
import com.example.spacedrepetitionapp.ui.fragments.ProfileFragment;
import com.example.spacedrepetitionapp.ui.fragments.SearchFragment;
import com.example.spacedrepetitionapp.ui.fragments.ThongKeFragment;
import com.google.android.material.bottomnavigation.BottomNavigationView;

public class MainActivity extends AppCompatActivity {
    private BottomNavigationView bottomNav;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        EdgeToEdge.enable(this);
        setContentView(R.layout.activity_main);
        ViewCompat.setOnApplyWindowInsetsListener(findViewById(R.id.main_activity), (v, insets) -> {
            Insets systemBars = insets.getInsets(WindowInsetsCompat.Type.systemBars());
            v.setPadding(systemBars.left, systemBars.top, systemBars.right, systemBars.bottom);
            return insets;
        });

        findViews();
        initData();
        addEvents();

        // Xử lý nếu được mở từ Thông báo (Notification)
        handleNotificationIntent(getIntent());
        //Tải các file mp3 của các từ có link nhưng không có file (Ví dụ khi ta chuyern thiết bị, vẫn còn link nhưng máy không có mp3 hoặc dùng cho 150 từ mẫu.)
        syncMissingAudioFiles();
    }

    private void handleNotificationIntent(Intent intent){
        if(intent != null && "OPEN_PROFILE".equals(intent.getStringExtra("ACTION"))){
            bottomNav.setSelectedItemId(R.id.nav_profile);
        }
    }

    @Override
    protected void onNewIntent(Intent intent) {
        super.onNewIntent(intent);
        setIntent(intent); // App đang mở sẵn ở dưới nền, Override hàm này
        handleNotificationIntent(intent);
    }

    private void findViews(){
        bottomNav = findViewById(R.id.bottom_navigation);
    }

    private void initData(){
        getSupportFragmentManager().beginTransaction().replace(R.id.fragment_container, new HomeFragment()).commit();
    }

    private void addEvents(){
        bottomNav.setOnItemSelectedListener(item -> {
            Fragment selected = null;
            int itemId = item.getItemId();
            if(itemId == R.id.nav_home){
                selected = new HomeFragment();
            }
            else if(itemId == R.id.nav_search){
                selected = new SearchFragment();
            }
            else if(itemId == R.id.nav_profile){
                selected = new ProfileFragment();
            }
            else if(itemId == R.id.nav_thongke){
                selected = new ThongKeFragment();
            }

            if(selected != null){
                getSupportFragmentManager().beginTransaction().replace(R.id.fragment_container, selected).commit();
                return true;
            }
            return false;
        });
    }

    // Hàm này sẽ chạy một luồng ngầm (Background Thread) để không làm đơ giao diện chính
    private void syncMissingAudioFiles() {
        new Thread(() -> {
            try {
                android.database.sqlite.SQLiteDatabase db =
                        com.example.spacedrepetitionapp.database.DatabaseHelper.getInstance(this).getReadableDatabase();

                // Lệnh SQL thần thánh: Chỉ lấy những từ CÓ link audio nhưng url không bị rỗng
                android.database.Cursor cursor = db.rawQuery(
                        "SELECT cardId, audioUrl FROM Flashcard WHERE audioUrl IS NOT NULL AND audioUrl != ''", null);

                if (cursor.moveToFirst()) {
                    do {
                        String cardId = cursor.getString(0);
                        String audioUrl = cursor.getString(1);
                        java.io.File audioFile = new java.io.File(getFilesDir(), cardId + ".mp3");

                        // Chỉ tải nếu trong máy CHƯA CÓ file mp3 này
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

    // Hàm tải file đồng bộ (Chạy tuần tự từng file để không làm quá tải RAM và Mạng)
    private void downloadAudioSync(String audioUrl, java.io.File audioFile) {
        try {
            String secureUrl = audioUrl.replace("http://", "https://");
            java.net.URL url = new java.net.URL(secureUrl);
            java.net.HttpURLConnection connection = (java.net.HttpURLConnection) url.openConnection();
            // Cài đặt thời gian timeout để nếu đứt mạng thì bỏ qua tải từ khác
            connection.setConnectTimeout(5000);
            connection.setReadTimeout(5000);
            connection.connect();

            if (connection.getResponseCode() == java.net.HttpURLConnection.HTTP_OK) {
                java.io.InputStream input = connection.getInputStream();
                java.io.FileOutputStream output = new java.io.FileOutputStream(audioFile);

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
            // Nếu lỗi (như link chết), xóa file rác (nếu có) để lần sau tải lại
            if(audioFile.exists()) audioFile.delete();
        }
    }
}