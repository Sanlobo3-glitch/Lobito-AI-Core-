
package com.lobito.feature.web
import android.content.Intent
import android.os.Bundle
import androidx.activity.compose.setContent
import androidx.appcompat.app.AppCompatActivity
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.viewinterop.AndroidView
import com.bumptech.glide.Glide
import dagger.hilt.android.AndroidEntryPoint
import javax.inject.Inject
@AndroidEntryPoint
class BookmarkActivity:AppCompatActivity(){
 @Inject lateinit var repository:BookmarkRepository
 @OptIn(androidx.compose.foundation.ExperimentalFoundationApi::class)
 override fun onCreate(s:Bundle?){super.onCreate(s)
  window.statusBarColor=android.graphics.Color.parseColor("#0D1117");window.navigationBarColor=window.statusBarColor
  setContent{
   var reload by remember{mutableIntStateOf(0)}
   val bookmarks=remember(reload){repository.getBookmarks()}
   var toDelete by remember{mutableStateOf<String?>(null)}
   Column(Modifier.fillMaxSize().background(Color(0xFF0D1117)).systemBarsPadding()){
    Row(Modifier.fillMaxWidth().background(Color(0xFF161B22)).padding(horizontal=16.dp,vertical=14.dp),verticalAlignment=Alignment.CenterVertically){
     Text("←",color=Color.White,fontSize=22.sp,modifier=Modifier.clickable{finish()}.padding(end=16.dp))
     Text("⭐ Marcadores",color=Color.White,fontSize=20.sp)}
    if(bookmarks.isEmpty())Text("No hay marcadores guardados",color=Color.Gray,fontSize=16.sp,modifier=Modifier.padding(32.dp))
    else LazyColumn(Modifier.fillMaxSize()){
     items(bookmarks,key={it.url}){bm->
      Column(Modifier.fillMaxWidth().combinedClickable(onClick={startActivity(Intent(this@BookmarkActivity,WebViewActivity::class.java).putExtra("url",bm.url));finish()},onLongClick={toDelete=bm.url}).padding(horizontal=24.dp,vertical=14.dp)){
       Row(verticalAlignment=Alignment.CenterVertically){Favicon(bm.url)
        Column(Modifier.weight(1f).padding(start=12.dp)){
         Text(bm.title.ifEmpty{bm.url},color=Color.White,fontSize=15.sp,maxLines=1,overflow=TextOverflow.Ellipsis)
         Text(bm.url,color=Color(0xFF8B949E),fontSize=12.sp,maxLines=1,overflow=TextOverflow.Ellipsis)}}
       HorizontalDivider(color=Color(0xFF21262D),modifier=Modifier.padding(top=12.dp))}}}}
   toDelete?.let{url->val bm=bookmarks.firstOrNull{it.url==url}
    AlertDialog(onDismissRequest={toDelete=null},title={Text("Eliminar marcador")},text={Text(bm?.title?.ifEmpty{url}?:url)},
     confirmButton={TextButton(onClick={repository.removeBookmark(url);toDelete=null;reload++}){Text("Eliminar")}},
     dismissButton={TextButton(onClick={toDelete=null}){Text("Cancelar")}})}}}}
