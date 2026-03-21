package com.example.spacedrepetitionapp.algorithm;

import com.example.spacedrepetitionapp.models.Flashcard;

public class SM2Engine {
    private static final float MIN_EASE_FACTOR = 1.3f;
    public static final float DEFAULT_EASE_FACTOR = 2.5f;
    private static float calculateEaseFactor(float oldEF, int quality){
        float newEF = oldEF + (0.1f - (3 - quality) * (0.08f+ (3 - quality) * 0.02f));
        return Math.max(newEF, MIN_EASE_FACTOR);
    }
    private static int calculateInterval(Flashcard card, int quality, float newEF){
        if(quality < 2){
            card.setRepetition(0);
            return 1;
        }

        int n = card.getRepetition() + 1;
        card.setRepetition(n);

        if(n==1) return 1;
        if(n==2) return 6;
        return Math.round(card.getInterval() * newEF);
    }
    public static void calculateNextReview(Flashcard card, int quality){
        float newEF = calculateEaseFactor(card.getEaseFactor(), quality);
        card.setEaseFactor(newEF);

        int nextInterval = calculateInterval(card, quality, newEF);
        card.setInterval(nextInterval);

        long nextReviewMillis = System.currentTimeMillis() + ((long) nextInterval * 24 * 60 * 60 * 1000);
        card.setNextReviewDate(nextReviewMillis);
        card.setStatus(quality<2 ? "Lapsed" : "Review");
    }
}
