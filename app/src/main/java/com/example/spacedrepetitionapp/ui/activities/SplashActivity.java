package com.example.spacedrepetitionapp.ui.activities;

import android.content.Intent;
import android.os.Bundle;
import android.os.Handler;
import android.widget.ImageView; // Import thêm ImageView
import androidx.appcompat.app.AppCompatActivity;
import com.example.spacedrepetitionapp.R;
import com.bumptech.glide.Glide; // Import thư viện Glide
import com.google.firebase.auth.FirebaseAuth;

public class SplashActivity extends AppCompatActivity {
    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_splash);

        // 1. Tìm ImageView và Load ảnh GIF gấu trúc bằng Glide
        ImageView ivPanda = findViewById(R.id.iv_panda_eat);
        Glide.with(this).load(R.drawable.panda_load).into(ivPanda);

        // 2. Đợi 2.5 giây cho gấu múa rồi chuyển màn hình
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