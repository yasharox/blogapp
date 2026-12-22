
package com.yash0x.blogapp.service;

import com.yash0x.blogapp.entity.Comment;
import com.yash0x.blogapp.repository.CommentRepository;
import com.yash0x.blogapp.exception.ResourceNotFoundException;

import org.springframework.stereotype.Service;

import java.util.List;
import java.util.Optional;

@Service
public class CommentService {

    private final CommentRepository commentRepository;
    private final PostService postService;

    // Constructor injection.
    public CommentService(
            CommentRepository commentRepository,
            PostService postService) {

        this.commentRepository = commentRepository;
        this.postService = postService;
    }

    // CREATE COMMENT
    // Public comment submission remains supported.
    public Comment createComment(Comment comment) {
        return commentRepository.save(comment);
    }

    // GET ALL COMMENTS
    public List<Comment> getAllComments() {
        return commentRepository.findAll();
    }

    // GET COMMENT BY ID
    public Optional<Comment> getCommentById(Long id) {
        return commentRepository.findById(id);
    }

    // GET COMMENTS BY POST ID
    public List<Comment> getCommentsByPostId(Long postId) {
        return commentRepository.findByPostIdOrderByCreatedAtDesc(postId);
    }

    // UPDATE COMMENT
    public Comment updateComment(Long id, Comment updatedComment) {

        // Find the existing comment.
        Comment existingComment = commentRepository.findById(id)
                .orElseThrow(() ->
                        new ResourceNotFoundException(
                                "Comment not found with ID: " + id));

        // Check ownership of the ORIGINAL post.
        // ADMIN can update any comment.
        // AUTHOR can update comments on their own posts.
        postService.checkPostOwnership(
                existingComment.getPost().getId());

        // Do not allow moving a comment to another post.
        if (updatedComment.getPost() != null
                && !existingComment.getPost().getId()
                .equals(updatedComment.getPost().getId())) {

            throw new IllegalArgumentException(
                    "A comment cannot be moved to another post");
        }

        // Update only the comment fields.
        existingComment.setName(updatedComment.getName());
        existingComment.setEmail(updatedComment.getEmail());
        existingComment.setComment(updatedComment.getComment());

        // Preserve the original post relationship.
        return commentRepository.save(existingComment);
    }

    // DELETE COMMENT
    public void deleteComment(Long id) {

        // Find the existing comment.
        Comment existingComment = commentRepository.findById(id)
                .orElseThrow(() ->
                        new ResourceNotFoundException(
                                "Comment not found with ID: " + id));

        // Check ownership of the post associated with this comment.
        postService.checkPostOwnership(
                existingComment.getPost().getId());

        // Delete only after ownership is verified.
        commentRepository.delete(existingComment);
    }
}
