package com.college.chat.service;

import com.college.chat.dto.AuthRequest;
import com.college.chat.dto.AuthResponse;
import com.college.chat.dto.RegisterRequest;
import com.college.chat.engine.ConflictDetectionEngine;
import com.college.chat.engine.ConflictResult;
import com.college.chat.model.User;
import com.college.chat.model.UserSession;
import com.college.chat.repository.UserRepository;
import com.college.chat.repository.UserSessionRepository;
import com.college.chat.util.PasswordUtil;
import org.springframework.stereotype.Service;

import java.util.Optional;
import java.util.UUID;

@Service
public class AuthService {

    private final UserRepository userRepository;
    private final UserSessionRepository userSessionRepository;
    private final ConflictDetectionEngine conflictDetectionEngine;

    public AuthService(UserRepository userRepository,
                       UserSessionRepository userSessionRepository,
                       ConflictDetectionEngine conflictDetectionEngine) {
        this.userRepository = userRepository;
        this.userSessionRepository = userSessionRepository;
        this.conflictDetectionEngine = conflictDetectionEngine;
    }

    public User register(RegisterRequest req) {
        if (userRepository.findByUsername(req.getUsername()).isPresent()) {
            throw new IllegalArgumentException("Username '" + req.getUsername() + "' is already taken.");
        }
        if (userRepository.findByEmail(req.getEmail()).isPresent()) {
            throw new IllegalArgumentException("Email '" + req.getEmail() + "' is already registered.");
        }

        String salt = PasswordUtil.generateSalt();
        String hash = PasswordUtil.hashPassword(req.getPassword(), salt);

        String avatar = req.getAvatarUrl();
        if (avatar == null || avatar.isBlank()) {
            avatar = "https://api.dicebear.com/7.x/bottts/svg?seed=" + req.getUsername();
        }

        User user = new User();
        user.setUsername(req.getUsername().trim().toLowerCase());
        user.setEmail(req.getEmail().trim().toLowerCase());
        user.setPasswordHash(hash);
        user.setSalt(salt);
        user.setDisplayName(req.getDisplayName().trim());
        user.setAvatarUrl(avatar);
        user.setBio(req.getBio() != null ? req.getBio().trim() : "Hey there! I am using SyncWave Chat.");
        user.setStatus("ONLINE");

        return userRepository.save(user);
    }

    public AuthResponse login(AuthRequest req, String ipAddress) {
        Optional<User> userOpt = userRepository.findByUsername(req.getUsername().trim().toLowerCase());
        if (userOpt.isEmpty()) {
            throw new IllegalArgumentException("Invalid username or password.");
        }

        User user = userOpt.get();
        boolean valid = PasswordUtil.verify(req.getPassword(), user.getSalt(), user.getPasswordHash());
        if (!valid) {
            throw new IllegalArgumentException("Invalid username or password.");
        }

        String newToken = "tok-" + UUID.randomUUID().toString();
        String deviceInfo = req.getDeviceInfo() != null && !req.getDeviceInfo().isBlank() 
                            ? req.getDeviceInfo() : "Web Browser (" + ipAddress + ")";

        // Run duplicate login session conflict detection
        ConflictResult sessionConflict = conflictDetectionEngine.checkDuplicateSession(
            user.getId(), newToken, deviceInfo, ipAddress
        );

        boolean duplicateDetected = sessionConflict.hasConflict();

        // Invalidate previous sessions if concurrent collision occurs, or keep audit
        userSessionRepository.invalidateAllForUser(user.getId());

        UserSession session = new UserSession();
        session.setUserId(user.getId());
        session.setSessionToken(newToken);
        session.setDeviceInfo(deviceInfo);
        session.setIpAddress(ipAddress);
        session.setActive(true);
        userSessionRepository.save(session);

        // Update user status to ONLINE
        userRepository.updateStatus(user.getId(), "ONLINE");
        user.setStatus("ONLINE");

        String msg = duplicateDetected 
            ? "Login successful! Notice: Concurrent session detected and previous session was invalidated."
            : "Login successful!";

        return new AuthResponse(newToken, user, duplicateDetected, msg);
    }

    public void logout(String token) {
        if (token != null) {
            Optional<UserSession> sessionOpt = userSessionRepository.findByToken(token);
            if (sessionOpt.isPresent()) {
                Long userId = sessionOpt.get().getUserId();
                userSessionRepository.invalidateByToken(token);
                userRepository.updateStatus(userId, "OFFLINE");
            }
        }
    }

    public Optional<User> getUserByToken(String token) {
        if (token == null || token.isBlank()) return Optional.empty();
        Optional<UserSession> sessionOpt = userSessionRepository.findByToken(token);
        if (sessionOpt.isEmpty()) return Optional.empty();

        userSessionRepository.updateHeartbeat(token);
        return userRepository.findById(sessionOpt.get().getUserId());
    }
}
