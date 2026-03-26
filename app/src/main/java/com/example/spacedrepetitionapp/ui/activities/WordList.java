package com.example.spacedrepetitionapp.ui.activities;

import android.content.Intent;
import android.database.Cursor;
import android.os.Bundle;
import android.view.View;
import android.widget.Button;
import androidx.appcompat.widget.Toolbar;

import androidx.activity.EdgeToEdge;
import androidx.appcompat.app.AppCompatActivity;
import androidx.core.graphics.Insets;
import androidx.core.view.ViewCompat;
import androidx.core.view.WindowInsetsCompat;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import com.example.spacedrepetitionapp.R;
import com.example.spacedrepetitionapp.database.DatabaseHelper;
import com.example.spacedrepetitionapp.ui.adapters.WordAdapter;
import com.google.firebase.auth.FirebaseAuth;

public class WordList extends AppCompatActivity {
    private Toolbar toolbar;
    private RecyclerView rvWords;
    private Button btnStudyNow;
    private DatabaseHelper databaseHelper;
    private WordAdapter wordAdapter;
    private Cursor cursor;
    private String topicId, topicName;
    private void findViews(){
        toolbar = findViewById(R.id.toolbar);
        rvWords = findViewById(R.id.rvWords);
        btnStudyNow = findViewById(R.id.btnStudyNow);

        rvWords.setLayoutManager(new LinearLayoutManager(this));
    }
    private void initData(){
        topicId = getIntent().getStringExtra("topicId");
        topicName = getIntent().getStringExtra("topicName");

        if(topicName!=null){
            toolbar.setTitle("Chủ đề: " + topicName);
        }

        databaseHelper = DatabaseHelper.getInstance(this);
        String currentUserId = FirebaseAuth.getInstance().getUid();
        cursor = databaseHelper.getCardsByTopic(topicId, currentUserId);

        wordAdapter = new WordAdapter(cursor);
        rvWords.setAdapter(wordAdapter);
    }
    private void addEvents(){
        toolbar.setNavigationOnClickListener(v->finish());
        btnStudyNow.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                Intent intent = new Intent(WordList.this, com.example.spacedrepetitionapp.ui.activities.Study.class);
                intent.putExtra("topicId", topicId);
                intent.putExtra("topicName", topicName);
                startActivity(intent);
            }
        });
    }
    @Override
    public void onDestroy(){
        super.onDestroy();
        if(cursor != null && !cursor.isClosed()){
            cursor.close();
        }
    }
    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        EdgeToEdge.enable(this);
        setContentView(R.layout.activity_word_list);
        ViewCompat.setOnApplyWindowInsetsListener(findViewById(R.id.word_list_activity), (v, insets) -> {
            Insets systemBars = insets.getInsets(WindowInsetsCompat.Type.systemBars());
            v.setPadding(systemBars.left, systemBars.top, systemBars.right, systemBars.bottom);
            return insets;
        });
        findViews();
        initData();
        addEvents();
    }
}