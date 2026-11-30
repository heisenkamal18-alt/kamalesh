package com.college.chat.controller;

import com.college.chat.dto.ApiResponse;
import com.college.chat.dto.ConflictAlertDto;
import com.college.chat.dto.ConflictResolveDto;
import com.college.chat.model.ConflictLog;
import com.college.chat.model.Message;
import com.college.chat.model.User;
import com.college.chat.service.AuthService;
import com.college.chat.service.ConflictService;
import jakarta.validation.Valid;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.Optional;

@RestController
@RequestMapping("/api/conflicts")
public class ConflictController {

    private final ConflictService conflictService;
    private final AuthService authService;

    public ConflictController(ConflictService conflictService, AuthService authService) {
        this.conflictService = conflictService;
        this.authService = authService;
    }

    private User authenticate(String token) {
        return authService.getUserByToken(token)
                .orElseThrow(() -> new IllegalArgumentException("Unauthorized: Valid session token required."));
    }

    @GetMapping
    public ResponseEntity<ApiResponse<List<ConflictLog>>> getConflicts(@RequestParam(defaultValue = "100") int limit) {
        List<ConflictLog> list = conflictService.getAllConflicts(limit);
        return ResponseEntity.ok(ApiResponse.ok("Conflict logs retrieved", list));
    }

    @GetMapping("/{uuid}")
    public ResponseEntity<ApiResponse<ConflictLog>> getConflictByUuid(@PathVariable String uuid) {
        Optional<ConflictLog> logOpt = conflictService.getConflictByUuid(uuid);
        return logOpt.map(conflictLog -> ResponseEntity.ok(ApiResponse.ok("Conflict log found", conflictLog)))
                .orElseGet(() -> ResponseEntity.notFound().build());
    }

    @PostMapping("/resolve")
    public ResponseEntity<ApiResponse<Message>> resolveConflict(@Valid @RequestBody ConflictResolveDto dto,
                                                                @RequestHeader(value = "X-Auth-Token", required = false) String token) {
        try {
            User currentUser = authenticate(token);
            Message resolved = conflictService.resolveConflict(dto, currentUser.getId());
            return ResponseEntity.ok(ApiResponse.ok("Conflict resolved successfully!", resolved));
        } catch (Exception e) {
            return ResponseEntity.badRequest().body(ApiResponse.error(e.getMessage()));
        }
    }

    @PostMapping("/simulate/{type}")
    public ResponseEntity<ApiResponse<ConflictAlertDto>> simulateConflict(@PathVariable String type,
                                                                         @RequestParam(required = false) Long messageId,
                                                                         @RequestParam(required = false) Long roomId,
                                                                         @RequestHeader(value = "X-Auth-Token", required = false) String token) {
        try {
            User currentUser = authService.getUserByToken(token).orElse(null);
            Long userId = currentUser != null ? currentUser.getId() : 1L;

            ConflictAlertDto alert;
            switch (type.toLowerCase()) {
                case "edit" -> alert = conflictService.simulateSimultaneousEdit(messageId, userId);
                case "duplicate" -> alert = conflictService.simulateDuplicateMessage(userId, roomId);
                case "sequence", "order" -> alert = conflictService.simulateOutOfOrder(userId, roomId);
                case "session" -> alert = conflictService.simulateDuplicateSession(userId);
                default -> throw new IllegalArgumentException("Unknown simulation type: " + type + ". Supported: edit, duplicate, sequence, session");
            }

            return ResponseEntity.ok(ApiResponse.ok("Simulation executed successfully: " + type, alert));
        } catch (Exception e) {
            return ResponseEntity.badRequest().body(ApiResponse.error(e.getMessage()));
        }
    }
}
