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
import android.view.View;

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
import com.example.spacedrepetitionapp.ui.fragments.GameFragment;
import com.example.spacedrepetitionapp.ui.fragments.HomeFragment;
import com.example.spacedrepetitionapp.ui.fragments.ProfileFragment;
import com.example.spacedrepetitionapp.ui.fragments.SearchFragment;
import com.example.spacedrepetitionapp.ui.fragments.ThongKeFragment;
import com.google.android.material.bottomnavigation.BottomNavigationView;
import com.google.android.material.button.MaterialButton;
import com.google.android.material.navigation.NavigationBarView;
import com.google.firebase.auth.FirebaseAuth;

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

    private void handleNotificationIntent(Intent intent) { //Hieu
        //Check xem intent co ma "OPEN_PROFILE" nhu ben NotificationReceiver gui toi hay khong?
        if (intent != null && "OPEN_PROFILE".equals(intent.getStringExtra("ACTION"))) {
            //Thuc hien chuyen TAB sang ProfileFragment, cap nhat trang thai icon tren BottomNav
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
        getSupportFragmentManager().beginTransaction().replace(R.id.fragment_container, new HomeFragment()).commit();//Khời tạo thì thay cái giao diện container trống không bằng fragment home
    }

    private void addEvents() {
        bottomNav.setOnItemSelectedListener(new NavigationBarView.OnItemSelectedListener() {
            @Override
            public boolean onNavigationItemSelected(@NonNull MenuItem item) {
                Fragment selected = null;
                int itemId = item.getItemId();

                //TÌm ra fragment được ấn và khởi tạo nó
                if (itemId == R.id.nav_home) {
                    selected = new HomeFragment();
                } else if (itemId == R.id.nav_search) {
                    selected = new SearchFragment();
                } else if (itemId == R.id.nav_profile) {
                    selected = new ProfileFragment();
                } else if (itemId == R.id.nav_thongke) {
                    selected = new ThongKeFragment();
                } else if (itemId == R.id.nav_game){
                    selected = new GameFragment();
                }

                if (selected != null) {
                    getSupportFragmentManager().beginTransaction().replace(R.id.fragment_container, selected).commit(); //thay cái giao diện container trống không bn fragment được chọn
                    return true;
                }
                return false;
            }
        });
    }
    private void requestPermissions(){ //Hieu
        //Check xem may co dang chay Android 13 (TIRAMISU) tro len hay khong
        if(Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU){
            //Check xem User da cho hien thong bao chua?
            if(ContextCompat.checkSelfPermission(this,
                    android.Manifest.permission.POST_NOTIFICATIONS)!= PackageManager.PERMISSION_GRANTED){
                //Hien bang thong bao cua he thong de xin quyen
                ActivityCompat.requestPermissions(this,
                        new String[]{Manifest.permission.POST_NOTIFICATIONS}, 101); //Ma xac nhan xin quyen
            }
        }
        //Check xem may co dang chay Android 12 (S) tro len hay khong
        if(Build.VERSION.SDK_INT >= Build.VERSION_CODES.S){
            AlarmManager am = (AlarmManager) getSystemService(Context.ALARM_SERVICE);
            //Check xem User da cap quyen dat bao thuc chinh xac chua?
            if(am!=null && !am.canScheduleExactAlarms()){
                //Hien hop thoai thong bao
                View dialogView = getLayoutInflater().inflate(R.layout.dialog_permission_alarm, null);
                AlertDialog.Builder builder = new AlertDialog.Builder(this);
                builder.setView(dialogView);
                builder.setCancelable(false);

                AlertDialog alertDialog = builder.create();
                if(alertDialog.getWindow() != null){
                    alertDialog.getWindow().setBackgroundDrawableResource(android.R.color.transparent);
                }

                MaterialButton btnLater = dialogView.findViewById(R.id.btnLater);
                MaterialButton btnGoToSettings = dialogView.findViewById(R.id.btnGoToSettings);

                btnLater.setOnClickListener(new View.OnClickListener() {
                    @Override
                    public void onClick(View v) {
                        alertDialog.dismiss();
                    }
                });

                btnGoToSettings.setOnClickListener(new View.OnClickListener() {
                    @Override
                    public void onClick(View v) {
                        alertDialog.dismiss();
                        Intent intent = new Intent(Settings.ACTION_REQUEST_SCHEDULE_EXACT_ALARM);
                        intent.setData(Uri.parse("package:" + getPackageName()));
                        startActivity(intent);
                    }
                });

                alertDialog.show();
            }
        }
    }
    private void syncMissingAudioFiles() {
        new Thread(() -> {//tạo 1 luồng phụ để tải file audio mỗi khi chạy app do không thể thực hiện thao tác trên lồng chính, tránh bị đơ giao diện
            try {
                SQLiteDatabase db = DatabaseHelper.getInstance(MainActivity.this).getReadableDatabase();//chỉ đọc
                // Lấy ID của user đang dùng app hiện tại
                String currentUserId = FirebaseAuth.getInstance().getUid();

                //Lấy ra thông tin cardId và audioUrl của các thẻ mà audioUrl không rỗng và không trống
                String query = "SELECT f.cardId, f.audioUrl FROM Flashcard f INNER JOIN Topic t ON f.topicId = t.topicId WHERE t.userId = ? AND f.audioUrl IS NOT NULL AND f.audioUrl != ''";

                Cursor cursor = db.rawQuery(query, new String[]{currentUserId});

                if (cursor.moveToFirst()) {
                    do {
                        String cardId = cursor.getString(0);
                        String audioUrl = cursor.getString(1);
                        File audioFile = new File(getFilesDir(), cardId + ".mp3");

                        if (!audioFile.exists()) {//nếu phát hiện file bi thiếu thì tải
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
            connection.setConnectTimeout(5000);//sau 5 giây mà không kết nối được thì hủy tác vụ
            connection.setReadTimeout(5000);//sau 5 giây mà không đọc được thì hủy tác vụ
            connection.connect();

            if (connection.getResponseCode() == HttpURLConnection.HTTP_OK) {//kết nối thành công
                InputStream input = connection.getInputStream(); //tạo luồng đọc dl
                FileOutputStream output = new FileOutputStream(audioFile);

                byte[] data = new byte[1024];
                int count; //số lượng thực tế các byte dl đc được mỗi lần
                while ((count = input.read(data)) != -1) {
                    output.write(data, 0, count); //ghi vào file cục bộ trong thiết bị
                }
                output.flush();
                output.close();
                input.close();
            }
        } catch (Exception e) {
            e.printStackTrace();
            if (audioFile.exists()) audioFile.delete();//xóa trong trường hợp việc tải xuống có vấn đề, ví dụ đang tải d mà mất magnj
        }
    }
}