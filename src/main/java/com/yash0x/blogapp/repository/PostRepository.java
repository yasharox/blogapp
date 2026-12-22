
package com.yash0x.blogapp.repository;

import com.yash0x.blogapp.entity.Post;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param; // Used to connect Java method parameters with named parameters inside JPQL queries.
                                                        //@Param("authorId") Long authorId -> :authorId

import java.time.LocalDateTime;
import java.util.List;

public interface PostRepository extends JpaRepository<Post, Long> {

    // Retrieve only posts that are published and publicly visible.
    List<Post> findAllByPublishedTrue();


    // Acts as the DAO in Spring Boot - DAO (Data Access Object)
    //  handles database operations, while DTO (Data Transfer Object) carries data between application layers—
    // most commonly between your REST API controllers and the client.

    // -Purpose. It separates low-level data access logic (SQL queries, JDBC, Hibernate) from your core business logic

    // @query - to tell spring data JPA that we are defining own SQL query
    //  Your query is written in JPQL – Java Persistence Query Language.

    // - SQL generally works with database tables and columns.
    //  - JPQL works with Java entities and their properties.

    // Search posts and apply the required optional filters.

    // Approach
    //1. First query: retrieve the selected page of posts and count matching posts.
    //2. Second query: fetch the authors and tags for only those selected post IDs.




    @Query(
            value = """
            SELECT DISTINCT p
            FROM Post p
            JOIN p.author a
            LEFT JOIN p.tags t
            WHERE
                p.published = true
                AND (:authorId IS NULL OR a.id = :authorId)
                AND (:filterTags = false OR t.id IN :tagIds)
                AND (:fromDate IS NULL OR p.publishedAt >= :fromDate)
                AND (:toDate IS NULL OR p.publishedAt <= :toDate)
                AND (
                    :search IS NULL
                    OR LOWER(p.title) LIKE LOWER(CONCAT('%', :search, '%'))
                    OR LOWER(p.content) LIKE LOWER(CONCAT('%', :search, '%'))
                    OR LOWER(p.excerpt) LIKE LOWER(CONCAT('%', :search, '%'))
                    OR LOWER(a.name) LIKE LOWER(CONCAT('%', :search, '%'))
                    OR LOWER(t.name) LIKE LOWER(CONCAT('%', :search, '%'))
                )
            """, //    The triple double quotes are Java text blocks.
            //    They allow us to write multi-line strings without manually concatenating strings or adding \n characters.
            countQuery = """
            SELECT COUNT(DISTINCT p.id)
            FROM Post p
            JOIN p.author a
            LEFT JOIN p.tags t
            WHERE
                p.published = true
                AND (:authorId IS NULL OR a.id = :authorId)
                AND (:filterTags = false OR t.id IN :tagIds)
                AND (:fromDate IS NULL OR p.publishedAt >= :fromDate)
                AND (:toDate IS NULL OR p.publishedAt <= :toDate)
                AND (
                    :search IS NULL
                    OR LOWER(p.title) LIKE LOWER(CONCAT('%', :search, '%'))
                    OR LOWER(p.content) LIKE LOWER(CONCAT('%', :search, '%'))
                    OR LOWER(p.excerpt) LIKE LOWER(CONCAT('%', :search, '%'))
                    OR LOWER(a.name) LIKE LOWER(CONCAT('%', :search, '%'))
                    OR LOWER(t.name) LIKE LOWER(CONCAT('%', :search, '%'))
                )
            """
    )
    Page<Post> searchPosts(
            @Param("search") String search,
            @Param("authorId") Long authorId,
            @Param("filterTags") boolean filterTags,
            @Param("tagIds") List<Long> tagIds,
            @Param("fromDate") LocalDateTime fromDate,
            @Param("toDate") LocalDateTime toDate,
            Pageable pageable
    );

    // Fetch authors and tags for the selected page in one bulk query.
    // Pagination is deliberately not applied to this collection fetch.
    @Query("""
           SELECT DISTINCT p
           FROM Post p
           JOIN FETCH p.author
           LEFT JOIN FETCH p.tags
           WHERE p.id IN :postIds
           """)
    List<Post> findPostsWithTagsAndAuthorByIdIn(
            @Param("postIds") List<Long> postIds
    );
}
