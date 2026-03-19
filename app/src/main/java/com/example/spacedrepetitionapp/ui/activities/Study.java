package com.example.spacedrepetitionapp.ui.activities;

import android.database.Cursor;
import android.os.Bundle;

import androidx.activity.EdgeToEdge;
import androidx.appcompat.app.AppCompatActivity;
import androidx.core.graphics.Insets;
import androidx.core.view.ViewCompat;
import androidx.core.view.WindowInsetsCompat;

import com.example.spacedrepetitionapp.R;
import com.example.spacedrepetitionapp.database.DatabaseHelper;

public class Study extends AppCompatActivity {
    private String topicId;
    private DatabaseHelper databaseHelper;
    private Cursor cursor;
    private void findViews(){

    }
    private void initData(){
        topicId = getIntent().getStringExtra("topicId");
        databaseHelper = DatabaseHelper.getInstance(this);
        cursor = databaseHelper.getCardsByTopic(topicId);
    }
    private void addEvents(){

    }
    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        EdgeToEdge.enable(this);
        setContentView(R.layout.activity_study);
        ViewCompat.setOnApplyWindowInsetsListener(findViewById(R.id.fragment_profile), (v, insets) -> {
            Insets systemBars = insets.getInsets(WindowInsetsCompat.Type.systemBars());
            v.setPadding(systemBars.left, systemBars.top, systemBars.right, systemBars.bottom);
            return insets;
        });
        findViews();
        initData();
        addEvents();
    }
}