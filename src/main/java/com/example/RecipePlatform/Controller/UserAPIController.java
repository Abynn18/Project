package com.example.RecipePlatform.Controller;

import com.example.RecipePlatform.Models.User;
import com.example.RecipePlatform.Repository.UserRepository;
import com.example.RecipePlatform.security.TokenGenerator;

import java.time.LocalDateTime;
import java.util.Map;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.Authentication;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api")
public class UserAPIController {

    @Autowired
    private UserRepository userRepository;

    @Autowired
    private TokenGenerator tokenGenerator;

    @Autowired
    private PasswordEncoder passwordEncoder;

    /* ================= REGISTER ================= */
    @PostMapping("/register")
    public ResponseEntity<?> register(@RequestBody User user) {

        if (user.getEmail() == null || user.getEmail().isBlank()) {
            return ResponseEntity.badRequest().body("Email is required");
        }

        if (userRepository.findByEmail(user.getEmail()) != null) {
            return ResponseEntity.badRequest().body("Email already registered");
        }

        if (user.getPassword() == null || user.getPassword().isBlank()) {
            return ResponseEntity.badRequest().body("Password required");
        }

        if (user.getFullname() == null || user.getFullname().isBlank()) {
            return ResponseEntity.badRequest().body("Full name is required");
        }

        // 🔒 Enforce USER rules
        user.setAdmin(false);
        user.setActive(true);
        user.setPassword(passwordEncoder.encode(user.getPassword()));

        userRepository.save(user);

        return ResponseEntity.ok("User registered successfully");
    }

    /* ================= LOGIN ================= */
    @PostMapping("/login")
    public ResponseEntity<?> login(@RequestBody User request) {

        User dbUser = userRepository.findByEmail(request.getEmail());
        if (dbUser == null) {
            return ResponseEntity.status(401).body("Invalid credentials");
        }

        // ❌ Admins must NOT log in via user API
        if (dbUser.isAdmin()) {
            return ResponseEntity.status(403)
                    .body("Admins must use admin login");
        }

        // ❌ Blocked users
        if (!dbUser.isActive()) {
            return ResponseEntity.status(403)
                    .body("Your account is blocked by admin");
        }

        if (!passwordEncoder.matches(
                request.getPassword(),
                dbUser.getPassword())) {
            return ResponseEntity.status(401).body("Invalid credentials");
        }

        String token = tokenGenerator.generateToken();
        dbUser.setToken(token);
        dbUser.setLastLogin(LocalDateTime.now());

        userRepository.save(dbUser);

        return ResponseEntity.ok(
                Map.of(
                        "token", token,
                        "isAdmin", false
                )
        );
    }

    /* ================= LOGOUT ================= */
    @PostMapping("/logout")
    public ResponseEntity<?> logout(
            @RequestHeader(value = "Authorization", required = false)
            String authHeader) {

        if (authHeader == null || !authHeader.startsWith("Bearer ")) {
            return ResponseEntity.status(401).body("Token required");
        }

        String token = authHeader.substring(7);
        User user = userRepository.findByToken(token);

        if (user == null) {
            return ResponseEntity.status(401).body("Invalid token");
        }

        user.setToken(null);
        userRepository.save(user);

        return ResponseEntity.ok("Logout successful");
    }

    /* ================= PROFILE ================= */
    @GetMapping("/profile")
    public ResponseEntity<?> myProfile(Authentication auth) {

        User user = (User) auth.getPrincipal();

        return ResponseEntity.ok(
                Map.of(
                        "id", user.getId(),
                        "fullname", user.getFullname(),
                        "email", user.getEmail(),
                        "isAdmin", user.isAdmin(),
                        "isActive", user.isActive(),
                        "lastLogin", user.getLastLogin()
                )
        );
    }

    /* ================= CHANGE PASSWORD ================= */
    @PostMapping("/change-password")
    public ResponseEntity<?> changePassword(
            @RequestBody Map<String, String> request,
            Authentication auth) {

        User user = (User) auth.getPrincipal();

        String currentPassword = request.get("currentPassword");
        String newPassword = request.get("newPassword");
        String confirmNewPassword = request.get("confirmNewPassword");

        if (currentPassword == null || newPassword == null || confirmNewPassword == null) {
            return ResponseEntity.badRequest().body("All fields are required");
        }

        if (!passwordEncoder.matches(currentPassword, user.getPassword())) {
            return ResponseEntity.status(401).body("Current password is incorrect");
        }

        if (!newPassword.equals(confirmNewPassword)) {
            return ResponseEntity.badRequest().body("New passwords do not match");
        }

        if (passwordEncoder.matches(newPassword, user.getPassword())) {
            return ResponseEntity.badRequest().body("New password must be different");
        }

        user.setPassword(passwordEncoder.encode(newPassword));
        userRepository.save(user);

        return ResponseEntity.ok("Password changed successfully");
    }

    /* ================= MAKE ADMIN ================= */
    @PutMapping("/admin/make-admin/{id}")
    public ResponseEntity<?> makeAdmin(
            @PathVariable Long id,
            Authentication auth) {

        User admin = (User) auth.getPrincipal();

        if (!admin.isAdmin()) {
            return ResponseEntity.status(403).body("Admin access only");
        }

        User user = userRepository.findById(id)
                .orElseThrow(() -> new RuntimeException("User not found"));

        user.setAdmin(true);
        user.setFullname(""); // mentor rule
        userRepository.save(user);

        return ResponseEntity.ok("User promoted to admin");
    }

    /* ================= REMOVE ADMIN ================= */
    @PutMapping("/admin/remove-admin/{id}")
    public ResponseEntity<?> removeAdmin(
            @PathVariable Long id,
            Authentication auth) {

        User admin = (User) auth.getPrincipal();

        if (!admin.isAdmin()) {
            return ResponseEntity.status(403).body("Admin access only");
        }

        if (admin.getId().equals(id)) {
            return ResponseEntity.badRequest().body("Admin cannot remove self");
        }

        User user = userRepository.findById(id)
                .orElseThrow(() -> new RuntimeException("User not found"));

        user.setAdmin(false);

        if (user.getFullname() == null || user.getFullname().isBlank()) {
            user.setFullname("User");
        }

        userRepository.save(user);

        return ResponseEntity.ok("Admin rights removed");
    }
}