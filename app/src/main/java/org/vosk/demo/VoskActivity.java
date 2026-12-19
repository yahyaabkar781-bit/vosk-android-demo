package org.vosk.demo;

import android.Manifest;
import android.content.pm.PackageManager;
import android.os.Bundle;
import android.widget.TextView;
import android.widget.Toast;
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

public class VoskActivity extends AppCompatActivity implements RecognitionListener {

    static {
        LibVosk.setLogLevel(LogLevel.INFO);
    }

    private Model model;
    private SpeechService speechService;
    private TextView resultView;

    @Override
    public void onCreate(Bundle state) {
        super.onCreate(state);
        setContentView(R.layout.main);
        resultView = findViewById(R.id.result_text);

        checkPermission();

        StorageService.unpack(this, "model-en-us", "model",
            (model) -> {
                this.model = model;
                startRecognition();
            },
            (exception) -> {
                resultView.setText("Failed to unpack model: " + exception.getMessage());
            });
    }

    private void checkPermission() {
        if (ContextCompat.checkSelfPermission(this, Manifest.permission.RECORD_AUDIO) != PackageManager.PERMISSION_GRANTED) {
            ActivityCompat.requestPermissions(this, new String[]{Manifest.permission.RECORD_AUDIO}, 1);
        }
    }

    private void startRecognition() {
        try {
            Recognizer rec = new Recognizer(model, 16000.0f);
            speechService = new SpeechService(rec, 16000.0f);
            speechService.startListening(this);
            resultView.setText("تكلم الآن...");
        } catch (IOException e) {
            Toast.makeText(this, e.getMessage(), Toast.LENGTH_LONG).show();
        }
    }

    @Override
    public void onResult(String hypothesis) {
        resultView.setText(hypothesis);
    }

    @Override
    public void onPartialResult(String hypothesis) {
        resultView.setText(hypothesis);
    }

    @Override
    public void onFinalResult(String hypothesis) {
        resultView.setText(hypothesis);
    }

    @Override
    public void onError(Exception e) {
        resultView.setText(e.getMessage());
    }

    @Override
    public void onTimeout() {
        startRecognition();
    }

    @Override
    public void onDestroy() {
        super.onDestroy();
        if (speechService != null) {
            speechService.stop();
            speechService.shutdown();
        }
    }
}
