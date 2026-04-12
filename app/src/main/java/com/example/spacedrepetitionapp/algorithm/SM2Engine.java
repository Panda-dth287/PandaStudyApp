package com.example.spacedrepetitionapp.algorithm;

import com.example.spacedrepetitionapp.models.Flashcard;
import java.util.Calendar;

public class SM2Engine {
    private static final int INTERVAL_LV1 = 1;
    private static final int INTERVAL_LV2 = 3;
    private static final int INTERVAL_LV3 = 7;
    private static final int INTERVAL_LV4 = 14;
    private static final int INTERVAL_MASTER = 36500;

    public static void calculateNextLevel(Flashcard card, int quality) {
        if (quality == 0) {
            card.setLevel(1);
            card.setCorrectCount(0);
            card.setInterval(INTERVAL_LV1);
            card.setStatus("Learning");
        } else {
            int currentLevel = card.getLevel();
            int currentCorrectCount = card.getCorrectCount() + 1;
            card.setCorrectCount(currentCorrectCount);

            if (shouldUpgrade(currentLevel, currentCorrectCount)) {
                card.setLevel(currentLevel + 1);
                card.setCorrectCount(0);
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
            default: return INTERVAL_MASTER;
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