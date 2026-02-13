package com.example.kotlinproject.ui.profile

import android.net.Uri
import android.os.Bundle
import android.widget.Toast
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.appcompat.app.AppCompatActivity
import androidx.lifecycle.lifecycleScope
import coil.load
import com.example.kotlinproject.data.SessionManager
import com.example.kotlinproject.data.local.AppDatabase
import com.example.kotlinproject.data.local.UserEntity
import com.example.kotlinproject.databinding.ActivityEditProfileBinding
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.File
import java.io.IOException
import java.io.InputStream

class EditProfileActivity : AppCompatActivity() {

    private lateinit var binding: ActivityEditProfileBinding
    private var currentUser: UserEntity? = null
    private var newAvatarUri: String? = null

    private val pickAvatarLauncher =
        registerForActivityResult(ActivityResultContracts.GetContent()) { uri: Uri? ->
            uri?.let {
                val copied = copyImageToInternal(it, "avatar_")
                if (copied != null) {
                    newAvatarUri = copied.toString()
                    binding.imageAvatarProfile.load(copied)
                } else {
                    Toast.makeText(this, "Failed to load image", Toast.LENGTH_SHORT).show()
                }
            }
        }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        binding = ActivityEditProfileBinding.inflate(layoutInflater)
        setContentView(binding.root)

        val sessionManager = SessionManager(this)
        val userId = sessionManager.getUserId()
        if (userId == null) {
            Toast.makeText(this, "Not logged in", Toast.LENGTH_SHORT).show()
            finish()
            return
        }

        lifecycleScope.launch(Dispatchers.IO) {
            val user = AppDatabase.getInstance(this@EditProfileActivity).userDao().getUserById(userId)
            currentUser = user
            withContext(Dispatchers.Main) {
                if (user != null) {
                    binding.inputUsername.setText(user.username)
                    binding.inputEmail.setText(user.email)
                    newAvatarUri = user.avatarUri
                    if (!user.avatarUri.isNullOrEmpty()) {
                        binding.imageAvatarProfile.load(user.avatarUri)
                    }
                }
            }
        }

        binding.buttonChangePhoto.setOnClickListener {
            pickAvatarLauncher.launch("image/*")
        }

        binding.buttonSave.setOnClickListener {
            val user = currentUser
            if (user == null) {
                finish()
                return@setOnClickListener
            }
            val updated = user.copy(
                username = binding.inputUsername.text.toString().trim(),
                email = binding.inputEmail.text.toString().trim(),
                avatarUri = newAvatarUri
            )
            lifecycleScope.launch(Dispatchers.IO) {
                AppDatabase.getInstance(this@EditProfileActivity).userDao().updateUser(updated)
                withContext(Dispatchers.Main) {
                    Toast.makeText(this@EditProfileActivity, "Profile updated", Toast.LENGTH_SHORT).show()
                    finish()
                }
            }
        }
    }

    private fun copyImageToInternal(sourceUri: Uri, prefix: String): Uri? {
        return try {
            val imagesDir = File(filesDir, "images").apply { if (!exists()) mkdirs() }
            val destFile = File.createTempFile(prefix, ".jpg", imagesDir)
            contentResolver.openInputStream(sourceUri)?.use { input: InputStream ->
                destFile.outputStream().use { output ->
                    input.copyTo(output)
                }
            }
            Uri.fromFile(destFile)
        } catch (e: IOException) {
            null
        }
    }
}


