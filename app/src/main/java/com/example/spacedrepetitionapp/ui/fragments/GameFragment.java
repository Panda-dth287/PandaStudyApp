package com.example.spacedrepetitionapp.ui.fragments;
import android.database.Cursor;
import android.os.Bundle;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.fragment.app.Fragment;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.ImageView;

import com.bumptech.glide.Glide;
import com.example.spacedrepetitionapp.R;
import com.example.spacedrepetitionapp.database.DatabaseHelper;
import com.example.spacedrepetitionapp.models.Game;
import com.example.spacedrepetitionapp.ui.adapters.GameAdapter;
import com.google.firebase.auth.FirebaseAuth;

import java.util.ArrayList;
import java.util.List;

public class GameFragment extends Fragment {
    private RecyclerView rvGames;
    private GameAdapter gameAdapter;
    private DatabaseHelper databaseHelper;
    private ImageView ivGamePanda;
    private Cursor cursor;
    public GameFragment() {

    }

    @Override
    public View onCreateView(LayoutInflater inflater, ViewGroup container, Bundle savedInstanceState) {
        return inflater.inflate(R.layout.fragment_game, container, false);
    }

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        super.onViewCreated(view, savedInstanceState);
        findViews(view);
        initData();
    }
    private void findViews(View view){
        rvGames = view.findViewById(R.id.rvGames);
        rvGames.setLayoutManager(new LinearLayoutManager(getContext()));
        ivGamePanda = view.findViewById(R.id.ivGamePanda);
    }
    private void initData(){
        if(cursor != null && !cursor.isClosed()){
            cursor.close();
        }

        databaseHelper = DatabaseHelper.getInstance(requireContext());
        cursor = databaseHelper.getReadableDatabase().rawQuery("SELECT * FROM Game", null);
        List<Game> gameList = new ArrayList<>();
        if (cursor != null && cursor.moveToFirst()) {
            do {
                Game game = new Game(
                        cursor.getString(0), // gameId
                        cursor.getString(1), // gameName
                        cursor.getString(2)  // gameDesc
                );
                gameList.add(game);
            } while (cursor.moveToNext());
            cursor.close();
        }

        gameAdapter = new GameAdapter(gameList);
        rvGames.setAdapter(gameAdapter);

        Glide.with(this).load(R.drawable.panda_game).into(ivGamePanda);
    }
}