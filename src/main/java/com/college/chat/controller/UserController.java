package com.college.chat.controller;

import com.college.chat.dto.ApiResponse;
import com.college.chat.dto.UserProfileDto;
import com.college.chat.model.User;
import com.college.chat.service.AuthService;
import com.college.chat.service.UserService;
import jakarta.validation.Valid;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api/users")
public class UserController {

    private final UserService userService;
    private final AuthService authService;

    public UserController(UserService userService, AuthService authService) {
        this.userService = userService;
        this.authService = authService;
    }

    private User authenticate(String token) {
        return authService.getUserByToken(token)
                .orElseThrow(() -> new IllegalArgumentException("Unauthorized: Valid session token required."));
    }

    @GetMapping
    public ResponseEntity<ApiResponse<List<User>>> getAllUsers() {
        List<User> users = userService.getAllUsers();
        return ResponseEntity.ok(ApiResponse.ok("Users retrieved", users));
    }

    @GetMapping("/{id}")
    public ResponseEntity<ApiResponse<User>> getUserById(@PathVariable Long id) {
        return userService.getUserById(id)
                .map(u -> ResponseEntity.ok(ApiResponse.ok("User found", u)))
                .orElseGet(() -> ResponseEntity.notFound().build());
    }

    @PutMapping("/profile")
    public ResponseEntity<ApiResponse<User>> updateProfile(@Valid @RequestBody UserProfileDto dto,
                                                          @RequestHeader(value = "X-Auth-Token", required = false) String token) {
        try {
            User currentUser = authenticate(token);
            User updated = userService.updateProfile(currentUser.getId(), dto);
            return ResponseEntity.ok(ApiResponse.ok("Profile updated successfully", updated));
        } catch (Exception e) {
            return ResponseEntity.badRequest().body(ApiResponse.error(e.getMessage()));
        }
    }

    @PutMapping("/status")
    public ResponseEntity<ApiResponse<User>> updateStatus(@RequestBody Map<String, String> body,
                                                         @RequestHeader(value = "X-Auth-Token", required = false) String token) {
        try {
            User currentUser = authenticate(token);
            String status = body.get("status");
            if (status == null || status.isBlank()) {
                throw new IllegalArgumentException("Status cannot be empty.");
            }
            User updated = userService.updateStatus(currentUser.getId(), status.toUpperCase());
            return ResponseEntity.ok(ApiResponse.ok("Status updated to " + status, updated));
        } catch (Exception e) {
            return ResponseEntity.badRequest().body(ApiResponse.error(e.getMessage()));
        }
    }
}
