package com.pawflip.api.task;

import java.time.Instant;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

import com.pawflip.api.dao.SessionDAO;

/** Removes expired login sessions once an hour. */
@Component
public class SessionCleanupTask {

    private static final Logger log = LoggerFactory.getLogger(SessionCleanupTask.class);

    private final SessionDAO sessionDAO;

    public SessionCleanupTask(SessionDAO sessionDAO) {
        this.sessionDAO = sessionDAO;
    }

    @Scheduled(initialDelayString = "PT1M", fixedDelayString = "PT1H")
    public void removeExpiredSessions() {

        try {
            int removed = sessionDAO.deleteExpiredSessions(Instant.now());

            if (removed > 0) {
                log.info("Removed {} expired session(s)", removed);
            }

        } catch (RuntimeException e) {
            log.warn("Could not clean up expired sessions: {}", e.getMessage());
        }
    }
}
