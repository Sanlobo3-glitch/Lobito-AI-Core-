
package com.lobito.feature.chat
import android.content.*
import android.graphics.Color
import android.net.Uri
import android.os.Build
import android.os.Bundle
import android.util.Log
import android.view.WindowInsetsController
import android.webkit.WebView
import androidx.activity.compose.setContent
import androidx.activity.result.contract.ActivityResultContracts
import androidx.activity.viewModels
import androidx.appcompat.app.AlertDialog
import androidx.compose.runtime.*
import androidx.core.content.FileProvider
import androidx.lifecycle.lifecycleScope
import com.lobito.core.database.ChatMessage
import com.lobito.core.utils.*
import dagger.hilt.android.AndroidEntryPoint
import io.noties.markwon.Markwon
import io.noties.markwon.ext.tables.TablePlugin
import io.noties.markwon.image.glide.GlideImagesPlugin
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.launch
import java.io.File
@AndroidEntryPoint
class AIChatActivity:com.lobito.core.ui.BaseActivity(),android.speech.tts.TextToSpeech.OnInitListener{
 private val viewModel:AIChatViewModel by viewModels()
 private lateinit var chatAdapter:ChatAdapter;private lateinit var selAdapter:SelectedFileAdapter;private lateinit var histAdapter:ChatHistoryAdapter
 private lateinit var voice:ChatVoiceController;private lateinit var ghost:ChatGhostController;private lateinit var profile:ChatProfileController
 private var gemini3 by mutableStateOf(false);private var monitor by mutableStateOf(false);private var loading by mutableStateOf(false)
 private var ghostMode by mutableStateOf(false);private var listening by mutableStateOf(false);private var profileUri by mutableStateOf<String?>(null);private var input by mutableStateOf("");private var closeDrawerSignal by mutableStateOf(0)
 private var gemini3Pending=false;private var pendingText="";private var photoFile:File?=null
 private val cameraLauncher=registerForActivityResult(ActivityResultContracts.StartActivityForResult()){r->if(r.resultCode==RESULT_OK)photoFile?.let{f->if(f.exists()&&f.length()>0)viewModel.addSelectedFile(FileProvider.getUriForFile(this,"$packageName.provider",f))}}
 private val galleryLauncher=registerForActivityResult(ActivityResultContracts.GetMultipleContents()){uris->uris?.take(10)?.forEach{u->runCatching{contentResolver.takePersistableUriPermission(u,Intent.FLAG_GRANT_READ_URI_PERMISSION)};viewModel.addSelectedFile(u)}}
 private val docLauncher=registerForActivityResult(ActivityResultContracts.StartActivityForResult()){r->if(r.resultCode==RESULT_OK){val d=r.data?:return@registerForActivityResult;val uris=mutableListOf<Uri>();d.clipData?.let{c->for(i in 0 until c.itemCount)uris.add(c.getItemAt(i).uri)}?:d.data?.let{uris.add(it)};uris.forEach{u->runCatching{contentResolver.takePersistableUriPermission(u,Intent.FLAG_GRANT_READ_URI_PERMISSION)};viewModel.addSelectedFile(u)}}}
 override fun attachBaseContext(b:Context){super.attachBaseContext(LocaleHelper.onAttach(b))}
 override fun onCreate(s:Bundle?){super.onCreate(s);runCatching{LobitoSensorManager.init(this)};setupSystemBars()
  val markwon=Markwon.builder(this).usePlugin(TablePlugin.create(this)).usePlugin(GlideImagesPlugin.create(this)).usePlugin(LobitoCodePlugin(this)).build()
  profileUri=ProfileManager.getUserPhoto(this)
  chatAdapter=ChatAdapter(markwon,null,userProfileUri=profileUri,onRetry={viewModel.retryLastMessage()},onLongClick={m,_ ->showOptions(m)})
  selAdapter=SelectedFileAdapter(mutableListOf()){viewModel.removeFile(it)}
  histAdapter=ChatHistoryAdapter(emptyList(),onSessionClick={viewModel.switchSession(it.id);closeDrawerSignal++},onDeleteClick={sess->AlertDialog.Builder(this).setTitle("Eliminar sesión").setPositiveButton("Eliminar"){_,_->viewModel.deleteSession(sess.id)}.show()})
  voice=ChatVoiceController(this,onText={input=it},onListening={listening=it});voice.init();chatAdapter.tts=voice.tts;chatAdapter.tts=voice.tts
  profile=ChatProfileController(this){uri->profileUri=uri;if(::chatAdapter.isInitialized)chatAdapter.updateUserProfileUri(uri)}
  ghost=ChatGhostController(this,WebView(this),onMonitorVisible={monitor=it},onLoading={loading=it},onGhostModeChanged={ghostMode=it;viewModel.createNewSession()},showOverlay={m,d->LobitoOverlayManager.showTimedMessage(this,m,d.toLong())},onProcessScrapedData={viewModel.processScrapedData(it)},onSearchStateChanged={})
  ghost.setupGhostWebView()
  lifecycleScope.launch{viewModel.sessions.collectLatest{histAdapter.updateSessions(it)}}
  lifecycleScope.launch{viewModel.overlayStatus.collectLatest{st->if(st!=null)LobitoOverlayManager.showMessage(this@AIChatActivity,st) else LobitoOverlayManager.hide(this@AIChatActivity)}}
  setContent{com.lobito.core.ui.theme.LobitoTheme(darkTheme=true){val vmLoading by viewModel.isLoading.collectAsState();ChatScreen(viewModel,chatAdapter,selAdapter,histAdapter,ghost.ghostWebView,monitor,loading||vmLoading,ghostMode,listening,profileUri,input,{input=it},gemini3,{gemini3=!gemini3},onSend={send()},onMic={voice.toggleVoiceInput()},onCamera={photoFile=profile.openCamera(cameraLauncher)},onGallery={galleryLauncher.launch("image/*")},onDoc={docLauncher.launch(Intent(Intent.ACTION_OPEN_DOCUMENT).apply{addCategory(Intent.CATEGORY_OPENABLE);type="*/*";putExtra(Intent.EXTRA_ALLOW_MULTIPLE,true)})},onGhost={ghost.setGhostMode(it)},onNew={viewModel.createNewSession()},onEditProfile={startActivity(Intent().setClassName(packageName,"com.lobito.core.ui.SettingsActivity"))},closeDrawerSignal=closeDrawerSignal)}}
  profile.syncProfileData();profile.checkPermissions()}
 private fun send(){val raw=input.trim();if(raw.isEmpty()&&viewModel.selectedFiles.value.isEmpty())return;input="";dispatch(if(raw.isEmpty())"Analiza esto" else raw,gemini3)}
 private fun dispatch(rawText:String,forceGemini3:Boolean=false){val(text,flagG3,_)=IntelligenceParser.extractFlags(rawText);val useG3=forceGemini3||flagG3;val cmd=IntelligenceParser.parseCommand(text)
  if(cmd?.startsWith("action_web_search:")==true){val q=cmd.substringAfter("action_web_search:").trim();gemini3Pending=useG3;pendingText=text;viewModel.saveUserMessageOnly(text);monitor=true;loading=true;Log.d("LOBITO_DEBUG","Monitor web: $q");ghost.webSearchHandler.postDelayed(ghost.webSearchTimeout,45000L);ghost.startGhostScraping(SearchProviderChain().buildPrimaryUrl(q),q)}
  else viewModel.sendMessage(text,isGemini3=useG3,isHidden=ghost.isGhostChatMode)}
 private fun setupSystemBars(){runCatching{if(Build.VERSION.SDK_INT>=Build.VERSION_CODES.R){window.statusBarColor=Color.TRANSPARENT;window.insetsController?.setSystemBarsAppearance(WindowInsetsController.APPEARANCE_LIGHT_STATUS_BARS,WindowInsetsController.APPEARANCE_LIGHT_STATUS_BARS)}}}
 private fun showOptions(m:ChatMessage){AlertDialog.Builder(this).setItems(arrayOf("Copiar","Eliminar")){_,w->if(w==0)(getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager).setPrimaryClip(ClipData.newPlainText("Chat",m.text)) else viewModel.deleteMessage(m)}.show()}
 override fun onResume(){super.onResume();if(::profile.isInitialized)profile.syncProfileData()}
 override fun onDestroy(){if(::ghost.isInitialized)ghost.cancelSearch();if(isFinishing&&::voice.isInitialized)voice.destroy();super.onDestroy()}
 override fun onInit(status:Int){if(::voice.isInitialized)voice.onInit(status)}}
