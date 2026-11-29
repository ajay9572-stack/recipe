package com.example.gofood.data

import android.content.Context
import android.content.SharedPreferences
import com.example.gofood.ui.notifications.DishItem
import org.json.JSONArray
import org.json.JSONObject
import java.io.Serializable

data class ShoppingItem(
    val id: String = System.currentTimeMillis().toString(),
    val name: String,
    val recipeTitle: String = "",
    var isPurchased: Boolean = false
) : Serializable

object SavedManager {
    private const val PREF_NAME = "gofood_saved_recipes"
    private const val KEY_SAVED_IDS = "saved_dish_ids"

    private fun getPrefs(context: Context): SharedPreferences {
        return context.getSharedPreferences(PREF_NAME, Context.MODE_PRIVATE)
    }

    fun isSaved(context: Context, dishId: String): Boolean {
        if (dishId.isBlank()) return false
        val set = getPrefs(context).getStringSet(KEY_SAVED_IDS, emptySet()) ?: emptySet()
        return set.contains(dishId)
    }

    fun toggleSave(context: Context, dish: DishItem): Boolean {
        if (dish.id.isBlank()) return false
        val prefs = getPrefs(context)
        val currentSet = prefs.getStringSet(KEY_SAVED_IDS, emptySet())?.toMutableSet() ?: mutableSetOf()
        val willBeSaved = !currentSet.contains(dish.id)

        if (willBeSaved) {
            currentSet.add(dish.id)
            saveDishJson(context, dish)
        } else {
            currentSet.remove(dish.id)
            removeDishJson(context, dish.id)
        }

        prefs.edit().putStringSet(KEY_SAVED_IDS, currentSet).apply()
        return willBeSaved
    }

    fun getSavedDishes(context: Context): List<DishItem> {
        val prefs = getPrefs(context)
        val savedIds = prefs.getStringSet(KEY_SAVED_IDS, emptySet()) ?: emptySet()
        val dishes = mutableListOf<DishItem>()

        for (id in savedIds) {
            val jsonStr = prefs.getString("dish_$id", null) ?: continue
            try {
                val obj = JSONObject(jsonStr)
                val imagesArray = obj.optJSONArray("images")
                val imagesList = mutableListOf<String>()
                if (imagesArray != null) {
                    for (i in 0 until imagesArray.length()) {
                        imagesList.add(imagesArray.getString(i))
                    }
                }

                val ingArray = obj.optJSONArray("ingredientsList")
                val ingList = mutableListOf<String>()
                if (ingArray != null) {
                    for (i in 0 until ingArray.length()) {
                        ingList.add(ingArray.getString(i))
                    }
                }

                val stepsArray = obj.optJSONArray("stepsList")
                val stepsList = mutableListOf<String>()
                if (stepsArray != null) {
                    for (i in 0 until stepsArray.length()) {
                        stepsList.add(stepsArray.getString(i))
                    }
                }

                val dish = DishItem(
                    id = obj.optString("id"),
                    title = obj.optString("title"),
                    description = obj.optString("description"),
                    item = obj.optString("item"),
                    time = obj.optString("time"),
                    timeMinutes = obj.optInt("timeMinutes", 30),
                    category = obj.optString("category", "Dinner"),
                    foodType = obj.optString("foodType", "Veg"),
                    difficulty = obj.optString("difficulty", "Medium"),
                    servings = obj.optInt("servings", 2),
                    calories = obj.optString("calories"),
                    protein = obj.optString("protein"),
                    ingredientsList = ingList,
                    stepsList = stepsList,
                    images = imagesList,
                    userId = obj.optString("userId"),
                    userName = obj.optString("userName"),
                    postTime = obj.optString("postTime"),
                    isFavorite = true,
                    rating = obj.optDouble("rating", 4.8).toFloat(),
                    reviewCount = obj.optInt("reviewCount", 0)
                )
                dishes.add(dish)
            } catch (_: Exception) {}
        }
        return dishes
    }

    private fun saveDishJson(context: Context, dish: DishItem) {
        val obj = JSONObject().apply {
            put("id", dish.id)
            put("title", dish.title)
            put("description", dish.description)
            put("item", dish.item)
            put("time", dish.time)
            put("timeMinutes", dish.timeMinutes)
            put("category", dish.category)
            put("foodType", dish.foodType)
            put("difficulty", dish.difficulty)
            put("servings", dish.servings)
            put("calories", dish.calories)
            put("protein", dish.protein)
            put("ingredientsList", JSONArray(dish.ingredientsList))
            put("stepsList", JSONArray(dish.stepsList))
            put("images", JSONArray(dish.images))
            put("userId", dish.userId)
            put("userName", dish.userName)
            put("postTime", dish.postTime)
            put("rating", dish.rating.toDouble())
            put("reviewCount", dish.reviewCount)
        }
        getPrefs(context).edit().putString("dish_${dish.id}", obj.toString()).apply()
    }

    private fun removeDishJson(context: Context, dishId: String) {
        getPrefs(context).edit().remove("dish_$dishId").apply()
    }
}

object ShoppingManager {
    private const val PREF_NAME = "gofood_shopping_list"
    private const val KEY_ITEMS = "shopping_items"

    private fun getPrefs(context: Context): SharedPreferences {
        return context.getSharedPreferences(PREF_NAME, Context.MODE_PRIVATE)
    }

    fun getItems(context: Context): MutableList<ShoppingItem> {
        val jsonStr = getPrefs(context).getString(KEY_ITEMS, "[]") ?: "[]"
        val items = mutableListOf<ShoppingItem>()
        try {
            val array = JSONArray(jsonStr)
            for (i in 0 until array.length()) {
                val obj = array.getJSONObject(i)
                items.add(
                    ShoppingItem(
                        id = obj.getString("id"),
                        name = obj.getString("name"),
                        recipeTitle = obj.optString("recipeTitle", ""),
                        isPurchased = obj.optBoolean("isPurchased", false)
                    )
                )
            }
        } catch (_: Exception) {}
        return items
    }

    fun saveItems(context: Context, items: List<ShoppingItem>) {
        val array = JSONArray()
        for (item in items) {
            val obj = JSONObject().apply {
                put("id", item.id)
                put("name", item.name)
                put("recipeTitle", item.recipeTitle)
                put("isPurchased", item.isPurchased)
            }
            array.put(obj)
        }
        getPrefs(context).edit().putString(KEY_ITEMS, array.toString()).apply()
    }

    fun addIngredients(context: Context, recipeTitle: String, ingredients: List<String>): Int {
        val existing = getItems(context)
        var addedCount = 0
        for (ing in ingredients) {
            val clean = ing.trim()
            if (clean.isNotEmpty()) {
                existing.add(0, ShoppingItem(name = clean, recipeTitle = recipeTitle, isPurchased = false))
                addedCount++
            }
        }
        saveItems(context, existing)
        return addedCount
    }

    fun addItem(context: Context, name: String) {
        val clean = name.trim()
        if (clean.isEmpty()) return
        val existing = getItems(context)
        existing.add(0, ShoppingItem(name = clean, recipeTitle = "Custom Item", isPurchased = false))
        saveItems(context, existing)
    }

    fun togglePurchased(context: Context, itemId: String) {
        val existing = getItems(context)
        val item = existing.find { it.id == itemId } ?: return
        item.isPurchased = !item.isPurchased
        saveItems(context, existing)
    }

    fun removeItem(context: Context, itemId: String) {
        val existing = getItems(context)
        existing.removeAll { it.id == itemId }
        saveItems(context, existing)
    }

    fun clearPurchased(context: Context) {
        val existing = getItems(context)
        existing.removeAll { it.isPurchased }
        saveItems(context, existing)
    }
}
