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
        data.put("easeFactor", flashcard.getEaseFactor());
        data.put("interval", flashcard.getInterval());
        data.put("repetition", flashcard.getRepetition());
        data.put("nextReviewDate", flashcard.getNextReviewDate());
        data.put("status", flashcard.getStatus());

        if(!flashcard.getCardId().startsWith("card_")){
            data.put("frontWord", flashcard.getFrontWord());
            data.put("backMeaning", flashcard.getBackMeaning());
            data.put("ipa", flashcard.getIpa());
            data.put("example", flashcard.getExample());
            data.put("topicId", flashcard.getTopicId());
        }

        dbCloud.collection("Users").document(userId).
                collection("UserProgress").document(flashcard.getCardId()).
                set(data);
    }

    public static void pullAllDataFromCloud(String userId, Context context){
        DatabaseHelper dbLocal = DatabaseHelper.getInstance(context);
        dbCloud.collection("Users").document(userId).
                collection("Topics").get().addOnSuccessListener(queryDocumentSnapshots -> {
                    for(DocumentSnapshot doc : queryDocumentSnapshots){
                        dbLocal.inserTopicFromCloud(doc.getId(), doc.getString("topicName"),
                                doc.getLong("totalCards").intValue(), userId);
                    }

                    dbCloud.collection("Users").document(userId).
                            collection("UserProgress").get().addOnSuccessListener(queryDocumentSnapshots1 -> {
                                for(DocumentSnapshot doc : queryDocumentSnapshots1){
                                    String cardId = doc.getId();
                                    Flashcard flashcard = new Flashcard();
                                    flashcard.setCardId(cardId);
                                    flashcard.setEaseFactor(doc.getDouble("easeFactor").floatValue());
                                    flashcard.setInterval(doc.getLong("interval").intValue());
                                    flashcard.setRepetition(doc.getLong("repetition").intValue());
                                    flashcard.setNextReviewDate(doc.getLong("nextReviewDate"));
                                    flashcard.setStatus(doc.getString("status"));

                                    if(!cardId.startsWith("card_")){
                                        flashcard.setFrontWord(doc.getString("frontWord"));
                                        flashcard.setBackMeaning(doc.getString("backMeaning"));
                                        flashcard.setIpa(doc.getString("ipa"));
                                        flashcard.setExample(doc.getString("example"));
                                        flashcard.setTopicId(doc.getString("topicId"));

                                        dbLocal.insertFlashcardFromCloud(flashcard);
                                    }
                                    dbLocal.saveProgressFromCloud(flashcard, userId);
                                }
                                Toast.makeText(context, "Đồng bộ thành công!", Toast.LENGTH_SHORT).show();
                            });
                }).addOnFailureListener(e -> Log.e("Sync", "Lỗi Pull: " + e.getMessage()));
    }
}
