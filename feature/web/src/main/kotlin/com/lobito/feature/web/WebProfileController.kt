package com.lobito.feature.web

import android.content.Intent
import android.net.Uri
import android.util.Log
import android.widget.EditText
import android.widget.FrameLayout
import android.widget.TextView
import androidx.activity.result.ActivityResultLauncher
import androidx.appcompat.app.AlertDialog
import androidx.appcompat.app.AppCompatActivity
import com.google.android.material.bottomsheet.BottomSheetDialog
import java.io.File

class WebProfileController(
    private val activity: AppCompatActivity,
    private val onProfileUpdated: () -> Unit
) {
    private val TAG = "WebProfileController"
    var isSelectingForProfile = false

    fun showEditNameDialog() {
        val input = EditText(activity).apply {
            setText(ProfileBridge.getUserName(activity) ?: "Usuario")
        }
        val container = FrameLayout(activity).apply {
            val p = FrameLayout.LayoutParams(-1, -2).also { it.setMargins(50, 20, 50, 20) }
            addView(input, p)
        }
        AlertDialog.Builder(activity)
            .setTitle("Editar nombre")
            .setView(container)
            .setPositiveButton("Actualizar") { _, _ ->
                val newName = input.text.toString().trim()
                if (newName.isNotEmpty()) {
                    ProfileBridge.saveProfile(activity, newName,
                        ProfileBridge.getUserBio(activity),
                        ProfileBridge.getUserPhoto(activity))
                    onProfileUpdated()
                }
            }
            .setNegativeButton("Cancelar", null)
            .show()
    }

    fun showProfileImageOptions(
        pickImageLauncher: ActivityResultLauncher<String>,
        cameraLauncher: ActivityResultLauncher<Intent>
    ) {
        isSelectingForProfile = true
        val dialog = BottomSheetDialog(activity, R.style.BottomSheetDialogTheme)
        val view = activity.layoutInflater.inflate(R.layout.dialog_image_options, null)
        view.findViewById<android.view.View>(R.id.option_camera)?.setOnClickListener {
            openCamera(cameraLauncher); dialog.dismiss()
        }
        view.findViewById<android.view.View>(R.id.option_gallery)?.setOnClickListener {
            pickImageLauncher.launch("image/*"); dialog.dismiss()
        }
        dialog.setContentView(view)
        dialog.show()
    }

    fun handleProfileImage(uri: Uri) {
        try {
            if (uri.toString().startsWith("content://"))
                activity.contentResolver.takePersistableUriPermission(
                    uri, Intent.FLAG_GRANT_READ_URI_PERMISSION)
            ProfileBridge.saveProfile(activity,
                ProfileBridge.getUserName(activity) ?: "Usuario",
                ProfileBridge.getUserBio(activity), uri.toString())
            onProfileUpdated()
        } catch (e: Exception) { Log.e(TAG, "Profile image error: ${e.message}") }
    }

    fun openCamera(launcher: ActivityResultLauncher<Intent>) {
        try {
            val photoFile = File.createTempFile("lobito_profile_", ".jpg",
                activity.getExternalFilesDir(android.os.Environment.DIRECTORY_PICTURES))
            val uri = androidx.core.content.FileProvider.getUriForFile(
                activity, "${activity.packageName}.provider", photoFile)
            launcher.launch(Intent(android.provider.MediaStore.ACTION_IMAGE_CAPTURE).apply {
                putExtra(android.provider.MediaStore.EXTRA_OUTPUT, uri)
                addFlags(Intent.FLAG_GRANT_WRITE_URI_PERMISSION)
            })
        } catch (e: Exception) { Log.e(TAG, "Camera Error", e) }
    }
}
