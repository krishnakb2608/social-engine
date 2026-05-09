package com.grid07.social_engine.scheduler;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.data.redis.core.RedisTemplate;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

import java.util.List;
import java.util.Set;

@Component
@RequiredArgsConstructor
@Slf4j
public class NotificationSweeper {

    private final RedisTemplate<String, String> redisTemplate;

    // Runs every 5 minutes
    @Scheduled(fixedRate = 5 * 60 * 1000)
    public void sweepPendingNotifications() {
        log.info("=== CRON Sweeper running ===");

        // Find all users with pending notifications
        Set<String> keys = redisTemplate.keys("user:*:pending_notifs");

        if (keys == null || keys.isEmpty()) {
            log.info("No pending notifications found.");
            return;
        }

        for (String key : keys) {
            Long size = redisTemplate.opsForList().size(key);
            if (size == null || size == 0) continue;

            // Pop ALL messages from the list atomically
            List<String> messages = redisTemplate.opsForList()
                    .range(key, 0, -1);

            // Clear the list immediately after reading
            redisTemplate.delete(key);

            if (messages != null && !messages.isEmpty()) {
                // Extract userId from key pattern "user:{id}:pending_notifs"
                String userId = key.split(":")[1];
                String firstMsg = messages.get(0);
                int others = messages.size() - 1;

                log.info("Summarized Push Notification to User {}: " +
                                "{} and [{}] others interacted with your posts.",
                        userId, firstMsg, others);
            }
        }
    }
}