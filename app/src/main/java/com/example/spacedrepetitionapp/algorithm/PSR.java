package com.example.spacedrepetitionapp.algorithm;

import com.example.spacedrepetitionapp.models.Flashcard;
import java.util.Calendar;

public class PSR {
    private static final int INTERVAL_LV1 = 1;
    private static final int INTERVAL_LV2 = 3;
    private static final int INTERVAL_LV3 = 7;
    private static final int INTERVAL_LV4 = 14;
    private static final int INTERVAL_MASTER = 90;

    public static void calculateNextLevel(Flashcard card, int quality) {
        int currentLevel = card.getLevel();

        if (quality == 0) {
            int newLevel = Math.max(1, currentLevel - 1);
            card.setLevel(newLevel);
            card.setCorrectCount(0);
            card.setInterval(getIntervalByLevel(newLevel));
            card.setStatus("Learning");
        } else {
            int currentCorrectCount = card.getCorrectCount() + 1;
            card.setCorrectCount(currentCorrectCount);

            if (shouldUpgrade(currentLevel, currentCorrectCount)) {
                if(currentLevel < 5){
                    card.setLevel(currentLevel + 1);
                    card.setCorrectCount(0);
                }
            }

            card.setInterval(getIntervalByLevel(card.getLevel()));
            card.setStatus(card.getLevel() >= 5 ? "Master" : "Learning");
        }

        card.setNextReviewDate(getStartOfDay(card.getInterval()));
    }

    private static boolean shouldUpgrade(int level, int count) {
        if (level == 1) return count >= 1;
        if (level == 2) return count >= 2;
        if (level == 3) return count >= 3;
        if (level == 4) return count >= 5;
        return false;
    }

    private static int getIntervalByLevel(int level) {
        switch (level) {
            case 1: return INTERVAL_LV1;
            case 2: return INTERVAL_LV2;
            case 3: return INTERVAL_LV3;
            case 4: return INTERVAL_LV4;
            case 5: return INTERVAL_MASTER;
            default: return INTERVAL_LV1;
        }
    }

    private static long getStartOfDay(int intervalInDays) {
        Calendar calendar = Calendar.getInstance(); //Lay ngay hien tai
        calendar.add(Calendar.DAY_OF_YEAR, intervalInDays); //Cong them so ngay theo interval
        //Set thoi gian ve 0h0p0s0ms
        calendar.set(Calendar.HOUR_OF_DAY, 0);
        calendar.set(Calendar.MINUTE, 0);
        calendar.set(Calendar.SECOND, 0);
        calendar.set(Calendar.MILLISECOND, 0);
        return calendar.getTimeInMillis();
    }
}