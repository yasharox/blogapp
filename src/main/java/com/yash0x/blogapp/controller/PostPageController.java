
package com.yash0x.blogapp.controller;

import com.yash0x.blogapp.entity.Comment;
import com.yash0x.blogapp.entity.Post;
import com.yash0x.blogapp.entity.Tag;
import com.yash0x.blogapp.entity.User;
import com.yash0x.blogapp.exception.ResourceNotFoundException;
import com.yash0x.blogapp.repository.UserRepository;
import com.yash0x.blogapp.service.CommentService;
import com.yash0x.blogapp.service.PostService;
import com.yash0x.blogapp.service.TagService;
import com.yash0x.blogapp.service.UserService;

import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.authentication.AnonymousAuthenticationToken;
import org.springframework.security.core.Authentication;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.*;

import java.time.LocalDateTime;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.stream.Collectors;

@Controller
public class PostPageController {

    private final PostService postService;
    private final CommentService commentService;
    private final UserService userService;
    private final TagService tagService;
    private final UserRepository userRepository;

    // Inject the services and repository used by this controller.
    public PostPageController(
            PostService postService,
            CommentService commentService,
            UserService userService,
            TagService tagService,
            UserRepository userRepository) {

        this.postService = postService;
        this.commentService = commentService;
        this.userService = userService;
        this.tagService = tagService;
        this.userRepository = userRepository;
    }

    // two methods used
    // 1. Non-mapped helper methods - Spring MVC never exposes them as URL endpoints.
    //          -> They are internal authorization helpers:
    // 2. Mapped handler method - This is the actual HTTP endpoint that serves the Post Details page:

    // Find the logged-in user using their email address.
    private User getCurrentUser(Authentication authentication) {

        if (authentication == null
                || !authentication.isAuthenticated()
                || authentication instanceof AnonymousAuthenticationToken) {

            throw new AccessDeniedException("Authentication required");
        }

        return userRepository.findByEmail(authentication.getName())
                .orElseThrow(() ->
                        new ResourceNotFoundException("User not found"));
    }

    // ADMIN can select any author; AUTHOR must use their own account.
    private User resolvePostAuthor(Long authorId, User currentUser) {

        if ("ADMIN".equals(currentUser.getRole())) {

            if (authorId == null) {
                return currentUser;
            }

            return userService.getUserById(authorId)
                    .orElseThrow(() ->
                            new ResourceNotFoundException(
                                    "User not found: " + authorId));
        }

        return currentUser;
    }

    // Convert selected tag IDs into Tag objects for legacy routes.
    private Set<Tag> buildSelectedTags(List<Long> tagIds) {

        // private - only post page controller class can use this method
        // Set<Tag> -collection of Tag object ( return type) with no duplicates
        // List<Long> tagIds) - Input parameter a list of Ids

        Set<Tag> selectedTags = new HashSet<>();

        if (tagIds != null) {

            for (Long tagId : tagIds) {

                Tag tag = new Tag();
                tag.setId(tagId);
                selectedTags.add(tag);
            }
        }

        return selectedTags;
    }

    // Check whether the current user can edit or delete this post.
    private void checkPostOwnership(Post post, User currentUser) {

        if (!"ADMIN".equals(currentUser.getRole())
                && !post.getAuthor().getId().equals(currentUser.getId())) {

            throw new AccessDeniedException(
                    "You are not allowed to manage this post");
        }
    }

    // Determine whether the current user can see management controls.
    //Spring MVC never exposes them as URL endpoints. They are internal authorization helpers:
    private boolean canManagePost(
            Post post,
            Authentication authentication) {

        // Anonymous visitors cannot manage posts.
        if (authentication == null
                || !authentication.isAuthenticated()
                || authentication instanceof AnonymousAuthenticationToken) {

            return false;
        }

        // ADMIN can manage every post.
        boolean isAdmin = authentication.getAuthorities().stream()
                .anyMatch(authority ->
                        authority.getAuthority().equals("ROLE_ADMIN"));

        if (isAdmin) {
            return true;
        }

        // AUTHOR can manage only their own posts.
        boolean isAuthor = authentication.getAuthorities().stream()
                .anyMatch(authority ->
                        authority.getAuthority().equals("ROLE_AUTHOR"));

        if (!isAuthor) {
            return false;
        }

        return userRepository.findByEmail(authentication.getName())
                .map(user ->
                        post.getAuthor().getId().equals(user.getId()))
                .orElse(false);
    }

    // --------------------------------------------------
    // POST DETAILS
    // URL: GET /posts/{id}
    // --------------------------------------------------

    @GetMapping("/posts/{id}")
    public String postDetails(
            @PathVariable Long id,
            Model model,
            Authentication authentication) {

        Post post = postService.getPostById(id)
                .orElseThrow(() ->
                        new ResourceNotFoundException(
                                "Post not found: " + id));

        model.addAttribute("post", post);

        model.addAttribute(
                "comments",
                commentService.getCommentsByPostId(id)
        );

        // Controls whether post and comment management buttons appear.
        model.addAttribute(
                "canManagePost",
                canManagePost(post, authentication)
        );

        return "post-details";
    }

    // --------------------------------------------------
    // OLD CREATE URL - REDIRECT
    // URL: GET /posts/new
    // --------------------------------------------------

    @GetMapping("/posts/new")
    public String oldCreatePostUrl() {
        return "redirect:/newpost";
    }

    // --------------------------------------------------
    // OLD EDIT URL - REDIRECT
    // URL: GET /posts/{id}/edit
    // --------------------------------------------------

    @GetMapping("/posts/{id}/edit")
    public String oldEditPostUrl(@PathVariable Long id) {
        return "redirect:/newpost?id=" + id;
    }

    // --------------------------------------------------
    // CREATE / EDIT FORM
    // URL: GET /newpost
    // URL: GET /newpost?id={id}
    // --------------------------------------------------

    @GetMapping("/newpost")
    public String showPostForm(
            @RequestParam(required = false) Long id,
            Model model,
            Authentication authentication) {

        User currentUser = getCurrentUser(authentication);

        Post post;
        boolean editMode = id != null;

        if (editMode) {

            post = postService.getPostById(id)
                    .orElseThrow(() ->
                            new ResourceNotFoundException(
                                    "Post not found: " + id));

            // Only ADMIN or the post's author can edit it.
            checkPostOwnership(post, currentUser);

        } else {
            post = new Post();
        }

        model.addAttribute("post", post);
        model.addAttribute("tags", tagService.getAllTags());
        model.addAttribute("currentUser", currentUser);
        model.addAttribute("editMode", editMode);

        // Populate the comma-separated tag field when editing.
        String existingTagNames = post.getTags()
                .stream()
                .map(Tag::getName)
                .collect(Collectors.joining(", "));

        model.addAttribute("existingTagNames", existingTagNames);

        return "post-form";
    }

    // --------------------------------------------------
    // CREATE / UPDATE POST
    // URL: POST /newpost
    // --------------------------------------------------

    @PostMapping("/newpost")
    public String savePost(
            @RequestParam(required = false) Long id,
            @RequestParam String title,
            @RequestParam String content,
            @RequestParam(required = false) String tagNames,
            Authentication authentication) {

        User currentUser = getCurrentUser(authentication);

        Post post;
        boolean editMode = id != null;

        if (editMode) {

            post = postService.getPostById(id)
                    .orElseThrow(() ->
                            new ResourceNotFoundException(
                                    "Post not found: " + id));

            // Check ownership again when the form is submitted.
            checkPostOwnership(post, currentUser);

        } else {

            post = new Post();

            // The logged-in user becomes the author of a new post.
            post.setAuthor(currentUser);
        }

        post.setTitle(title);
        post.setContent(content);

        // Generate the excerpt automatically from the content.
        String excerpt = content.length() > 500
                ? content.substring(0, 500)
                : content;

        post.setExcerpt(excerpt);

        // Publish the post immediately.
        post.setPublished(true);

        // Set the publication date for a new post.
        if (post.getPublishedAt() == null) {
            post.setPublishedAt(LocalDateTime.now());
        }

        // Reuse existing tags and create missing tags.
        // This also replaces the associations when editing.
        post.setTags(tagService.resolveOrCreateTags(tagNames));

        if (editMode) {

            postService.updatePost(id, post);

            return "redirect:/posts/" + id;
        }

        postService.createPost(post);

        return "redirect:/";
    }

    // --------------------------------------------------
    // LEGACY CREATE POST
    // URL: POST /posts
    // Kept for compatibility with existing callers.
    // --------------------------------------------------

    @PostMapping("/posts")
    public String createPost(
            @RequestParam String title,
            @RequestParam String excerpt,
            @RequestParam String content,
            @RequestParam(required = false) Long authorId,
            @RequestParam(required = false)
            @DateTimeFormat(iso = DateTimeFormat.ISO.DATE_TIME)
            LocalDateTime publishedAt,
            @RequestParam(defaultValue = "false") boolean published,
            @RequestParam(required = false) List<Long> tagIds,
            Authentication authentication) {

        User currentUser = getCurrentUser(authentication);

        User author = resolvePostAuthor(authorId, currentUser);

        Post post = new Post();
        post.setTitle(title);
        post.setExcerpt(excerpt);
        post.setContent(content);
        post.setAuthor(author);
        post.setPublishedAt(publishedAt);
        post.setPublished(published);
        post.setTags(buildSelectedTags(tagIds));

        postService.createPost(post);

        return "redirect:/";
    }

    // --------------------------------------------------
    // LEGACY UPDATE POST
    // URL: POST /posts/{id}/update
    // --------------------------------------------------

    @PostMapping("/posts/{id}/update")
    public String updatePost(
            @PathVariable Long id,
            @RequestParam String title,
            @RequestParam String excerpt,
            @RequestParam String content,
            @RequestParam(required = false) Long authorId,
            @RequestParam(required = false)
            @DateTimeFormat(iso = DateTimeFormat.ISO.DATE_TIME)
            LocalDateTime publishedAt,
            @RequestParam(defaultValue = "false") boolean published,
            @RequestParam(required = false) List<Long> tagIds,
            Authentication authentication) {

        User currentUser = getCurrentUser(authentication);

        Post existingPost = postService.getPostById(id)
                .orElseThrow(() ->
                        new ResourceNotFoundException(
                                "Post not found: " + id));

        // Only ADMIN or the post's author can update it.
        checkPostOwnership(existingPost, currentUser);

        User author = "ADMIN".equals(currentUser.getRole())
                ? resolvePostAuthor(authorId, currentUser)
                : existingPost.getAuthor();

        Post updatedPost = new Post();
        updatedPost.setTitle(title);
        updatedPost.setExcerpt(excerpt);
        updatedPost.setContent(content);
        updatedPost.setAuthor(author);
        updatedPost.setPublishedAt(publishedAt);
        updatedPost.setPublished(published);
        updatedPost.setTags(buildSelectedTags(tagIds));

        postService.updatePost(id, updatedPost);

        return "redirect:/posts/" + id;
    }

    // --------------------------------------------------
    // DELETE POST
    // URL: POST /posts/{id}/delete
    // --------------------------------------------------

    @PostMapping("/posts/{id}/delete")
    public String deletePost(
            @PathVariable Long id,
            Authentication authentication) {

        User currentUser = getCurrentUser(authentication);

        Post post = postService.getPostById(id)
                .orElseThrow(() ->
                        new ResourceNotFoundException(
                                "Post not found: " + id));

        // Only ADMIN or the post's author can delete it.
        checkPostOwnership(post, currentUser);

        postService.deletePost(id);

        return "redirect:/";
    }

    // --------------------------------------------------
    // ADD COMMENT
    // URL: POST /posts/{id}/comments
    // Anonymous and authenticated users can comment.
    // --------------------------------------------------

    @PostMapping("/posts/{id}/comments")
    public String addComment(
            @PathVariable Long id,
            @RequestParam String name,
            @RequestParam String email,
            @RequestParam String comment) {

        // Verify that the requested post exists.
        Post post = postService.getPostById(id)
                .orElseThrow(() ->
                        new ResourceNotFoundException(
                                "Post not found: " + id));

        // Both anonymous and logged-in visitors can submit comments.
        Comment newComment = new Comment();
        newComment.setName(name);
        newComment.setEmail(email);
        newComment.setComment(comment);
        newComment.setPost(post);

        commentService.createComment(newComment);

        return "redirect:/posts/" + id;
    }

    // --------------------------------------------------
    // UPDATE COMMENT
    // URL: POST /posts/{postId}/comments/{commentId}/update
    // Only the post owner or ADMIN can update comments.
    // --------------------------------------------------

    @PostMapping("/posts/{postId}/comments/{commentId}/update")
    public String updateComment(
            @PathVariable Long postId,
            @PathVariable Long commentId,
            @RequestParam String name,
            @RequestParam String email,
            @RequestParam String comment) {

        Comment existingComment = commentService.getCommentById(commentId)
                .orElseThrow(() ->
                        new ResourceNotFoundException(
                                "Comment not found: " + commentId));

        // Confirm that this comment belongs to the requested post.
        if (!existingComment.getPost().getId().equals(postId)) {
            throw new ResourceNotFoundException(
                    "Comment not found for this post");
        }

        // Enforce post-owner or ADMIN authorization.
        postService.checkPostOwnership(postId);

        Comment updatedComment = new Comment();
        updatedComment.setName(name);
        updatedComment.setEmail(email);
        updatedComment.setComment(comment);

        commentService.updateComment(commentId, updatedComment);

        return "redirect:/posts/" + postId;
    }

    // --------------------------------------------------
    // DELETE COMMENT
    // URL: POST /posts/{postId}/comments/{commentId}/delete
    // Only the post owner or ADMIN can delete comments.
    // --------------------------------------------------

    @PostMapping("/posts/{postId}/comments/{commentId}/delete")
    public String deleteComment(
            @PathVariable Long postId,
            @PathVariable Long commentId) {

        Comment existingComment = commentService.getCommentById(commentId)
                .orElseThrow(() ->
                        new ResourceNotFoundException(
                                "Comment not found: " + commentId));

        // Confirm that this comment belongs to the requested post.
        if (!existingComment.getPost().getId().equals(postId)) {
            throw new ResourceNotFoundException(
                    "Comment not found for this post");
        }

        // Enforce post-owner or ADMIN authorization.
        postService.checkPostOwnership(postId);

        commentService.deleteComment(commentId);

        return "redirect:/posts/" + postId;
    }
}
