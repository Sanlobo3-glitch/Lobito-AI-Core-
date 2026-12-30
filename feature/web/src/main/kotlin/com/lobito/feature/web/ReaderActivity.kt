
package com.lobito.feature.web
import android.content.Intent
import android.graphics.Color
import android.os.Build
import android.os.Bundle
import android.view.View
import android.view.WindowInsetsController
import android.webkit.WebView
import androidx.activity.compose.setContent
import androidx.appcompat.app.AppCompatActivity
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color as CColor
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.core.text.HtmlCompat
class ReaderActivity:AppCompatActivity(){
 companion object{var tempContent:String?=null}
 private var titleText="Modo Lector"
 override fun onCreate(savedInstanceState:Bundle?){super.onCreate(savedInstanceState)
  window.apply{
   if(Build.VERSION.SDK_INT>=Build.VERSION_CODES.R)insetsController?.setSystemBarsAppearance(0,WindowInsetsController.APPEARANCE_LIGHT_STATUS_BARS)
   else @Suppress("DEPRECATION") decorView.systemUiVisibility=(View.SYSTEM_UI_FLAG_LAYOUT_STABLE or View.SYSTEM_UI_FLAG_LAYOUT_FULLSCREEN)
   statusBarColor=Color.parseColor("#E6D5B8");navigationBarColor=Color.parseColor("#F0E6D2")}
  titleText=intent.getStringExtra("EXTRA_READER_TITLE")?:"Modo Lector"
  val content=tempContent?:"Contenido no disponible."
  val styled="<html><head><meta name=\"viewport\" content=\"width=device-width,initial-scale=1.0\">"+
   "<style>body{font-family:serif;line-height:1.8;color:#3E2723;background:#F0E6D2;padding:30px 25px;text-align:justify;}"+
   "h1{font-size:1.5em;color:#5D4037;margin-bottom:20px;border-bottom:1px solid #E6D5B8;}"+
   "p{margin-bottom:1.5em;}img,.infobox,.navbox{display:none!important;}</style></head><body>"+
   "<h1>"+titleText+"</h1>"+content+"</body></html>"
  setContent{ReaderScreen(titleText,styled,onShare={shareContent(titleText,content)},onClose={finish()})}}
 private fun shareContent(title:String,html:String){
  val plain=HtmlCompat.fromHtml(html,HtmlCompat.FROM_HTML_MODE_LEGACY).toString()
  startActivity(Intent.createChooser(Intent(Intent.ACTION_SEND).apply{type="text/plain";putExtra(Intent.EXTRA_TEXT,"$title\n\n$plain")},"Compartir via Lobito"))}
 override fun onDestroy(){super.onDestroy();tempContent=null}}
@Composable fun ReaderScreen(title:String,styledHtml:String,onShare:()->Unit,onClose:()->Unit){
 Column(Modifier.fillMaxSize().background(CColor(0xFFF0E6D2)).systemBarsPadding()){
  Row(Modifier.fillMaxWidth().background(CColor(0xFFE6D5B8)).padding(horizontal=16.dp,vertical=12.dp)){
   Text(title,color=CColor(0xFF3E2723),fontSize=18.sp,maxLines=1,overflow=TextOverflow.Ellipsis,modifier=Modifier.weight(1f))
   Text("↗",color=CColor(0xFF5D4037),fontSize=20.sp,modifier=Modifier.clickable{onShare()}.padding(horizontal=8.dp))
   Text("✕",color=CColor(0xFF3E2723),fontSize=20.sp,modifier=Modifier.clickable{onClose()}.padding(horizontal=8.dp))}
  AndroidView({ctx->WebView(ctx).apply{
   settings.apply{javaScriptEnabled=false;setSupportZoom(true);builtInZoomControls=true;displayZoomControls=false;textZoom=135}
   setBackgroundColor(Color.parseColor("#F0E6D2"))
   loadDataWithBaseURL(null,styledHtml,"text/html","UTF-8",null)}},Modifier.fillMaxSize())}}
