package org.vosk.demo;

import android.Manifest;
import android.content.Intent;
import android.content.pm.PackageManager;
import android.net.Uri;
import android.os.Bundle;
import android.os.Environment;
import android.speech.tts.TextToSpeech;
import android.widget.Button;
import android.widget.TextView;
import androidx.annotation.Nullable;
import androidx.appcompat.app.AppCompatActivity;
import androidx.core.app.ActivityCompat;
import androidx.core.content.ContextCompat;
import org.vosk.LibVosk;
import org.vosk.LogLevel;
import org.vosk.Model;
import org.vosk.Recognizer;
import org.vosk.android.RecognitionListener;
import org.vosk.android.SpeechService;
import java.io.*;
import java.net.HttpURLConnection;
import java.net.URL;
import java.util.HashMap;
import java.util.Locale;
import java.util.zip.ZipEntry;
import java.util.zip.ZipInputStream;

public class VoskActivity extends AppCompatActivity implements RecognitionListener {
    static { LibVosk.setLogLevel(LogLevel.INFO); }
    private static final String MODEL_URL = "https://alphacephei.com/vosk/models/vosk-model-ar-mgb2-0.4.zip";
    private Model model;
    private SpeechService speechService;
    private TextToSpeech tts;
    private TextView itemView, resultView;
    private Button startBtn, downloadBtn, restoreBtn;
    private String[] items = {"بقلاوة", "بسبوسه", "رايغلو ابيض", "كرواسون", "غريبات"};
    private int currentIndex = 0;
    private HashMap<String,Integer> results = new HashMap<>();
    private String grammar = "[\"صفر\", \"واحد\", \"اثنين\", \"ثلاثة\", \"اربعة\", \"خمسة\", \"ستة\", \"سبعة\", \"ثمانية\", \"تسعة\", \"عشرة\", \"عشرين\", \"ثلاثين\", \"اربعين\", \"خمسين\", \"ستين\", \"سبعين\", \"ثمانين\", \"تسعين\", \"مئة\"]";
    private File getModelDir() {
        return new File(Environment.getExternalStoragePublicDirectory(Environment.DIRECTORY_DOWNLOADS), "model-ar");
    }
    @Override protected void onCreate(Bundle b) {
        super.onCreate(b);
        setContentView(R.layout.main);
        itemView = findViewById(R.id.item_text);
        resultView = findViewById(R.id.result_text);
        startBtn = findViewById(R.id.start_btn);
        downloadBtn = findViewById(R.id.download_btn);
        restoreBtn = findViewById(R.id.restore_btn);
        startBtn.setEnabled(false);
        if (ContextCompat.checkSelfPermission(this, Manifest.permission.RECORD_AUDIO) != PackageManager.PERMISSION_GRANTED) {
            ActivityCompat.requestPermissions(this, new String[]{Manifest.permission.RECORD_AUDIO}, 1);
        }
        tts = new TextToSpeech(this, s -> { if (s == TextToSpeech.SUCCESS) tts.setLanguage(new Locale("ar")); });
        File modelDir = getModelDir();
        if (modelDir.exists() && new File(modelDir, "am").exists()) {
            resultView.setText("المودل جاهز - بلا نت");
            try { model = new Model(modelDir.getAbsolutePath()); } catch (Exception e) { resultView.setText("خطأ مودل: " + e.getMessage()); }
            startBtn.setEnabled(true);
            downloadBtn.setEnabled(false);
            restoreBtn.setEnabled(false);
        } else {
            resultView.setText("المودل مو موجود - اختر تحميل او استعادة");
        }
        startBtn.setOnClickListener(v -> { currentIndex = 0; results.clear(); askCurrent(); });
        downloadBtn.setOnClickListener(v -> {
            resultView.setText("جاري تحميل المودل من النت... خليك على الواي فاي");
            new Thread(this::downloadAndUnzip).start();
        });
        restoreBtn.setOnClickListener(v -> {
            Intent intent = new Intent(Intent.ACTION_OPEN_DOCUMENT);
            intent.setType("application/zip");
            intent.addCategory(Intent.CATEGORY_OPENABLE);
            startActivityForResult(intent, 1001);
        });
    }
    @Override protected void onActivityResult(int requestCode, int resultCode, @Nullable Intent data) {
        super.onActivityResult(requestCode, resultCode, data);
        if (requestCode == 1001 && resultCode == RESULT_OK && data != null && data.getData() != null) {
            Uri uri = data.getData();
            resultView.setText("جاري فك الضغط من الملفات...");
            new Thread(() -> {
                try {
                    InputStream in = getContentResolver().openInputStream(uri);
                    unzipStream(in);
                    runOnUiThread(() -> {
                        resultView.setText("تمت الاستعادة - الان بلا نت للابد");
                        try { model = new Model(getModelDir().getAbsolutePath()); } catch (Exception e) { resultView.setText("خطأ مودل: " + e.getMessage()); }
                        startBtn.setEnabled(true);
                    });
                } catch (Exception e) {
                    runOnUiThread(() -> resultView.setText("خطأ في الاستعادة: " + e.getMessage()));
                }
            }).start();
        }
    }
    private void unzipStream(InputStream in) throws Exception {
        File modelDir = getModelDir();
        ZipInputStream zis = new ZipInputStream(in);
        ZipEntry entry; byte[] buf = new byte[8192]; int len;
        while ((entry = zis.getNextEntry()) != null) {
            String name = entry.getName().replaceFirst("vosk-model-ar-mgb2-0.4/", "");
            if (name.isEmpty()) continue;
            File f = new File(modelDir, name);
            if (entry.isDirectory()) { f.mkdirs(); continue; }
            f.getParentFile().mkdirs();
            FileOutputStream fos = new FileOutputStream(f);
            while ((len = zis.read(buf)) > 0) fos.write(buf, 0, len);
            fos.close();
        }
        zis.close();
    }
    private void downloadAndUnzip() {
        try {
            File zipFile = new File(Environment.getExternalStoragePublicDirectory(Environment.DIRECTORY_DOWNLOADS), "model.zip");
            HttpURLConnection conn = (HttpURLConnection) new URL(MODEL_URL).openConnection();
            conn.connect();
            int total = conn.getContentLength();
            InputStream in = conn.getInputStream();
            FileOutputStream out = new FileOutputStream(zipFile);
            byte[] buf = new byte[8192]; int len; long downloaded = 0;
            while ((len = in.read(buf)) > 0) {
                out.write(buf, 0, len); downloaded += len;
                int p = total > 0 ? (int)(downloaded * 100 / total) : 0;
                runOnUiThread(() -> resultView.setText("تحميل المودل... " + p + "%"));
            }
            out.close(); in.close();
            runOnUiThread(() -> resultView.setText("جاري فك الضغط..."));
            unzipStream(new FileInputStream(zipFile));
            // نحتفظ بنسخة من الـ zip عشان الاستعادة بعدين، ما نحذفه
            runOnUiThread(() -> {
                resultView.setText("تم التحميل - الان بلا نت للابد");
                try { model = new Model(getModelDir().getAbsolutePath()); } catch (Exception e) { resultView.setText("خطأ مودل: " + e.getMessage()); }
                startBtn.setEnabled(true);
            });
        } catch (Exception e) {
            runOnUiThread(() -> resultView.setText("خطأ في التحميل: " + e.getMessage()));
        }
    }
    private void askCurrent() {
        itemView.setText(items[currentIndex]);
        speak(items[currentIndex]);
        new android.os.Handler().postDelayed(this::startListening, 1200);
    }
    private void startListening() {
        try {
            if (speechService != null) { speechService.stop(); speechService.shutdown(); }
            Recognizer rec = new Recognizer(model, 16000.0f, grammar);
            speechService = new SpeechService(rec, 16000.0f);
            speechService.startListening(this);
        } catch (IOException e) { resultView.setText(e.getMessage()); }
    }
    private void speak(String t) { tts.speak(t, TextToSpeech.QUEUE_FLUSH, null, null); }
    @Override public void onResult(String hyp) {
        String text = hyp.replaceAll(".*\"text\"\\s*:\\s*\"", "").replaceAll("\".*", "").trim();
        if (text.isEmpty()) return;
        int num = wordsToNum(text);
        if (num >= 0) {
            results.put(items[currentIndex], num);
            resultView.setText(items[currentIndex] + " = " + num);
            if (speechService != null) speechService.stop();
            speak(num + " تم");
            new android.os.Handler().postDelayed(() -> {
                currentIndex++;
                if (currentIndex < items.length) askCurrent();
                else { speak("تم حفظ المتوفر كاملا"); resultView.setText("تم! " + results.toString()); }
            }, 1300);
        } else { speak("ما فهمت، عيد الرقم"); startListening(); }
    }
    @Override public void onPartialResult(String h) {}
    @Override public void onFinalResult(String h) { onResult(h); }
    @Override public void onError(Exception e) { resultView.setText(e.getMessage()); }
    @Override public void onTimeout() { startListening(); }
    private int wordsToNum(String t) {
        HashMap<String,Integer> m = new HashMap<>();
        m.put("صفر",0); m.put("واحد",1); m.put("اثنين",2); m.put("ثلاثة",3); m.put("اربعة",4);
        m.put("خمسة",5); m.put("ستة",6); m.put("سبعة",7); m.put("ثمانية",8); m.put("تسعة",9);
        m.put("عشرة",10); m.put("عشرين",20); m.put("ثلاثين",30); m.put("اربعين",40);
        m.put("خمسين",50); m.put("ستين",60); m.put("سبعين",70); m.put("ثمانين",80);
        m.put("تسعين",90); m.put("مئة",100);
        if (m.containsKey(t)) return m.get(t);
        if (t.contains("و")) { int tot=0; for(String p: t.split("و")){ p=p.trim(); if(m.containsKey(p)) tot+=m.get(p); } if(tot>0) return tot; }
        try { return Integer.parseInt(t.replaceAll("[^0-9]","")); } catch(Exception e){ return -1; }
    }
    @Override protected void onDestroy() {
        super.onDestroy();
        if (speechService!=null){ speechService.stop(); speechService.shutdown(); }
        if (tts!=null) tts.shutdown();
    }
}
