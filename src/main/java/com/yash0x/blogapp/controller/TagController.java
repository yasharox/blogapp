
package com.yash0x.blogapp.controller;

import com.yash0x.blogapp.dto.TagRequest;
import com.yash0x.blogapp.dto.TagResponse;
import com.yash0x.blogapp.entity.Tag;
import com.yash0x.blogapp.exception.ResourceNotFoundException;
import com.yash0x.blogapp.service.TagService;

import jakarta.validation.Valid;

import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/tags")
public class TagController {

    // Dependency injection: TagService handles database operations.
    private final TagService tagService;

    public TagController(TagService tagService) {
        this.tagService = tagService;
    }

    // NEW: Converts Tag entity into TagResponse DTO.
    // This keeps the API response separate from the database entity.
    private TagResponse toTagResponse(Tag tag) {
        return new TagResponse(
                tag.getId(),
                tag.getName(),
                tag.getCreatedAt(),
                tag.getUpdatedAt()
        );
    }

    // CREATE TAG
    @PostMapping
    public ResponseEntity<TagResponse> createTag(
            // @Valid triggers the validation rules in TagRequest.
            @Valid @RequestBody TagRequest request) {

        // Convert incoming DTO into a Tag entity.
        Tag tag = new Tag();
        tag.setName(request.getName());

        // Save through the service layer.
        Tag savedTag = tagService.createTag(tag);

        // Convert saved entity into response DTO.
        return ResponseEntity.ok(toTagResponse(savedTag));
    }

    // GET ALL TAGS
    @GetMapping
    public ResponseEntity<List<TagResponse>> getAllTags() {

        // Convert every Tag entity into TagResponse.
        List<TagResponse> tags = tagService.getAllTags()
                .stream()
                .map(this::toTagResponse)
                .toList();

        return ResponseEntity.ok(tags);
    }

    // GET TAG BY ID
    @GetMapping("/{id}")
    public ResponseEntity<TagResponse> getTagById(
            @PathVariable Long id) {

        // Return 404 when the requested tag does not exist.
        Tag tag = tagService.getTagById(id)
                .orElseThrow(() ->
                        new ResourceNotFoundException(
                                "Tag not found with ID: " + id));

        return ResponseEntity.ok(toTagResponse(tag));
    }

    // UPDATE TAG
    @PutMapping("/{id}")
    public ResponseEntity<TagResponse> updateTag(
            @PathVariable Long id,
            @Valid @RequestBody TagRequest request) {

        // Build entity from the incoming DTO.
        Tag tag = new Tag();
        tag.setName(request.getName());

        // Update the existing database record.
        Tag updatedTag = tagService.updateTag(id, tag);

        return ResponseEntity.ok(toTagResponse(updatedTag));
    }

    // DELETE TAG
    @DeleteMapping("/{id}")
    public ResponseEntity<Void> deleteTag(@PathVariable Long id) {

        tagService.deleteTag(id);

        // HTTP 204: deletion successful, no response body.
        return ResponseEntity.noContent().build();
    }
}
