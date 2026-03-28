package com.example.spacedrepetitionapp.services;

import android.util.Log;

import com.example.spacedrepetitionapp.models.Flashcard;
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
        }

        dbCloud.collection("Users").document(userId).
                collection("UserProgress").document(flashcard.getCardId()).
                set(data);
    }
}
