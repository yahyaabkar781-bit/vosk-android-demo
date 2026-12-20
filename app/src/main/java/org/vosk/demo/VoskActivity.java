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
import org.vosk.Model; import org.vosk.Recognizer;
import org.vosk.android.RecognitionListener; import org.vosk.android.SpeechService;
import org.json.JSONObject;
import java.io.*; import java.net.URL; import java.util.*;
import java.util.regex.*;
import java.util.zip.ZipEntry; import java.util.zip.ZipInputStream;

public class VoskActivity extends AppCompatActivity implements RecognitionListener {
    TextView itemText, resultText;
    Button startHalawiyatBtn, startIceBtn, downloadBtn, restoreFileBtn, restoreBtn;
    TextToSpeech tts; Model model; SpeechService speechService; Recognizer recognizer;
    boolean listening=false, voiceRunning=false, advanceLock=false, itemHandled=false;
    List<String> items = new ArrayList<>(); List<String> quantities = new ArrayList<>();
    int index=0; String mode="halawiyat";
    Handler handler=new Handler(Looper.getMainLooper());
    String pendingText=""; long lastPartialTime=0;
    // قاموس زمزم - موسع: يقبل ارقام عربية وانجليزية وكلمات وسط جملة
    String GRAMMAR="[\"صفر\",\"واحد\",\"واحدة\",\"اثنين\",\"اثنان\",\"ثنتين\",\"ثلاثة\",\"ثلاث\",\"اربعة\",\"أربعة\",\"اربع\",\"خمسة\",\"خمس\",\"ستة\",\"ست\",\"سبعة\",\"سبع\",\"ثمانية\",\"ثمان\",\"تسعة\",\"تسع\",\"عشرة\",\"عشر\",\"احد عشر\",\"اثنا عشر\",\"ثلاثة عشر\",\"اربعة عشر\",\"خمسة عشر\",\"ستة عشر\",\"سبعة عشر\",\"ثمانية عشر\",\"تسعة عشر\",\"عشرين\",\"ثلاثين\",\"اربعين\",\"خمسين\",\"ستين\",\"سبعين\",\"ثمانين\",\"تسعين\",\"مئة\",\"مائة\",\"مئتين\",\"الف\",\"و\",\"نص\",\"ونص\",\"تخطي\",\"تالي\",\"التالي\",\"بعده\",\"مافي\",\"فاضي\",\"رجوع\",\"ارجع\",\"انهاء\",\"إنهاء\",\"كرر\",\"تم\",\"نعم\"]";
    String[] halawiyat={"بقلاوة","بسبوسة 150","بسبوسة 300","رايفلو ابيض","رايفلو شوكولاته","عين الجمل","طرمبة","سويس رول ابيض","سويس رول شوكولاته","كرواسون","غريبات","كعك سمسم","لادو هندي","قلصات مشكل","كب كيك شوكولاته","كيك انجليزي صغير","كيك انجليزي وسط","معمول عادي","معمول فاخر","بسكويت قلب طبقتين","كيس شابورة","بيتي فور","دونات منوعة","جاتو صغير","جاتو مثلث تريليتشي","تورتة 3000","تورتة 4000","تورتة 5000","بيتزا","مطايب رانجيل","كيك اسفنجي صغير","كيك اسفنجي وسط","بيتي فور شوكولاته","جاتو مثلث لوتس","تورتة ميني كيك"};
    String[] ice={"سطل ايسكريم شوكولاته","سطل ايسكريم توفي","سطل ايسكريم فراولة","سطل ايسكريم كيوي","سطل ايسكريم نسكافيه","سطل ايسكريم توت","سطل ايسكريم فستق","سطل ايسكريم فانيليا","سطل ايسكريم منجا","سطل ايسكريم كراميل","سطل ايسكريم سنكرس","سطل ايسكريم كيندر بوينو","سطل ايسكريم لوتس","سطل ايسكريم اناناس","سطل ايسكريم بندق","سطل ايسكريم اوريو","سطل ايسكريم كابتشينو","سطل ايسكريم جالكسي","حليب صافي 200 ملي","حليب صافي 250 ملي","حليب صافي 330 ملي","حليب شوكولاته 200 ملي","حليب فراولة 200 ملي","عصير توت 200 ملي","عصير توت 250 ملي","عصير اناناس 200 ملي","عصير اناناس 250 ملي","شراب شعير طبيعي 330 ملي","شراب شعير طبيعي 500 ملي","حليب بالموز 200 ملي"};

    @Override protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState); setContentView(R.layout.main);
        itemText=findViewById(R.id.item_text); resultText=findViewById(R.id.result_text);
        startHalawiyatBtn=findViewById(R.id.start_halawiyat_btn); startIceBtn=findViewById(R.id.start_ice_btn);
        downloadBtn=findViewById(R.id.download_btn); restoreFileBtn=findViewById(R.id.restore_file_btn); restoreBtn=findViewById(R.id.restore_btn);
        if(ContextCompat.checkSelfPermission(this,Manifest.permission.RECORD_AUDIO)!=PackageManager.PERMISSION_GRANTED) ActivityCompat.requestPermissions(this,new String[]{Manifest.permission.RECORD_AUDIO},1);
        tts=new TextToSpeech(this,s->{ if(s==TextToSpeech.SUCCESS) tts.setLanguage(new Locale("ar")); });
        itemText.setText("جرد فرع صدام"); resultText.setText("اختر: حلويات أو اسكريم");
        startHalawiyatBtn.setOnClickListener(v-> startJard("halawiyat"));
        startIceBtn.setOnClickListener(v-> startJard("ice"));
        downloadBtn.setOnClickListener(v->{ resultText.setText("جاري التحميل... 0%"); new DownloadTask().execute("https://alphacephei.com/vosk/models/vosk-model-ar-mgb2-0.4.zip"); });
        restoreFileBtn.setOnClickListener(v->{
            Intent intent=new Intent(Intent.ACTION_OPEN_DOCUMENT);
            intent.setType("*/*"); intent.addCategory(Intent.CATEGORY_OPENABLE);
            intent.addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION | Intent.FLAG_GRANT_PERSISTABLE_URI_PERMISSION);
            startActivityForResult(intent,100);
        });
        restoreBtn.setOnClickListener(v-> exportPDF());
    }

    @Override protected void onActivityResult(int requestCode, int resultCode, Intent data){
        super.onActivityResult(requestCode,resultCode,data);
        if(requestCode==100 && resultCode==RESULT_OK && data!=null){
            try{ getContentResolver().takePersistableUriPermission(data.getData(), Intent.FLAG_GRANT_READ_URI_PERMISSION); }catch(Exception e){}
            resultText.setText("جاري فك الضغط من الملف... انتظر");
            new Thread(()->{
                try{
                    InputStream in=getContentResolver().openInputStream(data.getData());
                    File outDir=new File(getExternalFilesDir(null),"model-ar");
                    ZipInputStream zin=new ZipInputStream(in); ZipEntry e; byte[] buf=new byte[8192]; int len;
                    while((e=zin.getNextEntry())!=null){
                        String name=e.getName(); if(name.contains("/")) name=name.substring(name.indexOf("/")+1);
                        if(name.isEmpty()) continue; File f=new File(outDir,name);
                        if(e.isDirectory()){ f.mkdirs(); continue; } f.getParentFile().mkdirs();
                        FileOutputStream fo=new FileOutputStream(f); while((len=zin.read(buf))>0) fo.write(buf,0,len); fo.close();
                    } zin.close();
                    runOnUiThread(()->{ resultText.setText("تمت الاستعادة! اضغط ابدأ الآن"); speak("تمت الاستعادة","DONE"); });
                }catch(Exception ex){ runOnUiThread(()-> resultText.setText("فشل الاستعادة: "+ex.getMessage())); }
            }).start();
        }
    }

    void startJard(String m) {
        if (voiceRunning) { stopAutoVoice(); return; }
        File f=new File(getExternalFilesDir(null),"model-ar");
        if(!f.exists()){Toast.makeText(this,"استعد الموديل من الملفات أولاً",Toast.LENGTH_LONG).show(); return;}
        mode=m; items.clear(); quantities.clear();
        if(mode.equals("halawiyat")) items.addAll(Arrays.asList(halawiyat)); else items.addAll(Arrays.asList(ice));
        for(int i=0;i<items.size();i++) quantities.add("");
        loadSaved(); index=0; voiceRunning=true; advanceLock=false;
        new InitTask().execute(f.getAbsolutePath());
    }
    void loadSaved(){ String s=getSharedPreferences("jard_"+mode,MODE_PRIVATE).getString("q",""); if(!s.isEmpty()){ String[] p=s.split(","); for(int i=0;i<p.length && i<quantities.size();i++) quantities.set(i,p[i]); } }
    void save(){ StringBuilder sb=new StringBuilder(); for(String q:quantities) sb.append(q).append(","); getSharedPreferences("jard_"+mode,MODE_PRIVATE).edit().putString("q",sb.toString()).apply(); }

    // === منطق زمزم: اوقف المايك قبل النطق، وبعد النطق شغل المايك ===
    void beginCurrentItemStep(){
        if(!voiceRunning || advanceLock) return;
        destroyRecognizer(); // زي زمزم destroyRecognizer قبل النطق
        String item=items.get(index);
        itemText.setText(item+"  ("+(index+1)+"/"+items.size()+")");
        resultText.setText("ينطق: "+item);
        // نطق اسم الصنف، وبعد ما يخلص يبدأ يسمع
        speak(item,"ITEM");
        setListenerFor("ITEM", () -> { if(voiceRunning && !advanceLock) startListeningSession(); });
    }
    void speakStart(){
        String startText = mode.equals("halawiyat") ? "بدء جرد الحلويات" : "بدء جرد الاسكريم";
        itemText.setText(startText); resultText.setText(startText);
        destroyRecognizer();
        speak(startText,"START");
        setListenerFor("START", () -> beginCurrentItemStep());
    }
    void setListenerFor(String wantId, Runnable run){
        tts.setOnUtteranceProgressListener(new UtteranceProgressListener(){
            public void onStart(String id){}
            public void onDone(String id){ if(id.equals(wantId)) runOnUiThread(run); }
            public void onError(String id){ if(id.equals(wantId)) runOnUiThread(run); }
        });
    }
    void speak(String t,String id){ if(tts!=null){ try{ tts.stop(); }catch(Exception e){} tts.speak(t,TextToSpeech.QUEUE_FLUSH,null,id); } }

    // === منطق زمزم: جلسة استماع واحدة، ترجع تشتغل بعد 220 ملي ثانية لو وقفت ===
    void startListeningSession(){
        if(!voiceRunning || advanceLock) return;
        destroyRecognizer();
        itemHandled=false; pendingText="";
        try{
            recognizer=new Recognizer(model,16000.0f,GRAMMAR);
            speechService=new SpeechService(recognizer,16000.0f);
            speechService.startListening(this);
            listening=true;
            resultText.setText("يستمع الآن للصنف: "+items.get(index)+" - انطق الرقم...");
        }catch(Exception e){ resultText.setText("خطأ مايك: "+e.getMessage()); restartListeningDelayed(); }
    }
    void destroyRecognizer(){
        handler.removeCallbacksAndMessages(null);
        if(speechService!=null){ try{ speechService.stop(); }catch(Exception e){} speechService=null; }
        if(recognizer!=null){ try{ recognizer.close(); }catch(Exception e){} recognizer=null; }
        listening=false;
    }
    void restartListeningDelayed(){
        // زي زمزم: onend يعيد التشغيل بعد 220 ملي ثانية
        handler.postDelayed(()->{ if(voiceRunning && !advanceLock && !itemHandled) startListeningSession(); }, 220);
    }
    void stopAutoVoice(){
        voiceRunning=false; advanceLock=false; destroyRecognizer();
        if(tts!=null) try{ tts.stop(); }catch(Exception e){}
        resultText.setText("تم إيقاف التسجيل الصوتي.");
    }

    // === منطق زمزم parseNumbersOnly: يستخرج الرقم من وسط الكلام، ويصفي الضوضاء ===
    String parseNumbersOnly(String text){
        if(text==null || text.isEmpty()) return null;
        String s=text.trim().replace("٠","0").replace("١","1").replace("٢","2").replace("٣","3").replace("٤","4").replace("٥","5").replace("٦","6").replace("٧","7").replace("٨","8").replace("٩","9");
        String norm=s.replace("أ","ا").replace("إ","ا").replace("آ","ا").replace("ة","ه");
        if(Pattern.compile("(^|\\s)(صفر|زيرو)(\\s|$)").matcher(norm).find()) return "0";
        if(Pattern.compile("(^|\\s)(مافي|ما في|فارغ|فاضي|تخطي|تالي|التالي|بعده|ما نطلب)(\\s|$)").matcher(norm).find()) return "SKIP";
        if(Pattern.compile("(^|\\s)(رجوع|ارجع|اللي قبله)(\\s|$)").matcher(norm).find()) return "BACK";
        if(Pattern.compile("(^|\\s)(كرر|عيد|اعد)(\\s|$)").matcher(norm).find()) return "REPEAT";
        if(Pattern.compile("(^|\\s)(انهاء|انتهاء|خلاص|تم الجرد)(\\s|$)").matcher(norm).find()) return "END";
        // ارقام مكتوبة بالارقام وسط الجملة: "عندي خمسة وعشرين" -> ياخذ اخر رقم
        Matcher m=Pattern.compile("\\d+").matcher(s);
        String last=null; while(m.find()) last=m.group();
        if(last!=null){ try{ int n=Integer.parseInt(last); if(n>=0 && n<=9999) return String.valueOf(n); }catch(Exception e){} }
        // كلمات: واحد ونص، اثنين ونص، خمسة وعشرين، مئة
        if(norm.contains("واحد ونص")) return "1.5"; if(norm.contains("اثنين ونص")) return "2.5"; if(norm.contains("ثلاثه ونص")) return "3.5"; if(norm.contains("اربعه ونص")) return "4.5"; if(norm.contains("خمسه ونص")) return "5.5";
        Map<String,Integer> ones=new HashMap<>(); ones.put("واحد",1); ones.put("واحده",1); ones.put("اثنين",2); ones.put("اثنان",2); ones.put("ثنتين",2); ones.put("ثلاثه",3); ones.put("ثلاث",3); ones.put("اربعه",4); ones.put("اربع",4); ones.put("خمسه",5); ones.put("خمس",5); ones.put("سته",6); ones.put("ست",6); ones.put("سبعه",7); ones.put("سبع",7); ones.put("ثمانيه",8); ones.put("ثمان",8); ones.put("تسعه",9); ones.put("تسع",9); ones.put("عشره",10); ones.put("عشر",10);
        Map<String,Integer> tens=new HashMap<>(); tens.put("عشرين",20); tens.put("ثلاثين",30); tens.put("اربعين",40); tens.put("خمسين",50); tens.put("ستين",60); tens.put("سبعين",70); tens.put("ثمانين",80); tens.put("تسعين",90); tens.put("ميه",100); tens.put("مئه",100); tens.put("مائه",100); tens.put("مئتين",200); tens.put("الف",1000);
        // "خمسة وعشرين" = 25
        if(norm.contains("و")){ String[] p=norm.split("و"); int total=0; boolean ok=false; for(String part:p){ part=part.trim(); if(ones.containsKey(part)){total+=ones.get(part); ok=true;} else if(tens.containsKey(part)){total+=tens.get(part); ok=true;} } if(ok && total>0) return String.valueOf(total); }
        for(Map.Entry<String,Integer> e: ones.entrySet()) if(Pattern.compile("(^|\\s)"+e.getKey()+"(\\s|$)").matcher(norm).find()) return String.valueOf(e.getValue());
        for(Map.Entry<String,Integer> e: tens.entrySet()) if(Pattern.compile("(^|\\s)"+e.getKey()+"(\\s|$)").matcher(norm).find()) return String.valueOf(e.getValue());
        return null;
    }

    // === منطق زمزم: يقبل النتيجة المؤقتة، وينتظر الرقم ذو الخانتين ===
    @Override public void onPartialResult(String hyp){
        try{
            String text=new JSONObject(hyp).getString("partial");
            if(text==null || text.isEmpty() || !voiceRunning || advanceLock || itemHandled) return;
            pendingText=text; lastPartialTime=System.currentTimeMillis();
            resultText.setText("سمع: \""+text+"\"");
            String detected=parseNumbersOnly(text);
            if(detected==null) return;
            if(detected.equals("SKIP")||detected.equals("BACK")||detected.equals("REPEAT")||detected.equals("END")){
                itemHandled=true; advanceLock=true; destroyRecognizer(); applyRecognizedValue(detected); return;
            }
            // زي زمزم: لو رقم من خانة وحدة، انتظر شوية يمكن يكون 15 او 20
            if(detected.length()==1){
                handler.postDelayed(()->{
                    if(itemHandled || !voiceRunning) return;
                    // لو مرت 800 ملي وما جاء رقم ثاني، اعتمد الرقم الواحد
                    if(System.currentTimeMillis()-lastPartialTime>=700){
                        itemHandled=true; advanceLock=true; destroyRecognizer(); applyRecognizedValue(detected);
                    }
                }, 800);
                return;
            }
            itemHandled=true; advanceLock=true; destroyRecognizer(); applyRecognizedValue(detected);
        }catch(Exception e){}
    }
    @Override public void onResult(String hyp){
        try{
            String text=new JSONObject(hyp).getString("text");
            if(text==null || text.isEmpty() || !voiceRunning) return;
            if(itemHandled) return;
            String detected=parseNumbersOnly(text);
            if(detected==null){
                // ما فهم، يعيد نفس الصنف زي زمزم
                resultText.setText("ما فهمت: "+text);
                destroyRecognizer();
                speak("ما فهمت العدد، قله مرة ثانية","RETRY");
                setListenerFor("RETRY", () -> { if(voiceRunning && !advanceLock) startListeningSession(); });
                return;
            }
            itemHandled=true; advanceLock=true; destroyRecognizer(); applyRecognizedValue(detected);
        }catch(Exception e){}
    }
    void applyRecognizedValue(String detected){
        if(detected.equals("SKIP")){
            quantities.set(index,""); save();
            destroyRecognizer();
            speak("تالي","NEXT"); setListenerFor("NEXT", () -> moveNextAfterSave()); return;
        }
        if(detected.equals("BACK")){
            if(index>0) index--; advanceLock=false; itemHandled=false; beginCurrentItemStep(); return;
        }
        if(detected.equals("REPEAT")){
            advanceLock=false; itemHandled=false; beginCurrentItemStep(); return;
        }
        if(detected.equals("END")){
            stopAutoVoice(); speak("تم حفظ المتوفر كاملا","DONE"); resultText.setText("تم الجرد - اضغط تصدير PDF"); return;
        }
        quantities.set(index,detected); save();
        resultText.setText(items.get(index)+" = "+detected);
        // تأكيد زي زمزم: ينطق الرقم ثم ينتقل
        destroyRecognizer();
        speak(detected+" تم","CONFIRM");
        setListenerFor("CONFIRM", () -> moveNextAfterSave());
    }
    void moveNextAfterSave(){
        if(!voiceRunning){ advanceLock=false; return; }
        if(index < items.size()-1){ index++; advanceLock=false; itemHandled=false; beginCurrentItemStep(); }
        else { advanceLock=false; stopAutoVoice(); speak("تم حفظ المتوفر كاملا","DONE"); resultText.setText("تم الجرد كامل - اضغط تصدير PDF"); }
    }

    class InitTask extends AsyncTask<String,Void,Model>{ protected Model doInBackground(String... p){ try{return new Model(p[0]);}catch(Exception e){return null;} } protected void onPostExecute(Model m){ if(m==null){resultText.setText("فشل فتح الموديل"); return;} model=m; speakStart(); } }
    class DownloadTask extends AsyncTask<String,Integer,Boolean>{ protected Boolean doInBackground(String... urls){ try{ File outDir=new File(getExternalFilesDir(null),"model-ar"); File zipFile=new File(getExternalFilesDir(null),"model.zip"); java.net.URLConnection conn=new URL(urls[0]).openConnection(); int total=conn.getContentLength(); InputStream in=conn.getInputStream(); FileOutputStream out=new FileOutputStream(zipFile); byte[] buf=new byte[8192]; int len; long d=0; while((len=in.read(buf))>0){out.write(buf,0,len); d+=len; if(total>0) publishProgress((int)(d*100/total));} out.close(); in.close(); ZipInputStream zin=new ZipInputStream(new FileInputStream(zipFile)); ZipEntry e; while((e=zin.getNextEntry())!=null){ String name=e.getName(); if(name.contains("/")) name=name.substring(name.indexOf("/")+1); if(name.isEmpty()) continue; File f=new File(outDir,name); if(e.isDirectory()){f.mkdirs(); continue;} f.getParentFile().mkdirs(); FileOutputStream fo=new FileOutputStream(f); while((len=zin.read(buf))>0) fo.write(buf,0,len); fo.close();} zin.close(); zipFile.delete(); return true; }catch(Exception ex){ex.printStackTrace(); return false;} } protected void onProgressUpdate(Integer... v){resultText.setText("جاري التحميل... "+v[0]+"%");} protected void onPostExecute(Boolean ok){resultText.setText(ok?"تم التحميل! اضغط ابدأ الآن":"فشل التحميل"); if(ok) speak("تم التحميل","DONE");} }

    void exportPDF(){
        try{
            PdfDocument doc=new PdfDocument(); Paint paint=new Paint(); paint.setTextSize(14); paint.setTextAlign(Paint.Align.RIGHT);
            PdfDocument.PageInfo info=new PdfDocument.PageInfo.Builder(595,842,1).create(); PdfDocument.Page page=doc.startPage(info); Canvas c=page.getCanvas(); int y=60;
            c.drawText("متوفر أصناف الحلويات والاسكريم لفرع صدام",500,y,paint); y+=30; c.drawText("م | بيان الصنف | المتوفر",500,y,paint); y+=20;
            List<String> all=new ArrayList<>(); all.addAll(Arrays.asList(halawiyat)); all.addAll(Arrays.asList(ice));
            for(int i=0;i<all.size();i++){
                if(y>800){ doc.finishPage(page); page=doc.startPage(info); c=page.getCanvas(); y=60; }
                String q=""; if(i<halawiyat.length){ String s=getSharedPreferences("jard_halawiyat",MODE_PRIVATE).getString("q",""); String[] p=s.split(","); if(i<p.length) q=p[i]; }
                else { String s=getSharedPreferences("jard_ice",MODE_PRIVATE).getString("q",""); String[] p=s.split(","); int j=i-halawiyat.length; if(j<p.length) q=p[j]; }
                c.drawText((i+1)+" | "+all.get(i)+" | "+q,500,y,paint); y+=18;
            }
            doc.finishPage(page); File f=new File(Environment.getExternalStoragePublicDirectory(Environment.DIRECTORY_DOWNLOADS),"جرد_صدام.pdf"); doc.writeTo(new FileOutputStream(f)); doc.close();
            Toast.makeText(this,"تم حفظ PDF في التنزيلات",Toast.LENGTH_LONG).show(); speak("تم حفظ الملف","DONE");
        }catch(Exception e){ Toast.makeText(this,"خطأ PDF: "+e.getMessage(),Toast.LENGTH_LONG).show(); }
    }
    @Override public void onFinalResult(String hyp){ onResult(hyp); }
    @Override public void onError(Exception e){ if(!voiceRunning || advanceLock) return; restartListeningDelayed(); }
    @Override public void onTimeout(){
        // زي زمزم onend: اذا فيه رقم معلق سجله، والا اعد تشغيل المايك بعد 220 ملي
        if(!voiceRunning || advanceLock || itemHandled) return;
        String fallback=parseNumbersOnly(pendingText);
        if(fallback!=null && !fallback.equals("BACK") && !fallback.equals("REPEAT") && !fallback.equals("END")){
            itemHandled=true; advanceLock=true; destroyRecognizer(); applyRecognizedValue(fallback); return;
        }
        destroyRecognizer(); restartListeningDelayed();
    }
    @Override protected void onDestroy(){ super.onDestroy(); stopAutoVoice(); if(tts!=null){tts.stop(); tts.shutdown();} }
}
