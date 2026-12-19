package org.vosk.demo;

import android.os.Bundle;
import android.speech.tts.TextToSpeech;
import android.widget.Button;
import android.widget.TextView;
import android.widget.Toast;
import androidx.appcompat.app.AppCompatActivity;
import java.util.Locale;

public class VoskActivity extends AppCompatActivity {
    TextToSpeech tts;
    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.main);
        TextView txt = findViewById(R.id.item_text);
        txt.setText("التطبيق فتح - اختبار");
        Button b1 = findViewById(R.id.start_btn);
        Button b2 = findViewById(R.id.download_btn);
        Button b3 = findViewById(R.id.restore_btn);
        tts = new TextToSpeech(this, s -> {
            if (s == TextToSpeech.SUCCESS) tts.setLanguage(new Locale("ar"));
        });
        b1.setOnClickListener(v -> {
            txt.setText("زر البدء شغال");
            if (tts != null) tts.speak("بقلاوة", TextToSpeech.QUEUE_FLUSH, null, "1");
        });
        b2.setOnClickListener(v -> Toast.makeText(this, "زر التحميل شغال", Toast.LENGTH_SHORT).show());
        b3.setOnClickListener(v -> Toast.makeText(this, "زر الاستعادة شغال", Toast.LENGTH_SHORT).show());
    }
}
