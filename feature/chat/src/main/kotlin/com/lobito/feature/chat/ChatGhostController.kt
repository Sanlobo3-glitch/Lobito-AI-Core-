package com.lobito.feature.chat
import android.os.Handler
import android.os.Looper
import android.util.Log
import android.webkit.WebView
import android.webkit.WebViewClient
import androidx.appcompat.app.AppCompatActivity
import java.util.concurrent.atomic.AtomicBoolean
class ChatGhostController(private val activity:AppCompatActivity,val ghostWebView:WebView,private val onMonitorVisible:(Boolean)->Unit,private val onLoading:(Boolean)->Unit,private val onGhostModeChanged:(Boolean)->Unit,private val showOverlay:(String,Int)->Unit,private val onProcessScrapedData:(String)->Unit,private val onSearchStateChanged:(Boolean)->Unit,private val searchChain:SearchProviderChain=SearchProviderChain()){
 var isGhostChatMode=false;var isScraping=false;val isProcessingWebResult=AtomicBoolean(false)
 val webSearchHandler=Handler(Looper.getMainLooper())
 val webSearchTimeout=Runnable{if(isScraping){Log.w("LOBITO_DEBUG","Timeout web");isScraping=false;onSearchStateChanged(false);onMonitorVisible(false);onLoading(false)}}
 val processingGuardRunnable=Runnable{isProcessingWebResult.set(false)}
 fun setupGhostWebView(){ghostWebView.settings.apply{javaScriptEnabled=true;domStorageEnabled=true;userAgentString="Mozilla/5.0 (Linux; Android 14) AppleWebKit/537.36 (KHTML, like Gecko) Chrome/120.0.0.0 Mobile Safari/537.36"}}
 fun setGhostMode(on:Boolean){isGhostChatMode=on;showOverlay(if(on)"🕵️ Modo Fantasma activo" else "👁️ Modo Fantasma desactivado",if(on)3000 else 2000);onGhostModeChanged(on)}
 fun startGhostScraping(url:String,pendingQuery:String){isScraping=true;isProcessingWebResult.set(false);activity.runOnUiThread{
  ghostWebView.webViewClient=object:WebViewClient(){private var task:Runnable?=null
   override fun onPageFinished(view:WebView?,u:String?){if(isProcessingWebResult.get())return;onLoading(false);task?.let{view?.removeCallbacks(it)}
    task=Runnable{if(isProcessingWebResult.get())return@Runnable;view?.evaluateJavascript("(function() { return document.body.innerText; })();"){raw->
     val clean=raw?.trim()?.replace("\\n","\n")?.replace("\"","")?:""
     if(clean.length>200&&!isProcessingWebResult.get()){isProcessingWebResult.set(true);webSearchHandler.postDelayed(processingGuardRunnable,15000);onProcessScrapedData(clean);isScraping=false;onSearchStateChanged(false);webSearchHandler.removeCallbacks(webSearchTimeout);webSearchHandler.removeCallbacks(processingGuardRunnable);isProcessingWebResult.set(false);view.postDelayed({onMonitorVisible(false)},1000)}
     else if(!isProcessingWebResult.get()){val f=u?.let{searchChain.fallbackFor(it)};isProcessingWebResult.set(false);if(f!=null)view.loadUrl(f.buildUrl(pendingQuery))}else isProcessingWebResult.set(false)}}
    view?.postDelayed(task,4000)}}
  ghostWebView.loadUrl(url)}}
 fun cancelSearch(){webSearchHandler.removeCallbacks(webSearchTimeout);webSearchHandler.removeCallbacks(processingGuardRunnable);isScraping=false}}
