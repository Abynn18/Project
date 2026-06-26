package com.example.RecipePlatform.Controller;

import java.util.List;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;

import com.example.RecipePlatform.Models.Recipe;
import com.example.RecipePlatform.Models.User;
import com.example.RecipePlatform.Repository.RecipeRepository;

@RestController
@RequestMapping("/api/recipes")
public class RecipeController {

    @Autowired
    private RecipeRepository recipeRepository;

 // 🔹 Add recipe (USER ONLY)
    @PostMapping
    public Recipe addRecipe(@RequestBody Recipe recipe, Authentication auth) {

        User user = (User) auth.getPrincipal();

        // 🚫 Admin cannot create recipes
        if (user.isAdmin()) {
            throw new RuntimeException("Admin cannot create recipes");
        }

        recipe.setUser(user);
        recipe.setViews(0); // optional but good practice

        return recipeRepository.save(recipe);
    }

    // 🔹 Get all recipes
    @GetMapping
    public List<Recipe> getAllRecipes() {
        return recipeRepository.findAll();
    }

    // 🔹 Get my recipes
    @GetMapping("/my")
    public List<Recipe> getMyRecipes(Authentication auth) {
        User user = (User) auth.getPrincipal();
        return recipeRepository.findByUser(user);
    }

    // 🔹 Delete recipe
    @DeleteMapping("/{id}")
    public void deleteRecipe(@PathVariable Long id, Authentication auth) {
        User user = (User) auth.getPrincipal();
        Recipe recipe = recipeRepository.findById(id).orElseThrow();

        if (!recipe.getUser().getId().equals(user.getId())) {
            throw new RuntimeException("Not allowed");
        }

        recipeRepository.deleteById(id);
    }
    @GetMapping("/{id}")
    public Recipe viewRecipe(@PathVariable Long id, Authentication auth) {
        Recipe recipe = recipeRepository.findById(id).orElseThrow();

        if (auth != null) {
            User viewer = (User) auth.getPrincipal();

            // 👇 increase views ONLY if different user
            if (!recipe.getUser().getId().equals(viewer.getId())) {
                recipe.setViews(recipe.getViews() + 1);
                recipeRepository.save(recipe);
            }
        }

        return recipe;
    }
    
    @PutMapping("/{id}")
    public Recipe editRecipe(
            @PathVariable Long id,
            @RequestBody Recipe updated,
            Authentication auth) {

        User user = (User) auth.getPrincipal();

        Recipe recipe = recipeRepository.findById(id)
                .orElseThrow(() -> new RuntimeException("Recipe not found"));

        if (!recipe.getUser().getId().equals(user.getId())) {
            throw new RuntimeException("Not allowed");
        }

        recipe.setTitle(updated.getTitle());
        recipe.setIngredients(updated.getIngredients());
        recipe.setSteps(updated.getSteps());
        recipe.setCookingTime(updated.getCookingTime());
        recipe.setDifficulty(updated.getDifficulty());
        recipe.setImage(updated.getImage());

        return recipeRepository.save(recipe);
    }
    @GetMapping("/search")
    public List<Recipe> searchRecipes(
            @RequestParam(required = false) String title,
            @RequestParam(required = false) String ingredients,
            @RequestParam(required = false) String difficulty) {

		if (title != null) {
            return recipeRepository.findByTitleContainingIgnoreCase(title);
        }

        if (ingredients != null) {
            return recipeRepository.findByIngredientsContainingIgnoreCase(ingredients);
        }

        if (difficulty != null) {
            return recipeRepository.findByDifficultyIgnoreCase(difficulty);
        }

        return recipeRepository.findAll();
    }
   
}