package com.grid07.social_engine.service;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.data.redis.core.RedisTemplate;
import org.springframework.stereotype.Service;

@Service
@RequiredArgsConstructor
@Slf4j
public class ViralityService {

    private final RedisTemplate<String, String> redisTemplate;

    // Redis key patterns
    private static final String VIRALITY_KEY = "post:%d:virality_score";
    private static final String BOT_COUNT_KEY = "post:%d:bot_count";

    /**
     * Increments virality score based on interaction type.
     * Bot Reply    = +1  point
     * Human Like   = +20 points
     * Human Comment= +50 points
     */
    public void incrementViralityScore(Long postId, String interactionType) {
        String key = String.format(VIRALITY_KEY, postId);

        switch (interactionType) {
            case "BOT_REPLY" -> {
                redisTemplate.opsForValue().increment(key, 1);
                log.info("Virality +1 (Bot Reply) for post {}", postId);
            }
            case "HUMAN_LIKE" -> {
                redisTemplate.opsForValue().increment(key, 20);
                log.info("Virality +20 (Human Like) for post {}", postId);
            }
            case "HUMAN_COMMENT" -> {
                redisTemplate.opsForValue().increment(key, 50);
                log.info("Virality +50 (Human Comment) for post {}", postId);
            }
            default -> log.warn("Unknown interaction type: {}", interactionType);
        }
    }

    /**
     * Returns current virality score for a post.
     */
    public Long getViralityScore(Long postId) {
        String value = redisTemplate.opsForValue()
                .get(String.format(VIRALITY_KEY, postId));
        return value != null ? Long.parseLong(value) : 0L;
    }

    /**
     * Atomically increments bot reply count for a post.
     * Redis INCR is single-threaded — guaranteed atomic.
     * Returns the NEW value after incrementing.
     */
    public Long incrementBotCount(Long postId) {
        String key = String.format(BOT_COUNT_KEY, postId);
        return redisTemplate.opsForValue().increment(key);
    }

    /**
     * Decrements bot count — called when a request is rejected
     * after the count already exceeded the cap.
     */
    public void decrementBotCount(Long postId) {
        String key = String.format(BOT_COUNT_KEY, postId);
        redisTemplate.opsForValue().decrement(key);
    }

    /**
     * Returns current bot reply count for a post.
     */
    public Long getBotCount(Long postId) {
        String value = redisTemplate.opsForValue()
                .get(String.format(BOT_COUNT_KEY, postId));
        return value != null ? Long.parseLong(value) : 0L;
    }
}