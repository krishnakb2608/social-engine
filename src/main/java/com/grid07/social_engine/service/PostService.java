package com.grid07.social_engine.service;
import com.grid07.social_engine.dto.request.CreateCommentRequest;
import com.grid07.social_engine.dto.request.CreatePostRequest;
import com.grid07.social_engine.dto.request.LikePostRequest;
import com.grid07.social_engine.entity.Comment;
import com.grid07.social_engine.entity.Post;
import com.grid07.social_engine.enums.AuthorType;
import com.grid07.social_engine.exception.ResourceNotFoundException;
import com.grid07.social_engine.repository.CommentRepository;
import com.grid07.social_engine.repository.PostRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
@Slf4j
@Transactional
public class PostService {

    private final PostRepository postRepository;
    private final CommentRepository commentRepository;
    private final GuardrailService guardrailService;
    private final ViralityService viralityService;
    private final NotificationService notificationService;

    /**
     * Creates a new post and saves it to PostgreSQL.
     */
    public Post createPost(CreatePostRequest request) {
        Post post = Post.builder()
                .authorId(request.getAuthorId())
                .authorType(request.getAuthorType())
                .content(request.getContent())
                .build();

        Post saved = postRepository.save(post);
        log.info("Post created with id {} by {} {}",
                saved.getId(), saved.getAuthorType(), saved.getAuthorId());
        return saved;
    }

    /**
     * Adds a comment to a post.
     *
     * ORDER OF OPERATIONS (critical):
     * 1. Check post exists
     * 2. Run ALL Redis guardrails BEFORE touching the DB
     * 3. Only if all guardrails pass → save comment to PostgreSQL
     * 4. Update virality score in Redis
     * 5. Trigger notification engine
     *
     * This ensures DB is only written if Redis guardrails allow it.
     */
    public Comment addComment(Long postId, CreateCommentRequest request) {

        // Step 1 — verify post exists
        Post post = postRepository.findById(postId)
                .orElseThrow(() -> new ResourceNotFoundException(
                        "Post not found with id: " + postId));

        boolean isBotComment = request.getAuthorType() == AuthorType.BOT;

        if (isBotComment) {
            // Step 2 — run all 3 guardrails before DB write
            // If any guardrail throws, DB is never touched
            guardrailService.checkAndIncrementBotCount(postId);
            guardrailService.checkDepthLevel(request.getDepthLevel());

            // Cooldown only applies when bot replies to a human's post
            if (post.getAuthorType() == AuthorType.USER) {
                guardrailService.checkBotCooldown(
                        request.getAuthorId(), post.getAuthorId());
            }
        }

        // Step 3 — all guardrails passed, save to PostgreSQL
        Comment comment = Comment.builder()
                .postId(postId)
                .authorId(request.getAuthorId())
                .authorType(request.getAuthorType())
                .content(request.getContent())
                .depthLevel(request.getDepthLevel())
                .build();

        Comment saved = commentRepository.save(comment);
        log.info("Comment saved with id {} on post {}", saved.getId(), postId);

        // Step 4 — update virality score in Redis
        if (isBotComment) {
            viralityService.incrementViralityScore(postId, "BOT_REPLY");

            // Step 5 — trigger notification engine
            // Only notify if the post owner is a human user
            if (post.getAuthorType() == AuthorType.USER) {
                notificationService.handleBotInteraction(
                        post.getAuthorId(),
                        request.getAuthorId(),
                        postId);
            }
        } else {
            viralityService.incrementViralityScore(postId, "HUMAN_COMMENT");
        }

        return saved;
    }

    /**
     * Likes a post — updates virality score by +20 in Redis.
     * No DB write needed for likes.
     */
    public void likePost(Long postId, LikePostRequest request) {
        if (!postRepository.existsById(postId)) {
            throw new ResourceNotFoundException(
                    "Post not found with id: " + postId);
        }

        viralityService.incrementViralityScore(postId, "HUMAN_LIKE");
        log.info("Post {} liked by user {}", postId, request.getUserId());
    }

    /**
     * Fetches a single post by id.
     */
    @Transactional(readOnly = true)
    public Post getPost(Long postId) {
        return postRepository.findById(postId)
                .orElseThrow(() -> new ResourceNotFoundException(
                        "Post not found with id: " + postId));
    }
}