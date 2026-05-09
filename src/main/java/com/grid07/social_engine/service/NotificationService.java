package com.grid07.social_engine.service;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.data.redis.core.RedisTemplate;
import org.springframework.stereotype.Service;

import java.util.concurrent.TimeUnit;

@Service
@RequiredArgsConstructor
@Slf4j
public class NotificationService {

    private final RedisTemplate<String, String> redisTemplate;

    private static final long NOTIF_COOLDOWN_MINUTES = 15;

    /**
     * Called whenever a bot interacts with a user's post.
     *
     * LOGIC:
     * Check if user has a 15-minute notification cooldown key in Redis.
     *
     * If YES (cooldown active):
     *   → Push notification into a Redis List (queue it for later)
     *   → The CRON sweeper will batch-send these every 5 minutes
     *
     * If NO (no cooldown):
     *   → Send notification immediately (log to console)
     *   → Set a 15-minute cooldown key so next notifications get queued
     */
    public void handleBotInteraction(
            Long userId, Long botId, Long postId) {

        String cooldownKey = "notif:cooldown:" + userId;
        String pendingKey  = "user:" + userId + ":pending_notifs";
        String notifMsg    = "Bot " + botId +
                " replied to your post " + postId;

        Boolean isOnCooldown = redisTemplate.hasKey(cooldownKey);

        if (Boolean.TRUE.equals(isOnCooldown)) {
            // User already got a notification recently
            // Queue this one into a Redis List for batching
            redisTemplate.opsForList().rightPush(pendingKey, notifMsg);
            log.info("Notification QUEUED for user {}: {}", userId, notifMsg);

        } else {
            // No cooldown active — send immediately
            log.info("Push Notification Sent to User {}: {}", userId, notifMsg);

            // Set 15-minute cooldown so next notifications get queued
            redisTemplate.opsForValue().set(
                    cooldownKey, "1",
                    NOTIF_COOLDOWN_MINUTES, TimeUnit.MINUTES);
        }
    }
}