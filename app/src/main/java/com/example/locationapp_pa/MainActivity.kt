package com.example.locationapp_pa

import android.content.Intent
import android.os.Bundle
import android.view.View
import android.widget.Button
import android.widget.EditText
import android.widget.TextView
import android.widget.Toast
import androidx.activity.enableEdgeToEdge
import androidx.appcompat.app.AppCompatActivity
import androidx.core.view.ViewCompat
import androidx.core.view.WindowInsetsCompat
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.database.FirebaseDatabase
import kotlin.jvm.java

class MainActivity : AppCompatActivity() {
    private lateinit var auth: FirebaseAuth
    private lateinit var database: FirebaseDatabase

    private lateinit var etUsername: EditText
    private lateinit var etEmail: EditText
    private lateinit var etPassword: EditText

    private lateinit var btnAuth: Button
    private lateinit var tvToggle: TextView
    private lateinit var tvStatus: TextView

    private var isSignUp = false

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_main)

        auth = FirebaseAuth.getInstance()
        database = FirebaseDatabase.getInstance()

        etUsername = findViewById(R.id.etUsername)
        etEmail = findViewById(R.id.etEmail)
        etPassword = findViewById(R.id.etPassword)

        btnAuth = findViewById(R.id.btnAuth)
        tvToggle = findViewById(R.id.tvToggle)
        tvStatus = findViewById(R.id.tvStatus)

        // Check existing login
        if (auth.currentUser != null) {
            openMap()
        }

        btnAuth.setOnClickListener {
            if (isSignUp) {
                registerUser()
            } else {
                loginUser()
            }
        }

        tvToggle.setOnClickListener {
            isSignUp = !isSignUp
            updateUI()
        }
    }

    private fun updateUI() {

        if (isSignUp) {

            etUsername.visibility = View.VISIBLE

            btnAuth.text = "Sign Up"

            tvToggle.text = "Already have an account? Sign In"

        } else {

            etUsername.visibility = View.GONE

            btnAuth.text = "Sign In"

            tvToggle.text = "Don't have an account? Sign Up"
        }

        tvStatus.text = ""
    }

    private fun registerUser() {

        val username = etUsername.text.toString().trim()
        val email = etEmail.text.toString().trim()
        val password = etPassword.text.toString().trim()

        if (username.isEmpty() || email.isEmpty() || password.isEmpty()) {
            tvStatus.text = "Please fill all fields"
            return
        }

        if (password.length < 6) {
            tvStatus.text = "Password must be at least 6 characters"
            return
        }

        btnAuth.isEnabled = false

        auth.createUserWithEmailAndPassword(email, password)
            .addOnCompleteListener { task ->

                if (task.isSuccessful) {

                    val uid = auth.currentUser!!.uid

                    val userMap = hashMapOf(
                        "username" to username,
                        "email" to email,
                        "latitude" to 0.0,
                        "longitude" to 0.0
                    )

                    database.reference
                        .child("Users")
                        .child(uid)
                        .setValue(userMap)
                        .addOnSuccessListener {

                            Toast.makeText(
                                this,
                                "Registration successful",
                                Toast.LENGTH_SHORT
                            ).show()

                            openMap()
                        }
                        .addOnFailureListener { error ->

                            tvStatus.text = error.message
                            btnAuth.isEnabled = true
                        }

                } else {

                    tvStatus.text = task.exception?.message
                    btnAuth.isEnabled = true
                }
            }
    }

    private fun loginUser() {

        val email = etEmail.text.toString().trim()
        val password = etPassword.text.toString().trim()

        if (email.isEmpty() || password.isEmpty()) {
            tvStatus.text = "Enter email and password"
            return
        }

        btnAuth.isEnabled = false

        auth.signInWithEmailAndPassword(email, password)
            .addOnCompleteListener { task ->

                if (task.isSuccessful) {

                    Toast.makeText(
                        this,
                        "Login successful",
                        Toast.LENGTH_SHORT
                    ).show()

                    openMap()

                } else {

                    tvStatus.text = task.exception?.message
                    btnAuth.isEnabled = true
                }
            }
    }

    private fun openMap() {

        startActivity(Intent(this, MapActivity::class.java))
        finish()
    }
}