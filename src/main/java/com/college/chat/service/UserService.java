package com.college.chat.service;

import com.college.chat.dto.UserProfileDto;
import com.college.chat.model.User;
import com.college.chat.repository.UserRepository;
import org.springframework.messaging.simp.SimpMessagingTemplate;
import org.springframework.stereotype.Service;

import java.util.List;
import java.util.Optional;

@Service
public class UserService {

    private final UserRepository userRepository;
    private final SimpMessagingTemplate messagingTemplate;

    public UserService(UserRepository userRepository, SimpMessagingTemplate messagingTemplate) {
        this.userRepository = userRepository;
        this.messagingTemplate = messagingTemplate;
    }

    public List<User> getAllUsers() {
        return userRepository.findAll();
    }

    public Optional<User> getUserById(Long id) {
        return userRepository.findById(id);
    }

    public User updateProfile(Long userId, UserProfileDto dto) {
        userRepository.updateProfile(userId, dto.getDisplayName(), dto.getBio(), dto.getAvatarUrl());
        if (dto.getStatus() != null && !dto.getStatus().isBlank()) {
            userRepository.updateStatus(userId, dto.getStatus());
        }
        User updated = userRepository.findById(userId).orElseThrow();
        // Broadcast presence/profile change
        messagingTemplate.convertAndSend("/topic/presence", updated);
        return updated;
    }

    public User updateStatus(Long userId, String status) {
        userRepository.updateStatus(userId, status);
        User updated = userRepository.findById(userId).orElseThrow();
        messagingTemplate.convertAndSend("/topic/presence", updated);
        return updated;
    }
}
