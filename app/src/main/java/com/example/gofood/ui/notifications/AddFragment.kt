package com.example.gofood.ui.notifications

import android.app.AlertDialog
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.net.Uri
import android.os.Bundle
import android.util.Base64
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.Toast
import androidx.activity.result.contract.ActivityResultContracts
import androidx.fragment.app.Fragment
import androidx.lifecycle.lifecycleScope
import androidx.navigation.fragment.findNavController
import androidx.recyclerview.widget.LinearLayoutManager
import com.example.gofood.R
import com.example.gofood.databinding.FragmentAddBinding
import com.example.gofood.databinding.ItemIngredientInputBinding
import com.example.gofood.databinding.ItemStepInputBinding
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.database.DatabaseReference
import com.google.firebase.database.FirebaseDatabase
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.ByteArrayOutputStream
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

class AddFragment : Fragment() {

    private var _binding: FragmentAddBinding? = null
    private val binding get() = _binding!!

    private lateinit var databaseReference: DatabaseReference
    private lateinit var auth: FirebaseAuth

    private val selectedImageUris = mutableListOf<Uri>()
    private lateinit var selectedImagesAdapter: SelectedImagesAdapter

    private val addedIngredients = mutableListOf<String>()
    private val addedSteps = mutableListOf<String>()

    private val maxImages = 5

    private val pickImagesLauncher =
        registerForActivityResult(ActivityResultContracts.GetMultipleContents()) { uris ->
            if (uris.isNotEmpty()) {
                val availableSlots = maxImages - selectedImageUris.size
                if (availableSlots <= 0) {
                    Toast.makeText(requireContext(), "Maximum $maxImages images allowed", Toast.LENGTH_SHORT).show()
                } else {
                    selectedImageUris.addAll(uris.take(availableSlots))
                    if (uris.size > availableSlots) {
                        Toast.makeText(requireContext(), "Added first $availableSlots images (max $maxImages)", Toast.LENGTH_SHORT).show()
                    }
                    updateImagesUi()
                }
            }
        }

    override fun onCreateView(
        inflater: LayoutInflater, container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View {
        _binding = FragmentAddBinding.inflate(inflater, container, false)
        return binding.root
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)

        databaseReference = FirebaseDatabase.getInstance().getReference("Dishes")
        auth = FirebaseAuth.getInstance()

        setupImagesRecyclerView()
        setupDynamicLists()

        binding.cardSelectImages.setOnClickListener {
            try {
                pickImagesLauncher.launch("image/*")
            } catch (e: Exception) {
                Toast.makeText(requireContext(), "Unable to open gallery: ${e.message}", Toast.LENGTH_SHORT).show()
            }
        }

        binding.submitBtn.setOnClickListener {
            submitRecipe()
        }
    }

    private fun setupImagesRecyclerView() {
        selectedImagesAdapter = SelectedImagesAdapter(selectedImageUris) { position ->
            if (position in selectedImageUris.indices) {
                selectedImageUris.removeAt(position)
                updateImagesUi()
            }
        }
        binding.selectedImagesRecycler.layoutManager =
            LinearLayoutManager(requireContext(), LinearLayoutManager.HORIZONTAL, false)
        binding.selectedImagesRecycler.adapter = selectedImagesAdapter
    }

    private fun updateImagesUi() {
        if (_binding == null) return
        selectedImagesAdapter.notifyDataSetChanged()
        val count = selectedImageUris.size
        binding.photosCountText.text = "$count selected"
        binding.selectedImagesRecycler.visibility = if (count > 0) View.VISIBLE else View.GONE
    }

    private fun setupDynamicLists() {
        binding.btnAddIngredient.setOnClickListener {
            val ingText = binding.editIngredientInput.text.toString().trim()
            if (ingText.isNotEmpty()) {
                addedIngredients.add(ingText)
                binding.editIngredientInput.text?.clear()
                renderIngredientsList()
            }
        }

        binding.btnAddStep.setOnClickListener {
            val stepText = binding.editStepInput.text.toString().trim()
            if (stepText.isNotEmpty()) {
                addedSteps.add(stepText)
                binding.editStepInput.text?.clear()
                renderStepsList()
            }
        }
    }

    private fun renderIngredientsList() {
        if (_binding == null) return
        binding.layoutIngredientsList.removeAllViews()
        val inflater = LayoutInflater.from(requireContext())

        for (ingredient in addedIngredients) {
            val itemBinding = ItemIngredientInputBinding.inflate(inflater, binding.layoutIngredientsList, false)
            itemBinding.textIngredient.text = "• $ingredient"
            itemBinding.btnDeleteIngredient.setOnClickListener {
                addedIngredients.remove(ingredient)
                renderIngredientsList()
            }
            binding.layoutIngredientsList.addView(itemBinding.root)
        }
    }

    private fun renderStepsList() {
        if (_binding == null) return
        binding.layoutStepsList.removeAllViews()
        val inflater = LayoutInflater.from(requireContext())

        addedSteps.forEachIndexed { index, step ->
            val itemBinding = ItemStepInputBinding.inflate(inflater, binding.layoutStepsList, false)
            itemBinding.textStepNumber.text = "${index + 1}"
            itemBinding.textStepDesc.text = step
            itemBinding.btnDeleteStep.setOnClickListener {
                addedSteps.remove(step)
                renderStepsList()
            }
            binding.layoutStepsList.addView(itemBinding.root)
        }
    }

    private fun submitRecipe() {
        val title = binding.dishAdd.text.toString().trim()
        val timeStr = binding.timeAdd.text.toString().trim()
        val servingsStr = binding.servingsAdd.text.toString().trim()
        val difficultyStr = binding.difficultyAdd.text.toString().trim()
        val calories = binding.caloriesAdd.text.toString().trim()
        val protein = binding.proteinAdd.text.toString().trim()

        if (title.isEmpty()) {
            binding.dishAdd.error = "Dish name required"
            binding.dishAdd.requestFocus()
            return
        }
        if (timeStr.isEmpty()) {
            binding.timeAdd.error = "Cooking time required"
            binding.timeAdd.requestFocus()
            return
        }

        val timeMins = timeStr.filter { it.isDigit() }.toIntOrNull() ?: 30
        val servings = servingsStr.toIntOrNull() ?: 2
        val difficulty = if (difficultyStr.isNotEmpty()) difficultyStr else "Medium"

        val category = when (binding.chipGroupCategory.checkedChipId) {
            R.id.chip_cat_breakfast -> "Breakfast"
            R.id.chip_cat_lunch -> "Lunch"
            R.id.chip_cat_snacks -> "Snacks"
            R.id.chip_cat_dessert -> "Dessert"
            else -> "Dinner"
        }

        val foodType = when (binding.chipGroupFoodType.checkedChipId) {
            R.id.chip_food_nonveg -> "Non-Veg"
            R.id.chip_food_vegan -> "Vegan"
            else -> "Veg"
        }

        if (addedIngredients.isEmpty()) {
            val singleIng = binding.editIngredientInput.text.toString().trim()
            if (singleIng.isNotEmpty()) {
                addedIngredients.add(singleIng)
                renderIngredientsList()
            } else {
                Toast.makeText(requireContext(), "Please add at least one ingredient", Toast.LENGTH_SHORT).show()
                binding.editIngredientInput.requestFocus()
                return
            }
        }

        if (addedSteps.isEmpty()) {
            val singleStep = binding.editStepInput.text.toString().trim()
            if (singleStep.isNotEmpty()) {
                addedSteps.add(singleStep)
                renderStepsList()
            } else {
                Toast.makeText(requireContext(), "Please add at least one preparation step", Toast.LENGTH_SHORT).show()
                binding.editStepInput.requestFocus()
                return
            }
        }

        val currentUser = auth.currentUser
        val userId = currentUser?.uid ?: "anonymous_user"
        val userName = currentUser?.displayName?.ifBlank { null }
            ?: currentUser?.email?.substringBefore("@")
            ?: "Chef"

        prepareAndSaveDish(title, timeMins, category, foodType, difficulty, servings, calories, protein, userId, userName)
    }

    private fun prepareAndSaveDish(
        title: String,
        timeMins: Int,
        category: String,
        foodType: String,
        difficulty: String,
        servings: Int,
        calories: String,
        protein: String,
        userId: String,
        userName: String
    ) {
        binding.submitBtn.isEnabled = false

        viewLifecycleOwner.lifecycleScope.launch {
            val base64Images = withContext(Dispatchers.IO) {
                val list = mutableListOf<String>()
                for (uri in selectedImageUris) {
                    val base64 = uriToBase64(uri)
                    if (base64 != null) {
                        list.add(base64)
                    }
                }
                list
            }

            if (_binding == null || !isAdded) return@launch

            val dishKey = databaseReference.push().key ?: System.currentTimeMillis().toString()
            val postTime = SimpleDateFormat("dd MMM yyyy", Locale.getDefault()).format(Date())

            val ingredientsSummary = addedIngredients.joinToString("\n")
            val stepsSummary = addedSteps.mapIndexed { idx, s -> "${idx + 1}. $s" }.joinToString("\n\n")

            val dish = DishItem(
                id = dishKey,
                title = title,
                description = stepsSummary,
                item = ingredientsSummary,
                time = "$timeMins mins",
                timeMinutes = timeMins,
                category = category,
                foodType = foodType,
                difficulty = difficulty,
                servings = servings,
                calories = calories,
                protein = protein,
                ingredientsList = ArrayList(addedIngredients),
                stepsList = ArrayList(addedSteps),
                imageResId = if (base64Images.isEmpty()) R.drawable.imagefirst else 0,
                images = base64Images,
                userId = userId,
                userName = userName,
                postTime = postTime,
                isFavorite = false,
                rating = 5.0f,
                reviewCount = 1
            )

            databaseReference.child(dishKey).setValue(dish)
                .addOnCompleteListener { task ->
                    if (_binding == null || !isAdded) return@addOnCompleteListener
                    binding.submitBtn.isEnabled = true
                    if (task.isSuccessful) {
                        if (userId != "anonymous_user") {
                            FirebaseDatabase.getInstance().getReference("Users")
                                .child(userId)
                                .child("dishes")
                                .child(dishKey)
                                .setValue(dish)
                        }

                        Toast.makeText(requireContext(), "Recipe published successfully!", Toast.LENGTH_SHORT).show()
                        clearAllInputs()
                        navigateToHomeTab()
                    } else {
                        val errorMsg = task.exception?.localizedMessage ?: "Unknown error"
                        handleFirebaseError(errorMsg)
                    }
                }
        }
    }

    private fun navigateToHomeTab() {
        if (!isAdded) return
        try {
            findNavController().navigate(R.id.navigation_home)
        } catch (_: Exception) {
            // Fallback if not using NavController for bottom tabs
        }
    }

    private fun handleFirebaseError(errorMsg: String) {
        if (_binding == null || !isAdded) return
        if (errorMsg.contains("Permission denied", ignoreCase = true)) {
            AlertDialog.Builder(requireContext())
                .setTitle("Firebase Permission Error")
                .setMessage("Database access denied. Please check your Firebase rules or sign in.")
                .setPositiveButton("OK", null)
                .show()
        } else {
            Toast.makeText(requireContext(), "Save failed: $errorMsg", Toast.LENGTH_LONG).show()
        }
    }

    private fun uriToBase64(uri: Uri): String? {
        return try {
            val ctx = context ?: return null
            val inputStream = ctx.contentResolver.openInputStream(uri) ?: return null
            val originalBitmap = inputStream.use { BitmapFactory.decodeStream(it) } ?: return null

            val maxDim = 600
            val ratio = minOf(
                maxDim.toFloat() / originalBitmap.width,
                maxDim.toFloat() / originalBitmap.height,
                1.0f
            )
            val scaledBitmap = Bitmap.createScaledBitmap(
                originalBitmap,
                (originalBitmap.width * ratio).toInt(),
                (originalBitmap.height * ratio).toInt(),
                true
            )

            val outputStream = ByteArrayOutputStream()
            scaledBitmap.compress(Bitmap.CompressFormat.JPEG, 70, outputStream)
            val bytes = outputStream.toByteArray()
            Base64.encodeToString(bytes, Base64.NO_WRAP)
        } catch (_: Exception) {
            null
        }
    }

    private fun clearAllInputs() {
        if (_binding == null) return
        binding.dishAdd.text?.clear()
        binding.timeAdd.text?.clear()
        binding.servingsAdd.text?.clear()
        binding.difficultyAdd.text?.clear()
        binding.caloriesAdd.text?.clear()
        binding.proteinAdd.text?.clear()
        binding.editIngredientInput.text?.clear()
        binding.editStepInput.text?.clear()

        addedIngredients.clear()
        addedSteps.clear()
        binding.layoutIngredientsList.removeAllViews()
        binding.layoutStepsList.removeAllViews()

        selectedImageUris.clear()
        updateImagesUi()
    }

    override fun onDestroyView() {
        super.onDestroyView()
        _binding = null
    }

    companion object {
        fun newInstance() = AddFragment()
    }
}