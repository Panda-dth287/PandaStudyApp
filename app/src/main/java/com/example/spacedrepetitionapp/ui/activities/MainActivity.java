package com.example.spacedrepetitionapp.ui.activities;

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
import com.google.android.material.bottomnavigation.BottomNavigationView;

public class MainActivity extends AppCompatActivity {
    private BottomNavigationView bottomNav;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        EdgeToEdge.enable(this);
        setContentView(R.layout.activity_main);
        ViewCompat.setOnApplyWindowInsetsListener(findViewById(R.id.main), (v, insets) -> {
            Insets systemBars = insets.getInsets(WindowInsetsCompat.Type.systemBars());
            v.setPadding(systemBars.left, systemBars.top, systemBars.right, systemBars.bottom);
            return insets;
        });
        findViewsById();
        initData();
        addEvents();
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
                android.content.Intent intent = new android.content.Intent(MainActivity.this, thongke.class);
                startActivity(intent);
                return true;
            }

            if(selected != null){
                getSupportFragmentManager().beginTransaction().replace(R.id.fragment_container, selected).commit();
                return true;
            }
            return false;
        });
    }
}