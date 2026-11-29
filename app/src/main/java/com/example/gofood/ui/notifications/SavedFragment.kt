package com.example.gofood.ui.notifications

import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import androidx.fragment.app.Fragment
import androidx.recyclerview.widget.LinearLayoutManager
import com.example.gofood.data.SavedManager
import com.example.gofood.databinding.FragmentSavedBinding

class SavedFragment : Fragment() {

    private var _binding: FragmentSavedBinding? = null
    private val binding get() = _binding!!

    override fun onCreateView(
        inflater: LayoutInflater, container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View {
        _binding = FragmentSavedBinding.inflate(inflater, container, false)
        return binding.root
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)
        binding.savedRecycler.layoutManager = LinearLayoutManager(requireContext())
        loadSavedRecipes()
    }

    override fun onResume() {
        super.onResume()
        loadSavedRecipes()
    }

    private fun loadSavedRecipes() {
        val saved = SavedManager.getSavedDishes(requireContext())
        if (saved.isEmpty()) {
            binding.emptySavedText.visibility = View.VISIBLE
            binding.savedRecycler.visibility = View.GONE
        } else {
            binding.emptySavedText.visibility = View.GONE
            binding.savedRecycler.visibility = View.VISIBLE
            binding.savedRecycler.adapter = Adapter(saved)
        }
    }

    override fun onDestroyView() {
        super.onDestroyView()
        _binding = null
    }

    companion object {
        fun newInstance() = SavedFragment()
    }
}
