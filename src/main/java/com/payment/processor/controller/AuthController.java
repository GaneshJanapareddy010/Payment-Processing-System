package com.payment.processor.controller;

import com.payment.processor.security.JwtTokenProvider;
import lombok.Data;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.HashMap;
import java.util.Map;

@RestController
@RequestMapping("/api/auth")
@RequiredArgsConstructor
public class AuthController {
    
    private final JwtTokenProvider tokenProvider;
    
    @PostMapping("/login")
    public ResponseEntity<Map<String, String>> login(@RequestBody LoginRequest request) {
        // For demo purposes, we'll accept any username/password
        // In production, this should validate against a user database
        String token = tokenProvider.generateToken(request.getUsername());
        
        Map<String, String> response = new HashMap<>();
        response.put("token", token);
        response.put("type", "Bearer");
        response.put("username", request.getUsername());
        
        return ResponseEntity.ok(response);
    }
    
    @Data
    static class LoginRequest {
        private String username;
        private String password;
    }
}

