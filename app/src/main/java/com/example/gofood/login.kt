package com.example.gofood

import android.content.Intent
import android.os.Bundle
import android.widget.Toast
import androidx.activity.enableEdgeToEdge
import androidx.appcompat.app.AppCompatActivity
import androidx.databinding.DataBindingUtil
import com.example.gofood.databinding.ActivityLoginBinding
import com.example.gofood.ui.notifications.HomeScreen
import com.google.firebase.auth.FirebaseAuth

class login : AppCompatActivity() {
    private lateinit var binding: ActivityLoginBinding
    private lateinit var auth: FirebaseAuth

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        auth = FirebaseAuth.getInstance()
        binding = DataBindingUtil.setContentView(this, R.layout.activity_login)

        with(binding) {
            login.setOnClickListener {
                val email = gamillogin.text.toString().trim()
                val password = passwordlogin.text.toString().trim()
                if (email.isNotEmpty() && password.isNotEmpty()) {
                    auth.signInWithEmailAndPassword(email, password).addOnCompleteListener { task ->
                        if (task.isSuccessful) {
                            startActivity(Intent(this@login, HomeScreen::class.java))
                            finish()
                        }
                    }.addOnFailureListener { exception ->
                        Toast.makeText(this@login, exception.localizedMessage, Toast.LENGTH_SHORT).show()
                    }
                }
            }
        }
    }
}
