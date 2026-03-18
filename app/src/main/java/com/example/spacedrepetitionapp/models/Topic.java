package com.example.spacedrepetitionapp.models;

import androidx.annotation.NonNull;

public class Topic {
    private String topicId;
    private String topicName;
    private boolean isDefault;
    private int totalCards;
    private String userId;

    public Topic() {
    }

    public Topic(String topicId, String topicName, boolean isDefault, int totalCards, String userId) {
        this.topicId = topicId;
        this.topicName = topicName;
        this.isDefault = isDefault;
        this.totalCards = totalCards;
        this.userId = userId;
    }

    public String getTopicId() {
        return topicId;
    }

    public void setTopicId(String topicId) {
        this.topicId = topicId;
    }

    public String getTopicName() {
        return topicName;
    }

    public void setTopicName(String topicName) {
        this.topicName = topicName;
    }

    public boolean isDefault() {
        return isDefault;
    }

    public void setDefault(boolean aDefault) {
        isDefault = aDefault;
    }

    public int getTotalCards() {
        return totalCards;
    }

    public void setTotalCards(int totalCards) {
        this.totalCards = totalCards;
    }

    public String getUserId() {
        return userId;
    }

    public void setUserId(String userId) {
        this.userId = userId;
    }
    @NonNull
    @Override
    public String toString() {
        return "Topic{" +
                "topicId='" + topicId + '\'' +
                ", topicName='" + topicName + '\'' +
                ", isDefault=" + isDefault +
                ", totalCards=" + totalCards +
                ", userId='" + userId + '\'' +
                '}';
    }
}
