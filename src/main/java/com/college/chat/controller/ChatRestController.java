package com.college.chat.controller;

import com.college.chat.dto.ApiResponse;
import com.college.chat.dto.ChatMessageDto;
import com.college.chat.dto.EditMessageDto;
import com.college.chat.model.Message;
import com.college.chat.model.User;
import com.college.chat.service.AuthService;
import com.college.chat.service.ChatService;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.Optional;

@RestController
@RequestMapping("/api/messages")
public class ChatRestController {

    private final ChatService chatService;
    private final AuthService authService;

    public ChatRestController(ChatService chatService, AuthService authService) {
        this.chatService = chatService;
        this.authService = authService;
    }

    private User authenticate(String token) {
        return authService.getUserByToken(token)
                .orElseThrow(() -> new IllegalArgumentException("Unauthorized: Valid session token required."));
    }

    @PostMapping("/send")
    public ResponseEntity<ApiResponse<Message>> sendMessage(@Valid @RequestBody ChatMessageDto dto,
                                                            @RequestHeader(value = "X-Auth-Token", required = false) String token) {
        try {
            User currentUser = authenticate(token);
            dto.setSenderId(currentUser.getId());
            Message saved = chatService.sendMessage(dto);
            return ResponseEntity.ok(ApiResponse.ok("Message sent successfully", saved));
        } catch (IllegalStateException e) {
            // Duplicate message or conflict rejection
            return ResponseEntity.status(HttpStatus.CONFLICT).body(ApiResponse.error(e.getMessage()));
        } catch (Exception e) {
            return ResponseEntity.badRequest().body(ApiResponse.error(e.getMessage()));
        }
    }

    @PutMapping("/edit")
    public ResponseEntity<?> editMessage(@Valid @RequestBody EditMessageDto dto,
                                         @RequestHeader(value = "X-Auth-Token", required = false) String token) {
        try {
            User currentUser = authenticate(token);
            Message updated = chatService.editMessage(dto, currentUser.getId());
            return ResponseEntity.ok(ApiResponse.ok("Message updated successfully", updated));
        } catch (ChatService.ConcurrencyConflictException e) {
            // Return HTTP 409 Conflict with the full alert details for client resolution modal!
            return ResponseEntity.status(HttpStatus.CONFLICT).body(
                ApiResponse.ok("Conflict Detected: " + e.getMessage(), e.getAlert())
            );
        } catch (Exception e) {
            return ResponseEntity.badRequest().body(ApiResponse.error(e.getMessage()));
        }
    }

    @DeleteMapping("/delete/{id}")
    public ResponseEntity<ApiResponse<Message>> deleteMessage(@PathVariable Long id,
                                                             @RequestHeader(value = "X-Auth-Token", required = false) String token) {
        try {
            User currentUser = authenticate(token);
            Message deleted = chatService.deleteMessage(id, currentUser.getId());
            return ResponseEntity.ok(ApiResponse.ok("Message deleted successfully", deleted));
        } catch (Exception e) {
            return ResponseEntity.badRequest().body(ApiResponse.error(e.getMessage()));
        }
    }

    @GetMapping("/room/{roomId}")
    public ResponseEntity<ApiResponse<List<Message>>> getRoomMessages(@PathVariable Long roomId,
                                                                      @RequestParam(defaultValue = "100") int limit) {
        List<Message> history = chatService.getRoomHistory(roomId, limit);
        return ResponseEntity.ok(ApiResponse.ok("Room messages retrieved", history));
    }

    @GetMapping("/direct/{targetUserId}")
    public ResponseEntity<ApiResponse<List<Message>>> getDirectMessages(@PathVariable Long targetUserId,
                                                                        @RequestParam(defaultValue = "100") int limit,
                                                                        @RequestHeader(value = "X-Auth-Token", required = false) String token) {
        try {
            User currentUser = authenticate(token);
            List<Message> history = chatService.getDirectHistory(currentUser.getId(), targetUserId, limit);
            return ResponseEntity.ok(ApiResponse.ok("Direct messages retrieved", history));
        } catch (Exception e) {
            return ResponseEntity.status(HttpStatus.UNAUTHORIZED).body(ApiResponse.error(e.getMessage()));
        }
    }

    @GetMapping("/search")
    public ResponseEntity<ApiResponse<List<Message>>> searchMessages(@RequestParam String query,
                                                                     @RequestParam(required = false) Long roomId,
                                                                     @RequestParam(required = false) Long userId) {
        List<Message> results = chatService.searchMessages(query, roomId, userId);
        return ResponseEntity.ok(ApiResponse.ok("Search results retrieved", results));
    }
}
