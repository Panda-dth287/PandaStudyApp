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
import com.example.spacedrepetitionapp.services.SyncService;
import com.example.spacedrepetitionapp.ui.fragments.HomeFragment;
import com.example.spacedrepetitionapp.ui.fragments.ProfileFragment;
import com.example.spacedrepetitionapp.ui.fragments.SearchFragment;
import com.example.spacedrepetitionapp.ui.fragments.ThongKeFragment;
import com.google.android.material.bottomnavigation.BottomNavigationView;
import com.google.firebase.auth.FirebaseAuth;

public class MainActivity extends AppCompatActivity {
    private BottomNavigationView bottomNav;
    private boolean isSyncing = false;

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
        findViewsById();
        initData();
        addEvents();

        handleNotificationIntent(getIntent());
        startSilentSync();
    }

    private void handleNotificationIntent(Intent intent){
        if(intent != null && "OPEN_PROFILE".equals(intent.getStringExtra("ACTION"))){
            bottomNav.setSelectedItemId(R.id.nav_profile);
        }
    }
    private void refreshCurrentFragment(){
        Fragment current = getSupportFragmentManager().findFragmentById(R.id.fragment_container);
        if(current instanceof ProfileFragment){
            current.onResume();
        }
    }
    private void startSilentSync(){
        String userId = FirebaseAuth.getInstance().getUid();
        if(userId != null && !isSyncing){
            isSyncing = true;
            SyncService.pullDataSilent(userId, this, () -> {
                isSyncing = false;
                refreshCurrentFragment();
            });
        }
    }

    @Override
    protected void onNewIntent(Intent intent) {
        super.onNewIntent(intent);
        setIntent(intent); // App đang mở sẵn ở dưới nền, Override hàm này
        handleNotificationIntent(intent);
    }
    private void findViewsById(){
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
}