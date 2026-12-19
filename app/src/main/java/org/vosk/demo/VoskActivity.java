package org.vosk.demo;

import android.Manifest;
import android.content.pm.PackageManager;
import android.os.Bundle;
import android.speech.tts.TextToSpeech;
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
    private Button startBtn;

    private String[] items = {"بقلاوة", "بسبوسه", "رايغلو ابيض", "كرواسون", "غريبات"};
    private int currentIndex = 0;
    private HashMap<String,Integer> results = new HashMap<>();
    private String grammar = "[\"صفر\", \"واحد\", \"اثنين\", \"ثلاثة\", \"اربعة\", \"خمسة\", \"ستة\", \"سبعة\", \"ثمانية\", \"تسعة\", \"عشرة\", \"عشرين\", \"ثلاثين\", \"اربعين\", \"خمسين\", \"ستين\", \"سبعين\", \"ثمانين\", \"تسعين\", \"مئة\"]";

    @Override protected void onCreate(Bundle b) {
        super
