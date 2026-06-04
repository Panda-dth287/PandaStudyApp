package com.example.spacedrepetitionapp.models;

import androidx.annotation.NonNull;

public class Game {
    private String gameId;
    private String gameName;
    private String gameDesc;

    public Game() {
    }

    public Game(String gameId, String gameName, String gameDesc) {
        this.gameId = gameId;
        this.gameName = gameName;
        this.gameDesc = gameDesc;
    }

    public String getGameId() {
        return gameId;
    }

    public void setGameId(String gameId) {
        this.gameId = gameId;
    }

    public String getGameName() {
        return gameName;
    }

    public void setGameName(String gameName) {
        this.gameName = gameName;
    }

    public String getGameDesc() {
        return gameDesc;
    }

    public void setGameDesc(String gameDesc) {
        this.gameDesc = gameDesc;
    }

    @NonNull
    @Override
    public String toString() {
        return "Game{" +
                "gameId='" + gameId + '\'' +
                ", gameName='" + gameName + '\'' +
                ", gameDesc='" + gameDesc + '\'' +
                '}';
    }
}