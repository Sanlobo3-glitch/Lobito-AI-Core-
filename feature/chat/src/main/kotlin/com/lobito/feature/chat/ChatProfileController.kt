package com.lobito.feature.chat
import android.Manifest
import android.content.Intent
import android.os.Build
import android.provider.MediaStore
import androidx.activity.result.ActivityResultLauncher
import androidx.appcompat.app.AppCompatActivity
import androidx.core.app.ActivityCompat
import androidx.core.content.FileProvider
import com.bumptech.glide.Glide
import com.lobito.core.utils.ProfileManager
import java.io.File
class ChatProfileController(private val activity:AppCompatActivity,private val onProfileUpdated:(String?)->Unit){
 private var last:String?=null;private var photoFile:File?=null
 fun syncProfileData(){val u=ProfileManager.getUserPhoto(activity);if(u!=last){last=u;Glide.get(activity).clearMemory();onProfileUpdated(u)}}
 fun checkPermissions(){val p=mutableListOf(Manifest.permission.CAMERA);p.add(if(Build.VERSION.SDK_INT>=Build.VERSION_CODES.TIRAMISU)Manifest.permission.READ_MEDIA_IMAGES else Manifest.permission.READ_EXTERNAL_STORAGE);ActivityCompat.requestPermissions(activity,p.toTypedArray(),101)}
 fun openCamera(l:ActivityResultLauncher<Intent>):File?{photoFile=File.createTempFile("lobito_cam_",".jpg",activity.getExternalFilesDir(null));val uri=FileProvider.getUriForFile(activity,"${activity.packageName}.provider",photoFile!!);l.launch(Intent(MediaStore.ACTION_IMAGE_CAPTURE).apply{putExtra(MediaStore.EXTRA_OUTPUT,uri);addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)});return photoFile}}
