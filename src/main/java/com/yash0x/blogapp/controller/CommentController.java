
package com.yash0x.blogapp.controller;

import com.yash0x.blogapp.dto.CommentRequest;
import com.yash0x.blogapp.dto.CommentResponse;
import com.yash0x.blogapp.entity.Comment;
import com.yash0x.blogapp.entity.Post;
import com.yash0x.blogapp.exception.ResourceNotFoundException;
import com.yash0x.blogapp.service.CommentService;
import com.yash0x.blogapp.service.PostService;

import jakarta.validation.Valid;

import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/comments")
public class CommentController {

    private final CommentService commentService;
    private final PostService postService;

    // Constructor injection.
    public CommentController(
            CommentService commentService,
            PostService postService) {

        this.commentService = commentService;
        this.postService = postService;
    }

    // Convert Comment entity into CommentResponse DTO.
    private CommentResponse toCommentResponse(Comment comment) {

        return new CommentResponse(
                comment.getId(),
                comment.getName(),
                comment.getEmail(),
                comment.getComment(),
                comment.getPost().getId(),
                comment.getPost().getTitle(),
                comment.getCreatedAt(),
                comment.getUpdatedAt()
        );
    }

    // CREATE COMMENT
    @PostMapping
    public ResponseEntity<CommentResponse> createComment(
            @Valid @RequestBody CommentRequest request) {

        // Find the post associated with this comment.
        Post post = postService.getPostById(request.getPostId())
                .orElseThrow(() ->
                        new ResourceNotFoundException(
                                "Post not found with ID: "
                                        + request.getPostId()));

        // Convert request data into Comment entity.
        Comment comment = new Comment();

        comment.setName(request.getName());
        comment.setEmail(request.getEmail());
        comment.setComment(request.getComment());
        comment.setPost(post);

        // Save the comment.
        Comment savedComment = commentService.createComment(comment);

        return ResponseEntity.ok(toCommentResponse(savedComment));
    }

    // GET ALL COMMENTS
    @GetMapping
    public ResponseEntity<List<CommentResponse>> getAllComments() {

        List<CommentResponse> comments =
                commentService.getAllComments()
                        .stream()
                        .map(this::toCommentResponse)
                        .toList();

        return ResponseEntity.ok(comments);
    }

    // GET COMMENT BY ID
    @GetMapping("/{id}")
    public ResponseEntity<CommentResponse> getCommentById(
            @PathVariable Long id) {

        Comment comment = commentService.getCommentById(id)
                .orElseThrow(() ->
                        new ResourceNotFoundException(
                                "Comment not found with ID: " + id));

        return ResponseEntity.ok(toCommentResponse(comment));
    }

    // UPDATE COMMENT
    @PutMapping("/{id}")
    public ResponseEntity<CommentResponse> updateComment(
            @PathVariable Long id,
            @Valid @RequestBody CommentRequest request) {

        // Validate that the supplied post exists.
        // CommentService also verifies that it is the original post.
        Post post = postService.getPostById(request.getPostId())
                .orElseThrow(() ->
                        new ResourceNotFoundException(
                                "Post not found with ID: "
                                        + request.getPostId()));

        // Convert request data into Comment entity.
        Comment comment = new Comment();

        comment.setName(request.getName());
        comment.setEmail(request.getEmail());
        comment.setComment(request.getComment());
        comment.setPost(post);

        // Service checks ownership before updating.
        Comment updatedComment =
                commentService.updateComment(id, comment);

        return ResponseEntity.ok(toCommentResponse(updatedComment));
    }

    // DELETE COMMENT
    @DeleteMapping("/{id}")
    public ResponseEntity<Void> deleteComment(
            @PathVariable Long id) {

        // Service checks ownership before deleting.
        commentService.deleteComment(id);

        // HTTP 204 means successful deletion.
        return ResponseEntity.noContent().build();
    }
}
