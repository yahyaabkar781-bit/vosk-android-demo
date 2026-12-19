package org.vosk.demo;
import android.os.Bundle;
import android.widget.TextView;
import androidx.appcompat.app.AppCompatActivity;
public class VoskActivity extends AppCompatActivity {
@Override public void onCreate(Bundle s) {
super.onCreate(s);
TextView tv = new TextView(this);
tv.setTextSize(24);
tv.setText("Hello - App works!");
tv.setPadding(50, 200, 50, 50);
setContentView(tv);
}
}
