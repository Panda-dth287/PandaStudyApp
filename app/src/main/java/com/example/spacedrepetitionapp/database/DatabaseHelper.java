package com.example.spacedrepetitionapp.database;

import android.content.ContentValues;
import android.content.Context;
import android.database.Cursor;
import android.database.sqlite.SQLiteDatabase;
import android.database.sqlite.SQLiteOpenHelper;

import com.example.spacedrepetitionapp.models.Flashcard;
import com.example.spacedrepetitionapp.services.SyncService;

import org.json.JSONArray;
import org.json.JSONObject;

import java.io.BufferedReader;
import java.io.IOException;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.util.Calendar;

public class DatabaseHelper extends SQLiteOpenHelper {
    private static final String db_name = "SpacedRepetition.db";
    private static final int db_version = 4;
    private Context mContext;
    private static DatabaseHelper instance;

    public static synchronized DatabaseHelper getInstance(Context context){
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
                "ipa TEXT, wordType TEXT, example TEXT, topicId TEXT, audioUrl TEXT," +
                "FOREIGN KEY(topicId) REFERENCES Topic(topicId))");

        db.execSQL("CREATE TABLE UserProgress (userId TEXT, cardId TEXT, nextReviewDate LONG, " +
                "correctCount INTEGER, interval INTEGER, level INTEGER, status TEXT, isSynced INTEGER, " +
                "PRIMARY KEY(userId, cardId), " +
                "FOREIGN KEY(userId) REFERENCES User(userId), " +
                "FOREIGN KEY(cardId) REFERENCES Flashcard(cardId))");

        seedData(db);
    }

    @Override
    public void onUpgrade(SQLiteDatabase db, int oldVersion, int newVersion) {
        db.execSQL("DROP TABLE IF EXISTS UserProgress");
        db.execSQL("DROP TABLE IF EXISTS Flashcard");
        db.execSQL("DROP TABLE IF EXISTS Topic");
        db.execSQL("DROP TABLE IF EXISTS User");
        onCreate(db);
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

                ContentValues cardValues = new ContentValues();
                cardValues.put("cardId", obj.getString("cardId"));
                cardValues.put("frontWord", obj.getString("frontWord"));
                cardValues.put("backMeaning", obj.getString("backMeaning"));
                cardValues.put("ipa", obj.getString("ipa"));
                cardValues.put("wordType", obj.getString("wordType"));
                cardValues.put("example", obj.getString("example"));
                cardValues.put("topicId", obj.getString("topicId"));
                cardValues.put("audioUrl", obj.has("audioUrl") ? obj.getString("audioUrl") : "");
                db.insert("Flashcard", null, cardValues);

                ContentValues progressValues = new ContentValues();
                progressValues.put("userId", "SYSTEM");
                progressValues.put("cardId", obj.getString("cardId"));
                progressValues.put("nextReviewDate", obj.getLong("nextReviewDate"));
                progressValues.put("correctCount", obj.getInt("correctCount"));
                progressValues.put("level", obj.getInt("level"));
                progressValues.put("interval", obj.getInt("interval"));
                progressValues.put("status", obj.getString("status"));
                progressValues.put("isSynced", obj.getInt("isSynced"));
                db.insert("UserProgress", null, progressValues);
            }
        } catch (Exception e) {
            e.printStackTrace();
        }
    }

    private String loadJSONFromAsset(String fileName){
        StringBuilder content = new StringBuilder();
        try(InputStream is = mContext.getAssets().open(fileName)){
            BufferedReader br = new BufferedReader(new InputStreamReader(is, StandardCharsets.UTF_8));
            String line;
            while((line = br.readLine()) != null) content.append(line);
            return content.toString();
        } catch (IOException ex) { ex.printStackTrace(); }
        return null;
    }

    public int getDueCardsCount(String currentUserId, int dailyLimit){
        SQLiteDatabase db = this.getReadableDatabase();
        long endOfDay = getEndOfDayTimestamp();
        String query = "SELECT COUNT(*) FROM UserProgress P WHERE P.nextReviewDate <= ? " +
                "AND P.level < 5 AND P.status != 'New' AND P.userId = ?";
        Cursor cursor = db.rawQuery(query, new String[]{String.valueOf(endOfDay), currentUserId});
        int actualCount = 0;
        if(cursor.moveToFirst()) actualCount = cursor.getInt(0);
        cursor.close();

        // Trả về số lượng nhỏ hơn giữa "Số từ thực tế cần học" và "Giới hạn cài đặt"
        return Math.min(actualCount, dailyLimit);
    }

    public Cursor getDueCardsCursor(String currentUserId, int dailyLimit){
        SQLiteDatabase db = this.getReadableDatabase();
        long endOfDay = getEndOfDayTimestamp();

        // Đã bổ sung LIMIT ? vào cuối câu truy vấn để giới hạn theo số lượng từ
        String query = "SELECT F.*, P.nextReviewDate, P.correctCount, P.interval, P.level, P.status " +
                "FROM Flashcard F " +
                "JOIN UserProgress P ON F.cardId = P.cardId " +
                "WHERE P.userId = ? AND P.nextReviewDate <= ? AND P.level < 5 AND P.status != 'New' " +
                "ORDER BY P.nextReviewDate ASC LIMIT ?";

        return db.rawQuery(query, new String[]{currentUserId, String.valueOf(endOfDay), String.valueOf(dailyLimit)});
    }

    public void saveOrUpdateProgress(Flashcard card, String userId) {
        SQLiteDatabase db = this.getWritableDatabase();
        if (card.getTopicId() == null || card.getTopicId().isEmpty()) {
            Cursor cursor = db.rawQuery("SELECT topicId FROM Flashcard WHERE cardId = ?", new String[]{card.getCardId()});
            if (cursor.moveToFirst()) card.setTopicId(cursor.getString(0));
            cursor.close();
        }
        ContentValues v = new ContentValues();
        v.put("userId", userId);
        v.put("cardId", card.getCardId());
        v.put("nextReviewDate", card.getNextReviewDate());
        v.put("correctCount", card.getCorrectCount());
        v.put("level", card.getLevel());
        v.put("interval", card.getInterval());
        v.put("status", card.getStatus());
        v.put("isSynced", 0);

        db.insertWithOnConflict("UserProgress", null, v, SQLiteDatabase.CONFLICT_REPLACE);
        SyncService.pushProgressRemote(userId, card);
    }

    public Cursor getCardsByTopic(String topicId, String currentUserId) {
        SQLiteDatabase db = this.getReadableDatabase();
        String query = "SELECT F.*, " +
                "COALESCE(P.nextReviewDate, S.nextReviewDate) as nextReviewDate, " +
                "COALESCE(P.correctCount, S.correctCount) as correctCount, " +
                "COALESCE(P.interval, S.interval) as interval, " +
                "COALESCE(P.level, S.level) as level, " +
                "COALESCE(P.status, S.status) as status " +
                "FROM Flashcard F " +
                "LEFT JOIN UserProgress P ON F.cardId = P.cardId AND P.userId = ? " +
                "LEFT JOIN UserProgress S ON F.cardId = S.cardId AND S.userId = 'SYSTEM' " +
                "WHERE F.topicId = ?";
        return db.rawQuery(query, new String[]{currentUserId, topicId});
    }

    public int countCardsByStatus(String currentUserId, String status) {
        SQLiteDatabase db = this.getReadableDatabase();

        // xly dlieu cho learning
        if (status.equals("Learning")) {
            String query = "SELECT COUNT(*) FROM Flashcard F " +
                    "JOIN Topic T ON F.topicId = T.topicId " +
                    "LEFT JOIN UserProgress P ON F.cardId = P.cardId AND P.userId = ? " +
                    "LEFT JOIN UserProgress S ON F.cardId = S.cardId AND S.userId = 'SYSTEM' " +
                    "WHERE (T.userId = 'SYSTEM' OR T.userId = ?) " +
                    "AND COALESCE(P.status, S.status) LIKE 'Level %'";
            //  like Level % để gom tất cả các từ có Level 1, 2, 3, 4

            Cursor cursor = db.rawQuery(query, new String[]{currentUserId, currentUserId});
            int count = 0;
            if (cursor.moveToFirst()) count = cursor.getInt(0);
            cursor.close();
            return count;
        }
        // ---------------------------------------------------------

        // truy vấn gốc cho các trạng thái cụ thể
        String query = "SELECT COUNT(*) FROM Flashcard F " +
                "JOIN Topic T ON F.topicId = T.topicId " +
                "LEFT JOIN UserProgress P ON F.cardId = P.cardId AND P.userId = ? " +
                "LEFT JOIN UserProgress S ON F.cardId = S.cardId AND S.userId = 'SYSTEM' " +
                "WHERE (T.userId = 'SYSTEM' OR T.userId = ?) " +
                "AND COALESCE(P.status, S.status) = ?";

        Cursor cursor = db.rawQuery(query, new String[]{currentUserId, currentUserId, status});
        int count = 0;
        if (cursor.moveToFirst()) count = cursor.getInt(0);
        cursor.close();
        return count;
    }

    public String getTopicNameIfWordExists(String word, String currentUserId){
        SQLiteDatabase db = this.getReadableDatabase();
        String query = "SELECT T.topicName FROM Flashcard F JOIN Topic T ON F.topicId = T.topicId " +
                "WHERE LOWER(F.frontWord) = LOWER(?) AND (T.userId = ? OR T.userId = 'SYSTEM')";
        Cursor cursor = db.rawQuery(query, new String[]{word.trim(), currentUserId});
        String topicName = null;
        if(cursor.moveToFirst()) topicName = cursor.getString(0);
        cursor.close();
        return topicName;
    }

    public long addUser(String uid, String username, String email){
        SQLiteDatabase db = this.getWritableDatabase();
        ContentValues v = new ContentValues();
        v.put("userId", uid); v.put("username", username); v.put("email", email);
        v.put("password", ""); v.put("lastSyncTime", 0); v.put("token", "");
        return db.insert("User", null, v);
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

    public boolean deleteFlashcard(String cardId, String topicId, String currentUserId) {
        SQLiteDatabase db = this.getWritableDatabase();
        db.beginTransaction();
        try {
            db.delete("UserProgress", "cardId = ? AND userId = ?", new String[]{cardId, currentUserId});
            int rows = db.delete("Flashcard", "cardId = ?", new String[]{cardId});
            if (rows > 0) {
                SyncService.deleteCardRemote(currentUserId, cardId);
                db.execSQL("UPDATE Topic SET totalCards = MAX(0, totalCards - 1) WHERE topicId = ?", new String[]{topicId});
            }
            db.setTransactionSuccessful();
            return rows > 0;
        } catch (Exception e) { return false; } finally { db.endTransaction(); }
    }

    public boolean deleteTopic(String topicId, String currentUserId) {
        SQLiteDatabase db = this.getWritableDatabase();
        db.beginTransaction();
        try {
            Cursor c = db.rawQuery("SELECT cardId FROM Flashcard WHERE topicId = ?", new String[]{topicId});
            while (c.moveToNext()) {
                String cardId = c.getString(0);
                db.delete("UserProgress", "cardId = ? AND userId = ?", new String[]{cardId, currentUserId});
                SyncService.deleteCardRemote(currentUserId, cardId);
            }
            c.close();
            db.delete("Flashcard", "topicId = ?", new String[]{topicId});
            int rows = db.delete("Topic", "topicId = ? AND userId = ?", new String[]{topicId, currentUserId});
            if(rows > 0) SyncService.deleteTopicRemote(currentUserId, topicId);
            db.setTransactionSuccessful();
            return rows > 0;
        } catch (Exception e) { return false; } finally { db.endTransaction(); }
    }

    public boolean deleteAllFlashcardsInTopic(String topicId, String currenUserId) {
        SQLiteDatabase db = this.getWritableDatabase();
        db.beginTransaction();
        try {
            Cursor cursor = db.rawQuery("SELECT cardId FROM Flashcard WHERE topicId = ?", new String[]{topicId});
            while (cursor.moveToNext()) {
                String cardId = cursor.getString(0);
                db.delete("UserProgress", "cardId = ? AND userId = ?", new String[]{cardId, currenUserId});
                SyncService.deleteCardRemote(currenUserId, cardId);
            }
            cursor.close();
            db.delete("Flashcard", "topicId = ?", new String[]{topicId});
            db.execSQL("UPDATE Topic SET totalCards = 0 WHERE topicId = ?", new String[]{topicId});
            db.setTransactionSuccessful();
            return true;
        } catch (Exception e) { return false; } finally { db.endTransaction(); }
    }

    public void saveProgressFromCloud(Flashcard flashcard, String userId){
        SQLiteDatabase db = this.getWritableDatabase();
        ContentValues v = new ContentValues();
        v.put("userId", userId); v.put("cardId", flashcard.getCardId());
        v.put("nextReviewDate", flashcard.getNextReviewDate());
        v.put("correctCount", flashcard.getCorrectCount());
        v.put("level", flashcard.getLevel());
        v.put("interval", flashcard.getInterval());
        v.put("status", flashcard.getStatus());
        v.put("isSynced", 1);
        db.insertWithOnConflict("UserProgress", null, v, SQLiteDatabase.CONFLICT_REPLACE);
    }

    public void insertFlashcardFromCloud(Flashcard flashcard){
        SQLiteDatabase db = this.getWritableDatabase();
        ContentValues values = new ContentValues();
        values.put("cardId", flashcard.getCardId());
        values.put("frontWord", flashcard.getFrontWord());
        values.put("backMeaning", flashcard.getBackMeaning());
        values.put("ipa", flashcard.getIpa());
        values.put("wordType", flashcard.getWordType());
        values.put("example", flashcard.getExample());
        values.put("topicId", flashcard.getTopicId());
        values.put("audioUrl", flashcard.getAudioUrl() != null ? flashcard.getAudioUrl() : "");

        db.insertWithOnConflict("Flashcard", null, values, SQLiteDatabase.CONFLICT_REPLACE);
    }

    public void inserTopicFromCloud(String id, String name, int count, String userId){
        SQLiteDatabase db = this.getWritableDatabase();
        ContentValues values = new ContentValues();
        values.put("topicId", id); values.put("topicName", name);
        values.put("totalCards", count); values.put("isDefault", 0); values.put("userId", userId);
        db.insertWithOnConflict("Topic", null, values, SQLiteDatabase.CONFLICT_REPLACE);
    }

    // Hàm lấy mốc thời gian cuối ngày hôm nay (23:59:59)
    private long getEndOfDayTimestamp() {
        Calendar calendar = Calendar.getInstance();
        calendar.set(Calendar.HOUR_OF_DAY, 23);
        calendar.set(Calendar.MINUTE, 59);
        calendar.set(Calendar.SECOND, 59);
        calendar.set(Calendar.MILLISECOND, 999);
        return calendar.getTimeInMillis();
    }
    public int countCardsByLevel(String currentUserId, int levelValue) {
        SQLiteDatabase db = this.getReadableDatabase();
        String query;

        if (levelValue == 0) {
            // Đếm thẻ MỚI (Chưa có trong bảng tiến độ hoặc level = 0)
            query = "SELECT COUNT(*) FROM Flashcard F " +
                    "JOIN Topic T ON F.topicId = T.topicId " +
                    "LEFT JOIN UserProgress P ON F.cardId = P.cardId AND P.userId = ? " +
                    "WHERE (T.userId = ? OR T.userId = 'SYSTEM') " +
                    "AND (P.cardId IS NULL OR P.level = 0)";
            Cursor cursor = db.rawQuery(query, new String[]{currentUserId, currentUserId});
            int count = 0;
            if (cursor.moveToFirst()) count = cursor.getInt(0);
            cursor.close();
            return count;
        } else {
            // Đếm các thẻ từ Level 1 đến 5 (Master)
            query = "SELECT COUNT(*) FROM UserProgress WHERE userId = ? AND level = ?";
            Cursor cursor = db.rawQuery(query, new String[]{currentUserId, String.valueOf(levelValue)});
            int count = 0;
            if (cursor.moveToFirst()) count = cursor.getInt(0);
            cursor.close();
            return count;
        }
    }
}