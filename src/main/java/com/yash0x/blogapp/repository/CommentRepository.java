package com.yash0x.blogapp.repository;

import com.yash0x.blogapp.entity.Comment;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

public interface CommentRepository extends JpaRepository<Comment,Long> {

    @Override
    @EntityGraph(attributePaths = {"post", "post.author", "post.tags"})
    List<Comment> findAll();

    @Override
    @EntityGraph(attributePaths = {"post", "post.author", "post.tags"})
    Optional<Comment> findById(Long id);

    // Fetch comments belonging to one post, newest first.
    List<Comment> findByPostIdOrderByCreatedAtDesc(Long postId);
}
