package com.albin.jarvis

import android.Manifest
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Bundle
import android.speech.RecognitionListener
import android.speech.RecognizerIntent
import android.speech.SpeechRecognizer
import android.speech.tts.TextToSpeech
import android.view.Gravity
import android.widget.Button
import android.widget.LinearLayout
import android.widget.TextView
import androidx.appcompat.app.AppCompatActivity
import androidx.core.app.ActivityCompat
import androidx.core.content.ContextCompat
import org.json.JSONObject
import java.net.HttpURLConnection
import java.net.URL
import java.util.Locale

class MainActivity : AppCompatActivity() {

    private lateinit var recognizer: SpeechRecognizer
    private lateinit var tts: TextToSpeech
    private lateinit var label: TextView

    val serverUrl = "https://weathered-wildflower-6bc6.bibinalbin0.workers.dev"

    fun askServer(text: String) {
        Thread {
            try {
                val conn = URL(serverUrl).openConnection() as HttpURLConnection
                conn.requestMethod = "POST"
                conn.setRequestProperty("Content-Type", "application/json")
                conn.doOutput = true
                val json = JSONObject()
                json.put("text", text)
                conn.outputStream.write(json.toString().toByteArray())
                val reply = conn.inputStream.bufferedReader().readText()
                val answer = JSONObject(reply).getString("answer")
                runOnUiThread {
                    label.text = "Jarvis: " + answer
                    tts.speak(answer, TextToSpeech.QUEUE_FLUSH, null, "j")
                }
            } catch (e: Exception) {
                runOnUiThread { label.text = "Server error: " + e.message }
            }
        }.start()
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        val box = LinearLayout(this)
        box.orientation = LinearLayout.VERTICAL
        box.gravity = Gravity.CENTER
        box.setPadding(40, 40, 40, 40)

        label = TextView(this)
        label.textSize = 22f
        label.text = "Press Talk and speak"

        val button = Button(this)
        button.text = "Talk"

        box.addView(label)
        box.addView(button)
        setContentView(box)

        tts = TextToSpeech(this) { tts.language = Locale.US }
        recognizer = SpeechRecognizer.createSpeechRecognizer(this)
        recognizer.setRecognitionListener(object : RecognitionListener {
            override fun onResults(results: Bundle?) {
                val list = results?.getStringArrayList(
                    SpeechRecognizer.RESULTS_RECOGNITION
                )
                val heard = list?.firstOrNull() ?: ""
                label.text = "You: " + heard + "\nThinking..."
                askServer(heard)
            }
            override fun onError(error: Int) {
                label.text = "Error " + error
            }
            override fun onReadyForSpeech(p: Bundle?) {
                label.text = "Listening..."
            }
            override fun onBeginningOfSpeech() {}
            override fun onRmsChanged(rms: Float) {}
            override fun onBufferReceived(b: ByteArray?) {}
            override fun onEndOfSpeech() {}
            override fun onPartialResults(p: Bundle?) {}
            override fun onEvent(t: Int, p: Bundle?) {}
        })

        button.setOnClickListener {
            if (ContextCompat.checkSelfPermission(
                    this, Manifest.permission.RECORD_AUDIO
                ) != PackageManager.PERMISSION_GRANTED
            ) {
                ActivityCompat.requestPermissions(
                    this,
                    arrayOf(Manifest.permission.RECORD_AUDIO), 1
                )
            } else {
                val i = Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH)
                i.putExtra(
                    RecognizerIntent.EXTRA_LANGUAGE_MODEL,
                    RecognizerIntent.LANGUAGE_MODEL_FREE_FORM
                )
                recognizer.startListening(i)
            }
        }
    }
}
