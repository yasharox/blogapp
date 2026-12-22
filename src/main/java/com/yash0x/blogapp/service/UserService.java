package com.yash0x.blogapp.service;

import com.yash0x.blogapp.entity.User;
import com.yash0x.blogapp.exception.ResourceNotFoundException;
import com.yash0x.blogapp.repository.UserRepository;

import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;

import java.util.List;
import java.util.Locale;
import java.util.Optional;

@Service
public class UserService {

    private final UserRepository userRepository;
    private final PasswordEncoder passwordEncoder;

    public UserService(UserRepository userRepository,
                       PasswordEncoder passwordEncoder) {
        this.userRepository = userRepository;
        this.passwordEncoder = passwordEncoder;
    }

    // Create a user through the ADMIN-only API.
    public User createUser(User user) {

        String email = normalizeEmail(user.getEmail());

        if (userRepository.findByEmail(email).isPresent()) {
            throw new IllegalArgumentException("Email is already registered");
        }

        String role = user.getRole().trim().toUpperCase(Locale.ROOT);

        if (!role.equals("AUTHOR") && !role.equals("ADMIN")) {
            throw new IllegalArgumentException("Role must be AUTHOR or ADMIN");
        }

        user.setEmail(email);
        user.setRole(role);
        user.setPassword(passwordEncoder.encode(user.getPassword()));

        return userRepository.save(user);
    }

    // Public registration always creates an AUTHOR.
    public User registerUser(String name, String email, String password) {

        String normalizedEmail = normalizeEmail(email);

        if (userRepository.findByEmail(normalizedEmail).isPresent()) {
            throw new IllegalArgumentException("Email is already registered");
        }

        User user = new User();
        user.setName(name);
        user.setEmail(normalizedEmail);
        user.setPassword(passwordEncoder.encode(password));
        user.setRole("AUTHOR");

        return userRepository.save(user);
    }

    // Return all users.
    public List<User> getAllUsers() {
        return userRepository.findAll();
    }

    // Find user by ID (used by existing controllers).
    public Optional<User> getUserById(Long id) {
        return userRepository.findById(id);
    }

    // Find user by email (used by existing controllers).
    public Optional<User> getUserByEmail(String email) {
        return userRepository.findByEmail(normalizeEmail(email));
    }

    // Keep aliases for existing service callers.
    public Optional<User> getById(Long id) {
        return getUserById(id);
    }

    public Optional<User> getByEmail(String email) {
        return getUserByEmail(email);
    }

    // Delete user; return 404 if the user does not exist.
    public void deleteUser(Long id) {

        User user = userRepository.findById(id)
                .orElseThrow(() ->
                        new ResourceNotFoundException(
                                "User not found with ID: " + id
                        ));

        userRepository.delete(user);
    }

    // Normalize email addresses consistently.
    private String normalizeEmail(String email) {
        return email.trim().toLowerCase(Locale.ROOT);
    }
}