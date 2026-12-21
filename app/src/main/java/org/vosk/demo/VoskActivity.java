
package org.vosk.demo;

import android.Manifest;
import android.content.Intent;
import android.content.pm.PackageManager;
import android.graphics.pdf.PdfDocument;
import android.graphics.*;
import android.os.*;
import android.speech.tts.TextToSpeech;
import android.speech.tts.UtteranceProgressListener;
import android.widget.*;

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
import java.util.regex.*;
import java.util.zip.ZipEntry;
import java.util.zip.ZipInputStream;

public class VoskActivity extends AppCompatActivity implements RecognitionListener {

    TextView itemText, resultText;
    Button startHalawiyatBtn, startIceBtn, downloadBtn, restoreFileBtn, restoreBtn;
    Button testVoiceBtn, testNextBtn;

    TextToSpeech tts;
    Model model;
    SpeechService speechService;
    Recognizer recognizer;

    boolean listening = false;
    boolean voiceRunning = false;
    boolean advanceLock = false;
    boolean itemHandled = false;

    // وضع الاختبار
    boolean testMode = false;
    boolean testAttemptHandled = false;
    int testIndex = 0;
    long testStartTime = 0;

    final int[] testNumbers = {
            1, 2, 3, 4, 5, 6, 7, 8, 9, 10,
            11, 12, 13, 14, 15, 16, 17, 18, 19, 20,
            21, 25, 30, 35, 40, 44, 50, 60, 75, 100
    };

    final List<String> testResults = new ArrayList<>();

    List<String> items = new ArrayList<>();
    List<String> quantities = new ArrayList<>();

    int index = 0;
    String mode = "halawiyat";

    Handler handler = new Handler(Looper.getMainLooper());

    String pendingText = "";

    Runnable testTimeoutRunnable;

    String GRAMMAR =
            "[\"صفر\",\"واحد\",\"واحدة\",\"اثنين\",\"ثنين\",\"اثنان\",\"ثنتين\"," +
            "\"ثلاثة\",\"ثلاث\",\"ثلاته\",\"اربعة\",\"اربع\",\"خمسة\",\"خمس\"," +
            "\"ستة\",\"ست\",\"سبعة\",\"سبع\",\"ثمانية\",\"ثمان\",\"تسعة\",\"تسعه\"," +
            "\"عشرة\",\"عشره\",\"احدعش\",\"احدعشر\",\"حدعش\",\"اثنعش\",\"اثنعشر\"," +
            "\"ثلاثطعش\",\"ثلاثتاعش\",\"اربعتعش\",\"اربعتعشر\",\"خمسطعش\",\"خمستعش\"," +
            "\"ستطعش\",\"ستعش\",\"سبعطعش\",\"سبعتعش\",\"ثمانطعش\",\"ثمانتاعش\"," +
            "\"تسعطعش\",\"تسعتعش\",\"عشرين\",\"واشرين\",\"اشرين\",\"ثلاثين\"," +
            "\"ثلاتين\",\"تلاتين\",\"اربعين\",\"خمسين\",\"ستين\",\"سبعين\"," +
            "\"ثمانين\",\"تسعين\",\"مئة\",\"مائة\",\"ميه\",\"ونص\",\"نص\"," +
            "\"تخطي\",\"رجوع\",\"انهاء\",\"كرر\",\"مافي\",\"مافيش\",\"مابش\",\"فاضي\"]";

    String[] halawiyat = {
            "بقلاوة","بسبوسة 150","بسبوسة 300","رايفلو ابيض",
            "رايفلو شوكولاته","عين الجمل","طرمبة","سويس رول ابيض",
            "سويس رول شوكولاته","كرواسون","غريبات","كعك سمسم",
            "لادو هندي","قلصات مشكل","كب كيك شوكولاته",
            "كيك انجليزي صغير","كيك انجليزي وسط","معمول عادي",
            "معمول فاخر","بسكويت قلب طبقتين","كيس شابورة",
            "بيتي فور","دونات منوعة","جاتو صغير",
            "جاتو مثلث تريليتشي","تورتة 3000","تورتة 4000",
            "تورتة 5000","بيتزا","مطايب رانجيل",
            "كيك اسفنجي صغير","كيك اسفنجي وسط",
            "بيتي فور شوكولاته","جاتو مثلث لوتس","تورتة ميني كيك"
    };

    String[] ice = {
            "سطل ايسكريم شوكولاته","سطل ايسكريم توفي",
            "سطل ايسكريم فراولة","سطل ايسكريم كيوي",
            "سطل ايسكريم نسكافيه","سطل ايسكريم توت",
            "سطل ايسكريم فستق","سطل ايسكريم فانيليا",
            "سطل ايسكريم منجا","سطل ايسكريم كراميل",
            "سطل ايسكريم سنكرس","سطل ايسكريم كيندر بوينو",
            "سطل ايسكريم لوتس","سطل ايسكريم اناناس",
            "سطل ايسكريم بندق","سطل ايسكريم اوريو",
            "سطل ايسكريم كابتشينو","سطل ايسكريم جالكسي",
            "حليب صافي 200 ملي","حليب صافي 250 ملي",
            "حليب صافي 330 ملي","حليب شوكولاته 200 ملي",
            "حليب فراولة 200 ملي","عصير توت 200 ملي",
            "عصير توت 250 ملي","عصير اناناس 200 ملي",
            "عصير اناناس 250 ملي","شراب شعير طبيعي 330 ملي",
            "شراب شعير طبيعي 500 ملي","حليب بالموز 200 ملي"
    };

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.main);

        itemText = findViewById(R.id.item_text);
        resultText = findViewById(R.id.result_text);

        startHalawiyatBtn = findViewById(R.id.start_halawiyat_btn);
        startIceBtn = findViewById(R.id.start_ice_btn);
        downloadBtn = findViewById(R.id.download_btn);
        restoreFileBtn = findViewById(R.id.restore_file_btn);
        restoreBtn = findViewById(R.id.restore_btn);

        // الزران المضافان في شاشة الاختبار
        testVoiceBtn = findViewById(R.id.test_voice_btn);
        testNextBtn = findViewById(R.id.test_next_btn);

        if (ContextCompat.checkSelfPermission(this,
                Manifest.permission.RECORD_AUDIO)
                != PackageManager.PERMISSION_GRANTED) {

            ActivityCompat.requestPermissions(
                    this,
                    new String[]{Manifest.permission.RECORD_AUDIO},
                    1
            );
        }

        tts = new TextToSpeech(this, status -> {
            if (status == TextToSpeech.SUCCESS) {
                tts.setLanguage(new Locale("ar"));
            }
        });

        itemText.setText("جرد فرع صدام");
        resultText.setText("اختر: حلويات أو آيسكريم");

        testNextBtn.setEnabled(false);

        startHalawiyatBtn.setOnClickListener(v -> startJard("halawiyat"));
        startIceBtn.setOnClickListener(v -> startJard("ice"));

        testVoiceBtn.setOnClickListener(v -> startVoiceTest());

        testNextBtn.setOnClickListener(v -> nextTestAttempt());

        downloadBtn.setOnClickListener(v -> {
            resultText.setText("جاري التحميل...");
            new DownloadTask().execute(
                    "https://alphacephei.com/vosk/models/vosk-model-ar-mgb2-0.4.zip"
            );
        });

        restoreFileBtn.setOnClickListener(v -> {
            Intent intent = new Intent(Intent.ACTION_OPEN_DOCUMENT);
            intent.setType("*/*");
            intent.addCategory(Intent.CATEGORY_OPENABLE);
            intent.addFlags(
                    Intent.FLAG_GRANT_READ_URI_PERMISSION |
                    Intent.FLAG_GRANT_PERSISTABLE_URI_PERMISSION
            );
            startActivityForResult(intent, 100);
        });

        restoreBtn.setOnClickListener(v -> exportPDF());
    }

    // =========================
    // تحميل واستعادة الموديل
    // =========================

    @Override
    protected void onActivityResult(int requestCode, int resultCode, Intent data) {
        super.onActivityResult(requestCode, resultCode, data);

        if (requestCode == 100 && resultCode == RESULT_OK && data != null) {
            try {
                getContentResolver().takePersistableUriPermission(
                        data.getData(),
                        Intent.FLAG_GRANT_READ_URI_PERMISSION
                );
            } catch (Exception ignored) {}

            resultText.setText("جاري فك الضغط... انتظر");

            new Thread(() -> {
                try {
                    InputStream in = getContentResolver()
                            .openInputStream(data.getData());

                    File outDir = new File(getExternalFilesDir(null), "model-ar");
                    outDir.mkdirs();

                    ZipInputStream zin = new ZipInputStream(in);
                    ZipEntry entry;
                    byte[] buffer = new byte[8192];
                    int len;

                    while ((entry = zin.getNextEntry()) != null) {
                        String name = entry.getName();

                        if (name.contains("/")) {
                            name = name.substring(name.indexOf("/") + 1);
                        }

                        if (name.isEmpty()) continue;

                        File file = new File(outDir, name);

                        if (entry.isDirectory()) {
                            file.mkdirs();
                            continue;
                        }

                        file.getParentFile().mkdirs();

                        FileOutputStream out = new FileOutputStream(file);

                        while ((len = zin.read(buffer)) > 0) {
                            out.write(buffer, 0, len);
                        }

                        out.close();
                    }

                    zin.close();

                    runOnUiThread(() -> {
                        resultText.setText("تمت الاستعادة! اضغط ابدأ الآن");
                        speak("تمت الاستعادة", "DONE");
                    });

                } catch (Exception e) {
                    runOnUiThread(() ->
                            resultText.setText("فشل الاستعادة: " + e.getMessage())
                    );
                }
            }).start();
        }
    }

    // =========================
    // بدء الجرد العادي
    // =========================

    void startJard(String m) {

        if (testMode) {
            stopVoiceTest();
        }

        if (voiceRunning) {
            stopAutoVoice();
            return;
        }

        File folder = new File(getExternalFilesDir(null), "model-ar");

        if (!folder.exists()) {
            Toast.makeText(this,
                    "استعد الموديل من الملفات أولاً",
                    Toast.LENGTH_LONG).show();
            return;
        }

        mode = m;

        items.clear();
        quantities.clear();

        if (mode.equals("halawiyat")) {
            items.addAll(Arrays.asList(halawiyat));
        } else {
            items.addAll(Arrays.asList(ice));
        }

        for (int i = 0; i < items.size(); i++) {
            quantities.add("");
        }

        loadSaved();

        index = 0;
        voiceRunning = true;
        advanceLock = false;

        if (model != null) {
            speakStart();
        } else {
            resultText.setText("جاري تجهيز نموذج الصوت...");
            new InitTask().execute(folder.getAbsolutePath());
        }
    }

    void loadSaved() {
        String saved = getSharedPreferences(
                "jard_" + mode, MODE_PRIVATE
        ).getString("q", "");

        if (!saved.isEmpty()) {
            String[] parts = saved.split(",", -1);

            for (int i = 0; i < parts.length && i < quantities.size(); i++) {
                quantities.set(i, parts[i]);
            }
        }
    }

    void save() {
        StringBuilder sb = new StringBuilder();

        for (String q : quantities) {
            sb.append(q).append(",");
        }

        getSharedPreferences("jard_" + mode, MODE_PRIVATE)
                .edit()
                .putString("q", sb.toString())
                .apply();
    }

    // =========================
    // بدء خطوة الصنف
    // =========================

    void beginCurrentItemStep() {
        if (!voiceRunning || advanceLock) return;

        destroyRecognizer();

        String item = items.get(index);

        itemText.setText(item + "  (" + (index + 1) + "/" + items.size() + ")");
        resultText.setText("ينطق اسم الصنف...");

        setListenerFor("ITEM", () -> {
            if (voiceRunning && !advanceLock) {
                startListeningSession();
            }
        });

        speak(item, "ITEM");
    }

    void speakStart() {
        String startText = mode.equals("halawiyat")
                ? "بدء جرد الحلويات"
                : "بدء جرد الاسكريم";

        itemText.setText(startText);
        resultText.setText(startText);

        destroyRecognizer();

        setListenerFor("START", this::beginCurrentItemStep);
        speak(startText, "START");
    }

    void setListenerFor(String wantedId, Runnable action) {
        if (tts == null) {
            action.run();
            return;
        }

        tts.setOnUtteranceProgressListener(
                new UtteranceProgressListener() {
                    @Override
                    public void onStart(String id) {}

                    @Override
                    public void onDone(String id) {
                        if (id.equals(wantedId)) {
                            runOnUiThread(action);
                        }
                    }

                    @Override
                    public void onError(String id) {
                        if (id.equals(wantedId)) {
                            runOnUiThread(action);
                        }
                    }
                }
        );
    }

    void speak(String text, String id) {
        if (tts != null) {
            try {
                tts.stop();
                tts.speak(text, TextToSpeech.QUEUE_FLUSH, null, id);
            } catch (Exception ignored) {}
        }
    }

    // =========================
    // تشغيل الاستماع
    // =========================

    void startListeningSession() {
        if (!voiceRunning || advanceLock) return;

        destroyRecognizer();

        itemHandled = false;
        pendingText = "";

        try {
            recognizer = new Recognizer(model, 16000.0f, GRAMMAR);
            speechService = new SpeechService(recognizer, 16000.0f);
            speechService.startListening(this);

            listening = true;

            resultText.setText(
                    "يستمع الآن للصنف: " + items.get(index) +
                    "\nانطق الكمية..."
            );

        } catch (Exception e) {
            resultText.setText("خطأ في تشغيل المايك: " + e.getMessage());
            restartListeningDelayed();
        }
    }

    void destroyRecognizer() {
        if (testTimeoutRunnable != null) {
            handler.removeCallbacks(testTimeoutRunnable);
            testTimeoutRunnable = null;
        }

        if (speechService != null) {
            try {
                speechService.stop();
            } catch (Exception ignored) {}

            speechService = null;
        }

        if (recognizer != null) {
            try {
                recognizer.close();
            } catch (Exception ignored) {}

            recognizer = null;
        }

        listening = false;
    }

    void restartListeningDelayed() {
        handler.postDelayed(() -> {
            if (voiceRunning && !advanceLock && !itemHandled) {
                startListeningSession();
            }
        }, 500);
    }

    void stopAutoVoice() {
        voiceRunning = false;
        advanceLock = false;
        itemHandled = false;

        destroyRecognizer();

        if (tts != null) {
            try {
                tts.stop();
            } catch (Exception ignored) {}
        }

        resultText.setText("تم إيقاف التسجيل الصوتي.");
    }

    // =========================
    // اختبار دقة الصوت - 30 محاولة
    // =========================

    void startVoiceTest() {

        if (ContextCompat.checkSelfPermission(
                this, Manifest.permission.RECORD_AUDIO
        ) != PackageManager.PERMISSION_GRANTED) {

            ActivityCompat.requestPermissions(
                    this,
                    new String[]{Manifest.permission.RECORD_AUDIO},
                    1
            );

            Toast.makeText(this,
                    "اسمح باستخدام الميكروفون ثم اضغط الاختبار",
                    Toast.LENGTH_LONG).show();
            return;
        }

        if (voiceRunning) {
            stopAutoVoice();
        }

        destroyRecognizer();

        testMode = true;
        testIndex = 0;
        testResults.clear();
        testAttemptHandled = false;

        testNextBtn.setEnabled(false);

        File folder = new File(getExternalFilesDir(null), "model-ar");

        if (!folder.exists()) {
            testMode = false;
            resultText.setText("الموديل غير موجود. استعد الموديل أولاً.");
            return;
        }

        if (model != null) {
            beginTestAttempt();
        } else {
            resultText.setText("جاري تجهيز نموذج الصوت للاختبار...");
            new InitTask().execute(folder.getAbsolutePath());
        }
    }

    void beginTestAttempt() {

        if (!testMode || testIndex >= testNumbers.length) {
            finishVoiceTest();
            return;
        }

        destroyRecognizer();

        testAttemptHandled = false;

        int expected = testNumbers[testIndex];

        itemText.setText(
                "اختبار الصوت\n" +
                "الرقم المطلوب قوله: " + expected
        );

        resultText.setText(
                "المحاولة " + (testIndex + 1) + " من " +
                testNumbers.length +
                "\nقل الرقم الظاهر كما هو."
        );

        try {
            recognizer = new Recognizer(model, 16000.0f, GRAMMAR);
            speechService = new SpeechService(recognizer, 16000.0f);

            testStartTime = System.currentTimeMillis();

            speechService.startListening(this);

            listening = true;

            // مهلة احتياطية حتى لا تبقى المحاولة معلقة
            testTimeoutRunnable = () -> {
                if (testMode && !testAttemptHandled) {
                    recordTestAttempt("", null, "انتهت المهلة");
                }
            };

            handler.postDelayed(testTimeoutRunnable, 9000);

        } catch (Exception e) {
            recordTestAttempt("", null, "خطأ: " + e.getMessage());
        }
    }

    void recordTestAttempt(String rawText, String parsed, String error) {

        if (!testMode || testAttemptHandled) return;

        testAttemptHandled = true;

        if (testTimeoutRunnable != null) {
            handler.removeCallbacks(testTimeoutRunnable);
            testTimeoutRunnable = null;
        }

        long duration = System.currentTimeMillis() - testStartTime;

        int expected = testNumbers[testIndex];

        String parsedText = parsed == null ? "لم يستخرج رقمًا" : parsed;

        String status;

        if (error != null) {
            status = error;
        } else if (parsed != null &&
                parsed.equals(String.valueOf(expected))) {
            status = "استخراج صحيح";
        } else {
            status = "استخراج غير صحيح";
        }

        String row =
                "المحاولة " + (testIndex + 1) +
                " | المطلوب: " + expected +
                " | سمع: " +
                (rawText == null || rawText.isEmpty() ? "لا يوجد نص" : rawText) +
                " | المستخرج: " + parsedText +
                " | " + status +
                " | " + duration + "ms";

        testResults.add(row);

        destroyRecognizer();

        resultText.setText(
                "انتهت المحاولة " + (testIndex + 1) +
                "\nالمطلوب: " + expected +
                "\nالنص الذي سمعه Vosk: " +
                (rawText == null || rawText.isEmpty() ? "لا يوجد" : rawText) +
                "\nالرقم المستخرج: " + parsedText +
                "\nالنتيجة: " + status +
                "\nالمدة: " + duration + " مللي ثانية" +
                "\n\nاضغط «المحاولة التالية» للمتابعة."
        );

        testNextBtn.setEnabled(true);
    }

    void nextTestAttempt() {

        if (!testMode) return;

        if (!testAttemptHandled) {
            Toast.makeText(this,
                    "انتظر انتهاء المحاولة الحالية",
                    Toast.LENGTH_SHORT).show();
            return;
        }

        testIndex++;

        if (testIndex >= testNumbers.length) {
            finishVoiceTest();
        } else {
            testNextBtn.setEnabled(false);
            beginTestAttempt();
        }
    }

    void finishVoiceTest() {

        testMode = false;
        testNextBtn.setEnabled(false);

        destroyRecognizer();

        int correct = 0;

        for (String row : testResults) {
            if (row.contains("استخراج صحيح")) {
                correct++;
            }
        }

        StringBuilder report = new StringBuilder();

        report.append("انتهى اختبار الصوت\n");
        report.append("عدد المحاولات: ").append(testResults.size()).append("/30\n");
        report.append("الاستخراج الصحيح: ").append(correct).append("\n");
        report.append("الاستخراج غير الصحيح أو الفاشل: ")
                .append(testResults.size() - correct).append("\n\n");

        report.append("تفاصيل المحاولات:\n\n");

        for (String row : testResults) {
            report.append(row).append("\n");
        }

        itemText.setText("نتيجة اختبار دقة الصوت");

        resultText.setText(report.toString());

        // مشاركة التقرير نصيًا
        Button shareButton = new Button(this);
        shareButton.setText("مشاركة تقرير الاختبار");

        // نستخدم زر الاختبار نفسه لبدء اختبار جديد بعد الانتهاء
        Toast.makeText(this,
                "انتهى الاختبار. يمكنك إرسال صورة التقرير لي.",
                Toast.LENGTH_LONG).show();
    }

    void stopVoiceTest() {
        testMode = false;
        testAttemptHandled = true;

        if (testTimeoutRunnable != null) {
            handler.removeCallbacks(testTimeoutRunnable);
            testTimeoutRunnable = null;
        }

        destroyRecognizer();

        testNextBtn.setEnabled(false);
    }

    // =========================
    // تحويل الكلام إلى رقم
    // =========================

    String normalizeArabic(String text) {

        return text
                .replace("أ", "ا")
                .replace("إ", "ا")
                .replace("آ", "ا")
                .replace("ة", "ه")
                .replace("ؤ", "و")
                .replace("ئ", "ي")
                .replace("ى", "ي")
                .replace("ق", "غ")
                .replace("٠", "0")
                .replace("١", "1")
                .replace("٢", "2")
                .replace("٣", "3")
                .replace("٤", "4")
                .replace("٥", "5")
                .replace("٦", "6")
                .replace("٧", "7")
                .replace("٨", "8")
                .replace("٩", "9")
                .trim();
    }

    String parseNumbersOnly(String text) {

        if (text == null || text.trim().isEmpty()) return null;

        String s = normalizeArabic(text);

        // الأوامر أولاً
        if (s.contains("مافي") || s.contains("مافيش") ||
                s.contains("مابش") || s.contains("فاضي") ||
                s.contains("تخطي") || s.contains("تالي") ||
                s.contains("بعده")) return "SKIP";

        if (s.contains("رجوع") || s.contains("ارجع") ||
                s.contains("اللي قبله")) return "BACK";

        if (s.contains("كرر") || s.contains("عيد") ||
                s.contains("اعد")) return "REPEAT";

        if (s.contains("انهاء") || s.contains("خلاص") ||
                s.contains("كملنا")) return "END";

        // الأرقام الرقمية
        Matcher matcher = Pattern.compile("\\d+").matcher(s);
        String last = null;

        while (matcher.find()) {
            last = matcher.group();
        }

        if (last != null) {
            try {
                int number = Integer.parseInt(last);
                if (number >= 0 && number <= 100) {
                    return String.valueOf(number);
                }
            } catch (Exception ignored) {}
        }

        // الكسور
        if (s.contains("واحد ونص") || s.contains("واحد ونصف")) return "1.5";
        if (s.contains("اثنين ونص") || s.contains("ثنين ونص")) return "2.5";
        if (s.contains("ثلاثه ونص") || s.contains("ثلاث ونص")) return "3.5";
        if (s.contains("اربعه ونص") || s.contains("اربع ونص")) return "4.5";
        if (s.contains("خمسه ونص") || s.contains("خمس ونص")) return "5.5";

        // الأعداد المركبة من 11 إلى 19 قبل الأرقام المفردة
        if (has(s, "احدعشر", "احدعش", "حدعشر", "حدعش", "احد عشر")) return "11";
        if (has(s, "اثنعشر", "اثنعش", "اثنا عشر", "اثناعشر")) return "12";
        if (has(s, "ثلاثطعش", "ثلاثتاعش", "ثلتعشر", "ثلاثة عشر")) return "13";
        if (has(s, "اربعتعشر", "اربعتعش", "اربعتاعش", "اربعة عشر")) return "14";
        if (has(s, "خمستعشر", "خمستعش", "خمسطعش", "خمسة عشر")) return "15";
        if (has(s, "ستعشر", "ستعش", "ستطعش", "ستة عشر")) return "16";
        if (has(s, "سبعتعشر", "سبعتعش", "سبعطعش", "سبعة عشر")) return "17";
        if (has(s, "ثمانية عشر", "ثمانتعش", "ثمانطعش", "ثمانتاعش")) return "18";
        if (has(s, "تسعة عشر", "تسعتعش", "تسعطعش")) return "19";

        // العشرات
        int tens = -1;

        if (has(s, "عشرين", "اشرين", "واشرين")) tens = 20;
        else if (has(s, "ثلاثين", "ثلاتين", "تلاتين")) tens = 30;
        else if (has(s, "اربعين")) tens = 40;
        else if (has(s, "خمسين")) tens = 50;
        else if (has(s, "ستين")) tens = 60;
        else if (has(s, "سبعين")) tens = 70;
        else if (has(s, "ثمانين")) tens = 80;
        else if (has(s, "تسعين")) tens = 90;

        if (has(s, "مئة", "مائه", "مئه", "ميه")) return "100";

        if (tens != -1) {
            int unit = getUnit(s);

            if (unit >= 0) {
                return String.valueOf(tens + unit);
            }

            return String.valueOf(tens);
        }

        // الأعداد المفردة
        int unit = getUnit(s);

        if (unit >= 0) return String.valueOf(unit);

        if (has(s, "عشرة", "عشره", "اشره", "اشره", "عشر")) return "10";

        return null;
    }

    boolean has(String text, String... words) {
        for (String word : words) {
            if (text.contains(word)) return true;
        }
        return false;
    }

    int getUnit(String s) {

        if (has(s, "واحد", "واحده")) return 1;

        if (has(s, "اثنين", "ثنين", "ثنتين", "اثنان")) return 2;

        if (has(s, "ثلاثه", "ثلاث", "ثلاته")) return 3;

        if (has(s, "اربعه", "اربع")) return 4;

        if (has(s, "خمسه", "خمس")) return 5;

        if (has(s, "سته", "ست")) return 6;

        if (has(s, "سبعه", "سبع")) return 7;

        if (has(s, "ثمانيه", "ثمان")) return 8;

        if (has(s, "تسعه", "تسع")) return 9;

        if (has(s, "صفر", "زيرو")) return 0;

        return -1;
    }

    // =========================
    // نتائج التعرف الصوتي
    // =========================

    @Override
    public void onPartialResult(String hyp) {

        try {
            String text = new JSONObject(hyp).getString("partial");

            if (text == null || text.isEmpty()) return;

            // في الاختبار نعرض النص فقط ولا نحسب الرقم من النتيجة الجزئية
            if (testMode) {
                if (!testAttemptHandled) {
                    resultText.setText(
                            "النص الذي يسمعه Vosk:\n" + text +
                            "\n\nواصل نطق الرقم..."
                    );
                }
                return;
            }

            if (!voiceRunning || advanceLock || itemHandled) return;

            pendingText = text;

            resultText.setText("سمع مؤقتًا: " + text);

        } catch (Exception ignored) {}
    }

    @Override
    public void onResult(String hyp) {

        try {
            String text = new JSONObject(hyp).getString("text");

            if (testMode) {
                String detected = parseNumbersOnly(text);
                recordTestAttempt(text, detected, null);
                return;
            }

            if (text == null || text.isEmpty() || !voiceRunning) return;
            if (itemHandled) return;

            String detected = parseNumbersOnly(text);

            if (detected == null) {
                itemHandled = true;
                advanceLock = true;
                destroyRecognizer();

                resultText.setText("لم أفهم الكلام: " + text);

                setListenerFor("RETRY", () -> {
                    if (voiceRunning) {
                        advanceLock = false;
                        itemHandled = false;
                        startListeningSession();
                    }
                });

                speak("ما فهمت العدد، قله مرة ثانية", "RETRY");
                return;
            }

            itemHandled = true;
            advanceLock = true;

            destroyRecognizer();
            applyRecognizedValue(detected);

        } catch (Exception ignored) {}
    }

    void applyRecognizedValue(String detected) {

        if (detected.equals("SKIP")) {
            quantities.set(index, "");
            save();

            setListenerFor("NEXT", this::moveNextAfterSave);
            speak("تالي", "NEXT");
            return;
        }

        if (detected.equals("BACK")) {
            if (index > 0) index--;

            advanceLock = false;
            itemHandled = false;

            beginCurrentItemStep();
            return;
        }

        if (detected.equals("REPEAT")) {
            advanceLock = false;
            itemHandled = false;

            beginCurrentItemStep();
            return;
        }

        if (detected.equals("END")) {
            stopAutoVoice();
            speak("تم حفظ المتوفر كاملا", "DONE");
            resultText.setText("تم الجرد - اضغط تصدير PDF");
            return;
        }

        quantities.set(index, detected);
        save();

        resultText.setText(items.get(index) + " = " + detected);

        setListenerFor("CONFIRM", this::moveNextAfterSave);
        speak(detected + " تم", "CONFIRM");
    }

    void moveNextAfterSave() {

        if (!voiceRunning) {
            advanceLock = false;
            return;
        }

        if (index < items.size() - 1) {
            index++;
            advanceLock = false;
            itemHandled = false;
            beginCurrentItemStep();

        } else {
            advanceLock = false;
            stopAutoVoice();

            speak("تم حفظ المتوفر كاملا", "DONE");
            resultText.setText("تم الجرد كامل - اضغط تصدير PDF");
        }
    }

    // =========================
    // مهام تحميل الموديل
    // =========================

    class InitTask extends AsyncTask<String, Void, Model> {

        protected Model doInBackground(String... paths) {
            try {
                return new Model(paths[0]);
            } catch (Exception e) {
                return null;
            }
        }

        protected void onPostExecute(Model loadedModel) {

            if (loadedModel == null) {
                resultText.setText("فشل فتح الموديل. تحقق من مجلد model-ar.");
                testMode = false;
                voiceRunning = false;
                return;
            }

            model = loadedModel;

            if (testMode) {
                beginTestAttempt();
            } else if (voiceRunning) {
                speakStart();
            }
        }
    }

    class DownloadTask extends AsyncTask<String, Integer, Boolean> {

        protected Boolean doInBackground(String... urls) {

            try {
                File outDir = new File(getExternalFilesDir(null), "model-ar");
                outDir.mkdirs();

                File zipFile = new File(getExternalFilesDir(null), "model.zip");

                java.net.URLConnection connection =
                        new URL(urls[0]).openConnection();

                int total = connection.getContentLength();

                InputStream in = connection.getInputStream();
                FileOutputStream out = new FileOutputStream(zipFile);

                byte[] buffer = new byte[8192];
                int len;
                long downloaded = 0;

                while ((len = in.read(buffer)) > 0) {
                    out.write(buffer, 0, len);
                    downloaded += len;

                    if (total > 0) {
                        publishProgress((int) (downloaded * 100 / total));
                    }
                }

                out.close();
                in.close();

                ZipInputStream zin =
                        new ZipInputStream(new FileInputStream(zipFile));

                ZipEntry entry;

                while ((entry = zin.getNextEntry()) != null) {

                    String name = entry.getName();

                    if (name.contains("/")) {
                        name = name.substring(name.indexOf("/") + 1);
                    }

                    if (name.isEmpty()) continue;

                    File file = new File(outDir, name);

                    if (entry.isDirectory()) {
                        file.mkdirs();
                        continue;
                    }

                    file.getParentFile().mkdirs();

                    FileOutputStream fo = new FileOutputStream(file);

                    while ((len = zin.read(buffer)) > 0) {
                        fo.write(buffer, 0, len);
                    }

                    fo.close();
                }

                zin.close();
                zipFile.delete();

                return true;

            } catch (Exception e) {
                return false;
            }
        }

        protected void onProgressUpdate(Integer... progress) {
            resultText.setText("جاري التحميل... " + progress[0] + "%");
        }

        protected void onPostExecute(Boolean success) {

            resultText.setText(
                    success
                            ? "تم التحميل! اضغط ابدأ الآن"
                            : "فشل التحميل"
            );

            if (success) {
                speak("تم التحميل", "DONE");
            }
        }
    }

    // =========================
    // تصدير PDF
    // =========================

    void exportPDF() {

        try {
            PdfDocument doc = new PdfDocument();

            Paint paint = new Paint();
            paint.setTextSize(14);
            paint.setTextAlign(Paint.Align.RIGHT);

            PdfDocument.PageInfo info =
                    new PdfDocument.PageInfo.Builder(595, 842, 1).create();

            PdfDocument.Page page = doc.startPage(info);
            Canvas canvas = page.getCanvas();

            int y = 60;

            canvas.drawText(
                    "متوفر أصناف الحلويات والاسكريم لفرع صدام",
                    500, y, paint
            );

            y += 30;

            canvas.drawText("م | بيان الصنف | المتوفر", 500, y, paint);
            y += 20;

            List<String> all = new ArrayList<>();
            all.addAll(Arrays.asList(halawiyat));
            all.addAll(Arrays.asList(ice));

            String sweetSaved = getSharedPreferences(
                    "jard_halawiyat", MODE_PRIVATE
            ).getString("q", "");

            String iceSaved = getSharedPreferences(
                    "jard_ice", MODE_PRIVATE
            ).getString("q", "");

            String[] sweetParts = sweetSaved.split(",", -1);
            String[] iceParts = iceSaved.split(",", -1);

            for (int i = 0; i < all.size(); i++) {

                if (y > 800) {
                    doc.finishPage(page);
                    page = doc.startPage(info);
                    canvas = page.getCanvas();
                    y = 60;
                }

                String quantity = "";

                if (i < halawiyat.length) {
                    if (i < sweetParts.length) {
                        quantity = sweetParts[i];
                    }
                } else {
                    int j = i - halawiyat.length;

                    if (j < iceParts.length) {
                        quantity = iceParts[j];
                    }
                }

                canvas.drawText(
                        (i + 1) + " | " + all.get(i) + " | " + quantity,
                        500, y, paint
                );

                y += 18;
            }

            doc.finishPage(page);

            File file = new File(
                    Environment.getExternalStoragePublicDirectory(
                            Environment.DIRECTORY_DOWNLOADS
                    ),
                    "جرد_صدام.pdf"
            );

            doc.writeTo(new FileOutputStream(file));
            doc.close();

            Toast.makeText(this,
                    "تم حفظ PDF في التنزيلات",
                    Toast.LENGTH_LONG).show();

            speak("تم حفظ الملف", "DONE");

        } catch (Exception e) {
            Toast.makeText(this,
                    "خطأ PDF: " + e.getMessage(),
                    Toast.LENGTH_LONG).show();
        }
    }

    // =========================
    // بقية واجهة Vosk
    // =========================

    @Override
    public void onFinalResult(String hyp) {
        onResult(hyp);
    }

    @Override
    public void onError(Exception e) {

        if (testMode) {
            recordTestAttempt("", null, "خطأ في التعرف الصوتي");
            return;
        }

        if (!voiceRunning || advanceLock) return;

        restartListeningDelayed();
    }

    @Override
    public void onTimeout() {

        if (testMode) {
            recordTestAttempt("", null, "لم يلتقط كلامًا");
            return;
        }

        if (!voiceRunning || advanceLock || itemHandled) return;

        // لا نعتمد على النص الجزئي في تسجيل الكمية
        destroyRecognizer();

        resultText.setText("لم أسمع كمية واضحة. حاول مرة أخرى.");

        restartListeningDelayed();
    }

    @Override
    public void onDestroy() {
        super.onDestroy();

        stopVoiceTest();
        stopAutoVoice();

        if (tts != null) {
            tts.stop();
            tts.shutdown();
        }

        if (model != null) {
            try {
                model.close();
            } catch (Exception ignored) {}
        }
    }
}
