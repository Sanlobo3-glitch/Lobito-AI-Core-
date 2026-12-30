
package com.lobito.feature.web
import android.os.Bundle
import androidx.activity.compose.setContent
import androidx.appcompat.app.AppCompatActivity
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
class DownloadActivity:AppCompatActivity(){
 override fun onCreate(s:Bundle?){super.onCreate(s)
  window.statusBarColor=android.graphics.Color.parseColor("#0D1117");window.navigationBarColor=window.statusBarColor
  DownloadHistory.init(this)
  setContent{
   var items by remember{mutableStateOf<List<DownloadEntry>?>(null)}
   LaunchedEffect(Unit){items=withContext(Dispatchers.IO){DownloadHistory.getAll()}}
   Column(Modifier.fillMaxSize().background(Color(0xFF0D1117)).systemBarsPadding()){
    Row(Modifier.fillMaxWidth().background(Color(0xFF161B22)).padding(horizontal=16.dp,vertical=14.dp)){
     Text("←",color=Color.White,fontSize=22.sp,modifier=Modifier.clickable{finish()}.padding(end=16.dp))
     Text("Descargas",color=Color.White,fontSize=20.sp)}
    val list=items
    if(list==null)Text("Cargando…",color=Color.Gray,modifier=Modifier.padding(32.dp))
    else if(list.isEmpty())Text("No hay descargas",color=Color.Gray,fontSize=16.sp,modifier=Modifier.padding(32.dp))
    else LazyColumn(Modifier.fillMaxSize(),contentPadding=PaddingValues(vertical=8.dp)){
     items(list){item->Column(Modifier.fillMaxWidth().padding(horizontal=32.dp,vertical=10.dp)){
      Text(item.title.ifBlank{item.url},color=Color.White,fontSize=14.sp,maxLines=1,overflow=TextOverflow.Ellipsis)
      Text(item.status.name,color=Color(0xFF58A6FF),fontSize=12.sp)}}}}}}}
