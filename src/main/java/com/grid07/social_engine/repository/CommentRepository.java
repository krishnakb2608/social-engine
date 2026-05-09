package com.grid07.social_engine.repository;

import com.grid07.social_engine.entity.Comment;
import com.grid07.social_engine.enums.AuthorType;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;
import java.util.List;

@Repository
public interface CommentRepository extends JpaRepository<Comment, Long> {
    List<Comment> findByPostId(Long postId);
    long countByPostIdAndAuthorType(Long postId, AuthorType authorType);
}