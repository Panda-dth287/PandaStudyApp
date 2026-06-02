package com.example.spacedrepetitionapp.database;

import android.content.ContentValues;
import android.content.Context;
import android.database.Cursor;
import android.database.sqlite.SQLiteDatabase;
import android.database.sqlite.SQLiteOpenHelper;

import com.example.spacedrepetitionapp.models.Flashcard;
import com.example.spacedrepetitionapp.models.Topic;
import com.example.spacedrepetitionapp.services.SyncService;

import org.json.JSONArray;
import org.json.JSONObject;

import java.io.BufferedReader;
import java.io.IOException;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.Calendar;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

public class DatabaseHelper extends SQLiteOpenHelper {
    private static final String db_name = "SpacedRepetition.db";
    private static final int db_version = 5;
    private Context mContext;
    private static DatabaseHelper instance;

    //Tao 1 doi tuong duy nhat ket noi voi DB
    //Dung synchronized de dam bao an toan khi nhieu luong cung truy cap DB mot luc
    public static synchronized DatabaseHelper getInstance(Context context) { //Hieu
        if (instance == null) {
            instance = new DatabaseHelper(context.getApplicationContext());
        }
        return instance;
    }

    private DatabaseHelper(Context context) {
        super(context, db_name, null, db_version);
        this.mContext = context;
    }

    @Override
    public void onCreate(SQLiteDatabase db) { //Hieu
        db.execSQL("CREATE TABLE User (userId TEXT PRIMARY KEY, username TEXT, email TEXT, lastSyncTime LONG)");

        db.execSQL("CREATE TABLE Topic (topicId TEXT PRIMARY KEY, topicName TEXT, isDefault INTEGER, " +
                "totalCards INTEGER, userId TEXT, levelLabel TEXT, " +
                "FOREIGN KEY(userId) REFERENCES User(userId))");

        db.execSQL("CREATE TABLE Flashcard (cardId TEXT PRIMARY KEY, frontWord TEXT, backMeaning TEXT, " +
                "ipa TEXT, wordType TEXT, example TEXT, topicId TEXT, audioUrl TEXT," +
                "FOREIGN KEY(topicId) REFERENCES Topic(topicId))");

        db.execSQL("CREATE TABLE UserProgress (userId TEXT, cardId TEXT, nextReviewDate LONG, " +
                "correctCount INTEGER, interval INTEGER, level INTEGER, status TEXT, isSynced INTEGER, " +
                "PRIMARY KEY(userId, cardId), " +
                "FOREIGN KEY(userId) REFERENCES User(userId), " +
                "FOREIGN KEY(cardId) REFERENCES Flashcard(cardId))");

        //Phat trien len do an
        db.execSQL("CREATE TABLE Game (gameId TEXT PRIMARY KEY, gameName TEXT, gameDesc TEXT)");
        db.execSQL("INSERT INTO Game VALUES ('g1', 'Hangman', 'Đoán từ vựng để cứu người treo cổ')");
        db.execSQL("INSERT INTO Game VALUES ('g2', 'Ai là triệu phú', 'Chọn đáp án đúng để nhận thưởng')");

        seedData(db); //Nap du lieu mau file JSON
    }

    @Override
    public void onUpgrade(SQLiteDatabase db, int oldVersion, int newVersion) { //Hieu
        db.execSQL("DROP TABLE IF EXISTS Game");
        db.execSQL("DROP TABLE IF EXISTS UserProgress");
        db.execSQL("DROP TABLE IF EXISTS Flashcard");
        db.execSQL("DROP TABLE IF EXISTS Topic");
        db.execSQL("DROP TABLE IF EXISTS User");
        onCreate(db);
    }

    private String loadJSONFromAsset(String fileName) { //Hieu
        StringBuilder content = new StringBuilder();
        try (InputStream is = mContext.getAssets().open(fileName)) {
            BufferedReader br = new BufferedReader(new InputStreamReader(is, StandardCharsets.UTF_8));
            String line;
            while ((line = br.readLine()) != null) content.append(line);
            return content.toString();
        } catch (IOException ex) {
            ex.printStackTrace();
        }
        return null;
    }

    private void seedData(SQLiteDatabase db) { //Hieu
        String[] levels = {"b", "i", "a"};
        for (String lv : levels) {
            try {
                String label = "";
                if (lv.equals("b")) {
                    label = "Trình độ A (Cơ bản)";
                } else if (lv.equals("i")) {
                    label = "Trình độ B (Trung cấp)";
                } else label = "Trình độ C (Cao cấp)";

                String topicJSON = loadJSONFromAsset("topics_" + lv + ".json");
                if (topicJSON != null) {
                    JSONArray topics = new JSONArray(topicJSON);
                    for (int i = 0; i < topics.length(); i++) {
                        JSONObject obj = topics.getJSONObject(i);
                        ContentValues v = new ContentValues();
                        v.put("topicId", obj.getString("topicId"));
                        v.put("topicName", obj.getString("topicName"));
                        v.put("isDefault", obj.getBoolean("isDefault") ? 1 : 0);
                        v.put("totalCards", obj.getInt("totalCards"));
                        v.put("userId", obj.getString("userId"));
                        v.put("levelLabel", label);
                        db.insert("Topic", null, v);
                    }
                }

                String flashcardJSON = loadJSONFromAsset("flashcards_" + lv + ".json");
                if (flashcardJSON != null) {
                    JSONArray cards = new JSONArray(flashcardJSON);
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
                }
            } catch (Exception e) {
                e.printStackTrace();
            }
        }
    }

    public Map<String, List<Topic>> getTopicsGroupedByLevel(String currentUserId) { // Hieu
        Map<String, List<Topic>> groupedData = new LinkedHashMap<>();
        SQLiteDatabase db = this.getReadableDatabase();

        // Truy vấn tất cả Topic hệ thống hoặc của User, sắp xếp theo nhãn trình độ
        String query = "SELECT * FROM Topic WHERE isDefault = 1 OR userId = ? ORDER BY levelLabel ASC";
        Cursor cursor = db.rawQuery(query, new String[]{currentUserId != null ? currentUserId : "SYSTEM"});

        if (cursor.moveToFirst()) {
            do {
                // Lấy nhãn trình độ (Trình độ A, B, C...) để làm Key cho Map
                String label = cursor.getString(cursor.getColumnIndexOrThrow("levelLabel"));
                // Nếu dữ liệu cũ bị NULL hoặc trống, ép nó về chung phân vùng của User tự tạo
                if (label == null || label.trim().isEmpty()) {
                    label = "Chủ đề của bạn";
                }

                // Khởi tạo đối tượng Topic từ dữ liệu Cursor
                Topic topic = new Topic(
                        cursor.getString(cursor.getColumnIndexOrThrow("topicId")),
                        cursor.getString(cursor.getColumnIndexOrThrow("topicName")),
                        cursor.getInt(cursor.getColumnIndexOrThrow("isDefault")) == 1,
                        cursor.getInt(cursor.getColumnIndexOrThrow("totalCards")),
                        cursor.getString(cursor.getColumnIndexOrThrow("userId"))
                );

                // Nhóm vào Map
                if (!groupedData.containsKey(label)) {
                    groupedData.put(label, new ArrayList<>());
                }
                groupedData.get(label).add(topic);
            } while (cursor.moveToNext());
        }
        cursor.close();
        return groupedData;
    }

    public int getDueCardsCount(String currentUserId, int dailyLimit) { //Truong
        SQLiteDatabase db = this.getReadableDatabase(); //Chỉ đọc
        long endOfDay = getEndOfDayTimestamp();
        String query = "SELECT COUNT(*) FROM UserProgress P WHERE P.nextReviewDate <= ? " +
                "AND P.level < 5 AND P.status != 'New' AND P.userId = ?";
        Cursor cursor = db.rawQuery(query, new String[]{String.valueOf(endOfDay), currentUserId});
        //Lấy được tập kết quả chứa số từ đang học có ngày cần ôn tập (nextReviewDate) < hơn 23h59m59s999millis ngày hôm nay
        int actualCount = 0;
        if (cursor.moveToFirst()) actualCount = cursor.getInt(0);
        cursor.close();
        return Math.min(actualCount, dailyLimit); //Trả về giá trị nhỏ nhất giữa số lượng từ cần ôn và số từ giới hạn
    }

    public Cursor getDueCardsCursor(String currentUserId, int dailyLimit) { //Truong
        SQLiteDatabase db = this.getReadableDatabase(); //chỉ đọc
        long endOfDay = getEndOfDayTimestamp();
        String query = "SELECT F.*, P.nextReviewDate, P.correctCount, P.interval, P.level, P.status " +
                "FROM Flashcard F " +
                "JOIN UserProgress P ON F.cardId = P.cardId " +
                "WHERE P.userId = ? AND P.nextReviewDate <= ? AND P.level < 5 AND P.status != 'New' " +
                "ORDER BY P.nextReviewDate ASC LIMIT ?";
        return db.rawQuery(query, new String[]{currentUserId, String.valueOf(endOfDay), String.valueOf(dailyLimit)});
        //Trả về tập kết quả chứa các từ cần ôn tập trong ngày, được sắp xếp tăng dần theo ngày cần ôn
    }

    public void saveOrUpdateProgress(Flashcard card, String userId) { //Hieu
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

    public Cursor getCardsByTopic(String topicId, String currentUserId) { //Truong
        SQLiteDatabase db = this.getReadableDatabase(); //chỉ đọc
        String query = "SELECT F.*, " +
                "COALESCE(P.nextReviewDate, S.nextReviewDate) as nextReviewDate, " + //COALESCE giúp java không đọc phải các giá trị null do dunùng left join vì đã có dữ liệu mồi seedData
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

    public Cursor getSingleCard(String cardId, String currentUserId) {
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
                "WHERE F.cardId = ?"; // Chỉ lấy 1 từ có cardId tương ứng
        return db.rawQuery(query, new String[]{currentUserId, cardId});
    }

    public String getTopicNameIfWordExists(String word, String currentUserId) { //Truong
        SQLiteDatabase db = this.getReadableDatabase();
        String query = "SELECT T.topicName FROM Flashcard F JOIN Topic T ON F.topicId = T.topicId " +
                "WHERE LOWER(F.frontWord) = LOWER(?) AND (T.userId = ? OR T.userId = 'SYSTEM')";
        //lấy bàng chứa topic name của từ nếu từ đó đã tồn tại trong db
        Cursor cursor = db.rawQuery(query, new String[]{word.trim(), currentUserId});
        String topicName = null;
        if (cursor.moveToFirst()) topicName = cursor.getString(0);
        cursor.close();
        return topicName;
    }

    public long addUser(String uid, String username, String email) { //Hieu
        SQLiteDatabase db = this.getWritableDatabase();
        ContentValues v = new ContentValues();
        v.put("userId", uid);
        v.put("username", username);
        v.put("email", email);
        v.put("lastSyncTime", 0);
        return db.insert("User", null, v);
    }

    public Cursor getUserById(String uid) { //Hieu
        SQLiteDatabase db = this.getReadableDatabase();
        return db.rawQuery("SELECT * FROM User WHERE userId = ?", new String[]{uid});
    }

    public boolean isUserExists(String uid) { //Hieu
        SQLiteDatabase db = this.getReadableDatabase();
        Cursor cursor = db.rawQuery("SELECT 1 FROM User WHERE userId = ?", new String[]{uid});
        boolean exists = cursor.getCount() > 0;
        cursor.close();
        return exists;
    }

    public boolean deleteFlashcard(String cardId, String topicId, String currentUserId) { //Truong
        SQLiteDatabase db = this.getWritableDatabase(); //đọc viết được
        db.beginTransaction(); //giúp hoàn thành tất cả câu lệnh, đảm bảo toàn vẹn dữ liệu ngay cả trong tình huống xấu (Mất điện, sập app, ...)
        try {
            db.delete("UserProgress", "cardId = ? AND userId = ?", new String[]{cardId, currentUserId}); //xóa tiến trình học trước
            int rows = db.delete("Flashcard", "cardId = ?", new String[]{cardId}); // xóa thẻ cứng trong bảng Flashcard. trả về số lượng dòng đã xóa thành công
            if (rows > 0) {
                SyncService.deleteCardRemote(currentUserId, cardId); //đồng bộ hành động xóa lên cloud
                db.execSQL("UPDATE Topic SET totalCards = MAX(0, totalCards - 1) WHERE topicId = ?", new String[]{topicId}); //cập nhật tổng số từ vào db
                Cursor cursor = db.rawQuery("SELECT topicName, totalCards, levelLabel FROM Topic WHERE topicId = ?", new String[]{topicId});
                if (cursor.moveToFirst()) {
                    String name = cursor.getString(0);
                    int count = cursor.getInt(1);
                    String levelLabel = cursor.getString(2);
                    //Lấy dữ liệu topicName và totalCards trong db và cập nhật lên cloud
                    SyncService.pushTopicRemote(currentUserId, topicId, name, count, levelLabel);
                }
                cursor.close();
            }
            db.setTransactionSuccessful();
            return rows > 0;
        } catch (Exception e) {
            return false;
        } finally {
            db.endTransaction();
        }
    }


    public boolean updateFlashcardMeaning(String cardId, String newMeaning, String currentUserId) {
        SQLiteDatabase db = this.getWritableDatabase();
        db.beginTransaction();
        try {
            ContentValues values = new ContentValues();
            values.put("backMeaning", newMeaning);

            //Cập nhật nghĩa trong SQLite
            int rows = db.update("Flashcard", values, "cardId=?", new String[]{cardId});

            //Đồng bộ lên Firebase nếu SQLite cập nhật thành công
            if (rows > 0) {
                // Gọi hàm đồng bộ (Bạn cần tạo hàm này trong SyncService)
                SyncService.updateCardMeaningRemote(currentUserId, cardId, newMeaning);
            }
            db.setTransactionSuccessful();
            return rows > 0;
        } catch (Exception e) {
            return false;
        } finally {
            db.endTransaction();
        }
    }

    public boolean deleteTopic(String topicId, String currentUserId) { //Truong
        SQLiteDatabase db = this.getWritableDatabase();
        db.beginTransaction();
        try {
            Cursor c = db.rawQuery("SELECT cardId FROM Flashcard WHERE topicId = ?", new String[]{topicId});
            //xóa từng tiến trình học trong topic đó ở db và cloud
            while (c.moveToNext()) {
                String cardId = c.getString(0);
                db.delete("UserProgress", "cardId = ? AND userId = ?", new String[]{cardId, currentUserId});
                SyncService.deleteCardRemote(currentUserId, cardId);
            }
            c.close();
            //xóa tất cả các từ nằm trong topic cần xóa
            db.delete("Flashcard", "topicId = ?", new String[]{topicId});
            int rows = db.delete("Topic", "topicId = ? AND userId = ?", new String[]{topicId, currentUserId}); //xóa topic trong db
            if (rows > 0)
                SyncService.deleteTopicRemote(currentUserId, topicId); //xóa topic trên cloud
            db.setTransactionSuccessful();
            return rows > 0;
        } catch (Exception e) {
            return false;
        } finally {
            db.endTransaction();
        }
    }

    public boolean deleteAllFlashcardsInTopic(String topicId, String currenUserId) { //Truong
        SQLiteDatabase db = this.getWritableDatabase();
        db.beginTransaction();
        try {
            Cursor cursor = db.rawQuery("SELECT cardId FROM Flashcard WHERE topicId = ?", new String[]{topicId}); //lấy tập kết quả các cardId để chuẩn bị xóa
            while (cursor.moveToNext()) {
                String cardId = cursor.getString(0);
                db.delete("UserProgress", "cardId = ? AND userId = ?", new String[]{cardId, currenUserId});
                SyncService.deleteCardRemote(currenUserId, cardId);
                //Xóa trong bảng UserProgress ở db và trên cloud
            }
            cursor.close();
            db.delete("Flashcard", "topicId = ?", new String[]{topicId});
            db.execSQL("UPDATE Topic SET totalCards = 0 WHERE topicId = ?", new String[]{topicId});
            //xóa thẻ trong bảng Flashcard và đặt tổng số từ của topic về 0
            Cursor topicCursor = db.rawQuery("SELECT topicName, levelLabel FROM Topic WHERE topicId = ?", new String[]{topicId});
            if (topicCursor.moveToFirst()) {
                String topicName = topicCursor.getString(0);
                String levelLabel = topicCursor.getString(1);
                SyncService.pushTopicRemote(currenUserId, topicId, topicName, 0, levelLabel);
                //cập nhật tổng từ = 0 lên cloud
            }
            topicCursor.close();
            db.setTransactionSuccessful();
            return true;
        } catch (Exception e) {
            return false;
        } finally {
            db.endTransaction();
        }
    }

    // Hàm này quét toàn bộ bảng Topic và tự đếm số thẻ thực tế đang có trong bảng Flashcard
    public void recalculateAllTopicCards() {
        SQLiteDatabase db = this.getWritableDatabase();
        String query = "UPDATE Topic SET totalCards = (" +
                "SELECT COUNT(*) FROM Flashcard WHERE Flashcard.topicId = Topic.topicId" +
                ")";
        db.execSQL(query);
    }

    public long getLastSyncTime(String uid) { //Hieu
        SQLiteDatabase db = this.getReadableDatabase();
        long syncTime = 0;
        Cursor cursor = db.rawQuery("SELECT lastSyncTime FROM User WHERE userId = ?", new String[]{uid});
        if (cursor.moveToFirst()) {
            syncTime = cursor.getLong(0);
        }
        cursor.close();
        return syncTime;
    }

    public void updateLastSyncTime(String uid, long newSyncTime) { //Hieu
        SQLiteDatabase db = this.getWritableDatabase();
        ContentValues values = new ContentValues();
        values.put("lastSyncTime", newSyncTime);
        db.update("User", values, "userId = ?", new String[]{uid});
    }

    public void saveProgressFromCloud(Flashcard flashcard, String userId) { //Hieu
        SQLiteDatabase db = this.getWritableDatabase();
        ContentValues v = new ContentValues();
        v.put("userId", userId);
        v.put("cardId", flashcard.getCardId());
        v.put("nextReviewDate", flashcard.getNextReviewDate());
        v.put("correctCount", flashcard.getCorrectCount());
        v.put("level", flashcard.getLevel());
        v.put("interval", flashcard.getInterval());
        v.put("status", flashcard.getStatus());
        v.put("isSynced", 1);
        db.insertWithOnConflict("UserProgress", null, v, SQLiteDatabase.CONFLICT_REPLACE);
    }

    public void insertFlashcardFromCloud(Flashcard flashcard) { //Hieu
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

    public void inserTopicFromCloud(String id, String name, int count, String userId, String levelLabel) { //Hieu
        SQLiteDatabase db = this.getWritableDatabase();
        ContentValues values = new ContentValues();
        values.put("topicId", id);
        values.put("topicName", name);
        values.put("totalCards", count);
        values.put("isDefault", 0);
        values.put("userId", userId);
        values.put("levelLabel", levelLabel);
        db.insertWithOnConflict("Topic", null, values, SQLiteDatabase.CONFLICT_REPLACE);
    }

    private long getEndOfDayTimestamp() { //Truong
        Calendar calendar = Calendar.getInstance(); // Lấy thời gian hiện tại
        calendar.set(Calendar.HOUR_OF_DAY, 23);
        calendar.set(Calendar.MINUTE, 59);
        calendar.set(Calendar.SECOND, 59);
        calendar.set(Calendar.MILLISECOND, 999);
        //Ép thời gian về 23 giườ 59 phút 59 giây 999 mili giaay
        return calendar.getTimeInMillis(); //Đổi giờ về milli giây và trả về
    }


    public int countCardsByLevel(String currentUserId, int levelValue) { //Hung
        SQLiteDatabase db = this.getReadableDatabase();
        String query;

        if (levelValue == 0) {
            // Phải là chưa có tiến trình or status là 'New'
            query = "SELECT COUNT(*) FROM Flashcard F " +
                    "JOIN Topic T ON F.topicId = T.topicId " +
                    "LEFT JOIN UserProgress P ON F.cardId = P.cardId AND P.userId = ? " +
                    "WHERE (T.userId = ? OR T.userId = 'SYSTEM') " +
                    "AND (P.cardId IS NULL OR P.status = 'New' OR P.level = 0)";

            Cursor cursor = db.rawQuery(query, new String[]{currentUserId, currentUserId});
            int count = 0;
            if (cursor.moveToFirst()) count = cursor.getInt(0);
            cursor.close();
            return count;

        } else if (levelValue >= 1 && levelValue <= 4) {
            // ràng buộc thêm status phải là 'Learning'
            query = "SELECT COUNT(*) FROM UserProgress WHERE userId = ? AND level = ? AND status = 'Learning'";

            Cursor cursor = db.rawQuery(query, new String[]{currentUserId, String.valueOf(levelValue)});
            int count = 0;
            if (cursor.moveToFirst()) count = cursor.getInt(0);
            cursor.close();
            return count;

        } else {

            // level 5 là chuẩn nhất cho Master
            query = "SELECT COUNT(*) FROM UserProgress WHERE userId = ? AND level >= 5";

            Cursor cursor = db.rawQuery(query, new String[]{currentUserId});
            int count = 0;
            if (cursor.moveToFirst()) count = cursor.getInt(0);
            cursor.close();
            return count;
        }
    }
    public Cursor getFlashcardDetailByWord(String word, String currentUserId){
        SQLiteDatabase db = this.getReadableDatabase();
        String query = "SELECT F.frontWord, F.backMeaning, F.ipa, F.wordType, F.example, T.topicName" +
                " FROM Flashcard F JOIN Topic T ON F.topicId = T.topicId WHERE LOWER(F.frontWord) = LOWER(?)" +
                " AND (T.userId = ? or T.userId = 'SYSTEM') LIMIT 1";
        return db.rawQuery(query, new String[]{word.trim(), currentUserId});
    }
    public List<String> getWordsByLevel(String currentUserId, int levelValue) { // Hung
        List<String> wordList = new ArrayList<>();
        SQLiteDatabase db = this.getReadableDatabase();
        String query;
        Cursor cursor;

        if (levelValue == 0) {
            query = "SELECT F.frontWord FROM Flashcard F " +
                    "JOIN Topic T ON F.topicId = T.topicId " +
                    "LEFT JOIN UserProgress P ON F.cardId = P.cardId AND P.userId = ? " +
                    "WHERE (T.userId = ? OR T.userId = 'SYSTEM') " +
                    "AND (P.cardId IS NULL OR P.status = 'New' OR P.level = 0)";
            cursor = db.rawQuery(query, new String[]{currentUserId, currentUserId});
        } else if (levelValue >= 1 && levelValue <= 4) {
            query = "SELECT F.frontWord FROM UserProgress P " +
                    "JOIN Flashcard F ON P.cardId = F.cardId " +
                    "WHERE P.userId = ? AND P.level = ? AND P.status = 'Learning'";
            cursor = db.rawQuery(query, new String[]{currentUserId, String.valueOf(levelValue)});
        } else {
            query = "SELECT F.frontWord FROM UserProgress P " +
                    "JOIN Flashcard F ON P.cardId = F.cardId " +
                    "WHERE P.userId = ? AND P.level >= 5";
            cursor = db.rawQuery(query, new String[]{currentUserId});
        }

        if (cursor.moveToFirst()) {
            do {
                wordList.add(cursor.getString(0)); // Lấy mặt chữ (frontWord) thêm vào mảng
            } while (cursor.moveToNext());
        }
        cursor.close();
        return wordList;
    }

    public List<String> getWrongMeanings(int limit, String correctMeaning) {
        List<String> wrongMeanings = new ArrayList<>();
        SQLiteDatabase db = this.getReadableDatabase();

        String query = "select backMeaning from Flashcard where backMeaning != ? and backMeaning is not null and backMeaning != '' order by random() limit ?";
        Cursor cursor = db.rawQuery(query, new String[]{correctMeaning, String.valueOf(limit)});

        if (cursor.moveToFirst()) {
            do {
                wrongMeanings.add(cursor.getString(0));
            } while (cursor.moveToNext());
        }
        cursor.close();

        //Trường hợp học quá ít từ mới không 3 đáp án sai thì thêm các đáp án nhiễu vào.
        int count = 1;
        while (wrongMeanings.size() < limit) {
            wrongMeanings.add("Đáp án nhiễu " + count);
            ++count;
        }
        return wrongMeanings;
    }
}