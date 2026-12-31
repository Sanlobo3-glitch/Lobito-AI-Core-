
package com.lobito.feature.web
import android.content.Context
import android.os.Bundle
import android.widget.Toast
import androidx.activity.compose.setContent
import androidx.activity.viewModels
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.lobito.core.ui.BaseActivity
import com.lobito.core.utils.LocaleHelper
import dagger.hilt.android.AndroidEntryPoint
@AndroidEntryPoint
class ProtectionManagerActivity:BaseActivity(){
 private val viewModel:ProtectionManagerViewModel by viewModels()
 override fun attachBaseContext(newBase:Context){super.attachBaseContext(LocaleHelper.onAttach(newBase))}
 override fun onResume(){super.onResume();viewModel.loadDomains()}
 override fun onCreate(savedInstanceState:Bundle?){super.onCreate(savedInstanceState);supportActionBar?.hide()
  setContent{
   val domains by viewModel.domains.collectAsState()
   val count by viewModel.preyCount.collectAsState()
   val bg=Color(0xFF0A192F);val panel=Color(0xFF1B2B44);val accent=Color(0xFF64FFDA)
   Column(Modifier.fillMaxSize().background(bg).systemBarsPadding()){
    Box(Modifier.fillMaxWidth().height(56.dp).background(panel).padding(horizontal=16.dp)){
     Text("←",color=Color.White,fontSize=24.sp,modifier=Modifier.align(Alignment.CenterStart).clickable{finish()}.padding(8.dp))
     Text("ESCUDO DE LOBITO",color=accent,fontSize=18.sp,fontWeight=FontWeight.Bold,modifier=Modifier.align(Alignment.Center))
     Text("Limpiar",fontSize=20.sp,modifier=Modifier.align(Alignment.CenterEnd).clickable{viewModel.clearAll();Toast.makeText(this@ProtectionManagerActivity,"Memoria de protección purgada",Toast.LENGTH_SHORT).show()}.padding(8.dp))}
    Column(Modifier.fillMaxWidth().padding(horizontal=16.dp).padding(top=16.dp).background(panel,RoundedCornerShape(12.dp)).padding(40.dp),horizontalAlignment=Alignment.CenterHorizontally){
     Text(count.toString(),color=Color.White,fontSize=90.sp,fontWeight=FontWeight.Bold)
     Text("AMENAZAS NEUTRALIZADAS",color=accent,fontSize=14.sp,fontWeight=FontWeight.Bold)}
    if(domains.isEmpty())Text(if(count>0)"$count amenazas neutralizadas.\nEl historial local está vacío." else "Historial local vacío.\nLa telemetría global sigue activa.",color=Color.White,fontSize=16.sp,textAlign=TextAlign.Center,modifier=Modifier.fillMaxWidth().padding(top=20.dp, start=16.dp,end=16.dp))
    else LazyColumn(Modifier.fillMaxSize().padding(top=16.dp),contentPadding=PaddingValues(4.dp)){
     items(domains,key={it.domain}){item->
      Row(Modifier.fillMaxWidth().padding(4.dp).background(Color(0xFF112240),RoundedCornerShape(12.dp)).padding(16.dp),verticalAlignment=Alignment.CenterVertically){
       Text("",color=accent,fontSize=24.sp)
       Column(Modifier.weight(1f).padding(start=16.dp)){
        Text(item.domain,color=Color(0xFFCCD6F6),fontSize=16.sp,fontWeight=FontWeight.Bold)
        Text("Bloqueado ${item.blockCount} veces",color=Color(0xFF8892B0),fontSize=12.sp)}
       Text("✕",color=Color(0xFFF44336),fontSize=20.sp,modifier=Modifier.clickable{viewModel.deleteDomain(item.domain)}.padding(8.dp))}}}}}}}
