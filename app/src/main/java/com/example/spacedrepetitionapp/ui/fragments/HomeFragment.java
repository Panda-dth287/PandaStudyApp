package com.example.spacedrepetitionapp.ui.fragments;

import android.database.Cursor;
import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.fragment.app.Fragment;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import com.example.spacedrepetitionapp.R;
import com.example.spacedrepetitionapp.database.DatabaseHelper;
import com.example.spacedrepetitionapp.ui.adapters.TopicAdapter;

public class HomeFragment extends Fragment {
    private RecyclerView rvTopics;
    private TopicAdapter topicAdapter;
    private DatabaseHelper databaseHelper;
    private Cursor cursor;

    public HomeFragment() {
    }

    public void findViews(View view){
        rvTopics = view.findViewById(R.id.rvTopics);
        rvTopics.setLayoutManager(new LinearLayoutManager(getContext()));
    }

    public void initData(){
        databaseHelper = DatabaseHelper.getInstance(requireContext());
        cursor = databaseHelper.getReadableDatabase().rawQuery("SELECT * FROM Topic", null);

        topicAdapter = new TopicAdapter(cursor);
        rvTopics.setAdapter(topicAdapter);
    }

    @Override
    public void onDestroyView(){
        super.onDestroyView();
        if(cursor != null && !cursor.isClosed()){
            cursor.close();
        }
    }

    @Override
    public View onCreateView(LayoutInflater inflater, ViewGroup container, Bundle savedInstanceState) {
        return inflater.inflate(R.layout.fragment_home, container, false);
    }

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        super.onViewCreated(view, savedInstanceState);
        findViews(view);
        initData();
    }

}