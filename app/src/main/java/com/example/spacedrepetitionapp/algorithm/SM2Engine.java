package com.example.spacedrepetitionapp.algorithm;

import com.example.spacedrepetitionapp.models.Flashcard;

public class SM2Engine {
    private static final float MIN_EASE_FACTOR = 1.3f;
    public static final float DEFAULT_EASE_FACTOR = 2.5f;
    public static void calculateNextReview(Flashcard card, int quality){
        float oldEF = card.getEaseFactor();
        float newEF = oldEF + (0.1f - (3 - quality) * (0.08f + (3 - quality) * 0.02f));

        if(newEF < MIN_EASE_FACTOR){
            newEF = MIN_EASE_FACTOR;

        }
        card.setEaseFactor(newEF);

        int nextInterval;
        if(quality < 2){
            card.setRepetition(0);
            nextInterval = 1;
        }
        else{
            int n = card.getRepetition() + 1;
            card.setRepetition(n);

            if(n==1){
                nextInterval = 1;
            }
            else if(n==2){
                nextInterval = 6;
            }
            else{
                nextInterval = Math.round(card.getInterval() * newEF);
            }
        }
        card.setInterval(nextInterval);

        long nextReviewMillis = System.currentTimeMillis() + ((long) nextInterval * 24 * 60 * 60 * 1000);
        card.setNextReviewDate(nextReviewMillis);

        if(quality < 2){
            card.setStatus("Lapsed");
        }
        else{
            card.setStatus("Review");
        }
    }
}
