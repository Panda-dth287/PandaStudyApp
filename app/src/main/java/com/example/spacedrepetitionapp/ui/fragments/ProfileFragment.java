package com.example.spacedrepetitionapp.ui.fragments;

import android.content.Intent;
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

public class ProfileFragment extends Fragment {
    private TextView tvTotalDue;
    private Button btnStudyAll;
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
        btnStudyAll = view.findViewById(R.id.btnStudyAll);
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
        int count = DatabaseHelper.getInstance(getContext()).getDueCardsCount("user_01");
        if(tvTotalDue != null){
            tvTotalDue.setText(count + " từ");
        }
    }
}