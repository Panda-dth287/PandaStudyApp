package com.example.spacedrepetitionapp.ui.adapters;

import android.content.Intent;
import android.database.Cursor;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.recyclerview.widget.RecyclerView;

import com.example.spacedrepetitionapp.R;
import com.example.spacedrepetitionapp.database.DatabaseHelper;
import com.example.spacedrepetitionapp.models.Game;
import com.example.spacedrepetitionapp.ui.activities.Hangman;
import com.example.spacedrepetitionapp.ui.activities.Millionaire;
import com.example.spacedrepetitionapp.utils.PandaSnackbar;
import com.google.firebase.auth.FirebaseAuth;

import java.util.List;

public class GameAdapter extends RecyclerView.Adapter<GameAdapter.GameViewHolder>{
    private List<Game> gameList; // Đã đổi sang List chuẩn OOP

    public GameAdapter(List<Game> gameList){
        this.gameList = gameList;
    }

    @NonNull
    @Override
    public GameViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        View view = LayoutInflater.from(parent.getContext()).inflate(R.layout.item_game, parent, false);
        return new GameViewHolder(view);
    }

    @Override
    public void onBindViewHolder(@NonNull GameViewHolder holder, int position) {
        Game game = gameList.get(position); // Lấy đối tượng Game ra

        // Set Text trực tiếp, triệt tiêu hoàn toàn lỗi "no usages"
        holder.tvGameName.setText(game.getGameName());
        holder.tvGameDesc.setText(game.getGameDesc());

        // Gắn sự kiện Click ngay tại đây (thay thế cho hàm addEvents cũ)
        holder.itemView.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                String gameId = game.getGameId(); // Lấy ID thẳng từ Model

                if(gameId.equals("g1") || gameId.equals("g2")){
                    String uid = FirebaseAuth.getInstance().getUid();
                    DatabaseHelper db = DatabaseHelper.getInstance(v.getContext());

                    // Check xem có từ vựng nào để ôn không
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

                    // Chuyển màn hình tương ứng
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
        });
    }

    @Override
    public int getItemCount() {
        // Trả về kích thước của mảng List thay vì cursor
        return gameList != null ? gameList.size() : 0;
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