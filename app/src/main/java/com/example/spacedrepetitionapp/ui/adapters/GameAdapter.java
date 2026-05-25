package com.example.spacedrepetitionapp.ui.adapters;

import android.content.Intent;
import android.database.Cursor;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.TextView;
import android.widget.Toast;

import androidx.annotation.NonNull;
import androidx.recyclerview.widget.RecyclerView;

import com.example.spacedrepetitionapp.R;
import com.example.spacedrepetitionapp.database.DatabaseHelper;
import com.example.spacedrepetitionapp.ui.activities.Hangman;
import com.example.spacedrepetitionapp.ui.activities.Millionaire;
import com.example.spacedrepetitionapp.utils.PandaSnackbar;
import com.google.firebase.auth.FirebaseAuth;

public class GameAdapter extends RecyclerView.Adapter<GameAdapter.GameViewHolder>{
    private Cursor cursor;
    public GameAdapter(Cursor cursor){
        this.cursor = cursor;
    }
    @NonNull
    @Override
    public GameViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        View view = LayoutInflater.from(parent.getContext()).inflate(R.layout.item_game, parent, false);
        return new GameViewHolder(view);
    }

    @Override
    public void onBindViewHolder(@NonNull GameViewHolder holder, int position) {
        if(cursor != null && cursor.moveToPosition(position)){
            bindData(holder, position);
            addEvents(holder);
        }
    }

    @Override
    public int getItemCount() {
        return (cursor != null) ? cursor.getCount() : 0;
    }
    private void bindData(GameViewHolder holder, int position){
        String name = cursor.getString(cursor.getColumnIndexOrThrow("gameName"));
        String desc = cursor.getString(cursor.getColumnIndexOrThrow("gameDesc"));
        holder.tvGameName.setText(name);
        holder.tvGameDesc.setText(desc);
    }
    private void addEvents(GameViewHolder holder){
        holder.itemView.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                int position = holder.getAdapterPosition();
                if (cursor != null && cursor.moveToPosition(position)){
                    String gameId = cursor.getString(cursor.getColumnIndexOrThrow("gameId"));

                    if(gameId.equals("g1") || gameId.equals("g2")){
                        String uid = FirebaseAuth.getInstance().getUid();
                        DatabaseHelper db = DatabaseHelper.getInstance(v.getContext());

                        String query = "select count(*) from UserProgress where userId = ? and status != 'New'";
                        Cursor countCursor = db.getReadableDatabase().rawQuery(query, new String[]{uid});

                        int count = 0;
                        if(countCursor != null && countCursor.moveToFirst()){
                            count = countCursor.getInt(0);
                            countCursor.close();
                        }
                        if(count == 0){
                            PandaSnackbar.show(v, "Bạn cần tích lũy học vài từ vựng trước khi chơi game nhé!", PandaSnackbar.Type.INFO);
                            return;
                        }

                        if(gameId.equals("g1")){
                            Intent intent = new Intent(v.getContext(), Hangman.class);
                            v.getContext().startActivity(intent);
                        }
                        else if(gameId.equals("g2")){
                            Intent intent = new Intent(v.getContext(), Millionaire.class);
                            v.getContext().startActivity(intent);
                        }
                    }
                    else{
                        PandaSnackbar.show(v, "Trò chơi đang phát triển!", PandaSnackbar.Type.INFO);
                    }
                }
            }
        });
    }
    public static class GameViewHolder extends RecyclerView.ViewHolder{
        TextView tvGameName, tvGameDesc;
        public GameViewHolder(@NonNull View itemView) {
            super(itemView);
            tvGameName = itemView.findViewById(R.id.tvGameName);
            tvGameDesc = itemView.findViewById(R.id.tvGameDesc);
        }
    }
}
