package com.yash0x.blogapp.controller;

import com.yash0x.blogapp.dto.PostRequest;
import com.yash0x.blogapp.dto.PostResponse;
import com.yash0x.blogapp.entity.Post;
import com.yash0x.blogapp.entity.Tag;
import com.yash0x.blogapp.entity.User; // Import User entity
import com.yash0x.blogapp.exception.ResourceNotFoundException;
import com.yash0x.blogapp.service.PostService;
import com.yash0x.blogapp.service.UserService;

import jakarta.validation.Valid;

import org.springframework.data.domain.Page;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Set;
import java.util.stream.Collectors;

@RestController
@RequestMapping("/api/posts")
public class PostController {

    private final PostService postService;
    private final UserService userService;

    // Constructor injection.
    public PostController(PostService postService, UserService userService) {
        this.postService = postService;
        this.userService = userService;
    }

    // Convert Post entity into PostResponse DTO.
    private PostResponse toPostResponse(Post post) {

        Set<String> tagNames = post.getTags().stream()
                .map(Tag::getName)
                .collect(Collectors.toSet());

        return new PostResponse(
                post.getId(),
                post.getTitle(),
                post.getExcerpt(),
                post.getContent(),
                post.getAuthor().getId(),
                post.getAuthor().getName(),
                post.getPublishedAt(),
                post.isPublished(),
                tagNames
        );
    }

    // AUTHOR must use their own account; ADMIN can select any author.
    private User resolveAuthor(
            Long requestedAuthorId,
            Authentication authentication) {

        User currentUser = userService.getUserByEmail(authentication.getName())
                .orElseThrow(() ->
                        new ResourceNotFoundException("Logged-in user not found"));

        if ("ADMIN".equals(currentUser.getRole())) {

            return userService.getUserById(requestedAuthorId)
                    .orElseThrow(() ->
                            new ResourceNotFoundException(
                                    "User not found with ID: " + requestedAuthorId));
        }

        return currentUser;
    }

    // Create post.
    @PostMapping
    public ResponseEntity<PostResponse> createPost(
            @Valid @RequestBody PostRequest request,
            Authentication authentication) {

        Post post = new Post();

        post.setTitle(request.getTitle());
        post.setExcerpt(request.getExcerpt());
        post.setContent(request.getContent());

        // Resolve author from the logged-in account and role.
        User author = resolveAuthor(request.getAuthorId(), authentication);

        post.setAuthor(author);
        post.setPublishedAt(request.getPublishedAt());
        post.setPublished(request.isPublished());

        // Resolve tag IDs into tag references.
        Set<Tag> tags = request.getTagIds() == null
                ? Set.of()
                : request.getTagIds().stream()
                .map(id -> {
                    Tag tag = new Tag();
                    tag.setId(id);
                    return tag;
                })
                .collect(Collectors.toSet());

        post.setTags(tags);

        return ResponseEntity.ok(
                toPostResponse(postService.createPost(post)));
    }

    // Get all posts.
    @GetMapping
    public ResponseEntity<List<PostResponse>> getAllPosts() {

        List<PostResponse> posts = postService.getAllPosts()
                .stream()
                .map(this::toPostResponse)
                .toList();

        return ResponseEntity.ok(posts);
    }

    // Search, filter, sort and paginate posts.
    @GetMapping("/search")
    public ResponseEntity<Page<PostResponse>> searchPosts(
            @RequestParam(required = false) String search,
            @RequestParam(required = false) Long authorId,
            @RequestParam(required = false) List<Long> tagId,
            @RequestParam(required = false)
            @DateTimeFormat(iso = DateTimeFormat.ISO.DATE_TIME)
            LocalDateTime fromDate,
            @RequestParam(required = false)
            @DateTimeFormat(iso = DateTimeFormat.ISO.DATE_TIME)
            LocalDateTime toDate,
            @RequestParam(defaultValue = "1") int start,
            @RequestParam(defaultValue = "10") int limit,
            @RequestParam(defaultValue = "desc") String order) {

        Page<PostResponse> result = postService.searchPosts(
                search,
                authorId,
                tagId,
                fromDate,
                toDate,
                start,
                limit,
                "publishedAt",
                order
        ).map(this::toPostResponse);

        return ResponseEntity.ok(result);
    }

    // Get post by ID.
    @GetMapping("/{id}")
    public ResponseEntity<PostResponse> getPostById(@PathVariable Long id) {

        Post post = postService.getPostById(id)
                .orElseThrow(() ->
                        new ResourceNotFoundException(
                                "Post not found with ID: " + id));

        // Do not expose unpublished posts through the public reading API.
        if (!post.isPublished()) {
            throw new ResourceNotFoundException(
                    "Post not found with ID: " + id);
        }

        return ResponseEntity.ok(toPostResponse(post));
    }

    // Update post.
    @PutMapping("/{id}")
    public ResponseEntity<PostResponse> updatePost(
            @PathVariable Long id,
            @Valid @RequestBody PostRequest request,
            Authentication authentication) {

        Post post = new Post();

        post.setTitle(request.getTitle());
        post.setExcerpt(request.getExcerpt());
        post.setContent(request.getContent());

        // AUTHOR remains the author of their own post.
        // ADMIN can select another author.
        User author = resolveAuthor(request.getAuthorId(), authentication);

        post.setAuthor(author);
        post.setPublishedAt(request.getPublishedAt());
        post.setPublished(request.isPublished());

        Set<Tag> tags = request.getTagIds() == null
                ? Set.of()
                : request.getTagIds().stream()
                .map(tagId -> {
                    Tag tag = new Tag();
                    tag.setId(tagId);
                    return tag;
                })
                .collect(Collectors.toSet());

        post.setTags(tags);

        return ResponseEntity.ok(
                toPostResponse(postService.updatePost(id, post)));
    }

    // Delete post.
    @DeleteMapping("/{id}")
    public ResponseEntity<Void> deletePost(@PathVariable Long id) {

        postService.deletePost(id);

        return ResponseEntity.noContent().build();
    }
}
