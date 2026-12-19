package org.vosk.demo;
import android.Manifest;
import android.content.pm.PackageManager;
import android.os.Bundle;
import android.speech.tts.TextToSpeech;
import android.widget.TextView;
import android.widget.ToggleButton;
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
private Model model;
private SpeechService speechService;
private TextView resultView;
private TextToSpeech tts;
private static final int PERMISSIONS_REQUEST_RECORD_AUDIO = 1;
@Override public void onCreate(Bundle s) {
super.onCreate(s);
setContentView(R.layout.main);
resultView = findViewById(R.id.result_text);
tts = new TextToSpeech(this, st -> { if (st == TextToSpeech.SUCCESS) tts.setLanguage(new Locale("ar")); });
((ToggleButton) findViewById(R.id.pause)).setOnCheckedChangeListener((v, c) -> { if (speechService != null) { if (c) speechService.setPause(true); else speechService.setPause(false); } });
LibVosk.setLogLevel(LogLevel.INFO);
if (ContextCompat.checkSelfPermission(this, Manifest.permission.RECORD_AUDIO) != PackageManager.PERMISSION_GRANTED) {
ActivityCompat.requestPermissions(this, new String[]{Manifest.permission.RECORD_AUDIO}, PERMISSIONS_REQUEST_RECORD_AUDIO);
} else { initModel(); }
}
private void initModel() {
StorageService.unpack(this, "model-en-us", "model", (m) -> {
this.model = m;
findViewById(R.id.recognize_mic).setOnClickListener(v -> recognizeMicrophone());
}, (e) -> resultView.setText("Failed to unpack the model: " + e.getMessage()));
}
private void recognizeMicrophone() {
if (speechService != null) { speechService.stop(); speechService = null; }
else {
try {
Recognizer rec = new Recognizer(model, 16000.0f);
speechService = new SpeechService(rec, 16000.0f);
speechService.startListening(this);
} catch (IOException e) { resultView.setText(e.getMessage()); }
}
}
@Override public void onResult(String h) {
String t = "";
try { t = new org.json.JSONObject(h).optString("text"); } catch (Exception e) {}
if (!t.isEmpty()) { resultView.setText(t); if (tts != null) tts.speak(t, TextToSpeech.QUEUE_FLUSH, null, "id1"); }
}
@Override public void onPartialResult(String h) { try { String t = new org.json.JSONObject(h).optString("partial"); if (!t.isEmpty()) resultView.setText(t); } catch (Exception e) {} }
@Override public void onFinalResult(String h) { onResult(h); }
@Override public void onError(Exception e) { resultView.setText(e.getMessage()); }
@Override public void onTimeout() { if (speechService != null) speechService.setPause(true); }
@Override protected void onDestroy() { super.onDestroy(); if (tts != null) tts.shutdown(); if (speechService != null) speechService.stop(); }
@Override public void onRequestPermissionsResult(int c, String[] p, int[] r) { super.onRequestPermissionsResult(c, p, r); if (r.length > 0 && r[0] == PackageManager.PERMISSION_GRANTED) initModel(); }
}
