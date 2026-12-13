package com.pawflip.api.service;

import org.springframework.dao.DuplicateKeyException;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.web.server.ResponseStatusException;

import com.pawflip.api.dao.PlayerDAO;
import com.pawflip.api.dto.PlayerResponse;
import com.pawflip.api.dto.UpdateProfileRequest;
import com.pawflip.api.model.Player;

@Service
public class PlayerService {

    private final PlayerDAO playerDAO;

    public PlayerService(PlayerDAO playerDAO) {
        this.playerDAO = playerDAO;
    }

    public PlayerResponse getProfile(int playerId) {
        return PlayerResponse.from(findPlayer(playerId));
    }

    public PlayerResponse updateProfile(int playerId, UpdateProfileRequest request) {

        String username = request.username().trim();

        if (playerDAO.existsByUsernameForOtherPlayer(username, playerId)) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, "Username already taken");
        }

        try {
            playerDAO.updateUsername(playerId, username);
        } catch (DuplicateKeyException e) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, "Username already taken");
        }

        return getProfile(playerId);
    }

    Player findPlayer(int playerId) {

        return playerDAO.findById(playerId)
            .orElseThrow(() -> new ResponseStatusException(HttpStatus.UNAUTHORIZED,
                "Player account no longer exists"));
    }
}
