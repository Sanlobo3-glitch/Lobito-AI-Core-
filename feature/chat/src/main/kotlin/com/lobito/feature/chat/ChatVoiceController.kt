package com.lobito.feature.chat
import android.app.Activity
import android.content.Intent
import android.os.Bundle
import android.speech.*
import android.speech.tts.TextToSpeech
import java.util.Locale
class ChatVoiceController(private val activity:Activity,private val onText:(String)->Unit,private val onListening:(Boolean)->Unit):TextToSpeech.OnInitListener{
 private var tts:TextToSpeech?=null;private var rec:SpeechRecognizer?=null;private var listening=false
 fun init(){tts=TextToSpeech(activity,this)}
 override fun onInit(s:Int){if(s==TextToSpeech.SUCCESS)tts?.setLanguage(Locale.getDefault())}
 fun speak(t:String){tts?.speak(t,TextToSpeech.QUEUE_FLUSH,null,null)}
 fun stopTTS(){tts?.stop();tts?.shutdown();tts=null;rec?.destroy();rec=null}
 fun destroy()=stopTTS()
 fun toggleVoiceInput(){if(listening){rec?.stopListening();listening=false;onListening(false);return}
  if(rec==null)rec=SpeechRecognizer.createSpeechRecognizer(activity)
  rec?.setRecognitionListener(object:RecognitionListener{
   override fun onReadyForSpeech(p:Bundle?){listening=true;onListening(true)}
   override fun onResults(r:Bundle?){listening=false;onListening(false);r?.getStringArrayList(SpeechRecognizer.RESULTS_RECOGNITION)?.firstOrNull()?.let(onText)}
   override fun onError(e:Int){listening=false;onListening(false)}
   override fun onBeginningOfSpeech(){};override fun onBufferReceived(b:ByteArray?){};override fun onEndOfSpeech(){};override fun onEvent(t:Int,p:Bundle?){};override fun onPartialResults(p:Bundle?){};override fun onRmsChanged(v:Float){}})
  rec?.startListening(Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH).apply{putExtra(RecognizerIntent.EXTRA_LANGUAGE_MODEL,RecognizerIntent.LANGUAGE_MODEL_FREE_FORM);putExtra(RecognizerIntent.EXTRA_LANGUAGE,Locale.getDefault());putExtra(RecognizerIntent.EXTRA_PREFER_OFFLINE,true)})}}
