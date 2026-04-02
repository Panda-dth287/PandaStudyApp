package com.example.spacedrepetitionapp.services;

import android.content.Context;
import android.util.Log;
import android.widget.Toast;

import com.example.spacedrepetitionapp.database.DatabaseHelper;
import com.example.spacedrepetitionapp.models.Flashcard;
import com.google.firebase.firestore.DocumentSnapshot;
import com.google.firebase.firestore.FirebaseFirestore;
import com.google.firebase.firestore.SetOptions;

import java.util.HashMap;
import java.util.Map;

public class SyncService {
    private static final FirebaseFirestore dbCloud = FirebaseFirestore.getInstance();

    public static void deleteCardRemote(String userId, String cardId){
        dbCloud.collection("Users").document(userId).
                collection("UserProgress").document(cardId).
                delete().addOnFailureListener(e -> Log.e("Sync", "Lỗi xóa thẻ trên Cloud: " + e.getMessage()));
    }

    public static void deleteTopicRemote(String userId, String topicId){
        dbCloud.collection("Users").document(userId).
                collection("Topics").document(topicId).delete();
    }

    public static void pushTopicRemote(String userId, String topicId, String topicName, int totalCards){
        Map<String, Object> data = new HashMap<>();
        data.put("topicName", topicName);
        data.put("totalCards", totalCards);
        data.put("isDefault", 0);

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

        if(flashcard.getCardId() != null && !flashcard.getCardId().startsWith("card_")){
            data.put("frontWord", flashcard.getFrontWord());
            // ĐÃ THÊM: Đẩy wordType lên Cloud
            data.put("wordType", flashcard.getWordType());
            data.put("backMeaning", flashcard.getBackMeaning());
            data.put("ipa", flashcard.getIpa());
            data.put("example", flashcard.getExample());
            data.put("topicId", flashcard.getTopicId());
            data.put("audioUrl", flashcard.getAudioUrl() != null ? flashcard.getAudioUrl() : "");
        }

        dbCloud.collection("Users").document(userId).
                collection("UserProgress").document(flashcard.getCardId()).
                set(data, SetOptions.merge());
    }

    public static void pullAllDataFromCloud(String userId, Context context, Runnable onFinished){
        DatabaseHelper dbLocal = DatabaseHelper.getInstance(context);
        dbCloud.collection("Users").document(userId).
                collection("Topics").get().addOnSuccessListener(queryDocumentSnapshots -> {
                    for(DocumentSnapshot doc : queryDocumentSnapshots){
                        if(doc.contains("totalCards")){
                            dbLocal.inserTopicFromCloud(doc.getId(), doc.getString("topicName"),
                                    doc.getLong("totalCards").intValue(), userId);
                        }
                    }

                    dbCloud.collection("Users").document(userId).
                            collection("UserProgress").get().addOnSuccessListener(queryDocumentSnapshots1 -> {
                                for(DocumentSnapshot doc : queryDocumentSnapshots1){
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
                                        // ĐÃ THÊM: Kéo wordType từ Cloud về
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
                                if(onFinished != null){
                                    onFinished.run();
                                }
                                Toast.makeText(context, "Đồng bộ thành công!", Toast.LENGTH_SHORT).show();
                            }).addOnFailureListener(e -> {
                                Log.e("Sync", "Lỗi Pull: " + e.getMessage());
                                if(onFinished != null) onFinished.run();
                            });
                }).addOnFailureListener(e -> {
                    Log.e("Sync", "Lỗi Pull: " + e.getMessage());
                    if(onFinished != null) onFinished.run();
                });
    }
    public static void pullDataSilent(String userId, Context context, Runnable onFinished){
        DatabaseHelper dbLocal = DatabaseHelper.getInstance(context);
        dbCloud.collection("Users").document(userId).
                collection("Topics").get().addOnSuccessListener(queryDocumentSnapshots -> {
                    for(DocumentSnapshot doc : queryDocumentSnapshots){
                        if(doc.contains("totalCards")){
                            dbLocal.inserTopicFromCloud(doc.getId(), doc.getString("topicName"),
                                    doc.getLong("totalCards").intValue(), userId);
                        }
                    }

                    dbCloud.collection("Users").document(userId).
                            collection("UserProgress").get().addOnSuccessListener(queryDocumentSnapshots1 -> {
                                for(DocumentSnapshot doc : queryDocumentSnapshots1){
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
                                        // ĐÃ THÊM: Kéo wordType từ Cloud về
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
                                if(onFinished != null){
                                    onFinished.run();
                                }
                            }).addOnFailureListener(e -> {
                                if(onFinished != null) onFinished.run();
                            });
                }).addOnFailureListener(e -> {
                    if(onFinished != null) onFinished.run();
                });
    }
}