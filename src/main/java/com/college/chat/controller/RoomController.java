package com.college.chat.controller;

import com.college.chat.dto.ApiResponse;
import com.college.chat.model.ChatRoom;
import com.college.chat.model.User;
import com.college.chat.service.AuthService;
import com.college.chat.service.ChatService;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api/rooms")
public class RoomController {

    private final ChatService chatService;
    private final AuthService authService;

    public RoomController(ChatService chatService, AuthService authService) {
        this.chatService = chatService;
        this.authService = authService;
    }

    private User authenticate(String token) {
        return authService.getUserByToken(token)
                .orElseThrow(() -> new IllegalArgumentException("Unauthorized: Valid session token required."));
    }

    @GetMapping
    public ResponseEntity<ApiResponse<List<ChatRoom>>> getAllRooms() {
        List<ChatRoom> rooms = chatService.getAllRooms();
        return ResponseEntity.ok(ApiResponse.ok("Chat rooms retrieved", rooms));
    }

    @PostMapping("/create")
    public ResponseEntity<ApiResponse<ChatRoom>> createRoom(@RequestBody Map<String, Object> body,
                                                            @RequestHeader(value = "X-Auth-Token", required = false) String token) {
        try {
            User currentUser = authenticate(token);
            String name = (String) body.get("name");
            String description = (String) body.get("description");
            boolean isPrivate = body.get("isPrivate") != null && (boolean) body.get("isPrivate");

            if (name == null || name.isBlank()) {
                throw new IllegalArgumentException("Room name cannot be empty.");
            }

            ChatRoom room = chatService.createRoom(name, description, currentUser.getId(), isPrivate);
            return ResponseEntity.ok(ApiResponse.ok("Chat room created successfully!", room));
        } catch (Exception e) {
            return ResponseEntity.badRequest().body(ApiResponse.error(e.getMessage()));
        }
    }

    @PostMapping("/{id}/join")
    public ResponseEntity<ApiResponse<String>> joinRoom(@PathVariable Long id,
                                                        @RequestHeader(value = "X-Auth-Token", required = false) String token) {
        try {
            User currentUser = authenticate(token);
            chatService.joinRoom(id, currentUser.getId());
            return ResponseEntity.ok(ApiResponse.ok("Successfully joined room", null));
        } catch (Exception e) {
            return ResponseEntity.badRequest().body(ApiResponse.error(e.getMessage()));
        }
    }
}
