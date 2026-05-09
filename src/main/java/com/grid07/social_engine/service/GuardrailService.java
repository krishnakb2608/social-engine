package com.grid07.social_engine.service;

import com.grid07.social_engine.exception.TooManyRequestsException;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.data.redis.core.RedisTemplate;
import org.springframework.stereotype.Service;

import java.util.concurrent.TimeUnit;

@Service
@RequiredArgsConstructor
@Slf4j
public class GuardrailService {

    private final RedisTemplate<String, String> redisTemplate;
    private final ViralityService viralityService;

    private static final int HORIZONTAL_CAP = 100;
    private static final int VERTICAL_CAP = 20;
    private static final long COOLDOWN_MINUTES = 10;

    /**
     * HORIZONTAL CAP — max 100 bot replies per post.
     *
     * HOW THREAD SAFETY IS GUARANTEED:
     * Redis INCR is an atomic single operation.
     * Even if 200 threads call this at the exact same millisecond,
     * Redis processes each INCR one at a time internally.
     * So the counter will go 1, 2, 3... 100, 101, 102...
     * never jumping or duplicating values.
     *
     * When we get back 101, we know we are the 101st thread.
     * We compensate by decrementing and reject with 429.
     * Threads 1-100 all pass. Thread 101+ all get rejected.
     * Exactly 100 bot comments will ever be saved. Guaranteed.
     */
    public void checkAndIncrementBotCount(Long postId) {
        Long newCount = viralityService.incrementBotCount(postId);
        log.info("Bot count for post {} is now {}", postId, newCount);

        if (newCount > HORIZONTAL_CAP) {
            // Compensate the over-increment
            viralityService.decrementBotCount(postId);
            throw new TooManyRequestsException(
                    "Post " + postId + " has reached the maximum limit " +
                            "of " + HORIZONTAL_CAP + " bot replies. " +
                            "Request rejected with 429.");
        }
    }

    /**
     * VERTICAL CAP — comment thread cannot exceed 20 levels deep.
     *
     * This is a simple stateless check — no Redis needed.
     * The depth level is sent in the request body.
     * If depth > 20, reject immediately.
     */
    public void checkDepthLevel(int depthLevel) {
        if (depthLevel > VERTICAL_CAP) {
            throw new TooManyRequestsException(
                    "Comment thread has exceeded the maximum depth of " +
                            VERTICAL_CAP + " levels. " +
                            "Request rejected with 429.");
        }
    }

    /**
     * COOLDOWN CAP — a bot cannot interact with the same human
     * more than once per 10 minutes.
     *
     * HOW THREAD SAFETY IS GUARANTEED:
     * Redis SET NX (setIfAbsent) is an atomic compare-and-set.
     * Only ONE thread can successfully set the key from
     * non-existent to a value.
     * All other threads will see the key already exists
     * and get FALSE back — they are rejected immediately.
     *
     * The key expires automatically after 10 minutes (TTL).
     * After expiry, the bot can interact with that human again.
     */
    public void checkBotCooldown(Long botId, Long humanId) {
        String cooldownKey = "cooldown:bot_" + botId + ":human_" + humanId;

        Boolean wasSet = redisTemplate.opsForValue()
                .setIfAbsent(cooldownKey, "1", COOLDOWN_MINUTES, TimeUnit.MINUTES);

        if (Boolean.FALSE.equals(wasSet)) {
            throw new TooManyRequestsException(
                    "Bot " + botId + " is on cooldown for user " + humanId +
                            ". This bot already interacted with this user " +
                            "within the last " + COOLDOWN_MINUTES + " minutes. " +
                            "Request rejected with 429.");
        }

        log.info("Cooldown set for bot {} and human {} — expires in {} minutes",
                botId, humanId, COOLDOWN_MINUTES);
    }
}