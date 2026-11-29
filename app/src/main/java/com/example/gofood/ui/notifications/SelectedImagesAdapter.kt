package com.example.gofood.ui.notifications

import android.net.Uri
import android.view.LayoutInflater
import android.view.ViewGroup
import androidx.recyclerview.widget.RecyclerView
import com.example.gofood.databinding.ItemSelectedImageBinding

class SelectedImagesAdapter(
    private val imageUris: MutableList<Uri>,
    private val onRemoveClick: (Int) -> Unit
) : RecyclerView.Adapter<SelectedImagesAdapter.ViewHolder>() {

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): ViewHolder {
        val binding = ItemSelectedImageBinding.inflate(
            LayoutInflater.from(parent.context),
            parent,
            false
        )
        return ViewHolder(binding)
    }

    override fun onBindViewHolder(holder: ViewHolder, position: Int) {
        val uri = imageUris[position]
        holder.bind(uri, position)
    }

    override fun getItemCount(): Int = imageUris.size

    inner class ViewHolder(private val binding: ItemSelectedImageBinding) :
        RecyclerView.ViewHolder(binding.root) {

        fun bind(uri: Uri, position: Int) {
            binding.imgThumbnail.setImageURI(uri)
            binding.btnRemoveImage.setOnClickListener {
                onRemoveClick(position)
            }
        }
    }
}
