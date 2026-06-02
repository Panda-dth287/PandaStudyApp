package com.example.spacedrepetitionapp.services;

import android.app.Activity;
import android.content.Context;
import android.database.Cursor;
import android.database.sqlite.SQLiteDatabase;
import android.util.Log;
import android.view.View;
import android.widget.Toast;

import com.example.spacedrepetitionapp.database.DatabaseHelper;
import com.example.spacedrepetitionapp.models.Flashcard;
import com.example.spacedrepetitionapp.utils.PandaSnackbar;
import com.google.firebase.firestore.DocumentSnapshot;
import com.google.firebase.firestore.FieldValue;
import com.google.firebase.firestore.FirebaseFirestore;
import com.google.firebase.firestore.Query;
import com.google.firebase.firestore.SetOptions;

import java.util.Calendar;
import java.util.Date;
import java.util.HashMap;
import java.util.Map;

public class SyncService {
    private static final FirebaseFirestore dbCloud = FirebaseFirestore.getInstance();

    public static void deleteCardRemote(String userId, String cardId){
        Map<String, Object> data = new HashMap<>();
        data.put("isDeleted", true);
        data.put("timestamp", FieldValue.serverTimestamp());

        Calendar cal = Calendar.getInstance();
        cal.add(Calendar.DAY_OF_YEAR, 30);
        data.put("expireAt", cal.getTime());

        dbCloud.collection("Users").document(userId)
                .collection("UserProgress").document(cardId)
                .set(data, SetOptions.merge())
                .addOnFailureListener(e -> Log.e("Sync", "Lỗi xóa thẻ trên Cloud: " + e.getMessage()));
    }

    public static void updateCardMeaningRemote(String userId, String cardId, String newMeaning) {
        Map<String, Object> data = new HashMap<>();
        data.put("backMeaning", newMeaning);

        // Bắt buộc phải cập nhật lại timestamp để hàm pullAllDataFromCloud ở máy khác
        // nhận diện được đây là dữ liệu mới và tải về.
        data.put("timestamp", FieldValue.serverTimestamp());

        dbCloud.collection("Users").document(userId)
                .collection("UserProgress").document(cardId)
                .set(data, SetOptions.merge())
                .addOnFailureListener(e -> Log.e("Sync", "Lỗi cập nhật nghĩa trên Cloud: " + e.getMessage()));
    }

    public static void deleteTopicRemote(String userId, String topicId){
        Map<String, Object> data = new HashMap<>();
        data.put("isDeleted", true);
        data.put("timestamp", FieldValue.serverTimestamp());
        data.put("totalCards", 0);

        Calendar cal = Calendar.getInstance();
        cal.add(Calendar.DAY_OF_YEAR, 30);
        data.put("expireAt", cal.getTime());

        dbCloud.collection("Users").document(userId)
                .collection("Topics").document(topicId)
                .set(data, SetOptions.merge());
    }

    public static void pushTopicRemote(String userId, String topicId, String topicName, int totalCards, String levelLabel){
        Map<String, Object> data = new HashMap<>();
        data.put("topicName", topicName);
        data.put("totalCards", totalCards);
        data.put("isDefault", 0);
        data.put("timestamp", FieldValue.serverTimestamp()); // Đã chuẩn bằng giờ Server
        data.put("levelLabel", levelLabel);

        data.put("isDeleted", false);
        data.put("expireAt", FieldValue.delete());

        dbCloud.collection("Users").document(userId)
                .collection("Topics").document(topicId)
                .set(data, SetOptions.merge());
    }

    public static void pushProgressRemote(String userId, Flashcard flashcard){
        Map<String, Object> data = new HashMap<>();
        data.put("correctCount", flashcard.getCorrectCount());
        data.put("interval", flashcard.getInterval());
        data.put("level", flashcard.getLevel());
        data.put("nextReviewDate", flashcard.getNextReviewDate());
        data.put("status", flashcard.getStatus());
        data.put("timestamp", FieldValue.serverTimestamp()); // Đã chuẩn bằng giờ Server

        data.put("isDeleted", false);
        data.put("expireAt", FieldValue.delete());

        if(flashcard.getCardId() != null && !flashcard.getCardId().startsWith("card_")){
            data.put("frontWord", flashcard.getFrontWord());
            data.put("wordType", flashcard.getWordType());
            data.put("backMeaning", flashcard.getBackMeaning());
            data.put("ipa", flashcard.getIpa());
            data.put("example", flashcard.getExample());
            data.put("topicId", flashcard.getTopicId());
            data.put("audioUrl", flashcard.getAudioUrl() != null ? flashcard.getAudioUrl() : "");
        }

        dbCloud.collection("Users").document(userId)
                .collection("UserProgress").document(flashcard.getCardId())
                .set(data, SetOptions.merge());
    }

    public static void pullAllDataFromCloud(String userId, Context context, boolean showNotification, Runnable onFinished){
        DatabaseHelper dbLocal = DatabaseHelper.getInstance(context);
        long lastSyncTime = dbLocal.getLastSyncTime(userId);

        // 1. Tạo mảng 1 phần tử để giữ giá trị timestamp lớn nhất thực sự kéo về được
        final long[] maxTimestampFetched = {lastSyncTime};

        // 2. Chuyển đổi lastSyncTime sang java.util.Date để tương thích với ServerTimestamp của Firestore
        Date lastSyncDate = new Date(lastSyncTime);

        Query topicQuery = dbCloud.collection("Users").document(userId).collection("Topics");
        if(lastSyncTime > 0){
            topicQuery = topicQuery.whereGreaterThan("timestamp", lastSyncDate);
        }

        topicQuery.get().addOnSuccessListener(queryDocumentSnapshots -> {
            boolean isTopicFromCache = queryDocumentSnapshots.getMetadata().isFromCache();
            for(DocumentSnapshot doc : queryDocumentSnapshots){
                // So sánh và lưu lại thời gian mới nhất từ Topic
                if (doc.contains("timestamp") && doc.getTimestamp("timestamp") != null) {
                    long docTimestamp = doc.getTimestamp("timestamp").toDate().getTime();
                    if (docTimestamp > maxTimestampFetched[0]) {
                        maxTimestampFetched[0] = docTimestamp;
                    }
                }
                // === CƠ CHẾ DỌN RÁC TRIỆT ĐỂ (LOCAL + CLOUD) ===
                Boolean isDeleted = doc.getBoolean("isDeleted");
                if (isDeleted != null && isDeleted) {
                    SQLiteDatabase db = dbLocal.getWritableDatabase();
                    String deletedTopicId = doc.getId();

                    // 1. Quét tìm tất cả các thẻ Flashcard "mồ côi" thuộc Topic bị xóa này
                    Cursor cursor = db.rawQuery("SELECT cardId FROM Flashcard WHERE topicId = ?", new String[]{deletedTopicId});
                    if (cursor.moveToFirst()) {
                        do {
                            String orphanedCardId = cursor.getString(0);

                            // 2. Bắn lệnh lên Cloud: Đổi cờ isDeleted = true và gắn mốc 30 ngày tự hủy cho thẻ
                            deleteCardRemote(userId, orphanedCardId);

                            // 3. Xóa đồng bộ ở cả 2 bảng Local cho từ vựng này
                            db.delete("UserProgress", "cardId = ?", new String[]{orphanedCardId});
                            db.delete("Flashcard", "cardId = ?", new String[]{orphanedCardId}); // Đưa vào trong vòng lặp

                        } while (cursor.moveToNext());
                    }
                    if (cursor != null) {
                        cursor.close();
                    }

                    // 4. Cuối cùng, xóa cái "vỏ" Topic
                    db.delete("Topic", "topicId = ?", new String[]{deletedTopicId});

                    continue; // Bỏ qua đoạn đắp dữ liệu insertTopicFromCloud bên dưới
                }
                // =====================================================
                if(doc.contains("totalCards")){
                    String levelLabel = doc.contains("levelLabel") ? doc.getString("levelLabel") : "Chủ đề của bạn";
                    dbLocal.inserTopicFromCloud(doc.getId(), doc.getString("topicName"),
                            doc.getLong("totalCards").intValue(), userId, levelLabel);
                }
            }

            Query progressQuery = dbCloud.collection("Users").document(userId).collection("UserProgress");
            if(lastSyncTime > 0){
                progressQuery = progressQuery.whereGreaterThan("timestamp", lastSyncDate);
            }
            progressQuery.get().addOnSuccessListener(queryDocumentSnapshots1 -> {
                boolean isProgressFromCache = queryDocumentSnapshots1.getMetadata().isFromCache();
                boolean hasDataChanged = !queryDocumentSnapshots1.isEmpty() || !queryDocumentSnapshots.isEmpty();
                for(DocumentSnapshot doc : queryDocumentSnapshots1){

                    // So sánh và lưu lại thời gian mới nhất từ UserProgress
                    if (doc.contains("timestamp") && doc.getTimestamp("timestamp") != null) {
                        long docTimestamp = doc.getTimestamp("timestamp").toDate().getTime();
                        if (docTimestamp > maxTimestampFetched[0]) {
                            maxTimestampFetched[0] = docTimestamp;
                        }
                    }
                    // === CHÈN THÊM ĐOẠN NÀY ĐỂ XỬ LÝ XÓA TỪ VỰNG CỤC BỘ ===
                    Boolean isDeleted = doc.getBoolean("isDeleted");
                    if (isDeleted != null && isDeleted) {
                        SQLiteDatabase db = dbLocal.getWritableDatabase();
                        db.delete("UserProgress", "cardId = ?", new String[]{doc.getId()});
                        db.delete("Flashcard", "cardId = ?", new String[]{doc.getId()});
                        continue; // Bỏ qua toàn bộ logic khởi tạo và ghi đè Flashcard ở dưới
                    }
                    // =======================================================
                    String cardId = doc.getId();
                    Flashcard flashcard = new Flashcard();
                    flashcard.setCardId(cardId);

                    flashcard.setCorrectCount(doc.contains("correctCount") ? doc.getLong("correctCount").intValue() : 0);
                    flashcard.setInterval(doc.contains("interval") ? doc.getLong("interval").intValue() : 0);
                    flashcard.setLevel(doc.contains("level") ? doc.getLong("level").intValue() : 1);
                    flashcard.setNextReviewDate(doc.contains("nextReviewDate") ? doc.getLong("nextReviewDate") : 0);
                    flashcard.setStatus(doc.getString("status"));

                    if(!cardId.startsWith("card_")){
                        flashcard.setFrontWord(doc.getString("frontWord"));
                        flashcard.setWordType(doc.getString("wordType"));
                        flashcard.setBackMeaning(doc.getString("backMeaning"));
                        flashcard.setIpa(doc.getString("ipa"));
                        flashcard.setExample(doc.getString("example"));
                        flashcard.setTopicId(doc.getString("topicId"));
                        flashcard.setAudioUrl(doc.contains("audioUrl") ? doc.getString("audioUrl") : "");

                        dbLocal.insertFlashcardFromCloud(flashcard);
                    }
                    dbLocal.saveProgressFromCloud(flashcard, userId);
                }
                dbLocal.recalculateAllTopicCards();
                if(!isTopicFromCache && !isProgressFromCache){
                    long safeSync = 0;
                    if(maxTimestampFetched[0] > 10000){
                        safeSync = maxTimestampFetched[0] - 10000;
                    }
                    dbLocal.updateLastSyncTime(userId, safeSync);
                } else{
                    Log.w("Sync", "Mạng chập chờn (Dùng Cache). Bỏ qua việc lưu mốc thời gian để tránh sót dữ liệu ở lần tải sau.");
                }

                if(onFinished != null){
                    onFinished.run();
                }
                if(showNotification && hasDataChanged && lastSyncTime > 0){
                    // 1. Kiểm tra xem Context truyền vào có phải là Activity không
                    if (context instanceof Activity) {
                        // 2. Ép kiểu Context thành Activity
                        Activity activity = (Activity) context;

                        // 3. Lấy ra View gốc của Activity đó
                        View rootView = activity.findViewById(android.R.id.content);

                        // 4. Hiển thị Snackbar lên View gốc
                        if (rootView != null) {
                            PandaSnackbar.show(rootView, "Đã đồng bộ tiến trình học mới!", PandaSnackbar.Type.SUCCESS);
                        }
                    } else {
                        // 5. Giải pháp dự phòng: Nếu không phải Activity thì fallback về Toast
                        // (Thường gặp nếu Service chạy ngầm khi đóng App)
                        Toast.makeText(context, "Đã đồng bộ tiến trình học mới!", Toast.LENGTH_SHORT).show();
                    }
                }
            }).addOnFailureListener(e -> {
                Log.e("Sync", "Lỗi Pull Progress: " + e.getMessage());
                if(onFinished != null) onFinished.run();
            });
        }).addOnFailureListener(e -> {
            Log.e("Sync", "Lỗi Pull Topics: " + e.getMessage());
            if(onFinished != null) onFinished.run();
        });
    }
}