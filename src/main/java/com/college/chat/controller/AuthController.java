package com.college.chat.controller;

import com.college.chat.dto.ApiResponse;
import com.college.chat.dto.AuthRequest;
import com.college.chat.dto.AuthResponse;
import com.college.chat.dto.RegisterRequest;
import com.college.chat.model.User;
import com.college.chat.service.AuthService;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.validation.Valid;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.Optional;

@RestController
@RequestMapping("/api/auth")
public class AuthController {

    private final AuthService authService;

    public AuthController(AuthService authService) {
        this.authService = authService;
    }

    @PostMapping("/register")
    public ResponseEntity<ApiResponse<User>> register(@Valid @RequestBody RegisterRequest req) {
        try {
            User created = authService.register(req);
            return ResponseEntity.ok(ApiResponse.ok("User registered successfully!", created));
        } catch (IllegalArgumentException e) {
            return ResponseEntity.badRequest().body(ApiResponse.error(e.getMessage()));
        }
    }

    @PostMapping("/login")
    public ResponseEntity<ApiResponse<AuthResponse>> login(@Valid @RequestBody AuthRequest req, HttpServletRequest request) {
        try {
            String clientIp = request.getHeader("X-Forwarded-For");
            if (clientIp == null || clientIp.isBlank()) {
                clientIp = request.getRemoteAddr();
            }
            AuthResponse res = authService.login(req, clientIp);
            return ResponseEntity.ok(ApiResponse.ok(res.getMessage(), res));
        } catch (IllegalArgumentException e) {
            return ResponseEntity.badRequest().body(ApiResponse.error(e.getMessage()));
        }
    }

    @PostMapping("/logout")
    public ResponseEntity<ApiResponse<String>> logout(@RequestHeader(value = "X-Auth-Token", required = false) String token) {
        authService.logout(token);
        return ResponseEntity.ok(ApiResponse.ok("Logged out successfully.", null));
    }

    @GetMapping("/me")
    public ResponseEntity<ApiResponse<User>> getCurrentUser(@RequestHeader(value = "X-Auth-Token", required = false) String token) {
        Optional<User> userOpt = authService.getUserByToken(token);
        if (userOpt.isEmpty()) {
            return ResponseEntity.status(401).body(ApiResponse.error("Unauthorized: Session expired or invalid."));
        }
        return ResponseEntity.ok(ApiResponse.ok("Authenticated user retrieved.", userOpt.get()));
    }
}
