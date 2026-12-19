package org.vosk.demo;

import android.app.Activity;
import android.app.DownloadManager;
import android.content.BroadcastReceiver;
import android.content.Context;
import android.content.Intent;
import android.content.IntentFilter;
import android.net.Uri;
import android.os.Build;
import android.os.Bundle;
import android.os.Environment;
import android.widget.Button;
import android.widget.TextView;
import android.widget.Toast;
import androidx.activity.result.ActivityResultLauncher;
import androidx.activity.result.contract.ActivityResultContracts;
import org.vosk.LibVosk;
import org.vosk.LogLevel;
import org.vosk.Model;
import org.vosk.Recognizer;
import org.vosk.android.RecognitionListener;
import org.vosk.android.SpeechService;
import org.vosk.android.StorageService;
import java.io.File;
import java.io.FileInputStream;
import java.io.FileOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.util.zip.ZipEntry;
import java.util.zip.ZipInputStream;

public class VoskActivity extends Activity implements RecognitionListener {

    // الرابط الصحيح الوحيد - المودل العربي ابو 304 ميجا
    private static final String MODEL_URL = "https://alphacephei.com/vosk/models/vosk-model-ar-mgb2-0.4.zip";
    private static final String MODEL_NAME = "vosk-model-ar-mgb2-0.4";

    private Model model;
    private SpeechService speechService;
    private TextView resultView;
    private Button btnDownload;
    private Button btnLocal;
    private TextView tvStatus;
    private long downloadId = -1;

    // خيار البحث المحلي - اختيار ملف zip من الجهاز
    private final ActivityResultLauncher<String[]> pickZipLauncher =
            registerForActivityResult(new ActivityResultContracts.OpenDocument(), uri -> {
                if (uri != null) {
                    tvStatus.setText("تم اختيار الملف، جاري فك الضغط...");
                    new Thread(() -> {
                        try {
                            File zipFile = new File(getFilesDir(), "model.zip");
                            copyUriToFile(uri, zipFile);
                            unzipModel(zipFile);
                            runOnUiThread(() -> {
                                tvStatus.setText("تم الاستيراد المحلي بنجاح");
                                initModel();
                            });
                        } catch (Exception e) {
                            runOnUiThread(() -> tvStatus.setText("خطأ في الملف: " + e.getMessage()));
                        }
                    }).start();
                }
            });

    // لما يخلص التنزيل من DownloadManager
    private final BroadcastReceiver onDownloadComplete = new BroadcastReceiver() {
        @Override
        public void onReceive(Context context, Intent intent) {
            long id = intent.getLongExtra(DownloadManager.EXTRA_DOWNLOAD_ID, -1);
            if (id == downloadId) {
                tvStatus.setText("تم التنزيل، جاري فك الضغط...");
                new Thread(() -> {
                    try {
                        File zipFile = new File(getExternalFilesDir(Environment.DIRECTORY_DOWNLOADS), "vosk-model-ar-mgb2-0.4.zip");
                        File destZip = new File(getFilesDir(), "model.zip");
                        copyFile(zipFile, destZip);
                        unzipModel(destZip);
                        runOnUiThread(() -> {
                            tvStatus.setText("تم التنزيل بنجاح");
                            initModel();
                        });
                    } catch (Exception e) {
                        runOnUiThread(() -> tvStatus.setText("خطأ في فك الضغط: " + e.getMessage()));
                    }
                }).start();
            }
        }
    };

    @Override
    public void onCreate(Bundle state) {
        super.onCreate(state);
        setContentView(R.layout.main);

        LibVosk.setLogLevel(LogLevel.DEBUG);

        resultView = findViewById(R.id.result_text);
        tvStatus = findViewById(R.id.tvStatus);
        btnDownload = findViewById(R.id.btnDownload);
        btnLocal = findViewById(R.id.btnLocal);

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            registerReceiver(onDownloadComplete, new IntentFilter(DownloadManager.ACTION_DOWNLOAD_COMPLETE), Context.RECEIVER_EXPORTED);
        } else {
            registerReceiver(onDownloadComplete, new IntentFilter(DownloadManager.ACTION_DOWNLOAD_COMPLETE));
        }

        // زر 1: تنزيل بالرابط الجديد الصحيح
        btnDownload.setOnClickListener(v -> {
            DownloadManager dm = (DownloadManager) getSystemService(DOWNLOAD_SERVICE);
            DownloadManager.Request request = new DownloadManager.Request(Uri.parse(MODEL_URL));
            request.setTitle("تحميل المودل العربي");
            request.setDescription("318 ميجا");
            request.setNotificationVisibility(DownloadManager.Request.VISIBILITY_VISIBLE_NOTIFY_COMPLETED);
            request.setDestinationInExternalFilesDir(this, Environment.DIRECTORY_DOWNLOADS, "vosk-model-ar-mgb2-0.4.zip");
            request.setAllowedOverMetered(true);
            request.setAllowedOverRoaming(true);
            downloadId = dm.enqueue(request);
            tvStatus.setText("بدأ التحميل في الخلفية...");
            Toast.makeText(this, "بدأ التحميل، بيكمل حتى لو خرجت", Toast.LENGTH_LONG).show();
        });

        // زر 2: بحث محلي
        btnLocal.setOnClickListener(v -> {
            pickZipLauncher.launch(new String[]{"application/zip", "*/*"});
        });

        // لو المودل موجود من قبل، شغله على طول
        File modelDir = new File(StorageService.syncDir(this), MODEL_NAME);
        if (modelDir.exists()) {
            tvStatus.setText("المودل جاهز");
            initModel();
        } else {
            tvStatus.setText("اختر تنزيل أو بحث محلي");
        }

        findViewById(R.id.recognize_mic).setOnClickListener(view -> recognizeMicrophone());
        findViewById(R.id.pause).setOnClickListener(view -> pause(true));
    }

    private void initModel() {
        StorageService.unpack(this, MODEL_NAME, "model", (model) -> {
            this.model = model;
            recognizeMicrophone();
        }, (exception) -> {
            tvStatus.setText("خطأ في فك الضغط: " + exception.getMessage());
        });
    }

    private void copyUriToFile(Uri uri, File dest) throws IOException {
        InputStream in = getContentResolver().openInputStream(uri);
        FileOutputStream out = new FileOutputStream(dest);
        byte[] b = new byte[8192];
        int l;
        while ((l = in.read(b)) != -1) out.write(b, 0, l);
        in.close();
        out.close();
    }

    private void copyFile(File src, File dest) throws IOException {
        InputStream in = new FileInputStream(src);
        FileOutputStream out = new FileOutputStream(dest);
        byte[] b = new byte[8192];
        int l;
        while ((l = in.read(b)) != -1) out.write(b, 0, l);
        in.close();
        out.close();
    }

    private void unzipModel(File zipFile) throws IOException {
        ZipInputStream zis = new ZipInputStream(new FileInputStream(zipFile));
        ZipEntry entry;
        while ((entry = zis.getNextEntry()) != null) {
            File f = new File(StorageService.syncDir(this), entry.getName());
            if (entry.isDirectory()) {
                f.mkdirs();
            } else {
                File parent = f.getParentFile();
                if (parent != null) parent.mkdirs();
                FileOutputStream o = new FileOutputStream(f);
                byte[] b = new byte[8192];
                int l;
                while ((l = zis.read(b)) != -1) o.write(b, 0, l);
                o.close();
            }
            zis.closeEntry();
        }
        zis.close();
        zipFile.delete();
    }

    @Override
    public void onResult(String hypothesis) {
        resultView.append(hypothesis + "\n");
    }

    @Override
    public void onFinalResult(String hypothesis) {
        resultView.append(hypothesis + "\n");
        setUiState(STATE_DONE);
    }

    @Override
    public void onPartialResult(String hypothesis) {
        resultView.append(hypothesis + "\n");
    }

    @Override
    public void onError(Exception e) {
        setUiState(STATE_DONE);
    }

    @Override
    public void onTimeout() {
        setUiState(STATE_DONE);
    }

    private void setUiState(int state) {
        switch (state) {
            case STATE_START:
                resultView.setText(R.string.preparing);
                findViewById(R.id.recognize_mic).setEnabled(false);
                findViewById(R.id.pause).setEnabled(false);
                break;
            case STATE_READY:
                resultView.setText(R.string.ready);
                ((Button) findViewById(R.id.recognize_mic)).setText(R.string.recognize_microphone);
                findViewById(R.id.recognize_mic).setEnabled(true);
                findViewById(R.id.pause).setEnabled(false);
                break;
            case STATE_DONE:
                ((Button) findViewById(R.id.recognize_mic)).setText(R.string.recognize_microphone);
                findViewById(R.id.recognize_mic).setEnabled(true);
                findViewById(R.id.pause).setEnabled(false);
                break;
            case STATE_FILE:
                resultView.setText(getString(R.string.starting));
                findViewById(R.id.recognize_mic).setEnabled(false);
                findViewById(R.id.pause).setEnabled(true);
                break;
            case STATE_MIC:
                ((Button) findViewById(R.id.recognize_mic)).setText(R.string.stop_microphone);
                findViewById(R.id.recognize_mic).setEnabled(true);
                findViewById(R.id.pause).setEnabled(true);
                break;
            default:
                throw new IllegalStateException("Unexpected value: " + state);
        }
    }

    private void recognizeMicrophone() {
        if (speechService != null) {
            setUiState(STATE_DONE);
            speechService.stop();
            speechService = null;
        } else {
            setUiState(STATE_START);
            try {
                Recognizer rec = new Recognizer(model, 16000.0f);
                speechService = new SpeechService(rec, 16000.0f);
                speechService.startListening(this);
                setUiState(STATE_MIC);
            } catch (IOException e) {
                setUiState(STATE_DONE);
            }
        }
    }

    private void pause(boolean checked) {
        if (speechService != null) {
            speechService.setPause(checked);
        }
    }

    @Override
    public void onDestroy() {
        super.onDestroy();
        try { unregisterReceiver(onDownloadComplete); } catch (Exception ignored) {}
        if (speechService != null) {
            speechService.stop();
            speechService = null;
        }
    }

    private static final int STATE_START = 0;
    private static final int STATE_READY = 1;
    private static final int STATE_DONE = 2;
    private static final int STATE_FILE = 3;
    private static final int STATE_MIC = 4;
}
