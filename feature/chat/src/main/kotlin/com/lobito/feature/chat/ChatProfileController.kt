package com.lobito.feature.chat

import android.Manifest
import android.content.Intent
import android.net.Uri
import android.os.Build
import android.provider.MediaStore
import android.widget.TextView
import androidx.activity.result.ActivityResultLauncher
import androidx.appcompat.app.AppCompatActivity
import androidx.core.app.ActivityCompat
import androidx.core.content.FileProvider
import com.bumptech.glide.Glide
import com.bumptech.glide.load.engine.DiskCacheStrategy
import com.google.android.material.imageview.ShapeableImageView
import com.google.android.material.navigation.NavigationView
import com.lobito.core.utils.ProfileManager
import java.io.File

class ChatProfileController(
    private val activity: AppCompatActivity,
    private val onProfileUpdated: (String?) -> Unit
) {
    private var lastKnownProfileUri: String? = null
    private var photoFile: File? = null

    fun syncProfileData() {
        val newUri = ProfileManager.getUserPhoto(activity)
        if (newUri != lastKnownProfileUri) {
            lastKnownProfileUri = newUri
            Glide.get(activity).clearMemory()
            onProfileUpdated(newUri)
            loadProfileIntoNavHeader()
        }
    }

    fun loadProfileIntoNavHeader() {
        val hdr    = activity.findViewById<NavigationView>(R.id.nav_view)
            ?.getHeaderView(0) ?: return
        val avatar = hdr.findViewById<ShapeableImageView>(R.id.img_profile_drawer) ?: return
        val uri    = ProfileManager.getUserPhoto(activity)
        if (uri != null) {
            Glide.with(activity).load(Uri.parse(uri))
                .skipMemoryCache(true)
                .diskCacheStrategy(DiskCacheStrategy.NONE)
                .circleCrop().into(avatar)
        }
        hdr.findViewById<TextView>(R.id.txt_username_drawer)?.text =
            ProfileManager.getUserFirstName(activity)
    }

    fun checkPermissions() {
        val perms = mutableListOf(Manifest.permission.CAMERA)
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU)
            perms.add(Manifest.permission.READ_MEDIA_IMAGES)
        else
            perms.add(Manifest.permission.READ_EXTERNAL_STORAGE)
        ActivityCompat.requestPermissions(activity, perms.toTypedArray(), 101)
    }

    fun openCamera(cameraLauncher: ActivityResultLauncher<Intent>): File? {
        photoFile = File.createTempFile("lobito_cam_", ".jpg", activity.getExternalFilesDir(null))
        val uri = FileProvider.getUriForFile(activity, "${activity.packageName}.provider", photoFile!!)
        cameraLauncher.launch(
            Intent(android.provider.MediaStore.ACTION_IMAGE_CAPTURE).apply {
                putExtra(MediaStore.EXTRA_OUTPUT, uri)
                addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
            }
        )
        return photoFile
    }
}
