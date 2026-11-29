package com.example.gofood.ui.notifications

import android.content.Intent
import android.graphics.BitmapFactory
import android.util.Base64
import android.view.LayoutInflater
import android.view.ViewGroup
import android.widget.Toast
import androidx.recyclerview.widget.RecyclerView
import com.example.gofood.R
import com.example.gofood.data.SavedManager
import com.example.gofood.databinding.RecycleHomeBinding
import java.util.Locale

class Adapter(
    private var dishes: List<DishItem>,
    private val onSaveToggled: ((DishItem, Boolean) -> Unit)? = null
) : RecyclerView.Adapter<Adapter.ViewHolder>() {

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): ViewHolder {
        val binding = RecycleHomeBinding.inflate(LayoutInflater.from(parent.context), parent, false)
        return ViewHolder(binding)
    }

    override fun onBindViewHolder(holder: ViewHolder, position: Int) {
        val item = dishes[position]
        holder.bind(item)
    }

    override fun getItemCount(): Int = dishes.size

    fun updateList(newDishes: List<DishItem>) {
        this.dishes = newDishes
        notifyDataSetChanged()
    }

    inner class ViewHolder(private val binding: RecycleHomeBinding) : RecyclerView.ViewHolder(binding.root) {
        fun bind(dish: DishItem) {
            val context = binding.root.context

            binding.dishHome.text = dish.title
            binding.userHome.text = dish.userName.ifBlank { "ajay kumar" }
            binding.catagoryHome.text = dish.category.ifBlank { "Dinner" }
            binding.foodTypeHome.text = dish.foodType.ifBlank { "Veg" }
            binding.difficultyHome.text = dish.difficulty.ifBlank { "Medium" }

            val cleanTime = dish.time.replace("⏱", "").trim()
            binding.timeHome.text = if (cleanTime.contains("min", ignoreCase = true)) cleanTime else "$cleanTime mins"
            binding.ratingHome.text = String.format(Locale.getDefault(), "%.1f (%d)", dish.rating, dish.reviewCount)

            // Dynamic food type badge background
            if (dish.foodType.equals("Non-Veg", ignoreCase = true)) {
                binding.foodTypeHome.setBackgroundResource(R.drawable.bg_badge_red)
            } else {
                binding.foodTypeHome.setBackgroundResource(R.drawable.bg_badge_green)
            }
            binding.foodTypeHome.setTextColor(0xFFFFFFFF.toInt())

            // Load dish image from Base64 or fallback to drawable resource
            if (dish.images.isNotEmpty()) {
                try {
                    val bytes = Base64.decode(dish.images[0], Base64.DEFAULT)
                    val bitmap = BitmapFactory.decodeByteArray(bytes, 0, bytes.size)
                    if (bitmap != null) {
                        binding.dishImage.setImageBitmap(bitmap)
                    } else {
                        binding.dishImage.setImageResource(R.drawable.imagefirst)
                    }
                } catch (_: Exception) {
                    binding.dishImage.setImageResource(R.drawable.imagefirst)
                }
            } else if (dish.imageResId != 0) {
                binding.dishImage.setImageResource(dish.imageResId)
            } else {
                binding.dishImage.setImageResource(R.drawable.imagefirst)
            }

            // Bookmark / Saved state
            var isSaved = SavedManager.isSaved(context, dish.id)
            updateBookmarkIcon(isSaved)

            binding.favHome.setOnClickListener {
                isSaved = SavedManager.toggleSave(context, dish)
                updateBookmarkIcon(isSaved)
                val msg = if (isSaved) "Recipe saved to bookmarks!" else "Recipe removed from bookmarks"
                Toast.makeText(context, msg, Toast.LENGTH_SHORT).show()
                onSaveToggled?.invoke(dish, isSaved)
            }

            binding.root.setOnClickListener {
                val intent = Intent(context, HomeDetail::class.java).apply {
                    putExtra("DISH_ITEM", dish)
                }
                context.startActivity(intent)
            }
        }

        private fun updateBookmarkIcon(isSaved: Boolean) {
            if (isSaved) {
                binding.favHome.setColorFilter(0xFF15803D.toInt()) // Forest Green when saved
            } else {
                binding.favHome.setColorFilter(0xFF4B5563.toInt()) // Gray slate when unsaved
            }
        }
    }
}
