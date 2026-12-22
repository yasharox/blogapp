package com.yash0x.blogapp.repository;

import com.yash0x.blogapp.entity.Tag;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Optional;

public interface TagRepository extends JpaRepository<Tag, Long> {

    // Find an existing tag regardless of its letter casing.
    Optional<Tag> findFirstByNameIgnoreCase(String name);
}
