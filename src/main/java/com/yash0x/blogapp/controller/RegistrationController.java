
package com.yash0x.blogapp.controller;

import com.yash0x.blogapp.service.UserService;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestParam;

@Controller
public class RegistrationController {

    private final UserService userService;

    public RegistrationController(UserService userService) {
        this.userService = userService;
    }

    // Display the Create Account page.
    @GetMapping("/register")
    public String showRegistrationPage() {
        return "register";
    }

    // Process the submitted registration form.
    @PostMapping("/register")
    public String registerUser(
            @RequestParam String name,
            @RequestParam String email,
            @RequestParam String password,
            @RequestParam String confirmPassword,
            Model model) {

        // Check whether both entered passwords match.
        if (!password.equals(confirmPassword)) {
            model.addAttribute("error", "Passwords do not match");
            return "register";
        }

        // Enforce the minimum password length.
        if (password.length() < 8) {
            model.addAttribute("error",
                    "Password must contain at least 8 characters");
            return "register";
        }

        try {
            // Register the user with the AUTHOR role.
            userService.registerUser(name, email, password);

            // Send the new user to the login page.
            return "redirect:/login?registered";

        } catch (IllegalArgumentException exception) {
            // Show an error if the email is already registered.
            model.addAttribute("error", exception.getMessage());
            return "register";
        }
    }
}
