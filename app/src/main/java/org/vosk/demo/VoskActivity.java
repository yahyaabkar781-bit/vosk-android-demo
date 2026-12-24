package org.vosk.demo;

import android.Manifest;
import android.content.Intent;
import android.content.pm.PackageManager;
import android.graphics.Canvas;
import android.graphics.Paint;
import android.graphics.pdf.PdfDocument;
import android.os.AsyncTask;
import android.os.Bundle;
import android.os.Environment;
import android.os.Handler;
import android.os.Looper;
import android.widget.Button;
import android.widget.TextView;
import android.widget.Toast;

import androidx.appcompat.app.AppCompatActivity;
import androidx.core.app.ActivityCompat;
import androidx.core.content.ContextCompat;

import org.json.JSONObject;
import org.vosk.Model;
import org.vosk.Recognizer;
import org.vosk.android.RecognitionListener;
import org.vosk.android.SpeechService;

import java.io.File;
import java.io.FileInputStream;
import java.io.FileOutputStream;
import java.io.InputStream;
import java.net.URL;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Set;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import java.util.zip.ZipEntry;
import java.util.zip.ZipInputStream;

public class VoskActivity extends AppCompatActivity implements RecognitionListener {

    private static final int REQUEST_MIC = 1;
    private static final int REQUEST_MODEL_FILE = 100;

    private TextView itemText, resultText;
    private Button startHalawiyatBtn, startIceBtn;
    private Button downloadBtn, restoreFileBtn, restoreBtn;
    private Button testVoiceBtn, testNextBtn, retryListenBtn;

    private Model model;
    private SpeechService speechService;
    private Recognizer recognizer;

    private boolean voiceRunning = false;
    private boolean advanceLock = false;
    private boolean itemHandled = false;
    private boolean listening = false;

    private boolean testMode = false;
    private boolean testAttemptHandled = false;
    private boolean modelLoading = false;

    private int testIndex = 0;
    private int index = 0;
    private long testStartTime = 0;

    private String mode = "halawiyat";
    private String pendingText = "";
    private String lastAcceptedText = "";
    private long lastAcceptedAt = 0;

    private final Handler handler = new Handler(Looper.getMainLooper());
    private Runnable testTimeoutRunnable;

    private final int[] testNumbers = {
            1, 2, 3, 4, 5, 6, 7, 8, 9, 10,
            11, 12, 13, 14, 15, 16, 17, 18, 19, 20,
            21, 25, 30, 35, 40, 44, 50, 60, 75, 100
    };

    private final List<String> testResults = new ArrayList<>();
    private final List<Boolean> testCorrect = new ArrayList<>();
    private final List<String> items = new ArrayList<>();
    private final List<String> quantities = new ArrayList<>();

    private final String[] halawiyat = {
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

    private final String[] ice = {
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

        if (!hasMicrophonePermission()) {
            ActivityCompat.requestPermissions(this,
                    new String[]{Manifest.permission.RECORD_AUDIO}, REQUEST_MIC);
        }

        itemText.setText("جرد فرع صدام");
        resultText.setText("اختر: حلويات أو آيسكريم");

        startHalawiyatBtn.setOnClickListener(v -> startJard("halawiyat"));
        startIceBtn.setOnClickListener(v -> startJard("ice"));
        testVoiceBtn.setOnClickListener(v -> startVoiceTest());
        testNextBtn.setOnClickListener(v -> nextTestAttempt());
        retryListenBtn.setOnClickListener(v -> retryListening());

        downloadBtn.setOnClickListener(v -> {
            resultText.setText("جاري تحميل النموذج...");
            new DownloadTask().execute(
                    "https://alphacephei.com/vosk/models/vosk-model-ar-mgb2-0.4.zip");
        });

        restoreFileBtn.setOnClickListener(v -> {
            Intent intent = new Intent(Intent.ACTION_OPEN_DOCUMENT);
            intent.setType("*/*");
            intent.addCategory(Intent.CATEGORY_OPENABLE);
            intent.addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION);
            startActivityForResult(intent, REQUEST_MODEL_FILE);
        });

        restoreBtn.setOnClickListener(v -> exportPDF());
    }

    // Arabic normalization and number parsing
    private String normalizeArabic(String text) {
        if (text == null) return "";
        String s = text.toLowerCase(Locale.ROOT);
        s = s.replaceAll("[\\u064B-\\u065F\\u0670]", "").replace("ـ", "");
        s = s.replace("أ", "ا").replace("إ", "ا").replace("آ", "ا")
                .replace("ٱ", "ا").replace("ة", "ه").replace("ؤ", "و")
                .replace("ئ", "ي").replace("ى", "ي");
        s = s.replace("٠", "0").replace("١", "1").replace("٢", "2")
                .replace("٣", "3").replace("٤", "4").replace("٥", "5")
                .replace("٦", "6").replace("٧", "7").replace("٨", "8")
                .replace("٩", "9");
        s = s.replaceAll("[،؛,.!?؟:]+", " ");
        return s.replaceAll("\\s+", " ").trim();
    }

    private Set<String> getWords(String text) {
        Set<String> words = new HashSet<>();
        String normalized = normalizeArabic(text);
        if (normalized.isEmpty()) return words;
        for (String word : normalized.split("\\s+")) {
            if (!word.isEmpty()) {
                words.add(word);
                if (word.startsWith("و") && word.length() > 2) {
                    words.add(word.substring(1));
                }
            }
        }
        return words;
    }

    private boolean hasWord(Set<String> words, String... options) {
        for (String option : options) {
            if (words.contains(normalizeArabic(option))) return true;
        }
        return false;
    }

    private boolean hasPhrase(String text, String... phrases) {
        String padded = " " + normalizeArabic(text) + " ";
        for (String phrase : phrases) {
            if (padded.contains(" " + normalizeArabic(phrase) + " ")) return true;
        }
        return false;
    }

    private int getUnit(Set<String> words) {
        if (hasWord(words, "واحد", "واحده", "واحدا", "وحده")) return 1;
        if (hasWord(words, "اثنين", "ثنين", "اثنان", "اثنتين", "ثنتين", "اثنتان")) return 2;
        if (hasWord(words, "ثلاثه", "ثلاث", "ثلاته", "تلاته", "تلات")) return 3;
        if (hasWord(words, "اربعه", "اربع")) return 4;
        if (hasWord(words, "خمسه", "خمس", "حمس", "حمسه")) return 5;
        if (hasWord(words, "سته", "ست")) return 6;
        if (hasWord(words, "سبعه", "سبع")) return 7;
        if (hasWord(words, "ثمانيه", "ثمان", "ثمن")) return 8;
        if (hasWord(words, "تسعه", "تسع")) return 9;
        if (hasWord(words, "صفر", "زيرو")) return 0;
        return -1;
    }

    /*
     * Conservative parser:
     * - Accepts a numeric transcript only when it contains digits alone.
     * - For spoken numbers, rejects unrelated words instead of extracting a
     *   number from a longer sentence.
     */
    private String parseNumbersOnly(String original) {
        if (original == null || original.trim().isEmpty()) return null;
        String s = normalizeArabic(original);
        if (s.isEmpty()) return null;

        if (isCommand(s, "تخطي", "تجاوز", "فاضي", "فارغ", "مافي", "مافيش",
                "مابش", "مفيش", "ما في", "ما فيش", "ما بش", "ما يوجد", "مافي شيء"))
            return "SKIP";
        if (isCommand(s, "رجوع", "ارجع", "السابق")) return "BACK";
        if (isCommand(s, "كرر", "عيد", "اعد", "اعاده")) return "REPEAT";
        if (isCommand(s, "انهاء", "خلاص", "انتهينا", "انهي")) return "END";

        Matcher digitMatcher = Pattern.compile("\\d+").matcher(s);
        if (digitMatcher.matches()) {
            try {
                int value = Integer.parseInt(s);
                return value <= 100 ? String.valueOf(value) : null;
            } catch (Exception ignored) {
                return null;
            }
        }

        // Reject digits mixed with other text. This prevents taking the last
        // accidental number from an unrelated phrase.
        if (Pattern.compile("\\d").matcher(s).find()) return null;

        Set<String> words = getWords(s);

        // Half quantities
        String half = parseHalf(s);
        if (half != null) return half;

        // Spoken numbers 11-19
        String[][] teens = {
                {"11", "احد عشر", "احدعشر", "احدعش", "حدعش", "حدعشر", "حداشر", "احداشر"},
                {"12", "اثنا عشر", "اثني عشر", "اثناعشر", "اثنعشر", "اثنعش", "اثناش", "اثنيش"},
                {"13", "ثلاثة عشر", "ثلاثه عشر", "ثلاثطعش", "ثلاثتاعش", "ثلتعش", "تلتعش", "ثلاثتعش"},
                {"14", "اربعة عشر", "اربعه عشر", "اربعتعشر", "اربعتعش", "اربعتاعش"},
                {"15", "خمسة عشر", "خمسه عشر", "خمستعشر", "خمستعش", "خمسطعش", "خمستاعش"},
                {"16", "ستة عشر", "سته عشر", "ستعشر", "ستعش", "ستطعش"},
                {"17", "سبعة عشر", "سبعه عشر", "سبعتعشر", "سبعتعش", "سبعطعش"},
                {"18", "ثمانية عشر", "ثمانيه عشر", "ثمانتعش", "ثمانتاعش", "ثمانطعش"},
                {"19", "تسعة عشر", "تسعه عشر", "تسعتعش", "تسعطعش"}
        };
        for (String[] teen : teens) {
            String[] phrases = Arrays.copyOfRange(teen, 1, teen.length);
            if (hasPhrase(s, phrases)) return teen[0];
        }

        if (hasWord(words, "مئة", "مائه", "ميه", "مية", "مئه") && words.size() == 1)
            return "100";

        int tens = -1;
        if (hasWord(words, "عشرين", "عشرون", "اشرين")) tens = 20;
        else if (hasWord(words, "ثلاثين", "ثلاثون", "ثلاتين", "تلاتين")) tens = 30;
        else if (hasWord(words, "اربعين", "اربعون")) tens = 40;
        else if (hasWord(words, "خمسين", "خمسون")) tens = 50;
        else if (hasWord(words, "ستين", "ستون")) tens = 60;
        else if (hasWord(words, "سبعين", "سبعون")) tens = 70;
        else if (hasWord(words, "ثمانين", "ثمانون")) tens = 80;
        else if (hasWord(words, "تسعين", "تسعون")) tens = 90;

        if (tens != -1) {
            int unit = getUnit(words);
            if (unit > 0) return words.size() <= 2 ? String.valueOf(tens + unit) : null;
            return words.size() == 1 ? String.valueOf(tens) : null;
        }

        if (hasWord(words, "عشرة", "عشره", "عشر") && words.size() == 1) return "10";

        int unit = getUnit(words);
        if (unit >= 0 && words.size() == 1) return String.valueOf(unit);

        return null;
    }

    private boolean isCommand(String text, String... commands) {
        for (String command : commands) {
            if (text.equals(normalizeArabic(command))) return true;
        }
        return false;
    }

    private String parseHalf(String s) {
        String[][] halves = {
                {"1.5", "واحد ونص", "واحد ونصف"},
                {"2.5", "اثنين ونص", "ثنين ونص", "اثنان ونصف"},
                {"3.5", "ثلاثة ونص", "ثلاثه ونص", "ثلاث ونص"},
                {"4.5", "اربعة ونص", "اربعه ونص", "اربع ونص"},
                {"5.5", "خمسة ونص", "خمسه ونص", "خمس ونص"},
                {"6.5", "ستة ونص", "سته ونص", "ست ونص"},
                {"7.5", "سبعة ونص", "سبعه ونص", "سبع ونص"},
                {"8.5", "ثمانية ونص", "ثمانيه ونص", "ثمان ونص"},
                {"9.5", "تسعة ونص", "تسعه ونص", "تسع ونص"}
        };
        for (String[] item : halves) {
            for (int i = 1; i < item.length; i++) {
                if (s.equals(normalizeArabic(item[i]))) return item[0];
            }
        }
        return null;
    }

    // Inventory start and model
    private void startJard(String selectedMode) {
        if (testMode) stopVoiceTest();
        if (voiceRunning) {
            stopAutoVoice();
            return;
        }
        if (!hasMicrophonePermission()) return;

        File folder = getModelFolder();
        if (!isModelFolderReady(folder)) {
            resultText.setText("نموذج Vosk غير جاهز. استعد النموذج من الملفات أولاً.");
            return;
        }

        mode = selectedMode;
        items.clear();
        quantities.clear();
        items.addAll(Arrays.asList(mode.equals("halawiyat") ? halawiyat : ice));
        for (int i = 0; i < items.size(); i++) quantities.add("");
        loadSaved();

        index = 0;
        voiceRunning = true;
        advanceLock = false;
        itemHandled = false;
        retryListenBtn.setEnabled(false);

        if (model != null) {
            beginCurrentItemStep();
        } else {
            resultText.setText("جاري فتح نموذج الصوت...");
            loadModel(folder);
        }
    }

    private File getModelFolder() {
        return new File(getExternalFilesDir(null), "model-ar");
    }

    private boolean isModelFolderReady(File folder) {
        if (folder == null || !folder.isDirectory()) return false;
        File am = new File(folder, "am");
        File conf = new File(folder, "conf");
        File graph = new File(folder, "graph");
        return am.exists() && conf.exists() && graph.exists();
    }

    private boolean hasMicrophonePermission() {
        return ContextCompat.checkSelfPermission(this, Manifest.permission.RECORD_AUDIO)
                == PackageManager.PERMISSION_GRANTED;
    }

    @Override
    public void onRequestPermissionsResult(int requestCode, String[] permissions, int[] grantResults) {
        super.onRequestPermissionsResult(requestCode, permissions, grantResults);
        if (requestCode == REQUEST_MIC && grantResults.length > 0
                && grantResults[0] != PackageManager.PERMISSION_GRANTED) {
            Toast.makeText(this, "يلزم السماح بالميكروفون لتشغيل الجرد الصوتي", Toast.LENGTH_LONG).show();
        }
    }

    private void loadModel(File folder) {
        if (modelLoading) return;
        modelLoading = true;
        new InitTask().execute(folder.getAbsolutePath());
    }

    private void loadSaved() {
        String saved = getSharedPreferences("jard_" + mode, MODE_PRIVATE)
                .getString("q", "");
        if (saved.isEmpty()) return;
        String[] parts = saved.split(",", -1);
        for (int i = 0; i < parts.length && i < quantities.size(); i++) {
            quantities.set(i, parts[i]);
        }
    }

    private void save() {
        StringBuilder sb = new StringBuilder();
        for (String q : quantities) sb.append(q).append(",");
        getSharedPreferences("jard_" + mode, MODE_PRIVATE)
                .edit().putString("q", sb.toString()).apply();
    }

    // Display item, then listen immediately. No TTS is used.
    private void beginCurrentItemStep() {
        if (!voiceRunning || advanceLock) return;
        destroyRecognizer();
        itemHandled = false;
        pendingText = "";
        retryListenBtn.setEnabled(true);

        if (index < 0 || index >= items.size()) {
            finishInventory();
            return;
        }

        itemText.setText(items.get(index) + " (" + (index + 1) + "/" + items.size() + ")");
        resultText.setText("استمع الآن: انطق الكمية فقط.");
        startListeningSession();
    }

    private void startListeningSession() {
        if ((!voiceRunning && !testMode) || advanceLock) return;
        destroyRecognizer();
        if (model == null) {
            resultText.setText("نموذج الصوت غير محمّل.");
            return;
        }
        try {
            recognizer = new Recognizer(model, 16000.0f);
            speechService = new SpeechService(recognizer, 16000.0f);
            speechService.startListening(this);
            listening = true;
            retryListenBtn.setEnabled(true);
            if (!testMode) resultText.setText("يستمع الآن... انطق الكمية فقط.");
        } catch (Exception e) {
            listening = false;
            resultText.setText("تعذر تشغيل الميكروفون: " + e.getMessage());
            retryListenBtn.setEnabled(true);
        }
    }

    private void retryListening() {
        if (testMode) {
            if (testAttemptHandled) {
                if (!testResults.isEmpty()) testResults.remove(testResults.size() - 1);
                if (!testCorrect.isEmpty()) testCorrect.remove(testCorrect.size() - 1);
            }
            pendingText = "";
            testAttemptHandled = false;
            beginTestAttempt();
            return;
        }
        if (!voiceRunning) {
            Toast.makeText(this, "ابدأ الجرد أولاً", Toast.LENGTH_SHORT).show();
            return;
        }
        if (advanceLock || itemHandled) return;
        pendingText = "";
        resultText.setText("نعيد الاستماع الآن...");
        startListeningSession();
    }

    private void destroyRecognizer() {
        if (testTimeoutRunnable != null) {
            handler.removeCallbacks(testTimeoutRunnable);
            testTimeoutRunnable = null;
        }
        if (speechService != null) {
            try { speechService.stop(); } catch (Exception ignored) {}
            speechService = null;
        }
        if (recognizer != null) {
            try { recognizer.close(); } catch (Exception ignored) {}
            recognizer = null;
        }
        listening = false;
    }

    private void stopAutoVoice() {
        voiceRunning = false;
        advanceLock = false;
        itemHandled = false;
        destroyRecognizer();
        retryListenBtn.setEnabled(false);
        resultText.setText("تم إيقاف الجرد الصوتي.");
    }

    private void finishInventory() {
        stopAutoVoice();
        itemText.setText("اكتمل الجرد");
        resultText.setText("اكتمل الجرد وتم حفظ الكميات.");
    }

    // Voice test
    private void startVoiceTest() {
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
        if (!isModelFolderReady(folder)) {
            testMode = false;
            resultText.setText("النموذج غير موجود أو غير مكتمل. استعده أولاً.");
            return;
        }
        if (model != null) beginTestAttempt();
        else {
            resultText.setText("جاري تجهيز نموذج الصوت...");
            loadModel(folder);
        }
    }

    private void beginTestAttempt() {
        if (!testMode) return;
        if (testIndex >= testNumbers.length) {
            finishVoiceTest();
            return;
        }
        destroyRecognizer();
        testAttemptHandled = false;
        pendingText = "";
        int expected = testNumbers[testIndex];
        itemText.setText("اختبار الصوت\nالرقم المطلوب قوله: " + expected);
        resultText.setText("المحاولة " + (testIndex + 1) + " من " + testNumbers.length
                + "\nانطق الرقم بوضوح.");
        retryListenBtn.setEnabled(true);
        testNextBtn.setEnabled(false);

        try {
            recognizer = new Recognizer(model, 16000.0f);
            speechService = new SpeechService(recognizer, 16000.0f);
            testStartTime = System.currentTimeMillis();
            speechService.startListening(this);
            listening = true;
            testTimeoutRunnable = () -> {
                if (testMode && !testAttemptHandled) {
                    recordTestAttempt(pendingText, parseNumbersOnly(pendingText), "انتهت مهلة الاستماع");
                }
            };
            handler.postDelayed(testTimeoutRunnable, 12000);
        } catch (Exception e) {
            recordTestAttempt("", null, "خطأ تشغيل الصوت: " + e.getMessage());
        }
    }

    private void recordTestAttempt(String rawText, String parsed, String error) {
        if (!testMode || testAttemptHandled) return;
        testAttemptHandled = true;
        if (testTimeoutRunnable != null) {
            handler.removeCallbacks(testTimeoutRunnable);
            testTimeoutRunnable = null;
        }
        long duration = System.currentTimeMillis() - testStartTime;
        int expected = testNumbers[testIndex];
        boolean correct = parsed != null && parsed.equals(String.valueOf(expected));
        String status = error != null ? error : (correct ? "استخراج صحيح" : "استخراج غير صحيح");
        testCorrect.add(correct);
        String row = "المحاولة " + (testIndex + 1) + " | المطلوب: " + expected
                + " | سمع: " + (rawText == null || rawText.isEmpty() ? "لا يوجد نص" : rawText)
                + " | المستخرج: " + (parsed == null ? "لا يوجد" : parsed)
                + " | " + status + " | " + duration + "ms";
        testResults.add(row);
        destroyRecognizer();
        resultText.setText("انتهت المحاولة " + (testIndex + 1)
                + "\nالمطلوب: " + expected
                + "\nالنص الذي سمعه Vosk: " + (rawText == null || rawText.isEmpty() ? "لا يوجد" : rawText)
                + "\nالرقم المستخرج: " + (parsed == null ? "لا يوجد" : parsed)
                + "\nالنتيجة: " + status
                + "\nالمدة: " + duration + " مللي ثانية"
                + "\n\nيمكنك إعادة الاستماع أو الانتقال للمحاولة التالية.");
        retryListenBtn.setEnabled(true);
        testNextBtn.setEnabled(true);
    }

    private void nextTestAttempt() {
        if (!testMode) return;
        if (!testAttemptHandled) {
            recordTestAttempt(pendingText, parseNumbersOnly(pendingText), "تم تجاوز المحاولة");
        }
        testIndex++;
        if (testIndex >= testNumbers.length) finishVoiceTest();
        else beginTestAttempt();
    }

    private void finishVoiceTest() {
        testMode = false;
        destroyRecognizer();
        testNextBtn.setEnabled(false);
        retryListenBtn.setEnabled(false);
        int correct = 0;
        for (Boolean value : testCorrect) if (value) correct++;
        int total = testCorrect.size();
        StringBuilder report = new StringBuilder();
        report.append("انتهى اختبار الصوت\nعدد المحاولات: ").append(total).append("/30\n")
                .append("الاستخراج الصحيح: ").append(correct).append("\n")
                .append("غير الصحيح أو الفاشل: ").append(total - correct).append("\n\n")
                .append("تفاصيل المحاولات:\n\n");
        for (String row : testResults) report.append(row).append("\n");
        itemText.setText("نتيجة اختبار دقة الصوت");
        resultText.setText(report.toString());
        Toast.makeText(this, "انتهى الاختبار", Toast.LENGTH_LONG).show();
    }

    private void stopVoiceTest() {
        testMode = false;
        testAttemptHandled = true;
        destroyRecognizer();
        testNextBtn.setEnabled(false);
        retryListenBtn.setEnabled(false);
    }

    // Vosk callbacks
    @Override
    public void onPartialResult(String hyp) {
        try {
            String text = new JSONObject(hyp).optString("partial", "");
            if (text.isEmpty()) return;
            pendingText = text;
            if (testMode) {
                if (!testAttemptHandled) resultText.setText("النص الذي يسمعه Vosk:\n" + text + "\n\nواصل نطق الرقم...");
                return;
            }
            if (!voiceRunning || advanceLock || itemHandled) return;
            resultText.setText("سمع مؤقتاً: " + text + "\nإذا لم يكن صحيحاً اضغط إعادة الاستماع.");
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

    private void processFinalText(String hyp) {
        try {
            JSONObject object = new JSONObject(hyp);
            String text = object.optString("text", "").trim();
            if (text.isEmpty()) return;

            if (testMode) {
                if (testAttemptHandled) return;
                recordTestAttempt(text, parseNumbersOnly(text), null);
                return;
            }
            if (!voiceRunning || advanceLock || itemHandled) return;

            // Vosk may deliver the same final phrase through more than one callback.
            // Ignore an identical duplicate arriving immediately after the first one.
            long now = System.currentTimeMillis();
            if (text.equals(lastAcceptedText) && now - lastAcceptedAt < 1800) return;

            String detected = parseNumbersOnly(text);
            if (detected == null) {
                destroyRecognizer();
                resultText.setText("سمعت: " + text
                        + "\nلم أتعرف على كمية مؤكدة. انطق الرقم فقط ثم أعد الاستماع.");
                retryListenBtn.setEnabled(true);
                return;
            }

            lastAcceptedText = text;
            lastAcceptedAt = now;
            itemHandled = true;
            advanceLock = true;
            retryListenBtn.setEnabled(false);
            destroyRecognizer();
            applyRecognizedValue(detected);
        } catch (Exception ignored) {}
    }

    private void applyRecognizedValue(String detected) {
        if ("SKIP".equals(detected)) {
            quantities.set(index, "");
            save();
            moveNextAfterSave();
            return;
        }
        if ("BACK".equals(detected)) {
            if (index > 0) index--;
            advanceLock = false;
            itemHandled = false;
            beginCurrentItemStep();
            return;
        }
        if ("REPEAT".equals(detected)) {
            advanceLock = false;
            itemHandled = false;
            beginCurrentItemStep();
            return;
        }
        if ("END".equals(detected)) {
            finishInventory();
            return;
        }

        quantities.set(index, detected);
        save();
        resultText.setText("تم تسجيل: " + detected + "\nالصنف: " + items.get(index));
        moveNextAfterSave();
    }

    private void moveNextAfterSave() {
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
            finishInventory();
        }
    }

    @Override
    public void onError(Exception e) {
        if (testMode) {
            recordTestAttempt(pendingText, parseNumbersOnly(pendingText), "خطأ في التعرف الصوتي");
            return;
        }
        if (!voiceRunning || advanceLock || itemHandled) return;
        destroyRecognizer();
        resultText.setText("حدث خطأ في الاستماع.\nاضغط إعادة الاستماع.");
        retryListenBtn.setEnabled(true);
    }

    @Override
    public void onTimeout() {
        if (testMode) {
            recordTestAttempt(pendingText, parseNumbersOnly(pendingText), "انتهت مهلة الاستماع");
            return;
        }
        if (!voiceRunning || advanceLock || itemHandled) return;
        destroyRecognizer();
        resultText.setText("لم أسمع كمية واضحة.\nاضغط إعادة الاستماع لتكرار المحاولة.");
        retryListenBtn.setEnabled(true);
    }

    // Load Vosk model
    private class InitTask extends AsyncTask<String, Void, Model> {
        @Override
        protected Model doInBackground(String... paths) {
            try {
                return new Model(paths[0]);
            } catch (Exception e) {
                return null;
            }
        }

        @Override
        protected void onPostExecute(Model loadedModel) {
            modelLoading = false;
            if (loadedModel == null) {
                resultText.setText("فشل فتح الموديل. تحقق من مجلد model-ar.");
                testMode = false;
                voiceRunning = false;
                retryListenBtn.setEnabled(false);
                testNextBtn.setEnabled(false);
                return;
            }
            model = loadedModel;
            if (testMode) beginTestAttempt();
            else if (voiceRunning) beginCurrentItemStep();
        }
    }

    // Restore model from selected ZIP
    @Override
    protected void onActivityResult(int requestCode, int resultCode, Intent data) {
        super.onActivityResult(requestCode, resultCode, data);
        if (requestCode != REQUEST_MODEL_FILE || resultCode != RESULT_OK || data == null) return;
        resultText.setText("جاري استعادة النموذج...");
        android.net.Uri uri = data.getData();

        new Thread(() -> {
            try (InputStream input = getContentResolver().openInputStream(uri)) {
                if (input == null) throw new Exception("تعذر فتح الملف");
                File outDir = getModelFolder();
                deleteDirectoryContents(outDir);
                if (!outDir.exists() && !outDir.mkdirs()) throw new Exception("تعذر إنشاء مجلد النموذج");

                try (ZipInputStream zin = new ZipInputStream(input)) {
                    ZipEntry entry;
                    byte[] buffer = new byte[8192];
                    while ((entry = zin.getNextEntry()) != null) {
                        String entryName = entry.getName().replace('\\', '/');
                        String baseName = "vosk-model-ar-mgb2-0.4/";
                        if (entryName.startsWith(baseName)) entryName = entryName.substring(baseName.length());
                        else if (entryName.contains("/")) {
                            entryName = entryName.substring(entryName.indexOf('/') + 1);
                        }
                        if (entryName.isEmpty()) continue;
                        File target = new File(outDir, entryName);
                        String root = outDir.getCanonicalPath() + File.separator;
                        if (!target.getCanonicalPath().startsWith(root)) {
                            throw new Exception("مسار غير آمن داخل ZIP");
                        }
                        if (entry.isDirectory()) {
                            if (!target.exists() && !target.mkdirs()) throw new Exception("تعذر إنشاء مجلد");
                            continue;
                        }
                        File parent = target.getParentFile();
                        if (parent != null && !parent.exists() && !parent.mkdirs()) {
                            throw new Exception("تعذر إنشاء مجلد فرعي");
                        }
                        try (FileOutputStream output = new FileOutputStream(target)) {
                            int len;
                            while ((len = zin.read(buffer)) > 0) output.write(buffer, 0, len);
                        }
                    }
                }
                boolean ready = isModelFolderReady(outDir);
                if (!ready) throw new Exception("الملف لا يحتوي على بنية نموذج Vosk المطلوبة");
                runOnUiThread(() -> resultText.setText("تمت استعادة النموذج والتحقق من مجلداته."));
            } catch (Exception e) {
                runOnUiThread(() -> resultText.setText("فشلت الاستعادة: " + e.getMessage()));
            }
        }).start();
    }

    private void deleteDirectoryContents(File directory) {
        if (directory == null || !directory.exists()) return;
        File[] files = directory.listFiles();
        if (files == null) return;
        for (File file : files) {
            if (file.isDirectory()) deleteDirectoryContents(file);
            file.delete();
        }
    }

    // Download model from internet
    private class DownloadTask extends AsyncTask<String, Integer, Boolean> {
        @Override
        protected Boolean doInBackground(String... urls) {
            File zipFile = new File(getExternalFilesDir(null), "model.zip");
            File outDir = getModelFolder();
            try {
                java.net.URLConnection connection = new URL(urls[0]).openConnection();
                connection.setConnectTimeout(30000);
                connection.setReadTimeout(60000);
                int total = connection.getContentLength();
                try (InputStream input = connection.getInputStream();
                     FileOutputStream output = new FileOutputStream(zipFile)) {
                    byte[] buffer = new byte[8192];
                    int len;
                    long downloaded = 0;
                    while ((len = input.read(buffer)) > 0) {
                        output.write(buffer, 0, len);
                        downloaded += len;
                        if (total > 0) publishProgress((int) (downloaded * 100 / total));
                    }
                }

                deleteDirectoryContents(outDir);
                if (!outDir.exists() && !outDir.mkdirs()) return false;
                try (ZipInputStream zin = new ZipInputStream(new FileInputStream(zipFile))) {
                    ZipEntry entry;
                    byte[] buffer = new byte[8192];
                    while ((entry = zin.getNextEntry()) != null) {
                        String name = entry.getName().replace('\\', '/');
                        String prefix = "vosk-model-ar-mgb2-0.4/";
                        if (name.startsWith(prefix)) name = name.substring(prefix.length());
                        else if (name.contains("/")) name = name.substring(name.indexOf('/') + 1);
                        if (name.isEmpty()) continue;
                        File file = new File(outDir, name);
                        String root = outDir.getCanonicalPath() + File.separator;
                        if (!file.getCanonicalPath().startsWith(root)) return false;
                        if (entry.isDirectory()) {
                            if (!file.exists()) file.mkdirs();
                            continue;
                        }
                        File parent = file.getParentFile();
                        if (parent != null && !parent.exists()) parent.mkdirs();
                        try (FileOutputStream output = new FileOutputStream(file)) {
                            int len;
                            while ((len = zin.read(buffer)) > 0) output.write(buffer, 0, len);
                        }
                    }
                }
                zipFile.delete();
                return isModelFolderReady(outDir);
            } catch (Exception e) {
                return false;
            }
        }

        @Override
        protected void onProgressUpdate(Integer... values) {
            resultText.setText("جاري التحميل... " + values[0] + "%");
        }

        @Override
        protected void onPostExecute(Boolean success) {
            resultText.setText(success ? "تم تحميل النموذج والتحقق منه." : "فشل التحميل أو فك الضغط.");
        }
    }

    // Export PDF through app-specific Downloads folder for Android compatibility.
    private void exportPDF() {
        PdfDocument doc = new PdfDocument();
        try {
            Paint paint = new Paint(Paint.ANTI_ALIAS_FLAG);
            paint.setTextSize(14);
            paint.setTextAlign(Paint.Align.RIGHT);

            PdfDocument.PageInfo info = new PdfDocument.PageInfo.Builder(595, 842, 1).create();
            PdfDocument.Page page = doc.startPage(info);
            Canvas canvas = page.getCanvas();
            int y = 60;

            canvas.drawText("متوفر أصناف الحلويات والآيسكريم لفرع صدام", 550, y, paint);
            y += 30;
            canvas.drawText("م | بيان الصنف | المتوفر", 550, y, paint);
            y += 24;

            List<String> all = new ArrayList<>();
            all.addAll(Arrays.asList(halawiyat));
            all.addAll(Arrays.asList(ice));

            String sweetSaved = getSharedPreferences("jard_halawiyat", MODE_PRIVATE).getString("q", "");
            String iceSaved = getSharedPreferences("jard_ice", MODE_PRIVATE).getString("q", "");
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
                    if (i < sweetParts.length) quantity = sweetParts[i];
                } else {
                    int j = i - halawiyat.length;
                    if (j < iceParts.length) quantity = iceParts[j];
                }
                canvas.drawText((i + 1) + " | " + all.get(i) + " | " + quantity, 550, y, paint);
                y += 18;
            }
            doc.finishPage(page);

            File base = getExternalFilesDir(Environment.DIRECTORY_DOWNLOADS);
            if (base == null) throw new Exception("مجلد التنزيلات غير متاح");
            if (!base.exists() && !base.mkdirs()) throw new Exception("تعذر إنشاء مجلد التنزيلات");
            File file = new File(base, "جرد_صدام.pdf");
            try (FileOutputStream output = new FileOutputStream(file)) {
                doc.writeTo(output);
            }
            Toast.makeText(this, "تم حفظ PDF داخل مجلد ملفات التطبيق/Download", Toast.LENGTH_LONG).show();
        } catch (Exception e) {
            Toast.makeText(this, "خطأ PDF: " + e.getMessage(), Toast.LENGTH_LONG).show();
        } finally {
            doc.close();
        }
    }

    @Override
    protected void onDestroy() {
        stopVoiceTest();
        stopAutoVoice();
        if (model != null) {
            try { model.close(); } catch (Exception ignored) {}
            model = null;
        }
        super.onDestroy();
    }
}
