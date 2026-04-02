package com.finance.service;

import com.finance.model.User;
import com.finance.repository.UserRepository;
import org.springframework.stereotype.Service;

import java.util.List;
import java.util.Map;
import java.util.Optional;

@Service
public class UserService {

    private final UserRepository userRepository;

    public UserService(UserRepository userRepository) {
        this.userRepository = userRepository;
    }

    // Get all users (Admin only)
    public List<User> getAllUsers() {
        return userRepository.findAll();
    }

    // Get user by ID
    public Optional<User> getUserById(Long id) {
        return userRepository.findById(id);
    }

    // Create a new user (Admin only)
    public User createUser(User user) {
        if (userRepository.existsByEmail(user.getEmail())) {
            throw new IllegalArgumentException("Email already exists: " + user.getEmail());
        }
        return userRepository.save(user);
    }

    // Update user role or status (Admin only)
    public User updateUser(Long id, Map<String, String> updates) {
        User user = userRepository.findById(id)
                .orElseThrow(() -> new RuntimeException("User not found with ID: " + id));

        if (updates.containsKey("role")) {
            try {
                user.setRole(User.Role.valueOf(updates.get("role").toUpperCase()));
            } catch (IllegalArgumentException e) {
                throw new IllegalArgumentException("Invalid role. Must be ADMIN, ANALYST, or VIEWER.");
            }
        }

        if (updates.containsKey("status")) {
            try {
                user.setStatus(User.Status.valueOf(updates.get("status").toUpperCase()));
            } catch (IllegalArgumentException e) {
                throw new IllegalArgumentException("Invalid status. Must be ACTIVE or INACTIVE.");
            }
        }

        if (updates.containsKey("name")) {
            user.setName(updates.get("name"));
        }

        return userRepository.save(user);
    }

    // Delete user (Admin only)
    public void deleteUser(Long id) {
        if (!userRepository.existsById(id)) {
            throw new RuntimeException("User not found with ID: " + id);
        }
        userRepository.deleteById(id);
    }
}
