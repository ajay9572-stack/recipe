package com.example.gofood.ui.notifications

import android.graphics.Paint
import android.view.LayoutInflater
import android.view.ViewGroup
import androidx.recyclerview.widget.RecyclerView
import com.example.gofood.data.ShoppingItem
import com.example.gofood.databinding.ItemShoppingBinding

class ShoppingAdapter(
    private val items: List<ShoppingItem>,
    private val onToggle: (String) -> Unit,
    private val onDelete: (String) -> Unit
) : RecyclerView.Adapter<ShoppingAdapter.ViewHolder>() {

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): ViewHolder {
        val binding = ItemShoppingBinding.inflate(
            LayoutInflater.from(parent.context),
            parent,
            false
        )
        return ViewHolder(binding)
    }

    override fun onBindViewHolder(holder: ViewHolder, position: Int) {
        val item = items[position]
        holder.bind(item)
    }

    override fun getItemCount(): Int = items.size

    inner class ViewHolder(private val binding: ItemShoppingBinding) :
        RecyclerView.ViewHolder(binding.root) {

        fun bind(item: ShoppingItem) {
            binding.textItemName.text = item.name
            binding.textRecipeOrigin.text = if (item.recipeTitle.isNotEmpty()) "From: ${item.recipeTitle}" else ""

            binding.checkPurchased.setOnCheckedChangeListener(null)
            binding.checkPurchased.isChecked = item.isPurchased

            updateStrikeThrough(item.isPurchased)

            binding.checkPurchased.setOnCheckedChangeListener { _, isChecked ->
                updateStrikeThrough(isChecked)
                onToggle(item.id)
            }

            binding.btnDeleteItem.setOnClickListener {
                onDelete(item.id)
            }
        }

        private fun updateStrikeThrough(isPurchased: Boolean) {
            if (isPurchased) {
                binding.textItemName.paintFlags =
                    binding.textItemName.paintFlags or Paint.STRIKE_THRU_TEXT_FLAG
                binding.textItemName.setTextColor(0xFF9CA3AF.toInt())
            } else {
                binding.textItemName.paintFlags =
                    binding.textItemName.paintFlags and Paint.STRIKE_THRU_TEXT_FLAG.inv()
                binding.textItemName.setTextColor(0xFF111827.toInt())
            }
        }
    }
}
