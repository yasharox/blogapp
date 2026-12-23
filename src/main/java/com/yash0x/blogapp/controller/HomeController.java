
package com.yash0x.blogapp.controller;

import com.yash0x.blogapp.entity.Post;
import com.yash0x.blogapp.service.PostService;
import com.yash0x.blogapp.service.TagService;
import com.yash0x.blogapp.service.UserService;

import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.data.domain.Page;
import org.springframework.security.authentication.AnonymousAuthenticationToken;
import org.springframework.security.core.Authentication;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestParam;

import java.time.LocalDateTime;
import java.util.List;

@Controller
public class HomeController {

    //Dependency injection – declaring service objects
    private final PostService postService; // PostService-	Variable's data type , postService	- Variable nam
    private final UserService userService;
    private final TagService tagService;

    //  Constructor based dependency injection
    public HomeController(
            PostService postService,
            UserService userService,
            TagService tagService) {

        this.postService = postService;
        this.userService = userService;
        this.tagService = tagService;
    }

    // Display the custom login page.
    @GetMapping("/login")
    public String login() {
        return "login";
    }

    // can you see my screen


    // Display the public homepage to both logged-in and logged-out visitors.
    @GetMapping("/")
    public String home(

            // @RequestParam reads a value from the URL.Here:
            //- Parameter name: search
            //- Value: Spring

            @RequestParam(required = false) String search,

            @RequestParam(required = false) Long authorId,

            @RequestParam(required = false) List<Long> tagId,

            @RequestParam(required = false)
            @DateTimeFormat(iso = DateTimeFormat.ISO.DATE_TIME)
            LocalDateTime fromDate,

            @RequestParam(required = false)
            @DateTimeFormat(iso = DateTimeFormat.ISO.DATE_TIME)
            LocalDateTime toDate,

            @RequestParam(defaultValue = "1") int start, // represents the requested page number in your application's pagination logic

            @RequestParam(defaultValue = "10") int limit, // represents the maximum number of posts to retrieve per page.

            @RequestParam(defaultValue = "desc") String order,

            Authentication authentication, // provided by Spring Security
            Model model) { //Model is provided by Spring MVC.-allows the controller to send data to the Thymeleaf template

        // Determine whether the visitor has logged in.
        boolean isAuthenticated = authentication != null //check this first to avoid a NullPointerException when authentication is null
                && authentication.isAuthenticated()
                && !(authentication instanceof AnonymousAuthenticationToken);
        // instanceof - Checks whether an object belongs to a particular class or its subclass.

        model.addAttribute("isAuthenticated", isAuthenticated); //Send authentication status to Thymeleaf


        // Maximum page size is 10 posts. ( pagination validation )
        limit = Math.min(Math.max(limit, 1), 10); //Validate pagination values
        start = Math.max(start, 1);

        // Retrieve posts using the existing search and filter service.

        //Page<Post> means -> "A page containing blog posts, along with pagination information."

        Page<Post> posts = postService.searchPosts(
                search,
                authorId,
                tagId,
                fromDate,
                toDate,
                start,
                limit,
                "publishedAt",
                order
        );

        // one way & two way binding
        // model.addAttribute is what feeds data into the thymeleaf / display (or pre-fill form inputs)
        // when user submits for to controller -> spring does the reverse binding using req param or model attribute

        // Supply users and tags for the homepage filters.
        model.addAttribute("users", userService.getAllUsers());
        model.addAttribute("tags", tagService.getAllTags());

        model.addAttribute("posts", posts);
        model.addAttribute("start", start);
        model.addAttribute("limit", limit);

        // Preserve selected search and filter values.
        model.addAttribute("search", search);
        model.addAttribute("authorId", authorId);
        model.addAttribute("tagIds", tagId);
        model.addAttribute("fromDate", fromDate);
        model.addAttribute("toDate", toDate);
        model.addAttribute("order", order);

        return "home";
    }
}
