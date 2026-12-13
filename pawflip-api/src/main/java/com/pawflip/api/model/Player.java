
package com.pawflip.api.model;

public class Player {

    private int playerId;
    private String username;
    private String email;
    private String passwordHash;

    public Player() {
    }

    public Player(int playerId, String username,
                  String email, String passwordHash) {
        this.playerId = playerId;
        this.username = username;
        this.email = email;
        this.passwordHash = passwordHash;
    }

    public int getPlayerId() {
        return playerId;
    }

    public void setPlayerId(int playerId) {
        this.playerId = playerId;
    }

    public String getUsername() {
        return username;
    }

    public void setUsername(String username) {
        this.username = username;
    }

    public String getEmail() {
        return email;
    }

    public void setEmail(String email) {
        this.email = email;
    }

    public String getPasswordHash() {
        return passwordHash;
    }

    public void setPasswordHash(String passwordHash) {
        this.passwordHash = passwordHash;
    }
}