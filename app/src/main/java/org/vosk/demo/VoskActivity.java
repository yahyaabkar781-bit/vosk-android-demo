package com.example.voskdemo

import android.Manifest
import android.content.pm.PackageManager
import android.os.Bundle
import android.speech.tts.TextToSpeech
import android.widget.Button
import android.widget.TextView
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import androidx.core.app.ActivityCompat
import androidx.core.content.ContextCompat
import kotlinx.coroutines.*
import org.vosk.LibVosk
import org.vosk.LogLevel
import org.vosk.Model
import org.vosk.Recognizer
import org.vosk.android.RecognitionListener
import org.vosk.android.SpeechService
import java.io.*
import java.net.HttpURLConnection
import java.net.URL
import java.util.*
import java.util.zip.ZipInputStream

class MainActivity : AppCompatActivity(), RecognitionListener {

    private var tts: TextToSpeech? = null
    private var model: Model? = null
    private var speechService: SpeechService? = null
    private var recognizer: Recognizer? = null

    private lateinit var statusText: TextView
    private lateinit var resultText: TextView
    private lateinit var btnStart: Button
    private lateinit var btnDownload: Button

    private val items = listOf("بقلاوة", "بسبوسه", "كنافة", "قطايف", "معمول")
    private var currentIndex = 0
    private val results = mutableMapOf<String, String>()
    private var isListening = false
    private var waitingForNumber = false

    private val MODEL_URL = "https://alphacephei.com/vosk/models/vosk-model-ar-mgb2-0.4.zip"
    private val scope = CoroutineScope(Dispatchers.Main + Job())

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_main)

        statusText = findViewById(R.id.statusText)
        resultText = findViewById(R.id.resultText)
        btnStart = findViewById(R.id.btnStart)
        btnDownload = findViewById(R.id.btnDownload)

        // مهم: لا نشغل المودل هنا أبداً، عشان ما ينهار التطبيق
        LibVosk.setLogLevel(LogLevel.INFO)

        tts = TextToSpeech(this) { status ->
            if (status == TextToSpeech.SUCCESS) {
                tts?.language = Locale("ar")
            }
        }

        // إذا المودل موجود وجاهز، نجهزه بهدوء بدون انهيار
        try {
            val modelDir = File(filesDir, "model")
            if (File(modelDir, "am/final.mdl").exists()) {
                statusText.text = "المودل موجود، جاهز للبدء"
            } else {
                statusText.text = "حمل المودل أولاً من النت"
            }
        } catch (e: Exception) {
            statusText.text = "حمل المودل أولاً من النت"
        }

        btnDownload.setOnClickListener {
            downloadModel()
        }

        btnStart.setOnClickListener {
            if (ContextCompat.checkSelfPermission(this, Manifest.permission.RECORD_AUDIO) != PackageManager.PERMISSION_GRANTED) {
                ActivityCompat.requestPermissions(this, arrayOf(Manifest.permission.RECORD_AUDIO), 1)
                return@setOnClickListener
            }
            startInventory()
        }
    }

    private fun downloadModel() {
        statusText.text = "جاري تحميل المودل... لا تقفل التطبيق"
        btnDownload.isEnabled = false

        scope.launch(Dispatchers.IO) {
            try {
                val modelDir = File(filesDir, "model")
                val zipFile = File(filesDir, "model.zip")

                // امسح القديم الناقص
                if (zipFile.exists()) zipFile.delete()
                if (modelDir.exists()) modelDir.deleteRecursively()

                val url = URL(MODEL_URL)
                val conn = url.openConnection() as HttpURLConnection
                conn.connect()
                val total = conn.contentLength
                val input = conn.inputStream
                val output = FileOutputStream(zipFile)
                val buffer = ByteArray(8192)
                var downloaded = 0
                var read: Int
                while (input.read(buffer).also { read = it } != -1) {
                    output.write(buffer, 0, read)
                    downloaded += read
                    val percent = if (total > 0) (downloaded * 100 / total) else 0
                    withContext(Dispatchers.Main) {
                        statusText.text = "تحميل المودل: $percent% - $downloaded / $total"
                    }
                }
                output.close()
                input.close()

                withContext(Dispatchers.Main) { statusText.text = "فك الضغط... انتظر" }

                // فك الضغط
                val zipInput = ZipInputStream(FileInputStream(zipFile))
                var entry = zipInput.nextEntry
                while (entry != null) {
                    val name = entry.name
                    // نتخطى المجلد الرئيسي الأول
                    val cleanName = name.substringAfter("/", "")
                    if (cleanName.isNotEmpty()) {
                        val outFile = File(modelDir, cleanName)
                        if (entry.isDirectory) {
                            outFile.mkdirs()
                        } else {
                            outFile.parentFile?.mkdirs()
                            val fos = FileOutputStream(outFile)
                            fos.write(zipInput.readBytes())
                            fos.close()
                        }
                    }
                    zipInput.closeEntry()
                    entry = zipInput.nextEntry
                }
                zipInput.close()
                zipFile.delete()

                withContext(Dispatchers.Main) {
                    statusText.text = "تم التحميل - الآن بلا نت للأبد"
                    btnDownload.isEnabled = true
                    Toast.makeText(this@MainActivity, "تم تحميل المودل", Toast.LENGTH_LONG).show()
                }
            } catch (e: Exception) {
                withContext(Dispatchers.Main) {
                    statusText.text = "فشل التحميل: ${e.message} - اضغط تحميل مرة ثانية"
                    btnDownload.isEnabled = true
                }
            }
        }
    }

    private fun startInventory() {
        val modelDir = File(filesDir, "model")
        if (!File(modelDir, "am/final.mdl").exists()) {
            Toast.makeText(this, "حمل المودل أولاً", Toast.LENGTH_LONG).show()
            statusText.text = "حمل المودل أولاً من النت"
            return
        }

        try {
            if (model == null) {
                model = Model(modelDir.absolutePath)
            }
            currentIndex = 0
            results.clear()
            resultText.text = ""
            speakNextItem()
        } catch (e: Exception) {
            Toast.makeText(this, "المودل ناقص، حمله من جديد", Toast.LENGTH_LONG).show()
            statusText.text = "المودل ناقص، احذفه وحمله من جديد"
        }
    }

    private fun speakNextItem() {
        if (currentIndex >= items.size) {
            speak("تم حفظ المتوفر كاملا")
            statusText.text = "تم: $results"
            return
        }
        val item = items[currentIndex]
        statusText.text = "الصنف: $item"
        speak(item)
        // بعد ما ينطق، نبدأ السماع بعد ثانية
        scope.launch {
            delay(1800)
            startListening()
        }
    }

    private fun speak(text: String) {
        tts?.speak(text, TextToSpeech.QUEUE_FLUSH, null, "id1")
    }

    private fun startListening() {
        try {
            if (isListening) return
            recognizer = Recognizer(model, 16000.0f)
            speechService = SpeechService(recognizer, 16000.0f)
            speechService?.startListening(this)
            isListening = true
            waitingForNumber = true
            statusText.text = "تكلم الآن... الصنف: ${items[currentIndex]}"
        } catch (e: Exception) {
            Toast.makeText(this, "خطأ في السماع: ${e.message}", Toast.LENGTH_SHORT).show()
        }
    }

    override fun onResult(hypothesis: String?) {
        // يتم استدعاؤه لما يسكت المستخدم
        val text = hypothesis ?: ""
        // نستخرج النص من JSON ببساطة
        val numberText = text.substringAfter("\"text\" : \"").substringBefore("\"")
        if (numberText.isNotEmpty() && waitingForNumber) {
            waitingForNumber = false
            stopListening()
            val item = items[currentIndex]
            results[item] = numberText
            resultText.text = resultText.text.toString() + "\n$item : $numberText"
            speak("$numberText تم")
            scope.launch {
                delay(1800)
                currentIndex++
                speakNextItem()
            }
        }
    }

    override fun onPartialResult(hypothesis: String?) {}
    override fun onFinalResult(hypothesis: String?) { onResult(hypothesis) }
    override fun onError(e: Exception?) {
        statusText.text = "خطأ: ${e?.message}"
        isListening = false
    }
    override fun onTimeout() { stopListening() }

    private fun stopListening() {
        try {
            speechService?.stop()
            speechService?.shutdown()
        } catch (e: Exception) {}
        isListening = false
    }

    override fun onDestroy() {
        super.onDestroy()
        try { stopListening() } catch (e: Exception) {}
        try { tts?.shutdown() } catch (e: Exception) {}
        try { model?.close() } catch (e: Exception) {}
        scope.cancel()
    }
}
