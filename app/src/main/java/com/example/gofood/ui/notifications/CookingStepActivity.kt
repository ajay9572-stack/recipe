package com.example.gofood.ui.notifications

import android.app.AlertDialog
import android.os.Bundle
import android.os.CountDownTimer
import android.speech.tts.TextToSpeech
import android.widget.Toast
import androidx.activity.enableEdgeToEdge
import androidx.appcompat.app.AppCompatActivity
import androidx.core.view.ViewCompat
import androidx.core.view.WindowInsetsCompat
import com.example.gofood.databinding.ActivityCookingStepBinding
import java.util.Locale

class CookingStepActivity : AppCompatActivity(), TextToSpeech.OnInitListener {

    private lateinit var binding: ActivityCookingStepBinding
    private var steps: List<String> = emptyList()
    private var currentStepIndex = 0

    private var countDownTimer: CountDownTimer? = null
    private var timerRunning = false
    private var timeLeftInMillis: Long = 300000 // default 5 mins

    private var tts: TextToSpeech? = null
    private var ttsReady = false

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        binding = ActivityCookingStepBinding.inflate(layoutInflater)
        setContentView(binding.root)

        tts = TextToSpeech(this, this)

        ViewCompat.setOnApplyWindowInsetsListener(binding.cookingStepRoot) { v, insets ->
            val systemBars = insets.getInsets(WindowInsetsCompat.Type.systemBars())
            v.setPadding(systemBars.left, systemBars.top, systemBars.right, systemBars.bottom)
            insets
        }

        val dish = intent.getSerializableExtra("DISH_ITEM", DishItem::class.java)
        if (dish == null) {
            Toast.makeText(this, "Recipe data missing", Toast.LENGTH_SHORT).show()
            finish()
            return
        }

        binding.textCookingTitle.text = dish.title
        steps = dish.getEffectiveSteps().ifEmpty { listOf("Follow recipe instructions and enjoy!") }

        binding.btnCloseCooking.setOnClickListener {
            finish()
        }

        binding.btnSpeakStep.setOnClickListener {
            speakCurrentStep()
        }

        binding.btnPrevStep.setOnClickListener {
            if (currentStepIndex > 0) {
                currentStepIndex--
                updateStepUi()
            }
        }

        binding.btnNextStep.setOnClickListener {
            if (currentStepIndex < steps.size - 1) {
                currentStepIndex++
                updateStepUi()
            } else {
                showCookingCompletedDialog()
            }
        }

        setupTimer()
        updateStepUi()
    }

    override fun onInit(status: Int) {
        if (status == TextToSpeech.SUCCESS) {
            val result = tts?.setLanguage(Locale.US)
            ttsReady = result != TextToSpeech.LANG_MISSING_DATA && result != TextToSpeech.LANG_NOT_SUPPORTED
        }
    }

    private fun speakCurrentStep() {
        if (!ttsReady || steps.isEmpty()) {
            Toast.makeText(this, "Voice Assistant initializing...", Toast.LENGTH_SHORT).show()
            return
        }
        val textToSpeak = "Step ${currentStepIndex + 1}. ${steps[currentStepIndex]}"
        tts?.speak(textToSpeak, TextToSpeech.QUEUE_FLUSH, null, "step_tts")
    }

    private fun updateStepUi() {
        val totalSteps = steps.size
        val stepNum = currentStepIndex + 1

        binding.textStepCounter.text = "Step $stepNum of $totalSteps"
        binding.textCurrentStep.text = steps[currentStepIndex]

        val progress = (stepNum.toFloat() / totalSteps * 100).toInt()
        binding.cookingProgressBar.progress = progress

        binding.btnPrevStep.isEnabled = currentStepIndex > 0

        if (currentStepIndex == totalSteps - 1) {
            binding.btnNextStep.text = "Finish Cooking! 🎉"
            binding.btnNextStep.setBackgroundColor(0xFF059669.toInt())
        } else {
            binding.btnNextStep.text = "Next Step →"
            binding.btnNextStep.setBackgroundColor(0xFF15803D.toInt())
        }
    }

    private fun setupTimer() {
        updateTimerDisplay()

        binding.btnTimerToggle.setOnClickListener {
            if (timerRunning) {
                pauseTimer()
            } else {
                startTimer()
            }
        }

        binding.btnTimerPlusOne.setOnClickListener {
            timeLeftInMillis += 60000
            updateTimerDisplay()
            if (timerRunning) {
                pauseTimer()
                startTimer()
            }
        }

        binding.btnTimerReset.setOnClickListener {
            resetTimer()
        }
    }

    private fun startTimer() {
        countDownTimer = object : CountDownTimer(timeLeftInMillis, 1000) {
            override fun onTick(millisUntilFinished: Long) {
                timeLeftInMillis = millisUntilFinished
                updateTimerDisplay()
            }

            override fun onFinish() {
                timerRunning = false
                binding.btnTimerToggle.text = "Start"
                if (ttsReady) {
                    tts?.speak("Step timer finished!", TextToSpeech.QUEUE_FLUSH, null, "timer_done")
                }
                Toast.makeText(this@CookingStepActivity, "⏰ Step Timer Finished!", Toast.LENGTH_LONG).show()
            }
        }.start()

        timerRunning = true
        binding.btnTimerToggle.text = "Pause"
    }

    private fun pauseTimer() {
        countDownTimer?.cancel()
        timerRunning = false
        binding.btnTimerToggle.text = "Resume"
    }

    private fun resetTimer() {
        countDownTimer?.cancel()
        timerRunning = false
        timeLeftInMillis = 300000
        binding.btnTimerToggle.text = "Start"
        updateTimerDisplay()
    }

    private fun updateTimerDisplay() {
        val minutes = (timeLeftInMillis / 1000) / 60
        val seconds = (timeLeftInMillis / 1000) % 60
        binding.textTimerDisplay.text = String.format(Locale.getDefault(), "%02d:%02d", minutes, seconds)
    }

    private fun showCookingCompletedDialog() {
        if (ttsReady) {
            tts?.speak("Bon Appétit! You've finished cooking this recipe.", TextToSpeech.QUEUE_FLUSH, null, "done_tts")
        }

        AlertDialog.Builder(this)
            .setTitle("Bon Appétit! 🍽️")
            .setMessage("Congratulations! You've finished cooking this delicious recipe. Would you like to rate it now?")
            .setPositiveButton("Rate Recipe") { _, _ ->
                finish()
            }
            .setNegativeButton("Done") { _, _ ->
                finish()
            }
            .show()
    }

    override fun onDestroy() {
        super.onDestroy()
        countDownTimer?.cancel()
        tts?.stop()
        tts?.shutdown()
    }
}
