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

public class DatabaseHelper extends SQLiteOpenHelper {
    private static final String db_name = "SpacedRepetition.db";
    private static final int db_version = 3;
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
                "ipa TEXT, wordType TEXT, example TEXT, topicId TEXT, " +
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

                // 1. Đổ vào bảng Flashcard (Chỉ nội dung)
                ContentValues cardValues = new ContentValues();
                cardValues.put("cardId", obj.getString("cardId"));
                cardValues.put("frontWord", obj.getString("frontWord"));
                cardValues.put("backMeaning", obj.getString("backMeaning"));
                cardValues.put("ipa", obj.getString("ipa"));
                cardValues.put("wordType", obj.getString("wordType"));
                cardValues.put("example", obj.getString("example"));
                cardValues.put("topicId", obj.getString("topicId"));
                db.insert("Flashcard", null, cardValues);

                // 2. Đổ vào bảng UserProgress (Tiến độ mặc định cho SYSTEM)
                // Tìm đoạn nạp bảng UserProgress trong seedData
                ContentValues progressValues = new ContentValues();
                progressValues.put("userId", "SYSTEM");
                progressValues.put("cardId", obj.getString("cardId"));
                progressValues.put("nextReviewDate", obj.getLong("nextReviewDate"));
                progressValues.put("correctCount", obj.getInt("correctCount")); // Key mới từ JSON
                progressValues.put("level", obj.getInt("level"));               // Key mới từ JSON
                progressValues.put("interval", obj.getInt("interval"));
                progressValues.put("status", obj.getString("status"));
                progressValues.put("isSynced", obj.getInt("isSynced"));
                db.insert("UserProgress", null, progressValues);
            }
        } catch (Exception e) {
            e.printStackTrace();
        }
    }
    public String getTopicNameIfWordExists(String word, String currentUserId){
        SQLiteDatabase db = this.getReadableDatabase();
        // Chỉ tìm trong các Topic của chính User này hoặc SYSTEM
        String query = "SELECT T.topicName FROM Flashcard F JOIN Topic T ON F.topicId = T.topicId " +
                "WHERE LOWER(F.frontWord) = LOWER(?) AND (T.userId = ? OR T.userId = 'SYSTEM')";
        Cursor cursor = db.rawQuery(query, new String[]{word.trim(), currentUserId});
        String topicName = null;
        if(cursor.moveToFirst()){
            topicName = cursor.getString(0);
            cursor.close();
        }
        return topicName;
    }

    public Cursor getCardsByTopic(String topicId, String currentUserId) {
        SQLiteDatabase db = this.getReadableDatabase();
        // Lấy nội dung từ Flashcard và tiến độ từ UserProgress (ưu tiên của User hiện tại, nếu ko có thì lấy SYSTEM)
        // Cập nhật Query trong getCardsByTopic
        String query = "SELECT F.*, " +
                "COALESCE(P.nextReviewDate, S.nextReviewDate) as nextReviewDate, " +
                "COALESCE(P.correctCount, S.correctCount) as correctCount, " + // Đổi tại đây
                "COALESCE(P.interval, S.interval) as interval, " +
                "COALESCE(P.level, S.level) as level, " +                     // Đổi tại đây
                "COALESCE(P.status, S.status) as status " +
                "FROM Flashcard F " +
                "LEFT JOIN UserProgress P ON F.cardId = P.cardId AND P.userId = ? " +
                "LEFT JOIN UserProgress S ON F.cardId = S.cardId AND S.userId = 'SYSTEM' " +
                "WHERE F.topicId = ?";
        return db.rawQuery(query, new String[]{currentUserId, topicId});
    }

    public void saveOrUpdateProgress(Flashcard card, String userId) {
        SQLiteDatabase db = this.getWritableDatabase();
        if (card.getTopicId() == null || card.getTopicId().isEmpty()) {
            Cursor cursor = db.rawQuery("SELECT topicId FROM Flashcard WHERE cardId = ?", new String[]{card.getCardId()});
            if (cursor.moveToFirst()) {
                card.setTopicId(cursor.getString(0));
            }
            cursor.close();
        }
        ContentValues v = new ContentValues();
        v.put("userId", userId);
        v.put("cardId", card.getCardId());
        v.put("nextReviewDate", card.getNextReviewDate());
        v.put("correctCount", card.getCorrectCount()); // Thay cho easeFactor
        v.put("level", card.getLevel());               // Thay cho repetition
        v.put("interval", card.getInterval());
        v.put("status", card.getStatus());
        v.put("isSynced", 0); // Đánh dấu để sau này đẩy lên Cloud

        // Sử dụng REPLACE để tự động UPDATE nếu đã có, hoặc INSERT nếu chưa có tiến độ cho User này
        db.insertWithOnConflict("UserProgress", null, v, SQLiteDatabase.CONFLICT_REPLACE);
        SyncService.pushProgressRemote(userId, card);
    }

    public int getDueCardsCount(String currentUserId){
        SQLiteDatabase db = this.getReadableDatabase();
        long currentTime = System.currentTimeMillis();
        String query = "SELECT COUNT(*) FROM UserProgress P WHERE P.nextReviewDate <= ? " +
                "AND P.level < 5 AND P.userId = ?"; // Lọc Master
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
        String query = "SELECT F.*, P.nextReviewDate, P.correctCount, P.interval, P.level, P.status " +
                "FROM Flashcard F " +
                "JOIN UserProgress P ON F.cardId = P.cardId " +
                "WHERE P.userId = ? AND P.nextReviewDate <= ? AND P.level < 5 " + // Lọc Master
                "ORDER BY P.nextReviewDate ASC";
        return db.rawQuery(query, new String[]{currentUserId, String.valueOf(currentTime)});
    }

    public int countCardsByStatus(String currentUserId, String status) {
        SQLiteDatabase db = this.getReadableDatabase();

        // Nối bảng Flashcard với bảng UserProgress của User VÀ của SYSTEM.
        //Ưu tiên lấy trạng thái của User, nếu User chưa học (NULL) thì lấy trạng thái của SYSTEM.
        String query = "SELECT COUNT(*) FROM Flashcard F " +
                "JOIN Topic T ON F.topicId = T.topicId " +
                "LEFT JOIN UserProgress P ON F.cardId = P.cardId AND P.userId = ? " +
                "LEFT JOIN UserProgress S ON F.cardId = S.cardId AND S.userId = 'SYSTEM' " +
                "WHERE (T.userId = 'SYSTEM' OR T.userId = ?) " +
                "AND COALESCE(P.status, S.status) = ?";


        Cursor cursor = db.rawQuery(query, new String[]{currentUserId, currentUserId, status});

        int count = 0;
        if (cursor.moveToFirst()) {
            count = cursor.getInt(0);
        }
        cursor.close();
        return count;
    }

    // ==========================================
    // CÁC HÀM XỬ LÝ XÓA (DELETE)
    // ==========================================

    // 1. Xóa 1 từ vựng (Xóa tiến độ trước, xóa thẻ sau, giảm số lượng tổng các thẻ trong Topic)
    public boolean deleteFlashcard(String cardId, String topicId, String currentUserId) {
        SQLiteDatabase db = this.getWritableDatabase();
        db.beginTransaction();
        try {
            db.delete("UserProgress", "cardId = ? AND userId = ?", new String[]{cardId, currentUserId});
            int rows = db.delete("Flashcard", "cardId = ?", new String[]{cardId});
            if (rows > 0) {
                SyncService.deleteCardRemote(currentUserId, cardId);
                db.execSQL("UPDATE Topic SET totalCards = MAX(0, totalCards - 1) WHERE topicId = ?", new String[]{topicId});
                Cursor c = db.rawQuery("SELECT totalCards, topicName FROM Topic WHERE topicId = ?", new String[]{topicId});
                if (c.moveToFirst()) {
                    int newTotal = c.getInt(0);
                    String tName = c.getString(1);
                    SyncService.pushTopicRemote(currentUserId, topicId, tName, newTotal);
                }
                c.close();
            }
            db.setTransactionSuccessful();
            return rows > 0;
        } catch (Exception e) {
            e.printStackTrace();
            return false;
        } finally {
            db.endTransaction();
        }
    }

    // 2. Xóa tất cả từ vựng trong 1 Topic
    public boolean deleteAllFlashcardsInTopic(String topicId, String currenUserId) {
        SQLiteDatabase db = this.getWritableDatabase();
        db.beginTransaction();
        try {
            // Tìm tất cả cardId thuộc topic này để xóa trong bảng UserProgress
            Cursor cursor = db.rawQuery("SELECT cardId FROM Flashcard WHERE topicId = ?", new String[]{topicId});
            while (cursor.moveToNext()) {
                String cardId = cursor.getString(0);
                db.delete("UserProgress", "cardId = ? AND userId = ?", new String[]{cardId, currenUserId});
                SyncService.deleteCardRemote(currenUserId, cardId);
            }
            cursor.close();

            // Xóa tất cả thẻ trong Flashcard và Reset totalCards
            db.delete("Flashcard", "topicId = ?", new String[]{topicId});
            db.execSQL("UPDATE Topic SET totalCards = 0 WHERE topicId = ?", new String[]{topicId});
            Cursor c = db.rawQuery("SELECT topicName FROM Topic WHERE topicId = ?", new String[]{topicId});
            if(c.moveToFirst()){
                SyncService.pushTopicRemote(currenUserId, topicId, c.getString(0), 0);
            }
            c.close();

            db.setTransactionSuccessful();
            return true;
        } catch (Exception e) {
            e.printStackTrace();
            return false;
        } finally {
            db.endTransaction();
        }
    }

    // 3. Xóa hoàn toàn 1 Topic
    public boolean deleteTopic(String topicId, String currentUserId) {
        SQLiteDatabase db = this.getWritableDatabase();
        db.beginTransaction();
        try {
            // Xóa toàn bộ từ vựng & tiến độ (tái sử dụng logic trên)
            Cursor c = db.rawQuery("SELECT cardId FROM Flashcard WHERE topicId = ?", new String[]{topicId});
            while (c.moveToNext()) {
                String cardId = c.getString(0);
                db.delete("UserProgress", "cardId = ? AND userId = ?", new String[]{cardId, currentUserId});
                SyncService.deleteCardRemote(currentUserId, cardId);
            }
            c.close();
            db.delete("Flashcard", "topicId = ?", new String[]{topicId});

            // Xóa Topic
            int rows = db.delete("Topic", "topicId = ? AND userId = ?", new String[]{topicId, currentUserId});
            if(rows > 0){
                SyncService.deleteTopicRemote(currentUserId, topicId);
            }
            db.setTransactionSuccessful();
            return rows > 0;
        } catch (Exception e) {
            e.printStackTrace();
            return false;
        } finally {
            db.endTransaction();
        }
    }

    public void insertFlashcardFromCloud(Flashcard flashcard){
        SQLiteDatabase db = this.getWritableDatabase();
        ContentValues values = new ContentValues();
        values.put("cardId", flashcard.getCardId());
        values.put("frontWord", flashcard.getFrontWord());
        values.put("backMeaning", flashcard.getBackMeaning());
        values.put("ipa", flashcard.getIpa());
        values.put("example", flashcard.getExample());
        values.put("topicId", flashcard.getTopicId());
        db.insertWithOnConflict("Flashcard", null, values, SQLiteDatabase.CONFLICT_REPLACE);
    }

    public void saveProgressFromCloud(Flashcard flashcard, String userId){
        SQLiteDatabase db = this.getWritableDatabase();
        ContentValues values = new ContentValues();
        values.put("userId", userId);
        values.put("cardId", flashcard.getCardId());
        values.put("nextReviewDate", flashcard.getNextReviewDate());
        values.put("correctCount", flashcard.getCorrectCount()); // Thay cho easeFactor
        values.put("level", flashcard.getLevel());               // Thay cho repetition
        values.put("interval", flashcard.getInterval());
        values.put("status", flashcard.getStatus());
        values.put("isSynced", 1);
        db.insertWithOnConflict("UserProgress", null, values, SQLiteDatabase.CONFLICT_REPLACE);
    }

    public void inserTopicFromCloud(String id, String name, int count, String userId){
        SQLiteDatabase db = this.getWritableDatabase();
        ContentValues values = new ContentValues();
        values.put("topicId", id);
        values.put("topicName", name);
        values.put("totalCards", count);
        values.put("isDefault", 0);
        values.put("userId", userId);
        db.insertWithOnConflict("Topic", null, values, SQLiteDatabase.CONFLICT_REPLACE);
    }
}
