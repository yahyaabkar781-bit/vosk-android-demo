package com.example.voskdemo;

import android.Manifest;
import android.content.pm.PackageManager;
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
       
