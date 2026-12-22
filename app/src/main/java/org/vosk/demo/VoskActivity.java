package org.vosk.demo;

import android.Manifest;
import android.content.Intent;
import android.content.pm.PackageManager;
import android.graphics.Canvas;
import android.graphics.Paint;
import android.graphics.pdf.PdfDocument;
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

public class VoskActivity extends AppCompatActivity
        implements RecognitionListener {

    TextView itemText, resultText;

    Button startHalawiyatBtn, startIceBtn;
    Button downloadBtn, restoreFileBtn, restoreBtn;
    Button testVoiceBtn, testNextBtn, retryListenBtn;

    TextToSpeech tts;
    Model model;
    SpeechService speechService;
    Recognizer recognizer;

    boolean voiceRunning = false;
    boolean advanceLock = false;
    boolean itemHandled = false;
    boolean listening = false;

    boolean testMode = false;
    boolean testAttemptHandled = false;

    int testIndex = 0;
    int index = 0;

    long testStartTime = 0;

    String mode = "halawiyat";
    String pendingText = "";

    final Handler handler = new Handler(Looper.getMainLooper());

    Runnable testTimeoutRunnable;

    final int[] testNumbers = {
            1, 2, 3, 4, 5, 6, 7, 8, 9, 10,
            11, 12, 13, 14, 15, 16, 17, 18, 19, 20,
            21, 25, 30, 35, 40, 44, 50, 60, 75, 100
    };

    final List<String> testResults = new ArrayList<>();
    final List<Boolean> testCorrect = new ArrayList<>();

    List<String> items = new ArrayList<>();
    List<String> quantities = new ArrayList<>();

    final String[] halawiyat = {
            "بقلاوة", "بسبوسة 150", "بسبوسة 300", "رايفلو ابيض",
            "رايفلو شوكولاته", "عين الجمل", "طرمبة", "سويس رول ابيض",
            "سويس رول شوكولاته", "كرواسون", "غريبات", "كعك سمسم",
            "لادو هندي", "قلصات مشكل", "كب كيك شوكولاته",
            "كيك انجليزي صغير", "كيك انجليزي وسط", "معمول عادي",
            "معمول فاخر", "بسكويت قلب طبقتين", "كيس شابورة",
            "بيتي فور", "دونات منوعة", "جاتو صغير",
            "جاتو مثلث تريليتشي", "تورتة 3000", "تورتة 4000",
            "تورتة 5000", "بيتزا", "مطايب رانجيل",
            "كيك اسفنجي صغير", "كيك اسفنجي وسط",
            "بيتي فور شوكولاته", "جاتو مثلث لوتس", "تورتة ميني كيك"
    };

    final String[] ice = {
            "سطل ايسكريم شوكولاته", "سطل ايسكريم توفي",
            "سطل ايسكريم فراولة", "سطل ايسكريم كيوي",
            "سطل ايسكريم نسكافيه", "سطل ايسكريم توت",
            "سطل ايسكريم فستق", "سطل ايسكريم فانيليا",
            "سطل ايسكريم منجا", "سطل ايسكريم كراميل",
            "سطل ايسكريم سنكرس", "سطل ايسكريم كيندر بوينو",
            "سطل ايسكريم لوتس", "سطل ايسكريم اناناس",
            "سطل ايسكريم بندق", "سطل ايسكريم اوريو",
            "سطل ايسكريم كابتشينو", "سطل ايسكريم جالكسي",
            "حليب صافي 200 ملي", "حليب صافي 250 ملي",
            "حليب صافي 330 ملي", "حليب شوكولاته 200 ملي",
            "حليب فراولة 200 ملي", "عصير توت 200 ملي",
            "عصير توت 250 ملي", "عصير اناناس 200 ملي",
            "عصير اناناس 250 ملي", "شراب شعير طبيعي 330 ملي",
            "شراب شعير طبيعي 500 ملي", "حليب بالموز 200 ملي"
    };

    // =====================================
    // تشغيل التطبيق
    // =====================================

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

        testVoiceBtn = findViewById(R.id.test_voice_btn);
        testNextBtn = findViewById(R.id.test_next_btn);
        retryListenBtn = findViewById(R.id.retry_listen_btn);

        testNextBtn.setEnabled(false);
        retryListenBtn.setEnabled(false);

        if (ContextCompat.checkSelfPermission(
                this, Manifest.permission.RECORD_AUDIO)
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

        startHalawiyatBtn.setOnClickListener(
                v -> startJard("halawiyat"));

        startIceBtn.setOnClickListener(
                v -> startJard("ice"));

        testVoiceBtn.setOnClickListener(
                v -> startVoiceTest());

        testNextBtn.setOnClickListener(
                v -> nextTestAttempt());

        retryListenBtn.setOnClickListener(
                v -> retryListening());

        downloadBtn.setOnClickListener(v -> {
            resultText.setText("جاري تحميل النموذج...");
            new DownloadTask().execute(
                    "https://alphacephei.com/vosk/models/vosk-model-ar-mgb2-0.4.zip"
            );
        });

        restoreFileBtn.setOnClickListener(v -> {
            Intent intent = new Intent(Intent.ACTION_OPEN_DOCUMENT);
            intent.setType("*/*");
            intent.addCategory(Intent.CATEGORY_OPENABLE);
            intent.addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION);
            startActivityForResult(intent, 100);
        });

        restoreBtn.setOnClickListener(v -> exportPDF());
    }

    // =====================================
    // تطبيع النص العربي
    // =====================================

    String normalizeArabic(String text) {

        if (text == null) return "";

        String s = text.toLowerCase(Locale.ROOT);

        s = s.replaceAll("[\\u064B-\\u065F\\u0670]", "");
        s = s.replace("ـ", "");

        s = s.replace("أ", "ا");
        s = s.replace("إ", "ا");
        s = s.replace("آ", "ا");
        s = s.replace("ٱ", "ا");

        s = s.replace("ة", "ه");
        s = s.replace("ؤ", "و");
        s = s.replace("ئ", "ي");
        s = s.replace("ى", "ي");

        s = s.replace("٠", "0");
        s = s.replace("١", "1");
        s = s.replace("٢", "2");
        s = s.replace("٣", "3");
        s = s.replace("٤", "4");
        s = s.replace("٥", "5");
        s = s.replace("٦", "6");
        s = s.replace("٧", "7");
        s = s.replace("٨", "8");
        s = s.replace("٩", "9");

        s = s.replaceAll("[،؛,.!?؟:]+", " ");
        s = s.replaceAll("\\s+", " ");

        return s.trim();
    }

    // =====================================
    // استخراج الكلمات
    // =====================================

    Set<String> getWords(String text) {

        Set<String> words = new HashSet<>();

        String normalized = normalizeArabic(text);

        if (normalized.isEmpty()) return words;

        for (String word : normalized.split("\\s+")) {

            if (word.isEmpty()) continue;

            words.add(word);

            // مثل: وعشرين تصبح وعشرين وعشرين بدون الواو
            if (word.startsWith("و") && word.length() > 2) {
                words.add(word.substring(1));
            }
        }

        return words;
    }

    boolean hasWord(Set<String> words, String... options) {

        for (String option : options) {
            if (words.contains(normalizeArabic(option))) {
                return true;
            }
        }

        return false;
    }

    boolean hasPhrase(String text, String... phrases) {

        String padded = " " + normalizeArabic(text) + " ";

        for (String phrase : phrases) {

            String p = " " + normalizeArabic(phrase) + " ";

            if (padded.contains(p)) return true;
        }

        return false;
    }

    // =====================================
    // استخراج الرقم المفرد
    // =====================================

    int getUnit(Set<String> words) {

        if (hasWord(words,
                "واحد", "واحده", "واحدا", "وحده")) return 1;

        if (hasWord(words,
                "اثنين", "ثنين", "اثنان",
                "اثنتين", "ثنتين", "اثنتان")) return 2;

        if (hasWord(words,
                "ثلاثه", "ثلاث", "ثلاته",
                "تلاته", "تلات")) return 3;

        if (hasWord(words,
                "اربعه", "اربع", "اربعة")) return 4;

        if (hasWord(words,
                "خمسه", "خمس", "حمس", "حمسه")) return 5;

        if (hasWord(words,
                "سته", "ست", "سته")) return 6;

        if (hasWord(words,
                "سبعه", "سبع")) return 7;

        if (hasWord(words,
                "ثمانيه", "ثمان", "ثمن")) return 8;

        if (hasWord(words,
                "تسعه", "تسع")) return 9;

        if (hasWord(words,
                "صفر", "زيرو")) return 0;

        return -1;
    }

    // =====================================
    // تحويل الكلام إلى رقم أو أمر
    // =====================================

    String parseNumbersOnly(String original) {

        if (original == null || original.trim().isEmpty()) {
            return null;
        }

        String s = normalizeArabic(original);
        Set<String> words = getWords(s);

        // أوامر التخطي
        if (hasWord(words,
                "تخطي", "تجاوز", "فاضي", "فارغ",
                "مافي", "مافيش", "مابش", "مفيش")) {
            return "SKIP";
        }

        if (hasPhrase(s,
                "ما في", "ما فيش", "ما بش",
                "ما يوجد", "مافي شيء")) {
            return "SKIP";
        }

        // الرجوع
        if (hasWord(words,
                "رجوع", "ارجع", "السابق")) {
            return "BACK";
        }

        // إعادة الصنف
        if (hasWord(words,
                "كرر", "عيد", "اعد", "اعاده")) {
            return "REPEAT";
        }

        // إنهاء الجرد
        if (hasWord(words,
                "انهاء", "خلاص", "انتهينا", "انهي")) {
            return "END";
        }

        // الأرقام المكتوبة
        Matcher digitMatcher = Pattern.compile("\\d+").matcher(s);

        String digit = null;

        while (digitMatcher.find()) {
            digit = digitMatcher.group();
        }

        if (digit != null) {
            try {
                int value = Integer.parseInt(digit);

                if (value >= 0 && value <= 100) {
                    return String.valueOf(value);
                }

            } catch (Exception ignored) {}
        }

        // الكسور والنصف
        if (hasPhrase(s,
                "واحد ونص", "واحد ونصف")) return "1.5";

        if (hasPhrase(s,
                "اثنين ونص", "ثنين ونص",
                "اثنان ونصف")) return "2.5";

        if (hasPhrase(s,
                "ثلاثة ونص", "ثلاثه ونص",
                "ثلاث ونص")) return "3.5";

        if (hasPhrase(s,
                "اربعة ونص", "اربعه ونص",
                "اربع ونص")) return "4.5";

        if (hasPhrase(s,
                "خمسة ونص", "خمسه ونص",
                "خمس ونص")) return "5.5";

        if (hasPhrase(s,
                "ستة ونص", "سته ونص",
                "ست ونص")) return "6.5";

        if (hasPhrase(s,
                "سبعة ونص", "سبعه ونص",
                "سبع ونص")) return "7.5";

        if (hasPhrase(s,
                "ثمانية ونص", "ثمانيه ونص",
                "ثمان ونص")) return "8.5";

        if (hasPhrase(s,
                "تسعة ونص", "تسعه ونص",
                "تسع ونص")) return "9.5";

        // المئة
        if (hasWord(words,
                "مئة", "مائه", "ميه", "مية", "مئه")) {
            return "100";
        }

        // 11
        if (hasPhrase(s,
                "احد عشر", "احدعشر",
                "احدعش", "حدعش", "حدعشر",
                "حداشر", "احداشر")) return "11";

        // 12
        if (hasPhrase(s,
                "اثنا عشر", "اثني عشر",
                "اثناعشر", "اثنعشر",
                "اثنعش", "اثناش", "اثنيش")) return "12";

        // 13
        if (hasPhrase(s,
                "ثلاثة عشر", "ثلاثه عشر",
                "ثلاثطعش", "ثلاثتاعش",
                "ثلتعش", "تلتعش", "ثلاثتعش")) return "13";

        // 14
        if (hasPhrase(s,
                "اربعة عشر", "اربعه عشر",
                "اربعتعشر", "اربعتعش",
                "اربعتاعش")) return "14";

        // 15
        if (hasPhrase(s,
                "خمسة عشر", "خمسه عشر",
                "خمستعشر", "خمستعش",
                "خمسطعش", "خمستاعش")) return "15";

        // 16
        if (hasPhrase(s,
                "ستة عشر", "سته عشر",
                "ستعشر", "ستعش", "ستطعش")) return "16";

        // 17
        if (hasPhrase(s,
                "سبعة عشر", "سبعه عشر",
                "سبعتعشر", "سبعتعش",
                "سبعطعش")) return "17";

        // 18
        if (hasPhrase(s,
                "ثمانية عشر", "ثمانيه عشر",
                "ثمانتعش", "ثمانتاعش",
                "ثمانطعش")) return "18";

        // 19
        if (hasPhrase(s,
                "تسعة عشر", "تسعه عشر",
                "تسعتعش", "تسعطعش")) return "19";

        // العشرات
        int tens = -1;

        if (hasWord(words,
                "عشرين", "عشرون", "اشرين")) {
            tens = 20;
        } else if (hasWord(words,
                "ثلاثين", "ثلاثون", "ثلاتين", "تلاتين")) {
            tens = 30;
        } else if (hasWord(words,
                "اربعين", "اربعون")) {
            tens = 40;
        } else if (hasWord(words,
                "خمسين", "خمسون")) {
            tens = 50;
        } else if (hasWord(words,
                "ستين", "ستون")) {
            tens = 60;
        } else if (hasWord(words,
                "سبعين", "سبعون")) {
            tens = 70;
        } else if (hasWord(words,
                "ثمانين", "ثمانون")) {
            tens = 80;
        } else if (hasWord(words,
                "تسعين", "تسعون")) {
            tens = 90;
        }

        if (tens != -1) {

            int unit = getUnit(words);

            if (unit > 0) {
                return String.valueOf(tens + unit);
            }

            return String.valueOf(tens);
        }

        // الرقم عشرة
        if (hasWord(words,
                "عشرة", "عشره", "عشر")) {
            return "10";
        }

        // الأرقام المفردة
        int unit = getUnit(words);

        if (unit >= 0) {
            return String.valueOf(unit);
        }

        return null;
    }

    // =====================================
    // بدء الجرد
    // =====================================

    void startJard(String selectedMode) {

        if (testMode) stopVoiceTest();

        if (voiceRunning) {
            stopAutoVoice();
            return;
        }

        if (!hasMicrophonePermission()) return;

        File folder = getModelFolder();

        if (!folder.exists()) {
            resultText.setText(
                    "استعد نموذج Vosk من الملفات أولاً."
            );
            return;
        }

        mode = selectedMode;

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
        itemHandled = false;

        retryListenBtn.setEnabled(false);

        if (model != null) {
            speakStart();
        } else {
            resultText.setText("جاري فتح نموذج الصوت...");
            new InitTask().execute(folder.getAbsolutePath());
        }
    }

    File getModelFolder() {
        return new File(getExternalFilesDir(null), "model-ar");
    }

    boolean hasMicrophonePermission() {

        if (ContextCompat.checkSelfPermission(
                this, Manifest.permission.RECORD_AUDIO)
                == PackageManager.PERMISSION_GRANTED) {
            return true;
        }

        ActivityCompat.requestPermissions(
                this,
                new String[]{Manifest.permission.RECORD_AUDIO},
                1
        );

        Toast.makeText(
                this,
                "اسمح باستخدام الميكروفون ثم أعد المحاولة",
                Toast.LENGTH_LONG
        ).show();

        return false;
    }

    // =====================================
    // حفظ واستعادة الكميات
    // =====================================

    void loadSaved() {

        String saved = getSharedPreferences(
                "jard_" + mode, MODE_PRIVATE
        ).getString("q", "");

        if (saved.isEmpty()) return;

        String[] parts = saved.split(",", -1);

        for (int i = 0;
             i < parts.length && i < quantities.size(); i++) {

            quantities.set(i, parts[i]);
        }
    }

    void save() {

        StringBuilder sb = new StringBuilder();

        for (String q : quantities) {
            sb.append(q).append(",");
        }

        getSharedPreferences(
                "jard_" + mode, MODE_PRIVATE
        ).edit().putString("q", sb.toString()).apply();
    }

    // =====================================
    // النطق والانتقال
    // =====================================

    void speakStart() {

        String text = mode.equals("halawiyat")
                ? "بدء جرد الحلويات"
                : "بدء جرد الاسكريم";

        itemText.setText(text);
        resultText.setText("استعد لتسجيل الكميات");

        setListenerFor("START", this::beginCurrentItemStep);

        speak(text, "START");
    }

    void beginCurrentItemStep() {

        if (!voiceRunning || advanceLock) return;

        destroyRecognizer();

        itemHandled = false;
        pendingText = "";

        retryListenBtn.setEnabled(false);

        String item = items.get(index);

        itemText.setText(
                item + " (" + (index + 1) + "/" + items.size() + ")"
        );

        resultText.setText("يتم نطق اسم الصنف...");

        setListenerFor("ITEM", this::startListeningSession);

        speak(item, "ITEM");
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
                        if (wantedId.equals(id)) {
                            runOnUiThread(action);
                        }
                    }

                    @Override
                    public void onError(String id) {
                        if (wantedId.equals(id)) {
                            runOnUiThread(action);
                        }
                    }
                }
        );
    }

    void speak(String text, String id) {

        if (tts == null) return;

        try {
            tts.stop();

            tts.speak(
                    text,
                    TextToSpeech.QUEUE_FLUSH,
                    null,
                    id
            );

        } catch (Exception ignored) {}
    }

    // =====================================
    // تشغيل الاستماع
    // =====================================

    void startListeningSession() {

        if (!voiceRunning || advanceLock) return;

        destroyRecognizer();

        itemHandled = false;
        pendingText = "";

        retryListenBtn.setEnabled(true);

        try {

            recognizer = new Recognizer(model, 16000.0f);

            speechService = new SpeechService(
                    recognizer,
                    16000.0f
            );

            speechService.startListening(this);

            listening = true;

            resultText.setText(
                    "يستمع الآن...\n" +
                    "انطق الكمية بوضوح.\n" +
                    "إذا لم يسمعك اضغط إعادة الاستماع."
            );

        } catch (Exception e) {

            listening = false;

            resultText.setText(
                    "تعذر تشغيل الميكروفون: " + e.getMessage()
            );

            retryListenBtn.setEnabled(true);
        }
    }

    // =====================================
    // إعادة الاستماع
    // =====================================

    void retryListening() {

        if (testMode) {

            if (testAttemptHandled) {

                // حذف نتيجة المحاولة السابقة حتى لا تتكرر
                if (!testResults.isEmpty()) {
                    testResults.remove(testResults.size() - 1);
                }

                if (!testCorrect.isEmpty()) {
                    testCorrect.remove(testCorrect.size() - 1);
                }
            }

            pendingText = "";
            testAttemptHandled = false;

            beginTestAttempt();

            return;
        }

        if (!voiceRunning) {

            Toast.makeText(
                    this,
                    "ابدأ الجرد أولاً",
                    Toast.LENGTH_SHORT
            ).show();

            return;
        }

        if (advanceLock || itemHandled) return;

        pendingText = "";

        resultText.setText("نعيد الاستماع الآن...");

        startListeningSession();
    }

    // =====================================
    // إيقاف محرك الصوت
    // =====================================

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

        retryListenBtn.setEnabled(false);

        resultText.setText("تم إيقاف التسجيل الصوتي.");
    }

    // =====================================
    // اختبار الثلاثين رقماً
    // =====================================

    void startVoiceTest() {

        if (!hasMicrophonePermission()) return;

        if (voiceRunning) stopAutoVoice();

        destroyRecognizer();

        testMode = true;
        testIndex = 0;

        testResults.clear();
        testCorrect.clear();

        testAttemptHandled = false;
        pendingText = "";

        testNextBtn.setEnabled(false);
        retryListenBtn.setEnabled(false);

        File folder = getModelFolder();

        if (!folder.exists()) {

            testMode = false;

            resultText.setText(
                    "الموديل غير موجود. استعده أولاً."
            );

            return;
        }

        if (model != null) {

            beginTestAttempt();

        } else {

            resultText.setText("جاري تجهيز نموذج الصوت...");

            new InitTask().execute(folder.getAbsolutePath());
        }
    }

    void beginTestAttempt() {

        if (!testMode) return;

        if (testIndex >= testNumbers.length) {
            finishVoiceTest();
            return;
        }

        destroyRecognizer();

        testAttemptHandled = false;
        pendingText = "";

        int expected = testNumbers[testIndex];

        itemText.setText(
                "اختبار الصوت\nالرقم المطلوب قوله: " + expected
        );

        resultText.setText(
                "المحاولة " + (testIndex + 1) +
                " من " + testNumbers.length +
                "\nانطق الرقم بوضوح."
        );

        retryListenBtn.setEnabled(true);
        testNextBtn.setEnabled(false);

        try {

            recognizer = new Recognizer(model, 16000.0f);

            speechService = new SpeechService(
                    recognizer,
                    16000.0f
            );

            testStartTime = System.currentTimeMillis();

            speechService.startListening(this);

            listening = true;

            testTimeoutRunnable = () -> {

                if (testMode && !testAttemptHandled) {

                    recordTestAttempt(
                            pendingText,
                            parseNumbersOnly(pendingText),
                            "انتهت مهلة الاستماع"
                    );
                }
            };

            handler.postDelayed(testTimeoutRunnable, 12000);

        } catch (Exception e) {

            recordTestAttempt(
                    "",
                    null,
                    "خطأ تشغيل الصوت: " + e.getMessage()
            );
        }
    }

    void recordTestAttempt(
            String rawText,
            String parsed,
            String error) {

        if (!testMode || testAttemptHandled) return;

        testAttemptHandled = true;

        if (testTimeoutRunnable != null) {

            handler.removeCallbacks(testTimeoutRunnable);
            testTimeoutRunnable = null;
        }

        long duration =
                System.currentTimeMillis() - testStartTime;

        int expected = testNumbers[testIndex];

        boolean correct = parsed != null &&
                parsed.equals(String.valueOf(expected));

        String status;

        if (error != null) {
            status = error;
        } else if (correct) {
            status = "استخراج صحيح";
        } else {
            status = "استخراج غير صحيح";
        }

        testCorrect.add(correct);

        String row =
                "المحاولة " + (testIndex + 1) +
                " | المطلوب: " + expected +
                " | سمع: " +
                (rawText == null || rawText.isEmpty()
                        ? "لا يوجد نص" : rawText) +
                " | المستخرج: " +
                (parsed == null ? "لا يوجد" : parsed) +
                " | " + status +
                " | " + duration + "ms";

        testResults.add(row);

        destroyRecognizer();

        resultText.setText(
                "انتهت المحاولة " + (testIndex + 1) +
                "\nالمطلوب: " + expected +
                "\nالنص الذي سمعه Vosk: " +
                (rawText == null || rawText.isEmpty()
                        ? "لا يوجد" : rawText) +
                "\nالرقم المستخرج: " +
                (parsed == null ? "لا يوجد" : parsed) +
                "\nالنتيجة: " + status +
                "\nالمدة: " + duration + " مللي ثانية" +
                "\n\nيمكنك إعادة الاستماع أو الانتقال للمحاولة التالية."
        );

        retryListenBtn.setEnabled(true);
        testNextBtn.setEnabled(true);
    }

    void nextTestAttempt() {

        if (!testMode) return;

        if (!testAttemptHandled) {

            recordTestAttempt(
                    pendingText,
                    parseNumbersOnly(pendingText),
                    "تم تجاوز المحاولة"
            );
        }

        testIndex++;

        if (testIndex >= testNumbers.length) {

            finishVoiceTest();

        } else {

            beginTestAttempt();
        }
    }

    void finishVoiceTest() {

        testMode = false;

        destroyRecognizer();

        testNextBtn.setEnabled(false);
        retryListenBtn.setEnabled(false);

        int correct = 0;

        for (Boolean value : testCorrect) {
            if (value) correct++;
        }

        int total = testCorrect.size();

        StringBuilder report = new StringBuilder();

        report.append("انتهى اختبار الصوت\n");

        report.append("عدد المحاولات: ")
                .append(total).append("/30\n");

        report.append("الاستخراج الصحيح: ")
                .append(correct).append("\n");

        report.append("غير الصحيح أو الفاشل: ")
                .append(total - correct).append("\n\n");

        report.append("تفاصيل المحاولات:\n\n");

        for (String row : testResults) {
            report.append(row).append("\n");
        }

        itemText.setText("نتيجة اختبار دقة الصوت");
        resultText.setText(report.toString());

        Toast.makeText(
                this,
                "انتهى الاختبار",
                Toast.LENGTH_LONG
        ).show();
    }

    void stopVoiceTest() {

        testMode = false;
        testAttemptHandled = true;

        destroyRecognizer();

        testNextBtn.setEnabled(false);
        retryListenBtn.setEnabled(false);
    }

    // =====================================
    // نتائج التعرف الصوتي
    // =====================================

    @Override
    public void onPartialResult(String hyp) {

        try {

            String text = new JSONObject(hyp).optString(
                    "partial", ""
            );

            if (text.isEmpty()) return;

            pendingText = text;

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

            resultText.setText(
                    "سمع مؤقتاً: " + text +
                    "\nإذا لم يكن صحيحاً اضغط إعادة الاستماع."
            );

        } catch (Exception ignored) {}
    }

    @Override
    public void onResult(String hyp) {
        processFinalText(hyp);
    }

    @Override
    public void onFinalResult(String hyp) {
        processFinalText(hyp);
    }

    void processFinalText(String hyp) {

        try {

            JSONObject object = new JSONObject(hyp);

            String text = object.optString("text", "");

            if (text.isEmpty()) return;

            if (testMode) {

                if (testAttemptHandled) return;

                String detected = parseNumbersOnly(text);

                recordTestAttempt(text, detected, null);

                return;
            }

            if (!voiceRunning || advanceLock || itemHandled) return;

            String detected = parseNumbersOnly(text);

            if (detected == null) {

                destroyRecognizer();

                resultText.setText(
                        "سمعت: " + text +
                        "\nلكن لم أتعرف على الكمية." +
                        "\nاضغط إعادة الاستماع وحاول مرة أخرى."
                );

                retryListenBtn.setEnabled(true);

                return;
            }

            itemHandled = true;
            advanceLock = true;

            retryListenBtn.setEnabled(false);

            destroyRecognizer();

            applyRecognizedValue(detected);

        } catch (Exception ignored) {}
    }

    // =====================================
    // تنفيذ الرقم أو الأمر
    // =====================================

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

            resultText.setText(
                    "تم إنهاء الجرد وحفظ الكميات."
            );

            return;
        }

        quantities.set(index, detected);

        save();

        resultText.setText(
                "تم تسجيل: " + detected +
                "\nالصنف: " + items.get(index)
        );

        setListenerFor(
                "CONFIRM",
                this::moveNextAfterSave
        );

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

            stopAutoVoice();

            speak("تم حفظ المتوفر كاملا", "DONE");

            resultText.setText(
                    "اكتمل الجرد وتم حفظ الكميات."
            );
        }
    }

    // =====================================
    // أخطاء ومهلة الاستماع
    // =====================================

    @Override
    public void onError(Exception e) {

        if (testMode) {

            recordTestAttempt(
                    pendingText,
                    parseNumbersOnly(pendingText),
                    "خطأ في التعرف الصوتي"
            );

            return;
        }

        if (!voiceRunning || advanceLock || itemHandled) return;

        destroyRecognizer();

        resultText.setText(
                "حدث خطأ في الاستماع.\nاضغط إعادة الاستماع."
        );

        retryListenBtn.setEnabled(true);
    }

    @Override
    public void onTimeout() {

        if (testMode) {

            recordTestAttempt(
                    pendingText,
                    parseNumbersOnly(pendingText),
                    "انتهت مهلة الاستماع"
            );

            return;
        }

        if (!voiceRunning || advanceLock || itemHandled) return;

        destroyRecognizer();

        resultText.setText(
                "لم أسمع كمية واضحة.\n" +
                "اضغط إعادة الاستماع لتكرار المحاولة."
        );

        retryListenBtn.setEnabled(true);
    }

    // =====================================
    // تحميل نموذج Vosk
    // =====================================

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

                resultText.setText(
                        "فشل فتح الموديل. تحقق من مجلد model-ar."
                );

                testMode = false;
                voiceRunning = false;

                retryListenBtn.setEnabled(false);
                testNextBtn.setEnabled(false);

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

    // =====================================
    // استعادة النموذج من ZIP
    // =====================================

    @Override
    protected void onActivityResult(
            int requestCode,
            int resultCode,
            Intent data) {

        super.onActivityResult(requestCode, resultCode, data);

        if (requestCode != 100 ||
                resultCode != RESULT_OK ||
                data == null) return;

        resultText.setText("جاري استعادة النموذج...");

        final android.net.Uri uri = data.getData();

        new Thread(() -> {

            try {

                InputStream input =
                        getContentResolver().openInputStream(uri);

                if (input == null) {
                    throw new Exception("تعذر فتح الملف");
                }

                File outDir = getModelFolder();

                if (!outDir.exists()) outDir.mkdirs();

                ZipInputStream zin = new ZipInputStream(input);

                ZipEntry entry;

                byte[] buffer = new byte[8192];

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

                    File parent = file.getParentFile();

                    if (parent != null) parent.mkdirs();

                    FileOutputStream output =
                            new FileOutputStream(file);

                    int len;

                    while ((len = zin.read(buffer)) > 0) {
                        output.write(buffer, 0, len);
                    }

                    output.close();
                }

                zin.close();

                runOnUiThread(() -> {

                    resultText.setText(
                            "تمت استعادة النموذج. يمكنك بدء الاختبار."
                    );

                    speak("تمت استعادة النموذج", "DONE");
                });

            } catch (Exception e) {

                runOnUiThread(() ->
                        resultText.setText(
                                "فشلت الاستعادة: " + e.getMessage()
                        )
                );
            }

        }).start();
    }

    // =====================================
    // تحميل النموذج من الإنترنت
    // =====================================

    class DownloadTask extends AsyncTask<String, Integer, Boolean> {

        protected Boolean doInBackground(String... urls) {

            File zipFile = new File(
                    getExternalFilesDir(null),
                    "model.zip"
            );

            try {

                File outDir = getModelFolder();

                if (!outDir.exists()) outDir.mkdirs();

                java.net.URLConnection connection =
                        new URL(urls[0]).openConnection();

                connection.setConnectTimeout(30000);
                connection.setReadTimeout(60000);

                int total = connection.getContentLength();

                InputStream input = connection.getInputStream();

                FileOutputStream output =
                        new FileOutputStream(zipFile);

                byte[] buffer = new byte[8192];

                int len;
                long downloaded = 0;

                while ((len = input.read(buffer)) > 0) {

                    output.write(buffer, 0, len);

                    downloaded += len;

                    if (total > 0) {
                        publishProgress(
                                (int) (downloaded * 100 / total)
                        );
                    }
                }

                output.close();
                input.close();

                ZipInputStream zin = new ZipInputStream(
                        new FileInputStream(zipFile)
                );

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

                    File parent = file.getParentFile();

                    if (parent != null) parent.mkdirs();

                    FileOutputStream fo =
                            new FileOutputStream(file);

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

        protected void onProgressUpdate(Integer... values) {

            resultText.setText(
                    "جاري التحميل... " + values[0] + "%"
            );
        }

        protected void onPostExecute(Boolean success) {

            resultText.setText(
                    success
                            ? "تم تحميل النموذج بنجاح."
                            : "فشل التحميل."
            );

            if (success) {
                speak("تم تحميل النموذج", "DONE");
            }
        }
    }

    // =====================================
    // تصدير PDF
    // =====================================

    void exportPDF() {

        try {

            PdfDocument doc = new PdfDocument();

            Paint paint = new Paint(Paint.ANTI_ALIAS_FLAG);

            paint.setTextSize(14);
            paint.setTextAlign(Paint.Align.RIGHT);

            PdfDocument.PageInfo info =
                    new PdfDocument.PageInfo.Builder(
                            595, 842, 1
                    ).create();

            PdfDocument.Page page = doc.startPage(info);

            Canvas canvas = page.getCanvas();

            int y = 60;

            canvas.drawText(
                    "متوفر أصناف الحلويات والاسكريم لفرع صدام",
                    500, y, paint
            );

            y += 30;

            canvas.drawText(
                    "م | بيان الصنف | المتوفر",
                    500, y, paint
            );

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
                        (i + 1) + " | " +
                        all.get(i) + " | " + quantity,
                        500, y, paint
                );

                y += 18;
            }

            doc.finishPage(page);

            File downloads =
                    Environment.getExternalStoragePublicDirectory(
                            Environment.DIRECTORY_DOWNLOADS
                    );

            if (!downloads.exists()) downloads.mkdirs();

            File file = new File(
                    downloads,
                    "جرد_صدام.pdf"
            );

            FileOutputStream output =
                    new FileOutputStream(file);

            doc.writeTo(output);

            output.close();

            doc.close();

            Toast.makeText(
                    this,
                    "تم حفظ PDF في التنزيلات",
                    Toast.LENGTH_LONG
            ).show();

        } catch (Exception e) {

            Toast.makeText(
                    this,
                    "خطأ PDF: " + e.getMessage(),
                    Toast.LENGTH_LONG
            ).show();
        }
    }

    // =====================================
    // إغلاق التطبيق
    // =====================================

    @Override
    protected void onDestroy() {

        stopVoiceTest();
        stopAutoVoice();

        if (tts != null) {

            try {
                tts.stop();
                tts.shutdown();
            } catch (Exception ignored) {}
        }

        if (model != null) {

            try {
                model.close();
            } catch (Exception ignored) {}
        }

        super.onDestroy();
    }
}
