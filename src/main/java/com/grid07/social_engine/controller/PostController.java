package com.grid07.social_engine.controller;

import com.grid07.social_engine.dto.request.CreateCommentRequest;
import com.grid07.social_engine.dto.request.CreatePostRequest;
import com.grid07.social_engine.dto.request.LikePostRequest;
import com.grid07.social_engine.dto.response.ApiResponse;
import com.grid07.social_engine.entity.Comment;
import com.grid07.social_engine.entity.Post;
import com.grid07.social_engine.service.PostService;
import com.grid07.social_engine.service.ViralityService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api")
@RequiredArgsConstructor
@Validated
public class PostController {

    private final PostService postService;
    private final ViralityService viralityService;

    // POST /api/posts
    @PostMapping("/posts")
    @ResponseStatus(HttpStatus.CREATED)
    public ApiResponse<Post> createPost(
            @Valid @RequestBody CreatePostRequest request) {
        Post post = postService.createPost(request);
        return ApiResponse.ok("Post created successfully", post);
    }

    // POST /api/posts/{postId}/comments
    @PostMapping("/posts/{postId}/comments")
    @ResponseStatus(HttpStatus.CREATED)
    public ApiResponse<Comment> addComment(
            @PathVariable Long postId,
            @Valid @RequestBody CreateCommentRequest request) {
        Comment comment = postService.addComment(postId, request);
        return ApiResponse.ok("Comment added successfully", comment);
    }

    // POST /api/posts/{postId}/like
    @PostMapping("/posts/{postId}/like")
    public ApiResponse<Void> likePost(
            @PathVariable Long postId,
            @Valid @RequestBody LikePostRequest request) {
        postService.likePost(postId, request);
        return ApiResponse.ok("Post liked successfully", null);
    }

    // GET /api/posts/{postId}
    @GetMapping("/posts/{postId}")
    public ApiResponse<Post> getPost(
            @PathVariable Long postId) {
        Post post = postService.getPost(postId);
        return ApiResponse.ok("Post fetched successfully", post);
    }

    // GET /api/posts/{postId}/virality
    @GetMapping("/posts/{postId}/virality")
    public ApiResponse<Long> getViralityScore(
            @PathVariable Long postId) {
        Long score = viralityService.getViralityScore(postId);
        return ApiResponse.ok("Virality score fetched", score);
    }
}