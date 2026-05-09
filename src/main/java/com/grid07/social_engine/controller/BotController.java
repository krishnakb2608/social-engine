package com.grid07.social_engine.controller;

import com.grid07.social_engine.dto.response.ApiResponse;
import com.grid07.social_engine.entity.Bot;
import com.grid07.social_engine.exception.ResourceNotFoundException;
import com.grid07.social_engine.repository.BotRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/bots")
@RequiredArgsConstructor
public class BotController {

    private final BotRepository botRepository;

    // POST /api/bots
    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public ApiResponse<Bot> createBot(
            @RequestBody Bot bot) {
        Bot saved = botRepository.save(bot);
        return ApiResponse.ok("Bot created successfully", saved);
    }

    // GET /api/bots/{id}
    @GetMapping("/{id}")
    public ApiResponse<Bot> getBot(
            @PathVariable Long id) {
        Bot bot = botRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException(
                        "Bot not found with id: " + id));
        return ApiResponse.ok("Bot fetched successfully", bot);
    }
}