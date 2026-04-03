package com.example.spacedrepetitionapp.ui.activities;

import android.content.Intent;
import android.os.Bundle;
import android.os.Handler;
import android.widget.ImageView;

import androidx.appcompat.app.AppCompatActivity;

import com.bumptech.glide.Glide;
import com.example.spacedrepetitionapp.R;
import com.google.firebase.auth.FirebaseAuth;

public class SplashActivity extends AppCompatActivity {
    private ImageView ivPanda;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_splash);

        findViews();
        setupSplashScreen();
    }

    private void findViews() {
        ivPanda = findViewById(R.id.iv_panda_eat);
    }

    private void setupSplashScreen() {
        Glide.with(this).load(R.drawable.panda_load).into(ivPanda);

        new Handler().postDelayed(() -> {
            if (FirebaseAuth.getInstance().getCurrentUser() != null) {
                startActivity(new Intent(SplashActivity.this, MainActivity.class));
            } else {
                startActivity(new Intent(SplashActivity.this, DangNhap.class));
            }
            finish();
        }, 2500);
    }
}