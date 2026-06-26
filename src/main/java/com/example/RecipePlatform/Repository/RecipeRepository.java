package com.example.RecipePlatform.Repository;

import java.util.List;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;

import com.example.RecipePlatform.Models.Recipe;
import com.example.RecipePlatform.Models.User;

public interface RecipeRepository extends JpaRepository<Recipe, Long> {

    // 🔹 Get all recipes created by a specific user
    List<Recipe> findByUser(User user);

    // 🔹 (Optional) Order recipes by newest first
    List<Recipe> findAllByOrderByCreatedAtDesc();
    
    List<Recipe> findByTitleContainingIgnoreCase(String title);

    List<Recipe> findByIngredientsContainingIgnoreCase(String ingredients);

    List<Recipe> findByDifficultyIgnoreCase(String difficulty);
    Page<Recipe> findAllByOrderByViewsDesc(Pageable pageable);
    List<Recipe> findAllByOrderByViewsDesc();
}