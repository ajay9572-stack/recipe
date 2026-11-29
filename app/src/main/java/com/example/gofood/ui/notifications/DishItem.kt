package com.example.gofood.ui.notifications

import java.io.Serializable

data class DishItem(
    var id: String = "",
    var title: String = "",
    var description: String = "",
    var item: String = "",
    var time: String = "",
    var timeMinutes: Int = 0,
    var category: String = "",
    var foodType: String = "Veg",
    var difficulty: String = "Easy",
    var servings: Int = 2,
    var calories: String = "",
    var protein: String = "",
    var imageResId: Int = 0,
    var images: List<String> = emptyList(),
    var ingredientsList: List<String> = emptyList(),
    var stepsList: List<String> = emptyList(),
    var userId: String = "",
    var userName: String = "",
    var postTime: String = "",
    var isFavorite: Boolean = false,
    var rating: Float = 5.0f,
    var reviewCount: Int = 0
) : Serializable {

    constructor(
        title: String,
        description: String,
        item: String,
        time: String,
        category: String,
        imageResId: Int
    ) : this(
        id = "",
        title = title,
        description = description,
        item = item,
        time = time,
        category = category,
        imageResId = imageResId
    )

    fun getEffectiveSteps(): List<String> {
        if (stepsList.isNotEmpty()) return stepsList
        if (description.isNotBlank()) {
            return description.split("\n").map { it.trim() }.filter { it.isNotBlank() }
        }
        return listOf("Follow standard cooking instructions for $title.")
    }
}
