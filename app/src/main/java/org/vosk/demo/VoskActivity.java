package org.vosk.demo;

import android.Manifest;
import android.content.pm.PackageManager;
import android.os.AsyncTask;
import android.os.Bundle;
import android.speech.tts.TextToSpeech;
import android.widget.Button;
import android.widget.TextView;
import android.widget.Toast;
import androidx.appcompat.app.AppCompatActivity;
import androidx.core.app.ActivityCompat;
import androidx.core.content.ContextCompat;
import org.vosk.Model;
import org.vosk.Recognizer;
import org.vosk.android.RecognitionListener;
import org.vosk.android.SpeechService;
import org.json.JSONObject;
import java.io.*;
import java.net.URL;
import java.util.*;
import java.util.zip.ZipEntry;
import java.util.zip.ZipInputStream;

public class VoskActivity extends AppCompatActivity implements RecognitionListener {
    TextView itemText, resultText;
    Button startBtn, downloadBtn, restoreBtn;
    TextToSpeech tts;
    Model model;
    SpeechService speechService;
    boolean listening = false;
    List<String> items = Arrays.asList("بقلاوة","كنافة","شاي","قهوة","تمر","عسل","ماء","خبز");
    int index = 0;
    String current = "بقلاوة";

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.main);
        itemText = findViewById(R.id.item_text);
        resultText = findViewById(R.id.result_text);
        startBtn = findViewById(R.id.start_btn);
        downloadBtn = findViewById(R.id.download_btn);
        restoreBtn = findViewById(R.id.restore_btn);

        if (ContextCompat.checkSelfPermission(this, Manifest.permission.RECORD_AUDIO) != PackageManager.PERMISSION_GRANTED) {
            ActivityCompat.requestPermissions(this, new String[]{Manifest.permission.RECORD_AUDIO}, 1);
        }

        tts = new TextToSpeech(this, s -> {
            if (s == TextToSpeech.SUCCESS) tts.setLanguage(new Locale("ar"));
        });

        showItem();

        startBtn.setOnClickListener(v -> {
            if (!listening) {
                File f = new File(getExternalFilesDir(null), "model-ar");
                if (!f.exists()) {
                    Toast.makeText(this, "حمل الموديل أولاً", Toast.LENGTH_LONG).show();
                    return;
                }
                new InitTask().execute(f.getAbsolutePath());
            } else {
                stopListening();
            }
        });

        downloadBtn.setOnClickListener(v -> {
            resultText.setText("جاري التحميل... 0%");
            new DownloadTask().execute("https://alphacephei.com/vosk/models/vosk-model-ar-mgb2-0.4.zip");
        });

        restoreBtn.setOnClickListener(v -> {
            File f = new File(getExternalFilesDir(null), "model-ar");
            if (f.exists()) {
                resultText.setText("تم العثور على الموديل");
                Toast.makeText(this, "تمت الاستعادة", Toast.LENGTH_SHORT).show();
            } else {
                resultText.setText("لا يوجد موديل، حمل من النت");
            }
        });
    }

    void showItem() {
        current = items.get(index);
        itemText.setText(current);
        resultText.setText("اضغط ابدأ وقل: " + current);
    }

    void speak(String t) {
        if (tts != null) tts.speak(t, TextToSpeech.QUEUE_FLUSH, null, "1");
    }

    void stopListening() {
        if (speechService != null) { speechService.stop(); speechService = null; }
        listening = false;
        startBtn.setText("ابدأ التسجيل الصوتي");
    }

    class InitTask extends AsyncTask<String, Void, Model> {
        protected Model doInBackground(String... p) {
            try { return new Model(p[0]); } catch (Exception e) { return null; }
        }
        protected void onPostExecute(Model m) {
            if (m == null) { resultText.setText("فشل فتح الموديل"); return; }
            model = m;
            try {
                Recognizer rec = new Recognizer(model, 16000.0f);
                speechService = new SpeechService(rec, 16000.0f);
                speechService.startListening(VoskActivity.this);
                listening = true;
                startBtn.setText("إيقاف");
                resultText.setText("اسمعك... قل: " + current);
            } catch (Exception e) { resultText.setText("خطأ: " + e.getMessage()); }
        }
    }

    class DownloadTask extends AsyncTask<String, Integer, Boolean> {
        protected Boolean doInBackground(String... urls) {
            try {
                File outDir = new File(getExternalFilesDir(null), "model-ar");
                File zipFile = new File(getExternalFilesDir(null), "model.zip");
                java.net.URLConnection conn = new URL(urls[0]).openConnection();
                int total = conn.getContentLength();
                InputStream in = conn.getInputStream();
                FileOutputStream out = new FileOutputStream(zipFile);
                byte[] buf = new byte[4096]; int len; long downloaded = 0;
                while ((len = in.read(buf)) > 0) {
                    out.write(buf, 0, len);
                    downloaded += len;
                    if (total > 0) publishProgress((int)(downloaded * 100 / total));
                }
                out.close(); in.close();
                publishProgress(100);
                ZipInputStream zin = new ZipInputStream(new FileInputStream(zipFile));
                ZipEntry e;
                while ((e = zin.getNextEntry()) != null) {
                    String name = e.getName();
                    if (name.contains("/")) name = name.substring(name.indexOf("/") + 1);
                    if (name.isEmpty()) continue;
                    File f = new File(outDir, name);
                    if (e.isDirectory()) { f.mkdirs(); continue; }
                    f.getParentFile().mkdirs();
                    FileOutputStream fo = new FileOutputStream(f);
                    while ((len = zin.read(buf)) > 0) fo.write(buf, 0, len);
                    fo.close();
                }
                zin.close();
                zipFile.delete();
                return true;
            } catch (Exception ex) { ex.printStackTrace(); return false; }
        }
        protected void onProgressUpdate(Integer... v) {
            resultText.setText("جاري التحميل... " + v[0] + "%");
        }
        protected void onPostExecute(Boolean ok) {
            resultText.setText(ok ? "تم التحميل! اضغط ابدأ الآن" : "فشل التحميل، حاول مرة ثانية");
            if (ok) speak("تم التحميل");
        }
    }

    @Override public void onResult(String hyp) {
        try {
            String text = new JSONObject(hyp).getString("text");
            if (text.isEmpty()) return;
            resultText.setText("سمعتك: " + text);
            if (text.contains(current)) {
                speak("صح، أحسنت");
                index = (index + 1) % items.size();
                showItem();
            } else {
                speak("حاول مرة ثانية");
            }
        } catch (Exception e) {}
    }
    @Override public void onPartialResult(String hyp) {}
    @Override public void onFinalResult(String hyp) { onResult(hyp); }
    @Override public void onError(Exception e) { resultText.setText("خطأ: " + e.getMessage()); }
    @Override public void onTimeout() { stopListening(); }

    @Override protected void onDestroy() {
        super.onDestroy();
        if (speechService != null) speechService.cancel();
        if (tts != null) { tts.stop(); tts.shutdown(); }
    }
}
