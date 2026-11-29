package com.example.gofood.ui.notifications

import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.Toast
import androidx.fragment.app.Fragment
import androidx.recyclerview.widget.LinearLayoutManager
import com.example.gofood.data.ShoppingManager
import com.example.gofood.databinding.FragmentShoppingBinding

class ShoppingFragment : Fragment() {

    private var _binding: FragmentShoppingBinding? = null
    private val binding get() = _binding!!

    override fun onCreateView(
        inflater: LayoutInflater, container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View {
        _binding = FragmentShoppingBinding.inflate(inflater, container, false)
        return binding.root
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)

        binding.shoppingRecycler.layoutManager = LinearLayoutManager(requireContext())

        binding.btnAddCustomItem.setOnClickListener {
            val name = binding.editCustomItem.text.toString().trim()
            if (name.isNotEmpty()) {
                ShoppingManager.addItem(requireContext(), name)
                binding.editCustomItem.text?.clear()
                loadShoppingList()
            }
        }

        binding.btnClearPurchased.setOnClickListener {
            ShoppingManager.clearPurchased(requireContext())
            Toast.makeText(requireContext(), "Cleared checked items", Toast.LENGTH_SHORT).show()
            loadShoppingList()
        }

        loadShoppingList()
    }

    override fun onResume() {
        super.onResume()
        loadShoppingList()
    }

    private fun loadShoppingList() {
        val items = ShoppingManager.getItems(requireContext())
        binding.textShoppingCount.text = "${items.size} items"

        if (items.isEmpty()) {
            binding.emptyShoppingText.visibility = View.VISIBLE
            binding.shoppingRecycler.visibility = View.GONE
        } else {
            binding.emptyShoppingText.visibility = View.GONE
            binding.shoppingRecycler.visibility = View.VISIBLE

            binding.shoppingRecycler.adapter = ShoppingAdapter(
                items,
                onToggle = { id ->
                    ShoppingManager.togglePurchased(requireContext(), id)
                },
                onDelete = { id ->
                    ShoppingManager.removeItem(requireContext(), id)
                    loadShoppingList()
                }
            )
        }
    }

    override fun onDestroyView() {
        super.onDestroyView()
        _binding = null
    }

    companion object {
        fun newInstance() = ShoppingFragment()
    }
}
