package com.example.kotlinproject.ui.create

import android.net.Uri
import android.os.Bundle
import android.view.View
import android.widget.Toast
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.activity.viewModels
import androidx.appcompat.app.AppCompatActivity
import androidx.core.content.FileProvider
import coil.load
import com.example.kotlinproject.databinding.ActivityCreatePostBinding
import java.io.File
import java.io.IOException
import java.io.InputStream

class CreatePostActivity : AppCompatActivity() {

    private lateinit var binding: ActivityCreatePostBinding
    private val viewModel: CreatePostViewModel by viewModels()

    private var cameraImageUri: Uri? = null

    private val pickImageLauncher =
        registerForActivityResult(ActivityResultContracts.GetContent()) { uri: Uri? ->
            uri?.let {
                val copied = copyImageToInternal(it, "gallery_")
                if (copied != null) {
                    viewModel.setImageUri(copied)
                } else {
                    Toast.makeText(this, "Failed to load image", Toast.LENGTH_SHORT).show()
                }
            }
        }

    private val takePictureLauncher =
        registerForActivityResult(ActivityResultContracts.TakePicture()) { success: Boolean ->
            if (success && cameraImageUri != null) {
                viewModel.setImageUri(cameraImageUri!!)
            }
        }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        binding = ActivityCreatePostBinding.inflate(layoutInflater)
        setContentView(binding.root)

        binding.buttonPickImage.setOnClickListener {
            pickImageLauncher.launch("image/*")
        }

        binding.buttonOpenCamera.setOnClickListener {
            openCamera()
        }

        binding.buttonPost.setOnClickListener {
            val caption = binding.inputCaption.text.toString()
            viewModel.createPost(caption)
        }

        viewModel.selectedImageUri.observe(this) { uri ->
            if (uri != null) {
                binding.imagePreview.load(uri)
            } else {
                binding.imagePreview.setImageDrawable(null)
            }
        }

        viewModel.isPosting.observe(this) { posting ->
            binding.progressBar.visibility =
                if (posting == true) View.VISIBLE else View.GONE
            binding.buttonPost.isEnabled = posting != true
        }

        viewModel.errorMessage.observe(this) { message ->
            if (!message.isNullOrBlank()) {
                Toast.makeText(this, message, Toast.LENGTH_SHORT).show()
            }
        }

        viewModel.postSuccess.observe(this) { success ->
            if (success == true) {
                Toast.makeText(this, "Posted!", Toast.LENGTH_SHORT).show()
                finish()
            }
        }
    }

    private fun openCamera() {
        val imagesDir = File(filesDir, "images").apply { if (!exists()) mkdirs() }
        val imageFile = File.createTempFile("post_", ".jpg", imagesDir)
        cameraImageUri = FileProvider.getUriForFile(
            this,
            "${applicationContext.packageName}.fileprovider",
            imageFile
        )
        takePictureLauncher.launch(cameraImageUri)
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

