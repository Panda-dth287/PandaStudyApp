package com.example.spacedrepetitionapp.ui.fragments;

import android.content.Intent;
import android.database.Cursor;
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
import com.example.spacedrepetitionapp.services.SyncService;
import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.auth.FirebaseUser;

public class ProfileFragment extends Fragment {
    private TextView tvTotalDue, tvUserName, tvUserEmail;
    private Button btnStudyAll, btnLogout, btnSyncNow;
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
        btnStudyAll = view.findViewById(R.id.btnStudyAll);
        btnLogout = view.findViewById(R.id.btnLogout);
        btnSyncNow = view.findViewById(R.id.btnSyncNow);
    }

    public void addEvents(){
        btnStudyAll.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                Intent intent = new Intent(getActivity(), com.example.spacedrepetitionapp.ui.activities.Study.class);
                intent.putExtra("MODE", "REVIEW_ALL");
                startActivity(intent);
            }
        });
        btnLogout.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                FirebaseAuth.getInstance().signOut();
                Intent intent = new Intent(getActivity(), com.example.spacedrepetitionapp.ui.activities.DangNhap.class);
                startActivity(intent);
                getActivity().finish();
            }
        });
        btnSyncNow.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                FirebaseUser user = FirebaseAuth.getInstance().getCurrentUser();
                if(user != null){
                    SyncService.pullAllDataFromCloud(user.getUid(), getContext());
                    onResume();
                }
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