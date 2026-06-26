package com.example.RecipePlatform.security;

import java.util.UUID;
import org.springframework.stereotype.Service;

@Service
public class TokenGenerator {

    public String generateToken() {
        return UUID.randomUUID().toString().replace("-", "");
    }

    public boolean validateToken(String token) {
        return token != null && token.length() > 20;
    }
}