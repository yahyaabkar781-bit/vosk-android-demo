package com.example.voskdemo;

import android.Manifest;
import android.os.Bundle;
import android.speech.tts.TextToSpeech;
import android.widget.Button;
import android.widget.TextView;
import android.widget.Toast;
import androidx.appcompat.app.AppCompatActivity;
import androidx.core.app.ActivityCompat;
import org.vosk.Model;
import org.vosk.Recognizer;
import org.vosk.android.RecognitionListener;
import org.vosk.android.SpeechService;
import java.io.*;
import java.net.HttpURLConnection;
import java.net.URL;
import java.util.Locale;
import java.util.zip.ZipEntry;
import java.util.zip.ZipInputStream;

public class VoskActivity extends AppCompatActivity implements RecognitionListener {
    Button btnStart, btnDownload, btnRestore;
    TextView txtStatus, txtResult;
    TextToSpeech tts;
    Model model;
    SpeechService speechService;
    boolean modelLoaded = false;
    String[] items = {"بقلاوة", "بسبوسه", "كنافة", "شكولاتة", "كيك"};
    int currentIndex = 0;
    StringBuilder savedData = new StringBuilder();
    String MODEL_URL = "https://alphacephei.com/vosk/models/vosk-model-ar-mgb2-0.4.zip";

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_main);
        btnStart = findViewById(R.id.btnStart);
        btnDownload = findViewById(R.id.btnDownload);
        btnRestore = findViewById(R.id.btnRestore);
        txtStatus = findViewById(R.id.txtStatus);
        txtResult = findViewById(R.id.txtResult);
        txtStatus.setText("جاهز - حمل المودل أولا");
        tts = new TextToSpeech(this, status -> {
            if (status == TextToSpeech.SUCCESS) {
                tts.setLanguage(new Locale("ar"));
                tts.setSpeechRate(0.9f);
            }
        });
        ActivityCompat.requestPermissions(this, new String[]{Manifest.permission.RECORD_AUDIO}, 1);
        btnDownload.setOnClickListener(v -> downloadModel());
        btnRestore.setOnClickListener(v -> restoreModel());
        btnStart.setOnClickListener(v -> {
            if (!modelLoaded) {
                speak("حمل المودل أولا");
                Toast.makeText(this, "حمل المودل أولا", Toast.LENGTH_SHORT).show();
                return;
            }
            currentIndex = 0;
            savedData.setLength(0);
            askNextItem();
        });
    }

    void speak(String text) {
        if (tts != null) tts.speak(text, TextToSpeech.QUEUE_FLUSH, null, "id1");
    }

    void askNextItem() {
        if (currentIndex >= items.length) {
            speak("تم حفظ المتوفر كاملا");
            txtStatus.setText("تم: " + savedData.toString());
            return;
        }
        String item = items[currentIndex];
        txtStatus.setText("الصنف: " + item + " - تكلم بالرقم");
        speak(item);
        txtStatus.postDelayed(() -> startListening(), 1500);
    }

    void startListening() {
        try {
            if (speechService != null) {
                speechService.stop();
                speechService = null;
            }
            Recognizer rec = new Recognizer(model, 16000.0f);
            speechService = new SpeechService(rec, 16000.0f);
            speechService.startListening(this);
        } catch (Exception e) {
            txtStatus.setText("خطأ في السماع: " + e.getMessage());
        }
    }

    @Override
    public void onResult(String hypothesis) {
        try {
            String text = hypothesis;
            if (text.contains("\"text\"")) {
                text = text.split("\"text\"")[1].split("\"")[1];
            }
            if (text == null || text.trim().isEmpty()) {
                speak("ما سمعت، عيد");
                startListening();
                return;
            }
            int num = arabicToNumber(text.trim());
            if (num < 0) {
                speak("ما فهمت، عيد الرقم");
                startListening();
                return;
            }
            savedData.append(items[currentIndex]).append(" = ").append(num).append("\n");
            txtResult.setText(savedData.toString());
            speak(num + " تم");
            currentIndex++;
            txtStatus.postDelayed(() -> askNextItem(), 1500);
        } catch (Exception e) {
            startListening();
        }
    }

    int arabicToNumber(String t) {
        t = t.replace("واحد", "1").replace("اثنين", "2").replace("اثنان", "2").replace("ثلاثة", "3").replace("ثلاثين", "30").replace("ثلاث", "3").replace("اربعة", "4").replace("أربعة", "4").replace("خمسة", "5").replace("ستة", "6").replace("سبعة", "7").replace("ثمانية", "8").replace("تسعة", "9").replace("عشرة", "10").replace("عشرين", "20").replace("اربعين", "40").replace("أربعين", "40").replace("خمسين", "50").replace("صفر", "0");
        try {
            String digits = t.replaceAll("[^0-9]", "");
            if (!digits.isEmpty()) return Integer.parseInt(digits);
        } catch (Exception ignored) {}
        return -1;
    }

    @Override public void onPartialResult(String h) {}
    @Override public void onError(Exception e) { txtStatus.setText("خطأ: " + e.getMessage()); }
    @Override public void onTimeout() { startListening(); }
    @Override public void onFinalResult(String h) { onResult(h); }

    void restoreModel() {
        try {
            File modelDir = new File(getExternalFilesDir(null), "model");
            if (new File(modelDir, "am/final.mdl").exists()) {
                model = new Model(modelDir.getAbsolutePath());
                modelLoaded = true;
                txtStatus.setText("تم استعادة المودل - جاهز");
                speak("تم استعادة المودل");
            } else {
                txtStatus.setText("ما لقيت مودل محفوظ، حمل من النت");
            }
        } catch (Exception e) {
            txtStatus.setText("المودل ناقص، حمل من جديد");
        }
    }

    void downloadModel() {
        txtStatus.setText("جاري التحميل... لا تقفل التطبيق");
        new Thread(() -> {
            try {
                File outDir = getExternalFilesDir(null);
                File zipFile = new File(outDir, "model.zip");
                File modelDir = new File(outDir, "model");
                if (modelDir.exists()) deleteRecursively(modelDir);
                URL url = new URL(MODEL_URL);
                HttpURLConnection conn = (HttpURLConnection) url.openConnection();
                conn.connect();
                int total = conn.getContentLength();
                InputStream input = conn.getInputStream();
                FileOutputStream output = new FileOutputStream(zipFile);
                byte[] buffer = new byte[4096];
                int read;
                long downloaded = 0;
                while ((read = input.read(buffer)) != -1) {
                    output.write(buffer, 0, read);
                    downloaded += read;
                    int percent = total > 0 ? (int)(downloaded * 100 / total) : 0;
                    runOnUiThread(() -> txtStatus.setText("تحميل المودل: " + percent + "%"));
                }
                output.close();
                input.close();
                runOnUiThread(() -> txtStatus.setText("فك الضغط..."));
                unzip(zipFile, outDir);
                File extracted = new File(outDir, "vosk-model-ar-mgb2-0.4");
                if (extracted.exists()) extracted.renameTo(modelDir);
                zipFile.delete();
                runOnUiThread(() -> {
                    try {
                        model = new Model(modelDir.getAbsolutePath());
                        modelLoaded = true;
                        txtStatus.setText("تم التحميل - الآن بلا نت للأبد");
                        speak("تم التحميل");
                    } catch (Exception e) {
                        txtStatus.setText("فشل تحميل المودل، حاول مرة ثانية");
                    }
                });
            } catch (Exception e) {
                runOnUiThread(() -> txtStatus.setText("فشل التحميل: " + e.getMessage()));
            }
        }).start();
    }

    void unzip(File zipFile, File targetDir) throws Exception {
        ZipInputStream zis = new ZipInputStream(new FileInputStream(zipFile));
        ZipEntry entry;
        byte[] buffer = new byte[4096];
        while ((entry = zis.getNextEntry()) != null) {
            File f = new File(targetDir, entry.getName());
            if (entry.isDirectory()) f.mkdirs();
            else {
                f.getParentFile().mkdirs();
                FileOutputStream fos = new FileOutputStream(f);
                int len;
                while ((len = zis.read(buffer)) > 0) fos.write(buffer, 0, len);
                fos.close();
            }
            zis.closeEntry();
        }
        zis.close();
    }

    void deleteRecursively(File f) {
        if (f.isDirectory()) {
            File[] files = f.listFiles();
            if (files != null) for (File c : files) deleteRecursively(c);
        }
        f.delete();
    }

    @Override
    protected void onDestroy() {
        if (speechService != null) speechService.stop();
        if (tts != null) tts.shutdown();
        super.onDestroy();
    }
}
