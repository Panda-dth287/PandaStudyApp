package com.example.spacedrepetitionapp.models;

import androidx.annotation.NonNull;

public class Flashcard {
    private String cardId;
    private String frontWord;
    private String backMeaning;
    private String ipa;
    private String example;
    private String topicId;

    private long nextReviewDate;
    private float easeFactor;
    private int interval;
    private int repetition;
    private String status;
    private int isSynced;

    public Flashcard() {

    }

    public Flashcard(String cardId, String frontWord, String backMeaning, String ipa, String example,
                     String topicId, long nextReviewDate, float easeFactor, int interval, int repetition,
                     String status, int isSynced) {
        this.cardId = cardId;
        this.frontWord = frontWord;
        this.backMeaning = backMeaning;
        this.ipa = ipa;
        this.example = example;
        this.topicId = topicId;
        this.nextReviewDate = nextReviewDate;
        this.easeFactor = easeFactor;
        this.interval = interval;
        this.repetition = repetition;
        this.status = status;
        this.isSynced = isSynced;
    }

    public String getCardId() {
        return cardId;
    }

    public void setCardId(String cardId) {
        this.cardId = cardId;
    }

    public String getFrontWord() {
        return frontWord;
    }

    public void setFrontWord(String frontWord) {
        this.frontWord = frontWord;
    }

    public String getBackMeaning() {
        return backMeaning;
    }

    public void setBackMeaning(String backMeaning) {
        this.backMeaning = backMeaning;
    }

    public String getIpa() {
        return ipa;
    }

    public void setIpa(String ipa) {
        this.ipa = ipa;
    }

    public String getExample() {
        return example;
    }

    public void setExample(String example) {
        this.example = example;
    }

    public String getTopicId() {
        return topicId;
    }

    public void setTopicId(String topicId) {
        this.topicId = topicId;
    }

    public long getNextReviewDate() {
        return nextReviewDate;
    }

    public void setNextReviewDate(long nextReviewDate) {
        this.nextReviewDate = nextReviewDate;
    }

    public float getEaseFactor() {
        return easeFactor;
    }

    public void setEaseFactor(float easeFactor) {
        this.easeFactor = easeFactor;
    }

    public int getInterval() {
        return interval;
    }

    public void setInterval(int interval) {
        this.interval = interval;
    }

    public int getRepetition() {
        return repetition;
    }

    public void setRepetition(int repetition) {
        this.repetition = repetition;
    }

    public String getStatus() {
        return status;
    }

    public void setStatus(String status) {
        this.status = status;
    }

    public int getIsSynced() {
        return isSynced;
    }

    public void setIsSynced(int isSynced) {
        this.isSynced = isSynced;
    }
    @NonNull
    @Override
    public String toString() {
        return "Flashcard{" +
                "cardId='" + cardId + '\'' +
                ", frontWord='" + frontWord + '\'' +
                ", backMeaning='" + backMeaning + '\'' +
                ", ipa='" + ipa + '\'' +
                ", example='" + example + '\'' +
                ", topicId='" + topicId + '\'' +
                ", nextReviewDate=" + nextReviewDate +
                ", easeFactor=" + easeFactor +
                ", interval=" + interval +
                ", repetition=" + repetition +
                ", status='" + status + '\'' +
                ", isSynced=" + isSynced +
                '}';
    }
}
