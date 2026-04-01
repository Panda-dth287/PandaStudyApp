package com.example.spacedrepetitionapp.ui.fragments;

import android.content.Intent;
import android.database.Cursor;
import android.database.sqlite.SQLiteDatabase;
import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.Button;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.core.graphics.Insets;
import androidx.core.view.ViewCompat;
import androidx.core.view.WindowInsetsCompat;
import androidx.fragment.app.Fragment;

import com.example.spacedrepetitionapp.R;
import com.example.spacedrepetitionapp.database.DatabaseHelper;
import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.auth.FirebaseUser;

public class ProfileFragment extends Fragment {
    private TextView tvTotalDue, tvUserName, tvUserEmail;
    private Button btnReviewAll, btnLogout;
    private View view;

    public ProfileFragment() {

    }

    @Override
    public View onCreateView(LayoutInflater inflater, ViewGroup container, Bundle savedInstanceState) {
        view =  inflater.inflate(R.layout.fragment_profile, container, false);
        return view;
    }

    public void findViews(){
        tvTotalDue = view.findViewById(R.id.tvTotalDue);
        tvUserName = view.findViewById(R.id.tvUserName);
        tvUserEmail = view.findViewById(R.id.tvUserEmail);
        btnReviewAll = view.findViewById(R.id.btnReviewAll);
        btnLogout = view.findViewById(R.id.btnLogout);
    }

    public void addEvents(){
        btnReviewAll.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                Intent intent = new Intent(getActivity(), com.example.spacedrepetitionapp.ui.activities.QuizReview.class);
                startActivity(intent);
            }
        });
        btnLogout.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                FirebaseUser currentUser = FirebaseAuth.getInstance().getCurrentUser();
                if(currentUser != null){
                    String userId = currentUser.getUid();
                    SQLiteDatabase db = DatabaseHelper.getInstance(getContext()).getWritableDatabase();
                    db.delete("Flashcard", "cardId IN (SELECT cardId FROM UserProgress WHERE userId = ?)", new String[]{userId});
                    db.delete("UserProgress", "userId = ?", new String[]{userId});
                    db.delete("Topic", "userId = ?", new String[]{userId});
                }

                FirebaseAuth.getInstance().signOut();
                Intent intent = new Intent(getActivity(), com.example.spacedrepetitionapp.ui.activities.DangNhap.class);
                startActivity(intent);
                getActivity().finish();
            }
        });
    }

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        super.onViewCreated(view, savedInstanceState);
        ViewCompat.setOnApplyWindowInsetsListener(view.findViewById(R.id.fragment_profile), (v, insets) -> {
            Insets systemBars = insets.getInsets(WindowInsetsCompat.Type.systemBars());
            v.setPadding(systemBars.left, systemBars.top, systemBars.right, systemBars.bottom);
            return insets;
        });
        findViews();
        addEvents();
    }
    @Override
    public void onResume(){
        super.onResume();
        FirebaseUser fbu = FirebaseAuth.getInstance().getCurrentUser();
        if(fbu != null){
            String uid = fbu.getUid();
            if(tvUserEmail != null){
                tvUserEmail.setText(fbu.getEmail());
            }

            Cursor cursor = DatabaseHelper.getInstance(getContext()).getUserById(uid);
            if(cursor != null && cursor.moveToFirst()){
                int nameIndex = cursor.getColumnIndex("username");
                if(nameIndex != -1){
                    String name = cursor.getString(nameIndex);
                    tvUserName.setText(name);
                }
                cursor.close();
            }
            int count = DatabaseHelper.getInstance(getContext()).getDueCardsCount(uid);
            if(tvTotalDue != null){
                tvTotalDue.setText(count + " từ");
            }
        }
    }
}