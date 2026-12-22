
package com.yash0x.blogapp.service;

import com.yash0x.blogapp.entity.Tag;
import com.yash0x.blogapp.exception.ResourceNotFoundException;
import com.yash0x.blogapp.repository.TagRepository;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.LinkedHashSet;
import java.util.List;
import java.util.Locale;
import java.util.Optional;
import java.util.Set;

@Service
public class TagService {

    private final TagRepository tagRepository;

    public TagService(TagRepository tagRepository) {
        this.tagRepository = tagRepository;
    }

    public Tag createTag(Tag tag) {
        return tagRepository.save(tag);
    }

    public List<Tag> getAllTags() {
        return tagRepository.findAll();
    }

    public Optional<Tag> getTagById(Long id) {
        return tagRepository.findById(id);
    }

    // Return 404 when the requested tag does not exist.
    public void deleteTag(Long id) {
        Tag tag = tagRepository.findById(id)
                .orElseThrow(() ->
                        new ResourceNotFoundException(
                                "Tag not found with ID: " + id));

        tagRepository.delete(tag);
    }

    // Update an existing tag.
    public Tag updateTag(Long id, Tag updatedTag) {

        Tag existingTag = tagRepository.findById(id)
                .orElseThrow(() ->
                        new ResourceNotFoundException(
                                "Tag not found with ID: " + id));

        existingTag.setName(updatedTag.getName());

        return tagRepository.save(existingTag);
    }

    // Parse submitted tag names and reuse or create database records.
    @Transactional
    public Set<Tag> resolveOrCreateTags(String submittedNames) {

        Set<Tag> resolvedTags = new LinkedHashSet<>();

        if (submittedNames == null || submittedNames.isBlank()) {
            return resolvedTags;
        }

        // Accept comma-separated tags and tags on separate lines.
        String[] names = submittedNames.split("[,\\n]");

        for (String name : names) {

            // Remove surrounding and repeated whitespace.
            String normalizedName = name.trim()
                    .replaceAll("\\s+", " ")
                    .toLowerCase(Locale.ROOT);

            // Ignore empty values.
            if (normalizedName.isBlank()) {
                continue;
            }

            // Reuse an existing tag regardless of casing.
            Tag tag = tagRepository
                    .findFirstByNameIgnoreCase(normalizedName)
                    .orElseGet(() -> {

                        // Create a new tag only when it does not exist.
                        Tag newTag = new Tag();
                        newTag.setName(normalizedName);

                        return tagRepository.save(newTag);
                    });

            // LinkedHashSet prevents duplicate associations.
            resolvedTags.add(tag);
        }

        return resolvedTags;
    }
}
