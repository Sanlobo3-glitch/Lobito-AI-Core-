
package com.lobito.feature.chat
import android.net.Uri
import android.webkit.WebView
import androidx.compose.animation.core.*
import androidx.compose.foundation.*
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.*
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.zIndex
import androidx.compose.ui.draw.scale
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.*
import androidx.compose.ui.viewinterop.AndroidView
import androidx.recyclerview.widget.LinearLayoutManager
import androidx.recyclerview.widget.RecyclerView
import com.lobito.core.utils.LocaleHelper
import com.lobito.core.utils.ProfileManager
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
val Purple=Color(0xFFA070FF);val Orange=Color(0xFFFF6D00);val Bg=Color(0xFF12101A);val CardC=Color(0xFF1E1B2E)
@Composable fun IconBtn(res:Int,tint:Color=Purple,onClick:()->Unit){IconButton(onClick){Icon(painterResource(res),null,tint=tint)}}
@OptIn(ExperimentalMaterial3Api::class)
@Composable fun ChatScreen(vm:AIChatViewModel,chatAdapter:ChatAdapter,selAdapter:SelectedFileAdapter,histAdapter:ChatHistoryAdapter,ghostWebView:WebView,monitor:Boolean,loading:Boolean,ghost:Boolean,listening:Boolean,profileUri:String?,input:String,onInput:(String)->Unit,gemini3:Boolean,onToggleModel:()->Unit,onSend:()->Unit,onMic:()->Unit,onCamera:()->Unit,onGallery:()->Unit,onDoc:()->Unit,onGhost:(Boolean)->Unit,onNew:()->Unit,onEditProfile:()->Unit,closeDrawerSignal:Int){
 val ctx=LocalContext.current;val drawer=rememberDrawerState(DrawerValue.Closed);val scope=rememberCoroutineScope()
 val messages by vm.messages.collectAsState();val visible=messages.filter{!it.isHidden};val files by vm.selectedFiles.collectAsState()
 var extra by remember{mutableStateOf(false)};var search by remember{mutableStateOf("")}
 var projects by remember{mutableStateOf(ProjectStore.getAll(ctx))};var expanded by remember{mutableStateOf(true)}
 var showProject by remember{mutableStateOf(false)};var showLang by remember{mutableStateOf(false)}
 LaunchedEffect(closeDrawerSignal){if(closeDrawerSignal>0)drawer.close()}
 LaunchedEffect(drawer.isOpen){if(drawer.isOpen){projects=ProjectStore.getAll(ctx);delay(600);projects=ProjectStore.getAll(ctx)}}
 ModalNavigationDrawer(modifier=Modifier.fillMaxSize().background(Color(0xFFFAFAFC)),drawerState=drawer,drawerContent={ModalDrawerSheet(Modifier.width(320.dp),drawerContainerColor=Color.White){
  Column(Modifier.padding(16.dp).verticalScroll(rememberScrollState())){Row(verticalAlignment=Alignment.CenterVertically){LobitoOrb(active=false,modifier=Modifier.size(56.dp));Spacer(Modifier.width(10.dp));Column{Text("LOBITO AI",color=Color(0xFF1A1A22),fontWeight=FontWeight.Bold,letterSpacing=1.5.sp);Text("Tu asistente personal",color=Color(0xFF777780),fontSize=12.sp)}};Spacer(Modifier.height(18.dp))
   Row(verticalAlignment=Alignment.CenterVertically){
    Box(Modifier.size(52.dp).clip(CircleShape).background(Color(0xFFEDE7FF)),contentAlignment=Alignment.Center){
     if(profileUri!=null)AndroidView({c->android.widget.ImageView(c).apply{scaleType=android.widget.ImageView.ScaleType.CENTER_CROP}},Modifier.fillMaxSize()){com.bumptech.glide.Glide.with(it).load(Uri.parse(profileUri)).circleCrop().into(it)}
     else Icon(painterResource(R.drawable.ic_user),null,tint=Purple)}
    Spacer(Modifier.width(12.dp));Column{Text(ProfileManager.getUserFirstName(ctx)?:"Richard",color=Color(0xFF1A1A22),fontWeight=FontWeight.Bold);Text("Adaptativo",color=Purple,fontSize=12.sp)}
    Spacer(Modifier.weight(1f));IconBtn(com.lobito.core.ui.R.drawable.ic_settings){onEditProfile()}}
   Spacer(Modifier.height(16.dp))
   OutlinedTextField(search,{search=it;histAdapter.filter(it)},placeholder={Text("Buscar conversaciones")},singleLine=true,modifier=Modifier.fillMaxWidth(),colors=OutlinedTextFieldDefaults.colors(focusedTextColor=Color(0xFF1A1A22),unfocusedTextColor=Color(0xFF1A1A22),focusedContainerColor=Color(0xFFF4F4F8),unfocusedContainerColor=Color(0xFFF4F4F8),focusedBorderColor=Purple,unfocusedBorderColor=Color.Transparent),trailingIcon={if(search.isNotEmpty())IconButton({search="";histAdapter.filter("")}){Text("",color=Color(0xFF1A1A22))}})
   Spacer(Modifier.height(12.dp));Button({onNew();scope.launch{drawer.close()}},Modifier.fillMaxWidth(),colors=ButtonDefaults.buttonColors(containerColor=Purple)){Text("＋ Nueva conversación",color=Color.White,fontWeight=FontWeight.Bold)}
   Spacer(Modifier.height(16.dp))
   Row(Modifier.fillMaxWidth().clickable{expanded=!expanded},verticalAlignment=Alignment.CenterVertically){Text("Proyectos",color=Color(0xFF1A1A22),fontWeight=FontWeight.Bold);Spacer(Modifier.weight(1f));Text(if(expanded)"▾" else "▸",color=Color(0xFF1A1A22));IconButton({showProject=true}){Text("＋",color=Purple,fontSize=20.sp)}}
   if(expanded){if(projects.isEmpty())Text("Sin proyectos",color=Color(0xFF777780),fontSize=13.sp);projects.forEach{p->Row(Modifier.fillMaxWidth().clickable{search=p.name;histAdapter.filter(p.name);scope.launch{drawer.close()}}.padding(vertical=8.dp)){Text(p.name,color=Color(0xFF1A1A22),modifier=Modifier.weight(1f));Text("",Modifier.clickable{ProjectStore.delete(ctx,p.id);projects=projects.filterNot{it.id==p.id}})}}}
   Spacer(Modifier.height(16.dp));Text("Historial",color=Color(0xFF1A1A22),fontWeight=FontWeight.Bold)
   AndroidView({c->RecyclerView(c).apply{layoutManager=LinearLayoutManager(c);adapter=histAdapter}},Modifier.fillMaxWidth().height(280.dp))
   HorizontalDivider(color=Color(0xFFECECF2));Spacer(Modifier.height(12.dp))
   Row(Modifier.fillMaxWidth(),verticalAlignment=Alignment.CenterVertically){Column(Modifier.weight(1f)){Text("Modo Fantasma",color=Color(0xFF1A1A22));Text(if(ghost)"Activo · sin rastro" else "Sin historial · Sin memoria",color=Color(0xFF777780),fontSize=12.sp)};Switch(ghost,{onGhost(it);if(it)scope.launch{drawer.close()}},colors=SwitchDefaults.colors(checkedThumbColor=Color.White,checkedTrackColor=Purple,uncheckedThumbColor=Color.White,uncheckedTrackColor=Color(0xFFD8D8E0),uncheckedBorderColor=Color.Transparent))}
   Spacer(Modifier.height(12.dp))
   Row(verticalAlignment=Alignment.CenterVertically){Text("Tema",color=Color(0xFF1A1A22),modifier=Modifier.weight(1f));IconBtn(com.lobito.core.ui.R.drawable.ic_sun){androidx.appcompat.app.AppCompatDelegate.setDefaultNightMode(androidx.appcompat.app.AppCompatDelegate.MODE_NIGHT_NO)};IconBtn(com.lobito.core.ui.R.drawable.ic_moon){androidx.appcompat.app.AppCompatDelegate.setDefaultNightMode(androidx.appcompat.app.AppCompatDelegate.MODE_NIGHT_YES)}}
   Row(Modifier.fillMaxWidth().clickable{showLang=true}.padding(vertical=10.dp)){Text("Idioma",color=Color(0xFF1A1A22),modifier=Modifier.weight(1f));Text(LocaleHelper.getLanguage(ctx).uppercase(),color=Purple)}
  }}}){
  Column(Modifier.fillMaxSize().background(Color(0xFFFAFAFC)).statusBarsPadding()){
   Row(Modifier.fillMaxWidth().zIndex(2f).background(Color(0xFFFAFAFC)).padding(horizontal=12.dp,vertical=8.dp),verticalAlignment=Alignment.CenterVertically){
    Box(Modifier.size(44.dp).background(Color(0xFFEDE7FF),CircleShape).clickable{scope.launch{drawer.open()}},contentAlignment=Alignment.Center){Icon(painterResource(com.lobito.core.ui.R.drawable.ic_hamburguesa),null,tint=Color(0xFF6A3DF0),modifier=Modifier.size(26.dp))}
    Text("Lobito AI",color=Color(0xFF1C1C1E),fontWeight=FontWeight.Bold,fontSize=19.sp,letterSpacing=0.2.sp,modifier=Modifier.weight(1f).padding(start=12.dp))
    Button(onToggleModel,shape=RoundedCornerShape(50),colors=ButtonDefaults.buttonColors(containerColor=if(gemini3)Orange else Color(0xFFEDE7FF),contentColor=if(gemini3)Color.White else Color(0xFF6A3DF0)),contentPadding=PaddingValues(horizontal=14.dp,vertical=6.dp)){Text(if(gemini3)"Gemini 3" else "Adaptativo",fontSize=13.sp)}}
   if(monitor)Card(Modifier.fillMaxWidth().padding(10.dp),colors=CardDefaults.cardColors(containerColor=CardC)){Column(Modifier.padding(10.dp)){Text("Buscando en la web…",color=Color.White);if(loading)LinearProgressIndicator(Modifier.fillMaxWidth(),color=Purple)}}
   AndroidView({ghostWebView},Modifier.size(1.dp))
   Box(Modifier.weight(1f).clipToBounds()){if(visible.isEmpty())Welcome(input.isNotEmpty(), loading)
    AndroidView({c->RecyclerView(c).apply{layoutManager=LinearLayoutManager(c).apply{stackFromEnd=true};adapter=chatAdapter}},Modifier.fillMaxSize()){rv->chatAdapter.submitList(visible){if(visible.isNotEmpty()&&chatAdapter.itemCount>0)rv.post{rv.scrollToPosition(chatAdapter.itemCount-1)}}}}
   if(loading && visible.isNotEmpty())ThinkingRow(monitor)
   if(files.isNotEmpty())AndroidView({c->RecyclerView(c).apply{layoutManager=LinearLayoutManager(c,LinearLayoutManager.HORIZONTAL,false);adapter=selAdapter}},Modifier.fillMaxWidth().height(72.dp)){selAdapter.updateFiles(files)}
   if(extra)Row(Modifier.fillMaxWidth().padding(horizontal=16.dp,vertical=4.dp).clip(RoundedCornerShape(16.dp)).background(Color(0xFFF1EFF7)).padding(4.dp),horizontalArrangement=Arrangement.SpaceEvenly){IconBtn(com.lobito.core.ui.R.drawable.ic_camera){extra=false;onCamera()};IconBtn(com.lobito.core.ui.R.drawable.ic_gallery){extra=false;onGallery()};IconBtn(com.lobito.core.ui.R.drawable.ic_attach_file){extra=false;onDoc()}}
   Row(Modifier.fillMaxWidth().zIndex(2f).background(Color(0xFFFAFAFC)).navigationBarsPadding().padding(horizontal=12.dp,vertical=8.dp),verticalAlignment=Alignment.CenterVertically){
    Box(Modifier.size(44.dp).background(Color(0xFFF1EFF7),CircleShape).clickable{extra=!extra},contentAlignment=Alignment.Center){Icon(painterResource(com.lobito.core.ui.R.drawable.ic_add),null,tint=Color(0xFF6A3DF0))}
    OutlinedTextField(input,onInput,placeholder={Text("Escribe a Lobito…",color=Color.Gray)},modifier=Modifier.weight(1f),shape=RoundedCornerShape(24.dp),maxLines=4,colors=OutlinedTextFieldDefaults.colors(focusedTextColor=Color.Black,unfocusedTextColor=Color.Black,focusedContainerColor=Color(0xFFF1EFF7),unfocusedContainerColor=Color(0xFFF1EFF7),cursorColor=Purple,focusedBorderColor=Color(0xFFD9D2F5),unfocusedBorderColor=Color.Transparent))
    IconBtn(R.drawable.ic_mic,Purple,onMic)
    IconButton(onSend,Modifier.size(48.dp).background(if(input.isNotBlank()||files.isNotEmpty())Purple else Color(0xFFD9D2F5),CircleShape),enabled=input.isNotBlank()||files.isNotEmpty()){Icon(painterResource(com.lobito.core.ui.R.drawable.ic_send),null,tint=Color.White)}}}}
    if(showProject){var name by remember{mutableStateOf("")};AlertDialog(onDismissRequest={showProject=false},title={Text("Nuevo Proyecto")},text={OutlinedTextField(name,{name=it},placeholder={Text("Nombre del proyecto")})},confirmButton={TextButton({if(name.isNotBlank())ProjectStore.save(ctx,name.trim());projects=ProjectStore.getAll(ctx);showProject=false}){Text("Crear")}},dismissButton={TextButton({showProject=false}){Text("Cancelar")}})}
 if(showLang)AlertDialog(onDismissRequest={showLang=false},title={Text("Idioma")},text={Column{LocaleHelper.SUPPORTED_LANGUAGES.forEach{l->Text(l.nativeName,Modifier.fillMaxWidth().clickable{LocaleHelper.setLocale(ctx,l.code);showLang=false;(ctx as? android.app.Activity)?.let{it.finish();it.startActivity(it.intent)}}.padding(12.dp))}}},confirmButton={})
}
@Composable fun Welcome(hideHint:Boolean, loading:Boolean=false){val ctx=LocalContext.current;val hints=listOf("Pregúntame lo que quieras","Puedo buscar en la web","Adjunta una foto y la analizo","Prueba el modo Fantasma");var i by remember{mutableStateOf(0)};LaunchedEffect(Unit){while(true){delay(3500);i=(i+1)%hints.size}}
 val scale by rememberInfiniteTransition(label="").animateFloat(1f,1.06f,infiniteRepeatable(tween(1600),RepeatMode.Reverse),label="")
 Column(Modifier.fillMaxSize().padding(24.dp),horizontalAlignment=Alignment.CenterHorizontally,verticalArrangement=Arrangement.Center){
  LobitoOrb(active=loading, modifier=Modifier.size(215.dp))
  Spacer(Modifier.height(20.dp));Text("Hola, ${ProfileManager.getUserFirstName(ctx)?:"Richard"}",color=Color(0xFF1C1C1E),fontSize=28.sp,fontWeight=FontWeight.Bold)
  if(!hideHint){Spacer(Modifier.height(10.dp));Text(hints[i],color=Color.Gray)}}}
