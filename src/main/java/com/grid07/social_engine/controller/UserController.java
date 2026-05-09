package com.grid07.social_engine.controller;

import com.grid07.social_engine.dto.response.ApiResponse;
import com.grid07.social_engine.entity.User;
import com.grid07.social_engine.exception.ResourceNotFoundException;
import com.grid07.social_engine.repository.UserRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/users")
@RequiredArgsConstructor
public class UserController {

    private final UserRepository userRepository;

    // POST /api/users
    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public ApiResponse<User> createUser(
            @RequestBody User user) {
        User saved = userRepository.save(user);
        return ApiResponse.ok("User created successfully", saved);
    }

    // GET /api/users/{id}
    @GetMapping("/{id}")
    public ApiResponse<User> getUser(
            @PathVariable Long id) {
        User user = userRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException(
                        "User not found with id: " + id));
        return ApiResponse.ok("User fetched successfully", user);
    }
}