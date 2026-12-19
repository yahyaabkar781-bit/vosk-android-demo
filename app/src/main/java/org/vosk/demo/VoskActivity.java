package org.vosk.demo;

import android.Manifest;
import android.content.pm.PackageManager;
import android.os.Bundle;
import android.speech.tts.TextToSpeech;
import android.speech.tts.UtteranceProgressListener;
import android.widget.Button;
import android.widget.TextView;
import androidx.appcompat.app.AppCompatActivity;
import androidx.core.app.ActivityCompat;
import androidx.core.content.ContextCompat;
import org.vosk.LibVosk;
import org.vosk.LogLevel;
import org.vosk.Model;
import org.vosk.Recognizer;
import org.vosk.android.RecognitionListener;
import org.vosk.android.SpeechService;
import org.vosk.android.StorageService;
import java.io.IOException;
import java.util.Locale;

public class VoskActivity extends AppCompatActivity implements RecognitionListener {
    TextToSpeech tts;
    Model model;
    SpeechService speechService;
    TextView textItem, textQty;
    Button btnStart;
    String[] items = {"بقلاوة", "بسبوسه"};
    String[] quantities = {"", ""};
    int index = 0;
    boolean isListening = false;
    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_main);
        textItem = findViewById(R.id.textItem);
        textQty = findViewById(R.id.textQty);
        btnStart = findViewById(R.id.btnStart);
        LibVosk.setLogLevel(LogLevel.INFO);
        tts = new TextToSpeech(this, status -> {
            if (status == TextToSpeech.SUCCESS) {
                tts.setLanguage(new Locale("ar", "SA"));
                tts.setSpeechRate(0.9f);
            }
        });
        if (ContextCompat.checkSelfPermission(this, Manifest.permission.RECORD_AUDIO) != PackageManager.PERMISSION_GRANTED) {
            ActivityCompat.requestPermissions(this, new String[]{Manifest.permission.RECORD_AUDIO}, 1);
        } else { initModel(); }
        btnStart.setOnClickListener(v -> { index = 0; speakAndListen(); });
    }
    void initModel() {
        StorageService.unpack(this, "model-ar", "model",
            (m) -> { model = m; textItem.setText("جاهز - اضغط ابدأ"); },
            (e) -> textItem.setText("خطأ في الموديل: " + e.getMessage()));
    }
    void speakAndListen() {
        if (index >= items.length) {
            tts.speak("تم الجرد", TextToSpeech.QUEUE_FLUSH, null, "end");
            textItem.setText("تم - بقلاوة: " + quantities[0] + " | بسبوسه: " + quantities[1]);
            return;
        }
        textItem.setText(items[index]);
        textQty.setText("اسمع...");
        String text = items[index] + " كم العدد ؟";
        tts.speak(text, TextToSpeech.QUEUE_FLUSH, null, "speak" + index);
        tts.setOnUtteranceProgressListener(new UtteranceProgressListener() {
            @Override public void onStart(String id) {}
            @Override public void onError(String id) {}
            @Override public void onDone(String id) { runOnUiThread(() -> startListening()); }
        });
    }
    void startListening() {
        try {
            if (speechService != null) { speechService.stop(); speechService = null; }
            Recognizer rec = new Recognizer(model, 16000.0f);
            speechService = new SpeechService(rec, 16000.0f);
            speechService.startListening(this);
            isListening = true;
        } catch (IOException e) { textItem.setText("خطأ: " + e.getMessage()); }
    }
    @Override
    public void onResult(String hypothesis) {
        if (!isListening) return;
        isListening = false;
        if (speechService != null) { speechService.stop(); speechService = null; }
        String num = extractNumber(hypothesis);
        if (num.equals("")) {
            tts.speak("ما سمعت، عيد العدد", TextToSpeech.QUEUE_FLUSH, null, "retry");
            tts.setOnUtteranceProgressListener(new UtteranceProgressListener() {
                @Override public void onStart(String id) {}    @Override protected void onDestroy() { super.onDestroy(); if (tts != null) tts.shutdown(); if (speechService != null) speechService.stop(); }
    @Override public void onRequestPermissionsResult(int c, String[] p, int[] r) { super.onRequestPermissionsResult(c,p,r); if(r.length>0 && r[0]==PackageManager.PERMISSION_GRANTED) initModel(); }
}
