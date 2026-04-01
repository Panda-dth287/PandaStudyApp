package com.example.spacedrepetitionapp.models;

import androidx.annotation.NonNull;

public class Flashcard {
    private String cardId;
    private String frontWord;
    private String backMeaning;
    private String ipa;
    private String wordType;
    private String example;
    private String topicId;

    private long nextReviewDate;
    private int correctCount;
    private int interval;
    private int level;
    private String status;
    private int isSynced;
    private String audioUrl;

    public Flashcard() {}

    public Flashcard(String cardId, String frontWord, String backMeaning, String ipa, String wordType, String example, String topicId,
                     int correctCount, long nextReviewDate, int interval, int level, String status, int isSynced) {
        this.cardId = cardId;
        this.frontWord = frontWord;
        this.backMeaning = backMeaning;
        this.ipa = ipa;
        this.wordType = wordType;
        this.example = example;
        this.topicId = topicId;
        this.correctCount = correctCount;
        this.nextReviewDate = nextReviewDate;
        this.interval = interval;
        this.level = level;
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

    public String getIpa() {
        return ipa;
    }

    public void setIpa(String ipa) {
        this.ipa = ipa;
    }

    public String getWordType() {
        return wordType;
    }

    public void setWordType(String wordType) {
        this.wordType = wordType;
    }

    public String getBackMeaning() {
        return backMeaning;
    }

    public void setBackMeaning(String backMeaning) {
        this.backMeaning = backMeaning;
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

    public int getCorrectCount() {
        return correctCount;
    }

    public void setCorrectCount(int correctCount) {
        this.correctCount = correctCount;
    }

    public int getLevel() {
        return level;
    }

    public void setLevel(int level) {
        this.level = level;
    }

    public String getStatus() {
        return status;
    }

    public void setStatus(String status) {
        this.status = status;
    }

    public int getInterval() {
        return interval;
    }

    public void setInterval(int interval) {
        this.interval = interval;
    }

    public int getIsSynced() {
        return isSynced;
    }

    public void setIsSynced(int isSynced) {
        this.isSynced = isSynced;
    }

    public String getAudioUrl() { return audioUrl; }

    public void setAudioUrl(String audioUrl) { this.audioUrl = audioUrl; }

    @Override
    public String toString() {
        return "Flashcard{" +
                "cardId='" + cardId + '\'' +
                ", frontWord='" + frontWord + '\'' +
                ", wordType='" + wordType + '\'' +
                ", backMeaning='" + backMeaning + '\'' +
                ", ipa='" + ipa + '\'' +
                ", example='" + example + '\'' +
                ", topicId='" + topicId + '\'' +
                ", nextReviewDate=" + nextReviewDate +
                ", correctCount=" + correctCount +
                ", interval=" + interval +
                ", level=" + level +
                ", status='" + status + '\'' +
                ", isSynced=" + isSynced +
                '}';
    }
}