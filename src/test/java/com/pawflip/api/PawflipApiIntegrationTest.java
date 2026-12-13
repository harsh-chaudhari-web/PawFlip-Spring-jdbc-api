package com.pawflip.api;

import static org.hamcrest.Matchers.hasSize;
import static org.hamcrest.Matchers.is;
import static org.hamcrest.Matchers.notNullValue;
import static org.hamcrest.Matchers.nullValue;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.patch;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import java.util.UUID;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;

@SpringBootTest
@AutoConfigureMockMvc
class PawflipApiIntegrationTest {

    @Autowired
    private MockMvc mvc;

    @Autowired
    private JdbcTemplate jdbcTemplate;

    @Autowired
    private ObjectMapper objectMapper;

    @BeforeEach
    void cleanDatabase() {
        jdbcTemplate.update("DELETE FROM game_results");
        jdbcTemplate.update("DELETE FROM player_sessions");
        jdbcTemplate.update("DELETE FROM players");
    }

    // ---------------------------------------------------------------- helpers

    private void register(String username, String email) throws Exception {
        mvc.perform(post("/api/auth/register").contentType(MediaType.APPLICATION_JSON)
                .content("""
                    {"username":"%s","email":"%s","password":"secret123"}
                    """.formatted(username, email)))
            .andExpect(status().isCreated());
    }

    private String login(String email) throws Exception {
        MvcResult result = mvc.perform(post("/api/auth/login")
                .contentType(MediaType.APPLICATION_JSON)
                .content("""
                    {"email":"%s","password":"secret123"}
                    """.formatted(email)))
            .andExpect(status().isOk())
            .andReturn();

        JsonNode json = objectMapper.readTree(result.getResponse().getContentAsString());
        return json.path("data").path("token").asText();
    }

    private String registerAndLogin(String username) throws Exception {
        String email = username.toLowerCase() + "@example.com";
        register(username, email);
        return login(email);
    }

    private String game(String difficulty, int score, int moves, int pairs, int seconds, String clientId) {
        return """
            {"clientResultId":%s,"difficulty":"%s","score":%d,"moves":%d,
             "matchedPairs":%d,"elapsedSeconds":%d}
            """.formatted(clientId == null ? "null" : "\"" + clientId + "\"",
                difficulty, score, moves, pairs, seconds);
    }

    // ---------------------------------------------------------------- health

    @Test
    void healthReportsDatabaseConnected() throws Exception {
        mvc.perform(get("/api/health"))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.database", is("Connected")));
    }

    // ---------------------------------------------------------------- auth

    @Test
    void registerLoginAndLogout() throws Exception {

        mvc.perform(post("/api/auth/register").contentType(MediaType.APPLICATION_JSON)
                .content("""
                    {"username":"  Janhvi ","email":"Janhvi@Example.COM","password":"secret123"}
                    """))
            .andExpect(status().isCreated())
            .andExpect(jsonPath("$.success", is(true)))
            .andExpect(jsonPath("$.data.username", is("Janhvi")))
            .andExpect(jsonPath("$.data.email", is("janhvi@example.com")));

        String token = login("JANHVI@example.com");

        mvc.perform(get("/api/players/me").header("Authorization", "Bearer " + token))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.data.username", is("Janhvi")));

        mvc.perform(post("/api/auth/logout").header("Authorization", "Bearer " + token))
            .andExpect(status().isOk());

        mvc.perform(get("/api/players/me").header("Authorization", "Bearer " + token))
            .andExpect(status().isUnauthorized())
            .andExpect(jsonPath("$.success", is(false)));
    }

    @Test
    void duplicateEmailAndUsernameAreRejected() throws Exception {

        register("player1", "p1@example.com");

        mvc.perform(post("/api/auth/register").contentType(MediaType.APPLICATION_JSON)
                .content("""
                    {"username":"other","email":"P1@example.com","password":"secret123"}
                    """))
            .andExpect(status().isConflict())
            .andExpect(jsonPath("$.message", is("Email already registered")));

        mvc.perform(post("/api/auth/register").contentType(MediaType.APPLICATION_JSON)
                .content("""
                    {"username":"PLAYER1","email":"new@example.com","password":"secret123"}
                    """))
            .andExpect(status().isConflict())
            .andExpect(jsonPath("$.message", is("Username already taken")));
    }

    @Test
    void invalidRegistrationReturnsFieldErrors() throws Exception {

        mvc.perform(post("/api/auth/register").contentType(MediaType.APPLICATION_JSON)
                .content("""
                    {"username":"a","email":"not-an-email","password":"short"}
                    """))
            .andExpect(status().isBadRequest())
            .andExpect(jsonPath("$.errors.username", notNullValue()))
            .andExpect(jsonPath("$.errors.email", notNullValue()))
            .andExpect(jsonPath("$.errors.password", notNullValue()));
    }

    @Test
    void wrongPasswordIsUnauthorized() throws Exception {

        register("player1", "p1@example.com");

        mvc.perform(post("/api/auth/login").contentType(MediaType.APPLICATION_JSON)
                .content("""
                    {"email":"p1@example.com","password":"wrongpass"}
                    """))
            .andExpect(status().isUnauthorized())
            .andExpect(jsonPath("$.message", is("Invalid email or password")));

        mvc.perform(post("/api/auth/login").contentType(MediaType.APPLICATION_JSON)
                .content("""
                    {"email":"nobody@example.com","password":"secret123"}
                    """))
            .andExpect(status().isUnauthorized());
    }

    @Test
    void protectedEndpointsRequireToken() throws Exception {

        mvc.perform(get("/api/games")).andExpect(status().isUnauthorized());
        mvc.perform(get("/api/players/me/stats")).andExpect(status().isUnauthorized());
        mvc.perform(get("/api/players/me").header("Authorization", "Bearer bogus"))
            .andExpect(status().isUnauthorized());
    }

    // ---------------------------------------------------------------- games

    @Test
    void submitGameAndReadHistory() throws Exception {

        String token = registerAndLogin("gamer");
        String clientId = UUID.randomUUID().toString();

        // EASY: 6 pairs, 8 moves -> 2 mismatches, perfect score 600 - 20 = 580
        mvc.perform(post("/api/games").header("Authorization", "Bearer " + token)
                .contentType(MediaType.APPLICATION_JSON)
                .content(game("easy", 580, 8, 6, 42, clientId)))
            .andExpect(status().isCreated())
            .andExpect(jsonPath("$.data.difficulty", is("EASY")))
            .andExpect(jsonPath("$.data.totalPairs", is(6)))
            .andExpect(jsonPath("$.data.accuracy", is(75.0)))
            .andExpect(jsonPath("$.data.stars", is(3)))
            .andExpect(jsonPath("$.data.clientResultId", is(clientId)));

        // Resubmitting the same game is idempotent
        mvc.perform(post("/api/games").header("Authorization", "Bearer " + token)
                .contentType(MediaType.APPLICATION_JSON)
                .content(game("EASY", 580, 8, 6, 42, clientId)))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.message", is("Game result already saved")));

        mvc.perform(get("/api/games").header("Authorization", "Bearer " + token))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.data", hasSize(1)));

        mvc.perform(get("/api/games?difficulty=HARD").header("Authorization", "Bearer " + token))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.data", hasSize(0)));
    }

    @Test
    void impossibleResultsAreRejected() throws Exception {

        String token = registerAndLogin("cheater");

        // Not completed
        mvc.perform(post("/api/games").header("Authorization", "Bearer " + token)
                .contentType(MediaType.APPLICATION_JSON)
                .content(game("EASY", 500, 6, 5, 30, null)))
            .andExpect(status().isBadRequest());

        // Score above maximum
        mvc.perform(post("/api/games").header("Authorization", "Bearer " + token)
                .contentType(MediaType.APPLICATION_JSON)
                .content(game("EASY", 9999, 6, 6, 30, null)))
            .andExpect(status().isBadRequest());

        // Fewer moves than pairs
        mvc.perform(post("/api/games").header("Authorization", "Bearer " + token)
                .contentType(MediaType.APPLICATION_JSON)
                .content(game("EASY", 600, 3, 6, 30, null)))
            .andExpect(status().isBadRequest());

        // Unknown difficulty
        mvc.perform(post("/api/games").header("Authorization", "Bearer " + token)
                .contentType(MediaType.APPLICATION_JSON)
                .content(game("IMPOSSIBLE", 600, 6, 6, 30, null)))
            .andExpect(status().isBadRequest())
            .andExpect(jsonPath("$.errors.difficulty", notNullValue()));

        // Missing fields
        mvc.perform(post("/api/games").header("Authorization", "Bearer " + token)
                .contentType(MediaType.APPLICATION_JSON)
                .content("{}"))
            .andExpect(status().isBadRequest())
            .andExpect(jsonPath("$.errors.difficulty", notNullValue()))
            .andExpect(jsonPath("$.errors.score", notNullValue()));

        // Many mismatches: score may clamp at 0
        mvc.perform(post("/api/games").header("Authorization", "Bearer " + token)
                .contentType(MediaType.APPLICATION_JSON)
                .content(game("EASY", 0, 100, 6, 300, null)))
            .andExpect(status().isCreated())
            .andExpect(jsonPath("$.data.stars", is(1)));
    }

    // ---------------------------------------------------------------- stats

    @Test
    void statsAggregateAndReset() throws Exception {

        String token = registerAndLogin("stats");

        mvc.perform(post("/api/games").header("Authorization", "Bearer " + token)
            .contentType(MediaType.APPLICATION_JSON)
            .content(game("EASY", 600, 6, 6, 20, null))).andExpect(status().isCreated());
        mvc.perform(post("/api/games").header("Authorization", "Bearer " + token)
            .contentType(MediaType.APPLICATION_JSON)
            .content(game("EASY", 560, 10, 6, 40, null))).andExpect(status().isCreated());
        mvc.perform(post("/api/games").header("Authorization", "Bearer " + token)
            .contentType(MediaType.APPLICATION_JSON)
            .content(game("HARD", 950, 15, 10, 90, null))).andExpect(status().isCreated());

        mvc.perform(get("/api/players/me/stats").header("Authorization", "Bearer " + token))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.data.totalGames", is(3)))
            .andExpect(jsonPath("$.data.totalPlayTimeSeconds", is(150)))
            .andExpect(jsonPath("$.data.highScore", is(950)))
            .andExpect(jsonPath("$.data.difficulties[0].difficulty", is("EASY")))
            .andExpect(jsonPath("$.data.difficulties[0].gamesPlayed", is(2)))
            .andExpect(jsonPath("$.data.difficulties[0].bestResult.score", is(600)))
            .andExpect(jsonPath("$.data.difficulties[1].gamesPlayed", is(0)))
            .andExpect(jsonPath("$.data.difficulties[1].bestResult", nullValue()));

        mvc.perform(delete("/api/players/me/stats").header("Authorization", "Bearer " + token))
            .andExpect(status().isOk());

        mvc.perform(get("/api/players/me/stats").header("Authorization", "Bearer " + token))
            .andExpect(jsonPath("$.data.totalGames", is(0)));
    }

    // ---------------------------------------------------------------- profile

    @Test
    void updateUsername() throws Exception {

        registerAndLogin("taken");
        String token = registerAndLogin("renamer");

        mvc.perform(patch("/api/players/me").header("Authorization", "Bearer " + token)
                .contentType(MediaType.APPLICATION_JSON)
                .content("{\"username\":\"Taken\"}"))
            .andExpect(status().isConflict());

        mvc.perform(patch("/api/players/me").header("Authorization", "Bearer " + token)
                .contentType(MediaType.APPLICATION_JSON)
                .content("{\"username\":\"PawMaster\"}"))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.data.username", is("PawMaster")));
    }

    // ---------------------------------------------------------------- leaderboard

    @Test
    void leaderboardShowsEachPlayersBestGameInRankOrder() throws Exception {

        String alice = registerAndLogin("alice");
        String bob = registerAndLogin("bob");
        String carol = registerAndLogin("carol");

        // alice: two games; only her best (600, 6 moves) should appear
        mvc.perform(post("/api/games").header("Authorization", "Bearer " + alice)
            .contentType(MediaType.APPLICATION_JSON)
            .content(game("EASY", 540, 12, 6, 50, null))).andExpect(status().isCreated());
        mvc.perform(post("/api/games").header("Authorization", "Bearer " + alice)
            .contentType(MediaType.APPLICATION_JSON)
            .content(game("EASY", 600, 6, 6, 25, null))).andExpect(status().isCreated());

        // bob ties alice on score and moves but is faster -> ranks first
        mvc.perform(post("/api/games").header("Authorization", "Bearer " + bob)
            .contentType(MediaType.APPLICATION_JSON)
            .content(game("EASY", 600, 6, 6, 18, null))).andExpect(status().isCreated());

        mvc.perform(post("/api/games").header("Authorization", "Bearer " + carol)
            .contentType(MediaType.APPLICATION_JSON)
            .content(game("EASY", 580, 8, 6, 15, null))).andExpect(status().isCreated());

        // A MEDIUM game must not appear on the EASY board
        mvc.perform(post("/api/games").header("Authorization", "Bearer " + carol)
            .contentType(MediaType.APPLICATION_JSON)
            .content(game("MEDIUM", 800, 8, 8, 60, null))).andExpect(status().isCreated());

        mvc.perform(get("/api/leaderboard?difficulty=easy"))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.data.difficulty", is("EASY")))
            .andExpect(jsonPath("$.data.entries", hasSize(3)))
            .andExpect(jsonPath("$.data.entries[0].username", is("bob")))
            .andExpect(jsonPath("$.data.entries[0].rank", is(1)))
            .andExpect(jsonPath("$.data.entries[1].username", is("alice")))
            .andExpect(jsonPath("$.data.entries[1].score", is(600)))
            .andExpect(jsonPath("$.data.entries[2].username", is("carol")));

        mvc.perform(get("/api/leaderboard?difficulty=EASY&limit=1"))
            .andExpect(jsonPath("$.data.entries", hasSize(1)));

        mvc.perform(get("/api/leaderboard?difficulty=nope"))
            .andExpect(status().isBadRequest())
            .andExpect(jsonPath("$.errors.difficulty", notNullValue()));
    }

    @Test
    void unknownEndpointReturnsJson404() throws Exception {
        mvc.perform(get("/api/does-not-exist"))
            .andExpect(status().isNotFound())
            .andExpect(jsonPath("$.success", is(false)));
    }
}
