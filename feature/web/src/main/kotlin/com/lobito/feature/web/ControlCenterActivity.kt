
package com.lobito.feature.web
import com.lobito.core.ui.R as CoreR
import androidx.compose.foundation.layout.size
import androidx.compose.ui.res.painterResource
import androidx.compose.material3.Icon
import android.content.Context
import android.content.Intent
import android.os.Bundle
import androidx.activity.compose.setContent
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.lobito.core.database.LobitoDatabase
import com.lobito.core.ui.BaseActivity
import com.lobito.core.utils.LocaleHelper
import com.lobito.feature.chat.VoiceCallActivity
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
class ControlCenterActivity:BaseActivity(){
 override fun attachBaseContext(newBase:Context){super.attachBaseContext(LocaleHelper.onAttach(newBase))}
 private fun cortexActive()=try{Class.forName("com.lobito.core.ai.LobitoCortex").getMethod("isActive").invoke(null) as? Boolean?:false}catch(e:Exception){false}
 private fun cortexReport()=try{Class.forName("com.lobito.core.ai.LobitoCortex").getMethod("getSystemStatus").invoke(null) as? String?:"Sistema activo"}catch(e:Exception){"Sistema activo"}
 override fun onCreate(savedInstanceState:Bundle?){super.onCreate(savedInstanceState);supportActionBar?.hide()
  setContent{
   val scope=rememberCoroutineScope()
   var blockedCount by remember{mutableIntStateOf(0)}
   var dialog by remember{mutableStateOf<Pair<String,String>?>(null)}
   LaunchedEffect(Unit){blockedCount=withContext(Dispatchers.IO){try{LobitoDatabase.getDatabase(this@ControlCenterActivity).blockedDomainDao().getAll().size}catch(e:Exception){0}}}
   val purple=Color(0xFFA070FF)
   Column(Modifier.fillMaxSize().background(Color(0xFF0D0D1A)).systemBarsPadding().verticalScroll(rememberScrollState()).padding(20.dp)){
    Row(Modifier.fillMaxWidth().padding(bottom=24.dp),verticalAlignment=Alignment.CenterVertically){
     Text("LOBITO OS",color=purple,fontSize=22.sp,fontWeight=FontWeight.Bold,modifier=Modifier.weight(1f))
     val active=cortexActive()
     Text(if(active)"● ACTIVO" else "● INACTIVO",color=if(active)Color(0xFF00FF88) else Color(0xFFFF6B6B),fontSize=13.sp)}
    Row(Modifier.fillMaxWidth().padding(bottom=24.dp),horizontalArrangement=Arrangement.spacedBy(8.dp)){
     listOf("0" to "Ciclos" to purple,"0" to "Páginas" to Color(0xFF00BFFF),"0" to "Decisiones" to Color(0xFFFF6B6B)).forEach{(pair,color)->
      Column(Modifier.weight(1f).background(Color(0xFF1A1A2E),RoundedCornerShape(8.dp)).padding(12.dp),horizontalAlignment=Alignment.CenterHorizontally){
       Text(pair.first,color=color,fontSize=24.sp,fontWeight=FontWeight.Bold)
       Text(pair.second,color=Color(0xFF888888),fontSize=11.sp)}}}
    Text("ACCIONES",color=Color(0xFF555555),fontSize=11.sp,modifier=Modifier.padding(bottom=12.dp))
    @Composable fun Action(icon:Int,title:String,sub:String?=null,onClick:()->Unit){
     Row(Modifier.fillMaxWidth().height(56.dp).clickable{onClick()}.padding(12.dp),verticalAlignment=Alignment.CenterVertically){
      Icon(painterResource(icon),null,Modifier.size(24.dp),tint=Color.White)
      Column(Modifier.weight(1f).padding(start=16.dp)){
       Text(title,color=Color.White,fontSize=15.sp)
       if(sub!=null)Text(sub,color=Color(0xFF888888),fontSize=12.sp)}}}
    Action(CoreR.drawable.ic_ai_brain,"Analizar página"){finish()}
    Action(CoreR.drawable.ic_ai_chat,"Chat con Lobito"){startActivity(Intent().setClassName(packageName,"com.lobito.feature.chat.AIChatActivity"));finish()}
    Action(CoreR.drawable.ic_mic,"Modo voz"){startActivity(Intent(this@ControlCenterActivity,VoiceCallActivity::class.java));finish()}
    Action(CoreR.drawable.ic_shield,"Seguridad","$blockedCount dominios bloqueados"){startActivity(Intent(this@ControlCenterActivity,ProtectionManagerActivity::class.java));finish()}
    Action(CoreR.drawable.ic_brain,"Memoria cognitiva","Sistema activo"){scope.launch{val blocked=withContext(Dispatchers.IO){try{LobitoDatabase.getDatabase(this@ControlCenterActivity).blockedDomainDao().getAll()}catch(e:Exception){emptyList()}}
     dialog="Memoria" to if(blocked.isEmpty())"Sin dominios bloqueados aún" else blocked.joinToString(", "){it.domain}}}
    Action(CoreR.drawable.ic_trends,"Reporte del Cortex"){dialog="Reporte" to cortexReport()}}
   dialog?.let{(t,m)->AlertDialog(onDismissRequest={dialog=null},title={Text(t)},text={Text(m)},confirmButton={TextButton(onClick={dialog=null}){Text("OK")}})}}}}
