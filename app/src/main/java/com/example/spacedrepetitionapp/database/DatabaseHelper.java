package com.example.spacedrepetitionapp.database;

import android.content.ContentValues;
import android.content.Context;
import android.database.Cursor;
import android.database.sqlite.SQLiteDatabase;
import android.database.sqlite.SQLiteOpenHelper;

import com.example.spacedrepetitionapp.models.Flashcard;

import org.json.JSONArray;
import org.json.JSONObject;

import java.io.BufferedReader;
import java.io.IOException;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;

public class DatabaseHelper extends SQLiteOpenHelper {
    private static final String db_name = "SpacedRepetition.db";
    private static final int db_version = 1;
    private Context mContext;
    private static DatabaseHelper instance;

    public static synchronized  DatabaseHelper getInstance(Context context){
        if(instance==null){
            instance = new DatabaseHelper(context.getApplicationContext());
        }
        return instance;
    }

    private DatabaseHelper(Context context){
        super(context, db_name, null, db_version);
        this.mContext = context;
    }

    @Override
    public void onCreate(SQLiteDatabase db) {
        db.execSQL("CREATE TABLE User (userId TEXT PRIMARY KEY, username TEXT, password TEXT, " +
                "email TEXT, lastSyncTime LONG, token TEXT)");

        db.execSQL("CREATE TABLE Topic (topicId TEXT PRIMARY KEY, topicName TEXT, isDefault INTEGER, " +
                "totalCards INTEGER, userId TEXT, FOREIGN KEY(userId) REFERENCES User(userId))");

        db.execSQL("CREATE TABLE Flashcard (cardId TEXT PRIMARY KEY, frontWord TEXT, backMeaning TEXT, " +
                "ipa TEXT, wordType TEXT, example TEXT, topicId TEXT, nextReviewDate LONG, easeFactor REAL, " +
                "interval INTEGER, repetition INTEGER, status TEXT, isSynced INTEGER, " +
                "FOREIGN KEY(topicId) REFERENCES Topic(topicId))");

        seedData(db);
    }

    @Override
    public void onUpgrade(SQLiteDatabase db, int oldVersion, int newVersion) {
        db.execSQL("DROP TABLE IF EXISTS Flashcard");
        db.execSQL("DROP TABLE IF EXISTS Topic");
        db.execSQL("DROP TABLE IF EXISTS User");
        onCreate(db);
    }

    public long addUser(String uid, String username, String email){
        SQLiteDatabase db = this.getWritableDatabase();
        ContentValues values = new ContentValues();
        values.put("userId", uid);
        values.put("username", username);
        values.put("email", email);
        values.put("password", "");
        values.put("lastSyncTime", 0);
        values.put("token", "");
        return db.insert("User", null, values);
    }
    public Cursor getUserById(String uid){
        SQLiteDatabase db = this.getReadableDatabase();
        return db.rawQuery("SELECT * FROM User WHERE userId = ?", new String[]{uid});
    }
    public boolean isUserExists(String uid){
        SQLiteDatabase db = this.getReadableDatabase();
        Cursor cursor = db.rawQuery("SELECT 1 FROM User WHERE userId = ?", new String[]{uid});
        boolean exists = cursor.getCount() > 0;
        cursor.close();
        return exists;
    }
    private String loadJSONFromAsset(String fileName){
        StringBuilder content = new StringBuilder();
        try(InputStream is = mContext.getAssets().open(fileName)){
            BufferedReader br = new BufferedReader(new InputStreamReader(is, StandardCharsets.UTF_8));
            String line;
            while((line = br.readLine()) != null){
                content.append(line);
            }
            return content.toString();
        }
        catch (IOException ex){
            ex.printStackTrace();
        }
        return null;
    }
    private void seedData(SQLiteDatabase db) {
        try {

            JSONArray topics = new JSONArray(loadJSONFromAsset("topics.json"));
            for (int i = 0; i < topics.length(); i++) {
                JSONObject obj = topics.getJSONObject(i);
                ContentValues v = new ContentValues();

                v.put("topicId", obj.getString("topicId"));
                v.put("topicName", obj.getString("topicName"));
                v.put("isDefault", obj.getBoolean("isDefault") ? 1 : 0);
                v.put("totalCards", obj.getInt("totalCards"));
                v.put("userId", obj.getString("userId"));
                db.insert("Topic", null, v);
            }

            JSONArray cards = new JSONArray(loadJSONFromAsset("flashcards.json"));
            for (int i = 0; i < cards.length(); i++) {
                JSONObject obj = cards.getJSONObject(i);
                ContentValues v = new ContentValues();

                v.put("cardId", obj.getString("cardId"));
                v.put("frontWord", obj.getString("frontWord"));
                v.put("backMeaning", obj.getString("backMeaning"));
                v.put("ipa", obj.getString("ipa"));
                v.put("wordType", obj.getString("wordType"));
                v.put("example", obj.getString("example"));
                v.put("topicId", obj.getString("topicId"));
                v.put("nextReviewDate", obj.getLong("nextReviewDate"));
                v.put("easeFactor", obj.getDouble("easeFactor"));
                v.put("interval", obj.getInt("interval"));
                v.put("repetition", obj.getInt("repetition"));
                v.put("status", obj.getString("status"));
                v.put("isSynced", obj.getInt("isSynced"));
                db.insert("Flashcard", null, v);
            }
        } catch (Exception e) {
            e.printStackTrace();
        }
    }

    public android.database.Cursor getCardsByTopic(String topicId){
        SQLiteDatabase db = this.getReadableDatabase();
        return db.rawQuery("SELECT * FROM Flashcard WHERE topicId = ?", new String[]{topicId});
    }

    public void updateCardProgress(Flashcard flashcard){
        SQLiteDatabase db = this.getWritableDatabase();
        ContentValues values = new ContentValues();

        values.put("repetition", flashcard.getRepetition());
        values.put("easeFactor", flashcard.getEaseFactor());
        values.put("interval", flashcard.getInterval());
        values.put("nextReviewDate", flashcard.getNextReviewDate());
        values.put("status", flashcard.getStatus());

        db.update("Flashcard", values, "cardId = ?", new String[]{flashcard.getCardId()});
    }

    public int getDueCardsCount(String currentUserId){
        SQLiteDatabase db = this.getReadableDatabase();
        long currentTime = System.currentTimeMillis();
        String query = "SELECT COUNT(*) FROM Flashcard F JOIN Topic T ON F.topicId = T.topicId WHERE F.nextReviewDate <= " +
                "? AND F.repetition >= 1 AND (T.userId = 'SYSTEM' OR T.userId = ?)";
        Cursor cursor = db.rawQuery(query, new String[]{String.valueOf(currentTime), currentUserId});
        int count = 0;
        if(cursor.moveToFirst()){
            count = cursor.getInt(0);
        }
        cursor.close();
        return count;
    }

    public Cursor getDueCardsCursor(String currentUserId){
        SQLiteDatabase db = this.getReadableDatabase();
        long currentTime = System.currentTimeMillis();
        String query = "SELECT F.* FROM Flashcard F JOIN Topic T ON F.topicId = T.topicId WHERE F.nextReviewDate <= ? " +
                "AND F.repetition >= 1 AND (T.userId = 'SYSTEM' OR T.userId = ?) ORDER BY F.nextReviewDate ASC";
        return db.rawQuery(query, new String[]{String.valueOf(currentTime), currentUserId});
    }
    public int countCardsByStatus(String currentUserId, String status) {
        android.database.sqlite.SQLiteDatabase db = this.getReadableDatabase();
        // Tìm các thẻ thuộc về user này (hoặc thẻ mặc định 'SYSTEM') và có status tương ứng
        String query = "SELECT COUNT(*) FROM Flashcard F JOIN Topic T ON F.topicId = T.topicId " +
                "WHERE (T.userId = 'SYSTEM' OR T.userId = ?) AND F.status = ?";
        android.database.Cursor cursor = db.rawQuery(query, new String[]{currentUserId, status});
        int count = 0;
        if (cursor.moveToFirst()) {
            count = cursor.getInt(0);
        }
        cursor.close();
        return count;
    }
}
