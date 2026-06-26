package com.example.RecipePlatform.Controller;

import com.example.RecipePlatform.Models.Recipe;
import com.example.RecipePlatform.Models.User;
import com.example.RecipePlatform.Repository.RecipeRepository;
import com.example.RecipePlatform.Repository.UserRepository;
import jakarta.servlet.http.HttpSession;

import java.time.LocalDateTime;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.*;

@Controller
@RequestMapping("/admin")
public class AdminController {

    @Autowired
    private UserRepository userRepository;

    @Autowired
    private RecipeRepository recipeRepository;
    
    @Autowired
    private PasswordEncoder passwordEncoder;

    /* ---------------- LOGIN PAGE ---------------- */
    @GetMapping("/login")
    public String loginPage() {
        return "admin-login";
    }

    /* ---------------- LOGIN ACTION ---------------- */
    @PostMapping("/login")
    public String login(
            @RequestParam("username") String email,
            @RequestParam("password") String password,
            HttpSession session
    ) {
        User admin = userRepository.findByEmail(email);

        // ❌ User not found
        if (admin == null) {
            return "redirect:/admin/login?error=invalid";
        }

        // ❌ Not admin
        if (!admin.isAdmin()) {
            return "redirect:/admin/login?error=notadmin";
        }

        // ❌ Wrong password (BCrypt)
        if (!passwordEncoder.matches(password, admin.getPassword())) {
            return "redirect:/admin/login?error=invalid";
        }

        // ✅ UPDATE LAST LOGIN
        admin.setLastLogin(LocalDateTime.now());
        userRepository.save(admin);

        session.setAttribute("ADMIN", admin);
        return "redirect:/admin/dashboard";
    }

    /* ---------------- LOGOUT ---------------- */
    @GetMapping("/logout")
    public String logout(HttpSession session) {

        User admin = (User) session.getAttribute("ADMIN");

        if (admin != null) {
            admin.setToken(null); // ✅ clear token
            userRepository.save(admin);
        }

        session.invalidate();
        return "redirect:/admin/login";
    }

    /* ---------------- ADMIN CHECK ---------------- */
    private boolean isAdminLoggedIn(HttpSession session) {
        return session.getAttribute("ADMIN") != null;
    }

    /* ---------------- DASHBOARD ---------------- */
    @GetMapping("/dashboard")
    public String dashboard(
            Model model,
            HttpSession session,
            @RequestParam(defaultValue = "1") int page
    ) {
        if (!isAdminLoggedIn(session)) return "redirect:/admin/login";

        int pageSize = 3;
        Page<Recipe> recipePage =
                recipeRepository.findAll(PageRequest.of(page - 1, pageSize));

        model.addAttribute("recipes", recipePage.getContent());
        model.addAttribute("currentPage", page);
        model.addAttribute("totalPages", recipePage.getTotalPages());
        model.addAttribute("totalRecipes", recipePage.getTotalElements());


        return "admin-dashboard";
    }

    /* ---------------- USERS LIST ---------------- */
    @GetMapping("/users")
    public String users(
            Model model,
            HttpSession session,
            @RequestParam(defaultValue = "1") int page
    ) {
        if (!isAdminLoggedIn(session)) return "redirect:/admin/login";

        int pageSize = 3;
        Page<User> userPage =
                userRepository.findByIsAdminFalse(
                        PageRequest.of(page - 1, pageSize)
                );

        model.addAttribute("users", userPage.getContent());
        model.addAttribute("totalUsers", userPage.getTotalElements());
        model.addAttribute("currentPage", page);
        model.addAttribute("totalPages", userPage.getTotalPages());

        return "admin-users";
    }

    /* ---------------- BLOCK / UNBLOCK USER ---------------- */
    @PostMapping("/users/{id}/toggle")
    public String toggleUser(@PathVariable Long id, HttpSession session) {
        if (!isAdminLoggedIn(session)) return "redirect:/admin/login";

        User user = userRepository.findById(id).orElse(null);
        if (user != null && !user.isAdmin()) {
            user.setActive(!user.isActive());
            userRepository.save(user);
        }
        return "redirect:/admin/users";
    }

    /* ---------------- USER PROFILE ---------------- */
    @GetMapping("/users/{id}")
    public String userProfile(
            @PathVariable Long id,
            Model model,
            HttpSession session
    ) {
        if (!isAdminLoggedIn(session)) return "redirect:/admin/login";

        User user = userRepository.findById(id).orElse(null);
        if (user == null) return "redirect:/admin/users";

        model.addAttribute("user", user);
        model.addAttribute("recipes", recipeRepository.findByUser(user));

        return "admin-user-profile";
    }

    /* ---------------- RECIPE DETAILS ---------------- */
    @GetMapping("/recipe-details/{id}")
    public String recipeDetails(
            @PathVariable Long id,
            Model model,
            HttpSession session
    ) {
        if (!isAdminLoggedIn(session)) return "redirect:/admin/login";

        Recipe recipe = recipeRepository.findById(id).orElse(null);
        if (recipe == null) return "redirect:/admin/dashboard";

        model.addAttribute("recipe", recipe);
        return "admin-recipe-details";
    }

    /* ---------------- MOST VIEWED ---------------- */
    @GetMapping("/most-viewed-recipes")
    public String mostViewed(
            Model model,
            HttpSession session,
            @RequestParam(defaultValue = "1") int page
    ) {
        if (!isAdminLoggedIn(session)) return "redirect:/admin/login";

        int pageSize = 3;
        Page<Recipe> recipePage =
                recipeRepository.findAllByOrderByViewsDesc(
                        PageRequest.of(page - 1, pageSize)
                );

        model.addAttribute("recipes", recipePage.getContent());
        model.addAttribute("currentPage", page);
        model.addAttribute("totalPages", recipePage.getTotalPages());

        return "admin-most-viewed";
    }
}