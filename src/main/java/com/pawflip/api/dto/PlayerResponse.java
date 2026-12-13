package com.pawflip.api.dto;

import com.pawflip.api.model.Player;

public record PlayerResponse(
    int playerId,
    String username,
    String email
) {

    public static PlayerResponse from(Player player) {
        return new PlayerResponse(
            player.getPlayerId(),
            player.getUsername(),
            player.getEmail()
        );
    }
}
