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
import java.util.zip.ZipEntry; import java.util.zip.ZipInputStream;

public class VoskActivity extends AppCompatActivity implements RecognitionListener {
    TextView itemText, resultText;
    Button startHalawiyatBtn, startIceBtn, downloadBtn, restoreFileBtn, restoreBtn;
    TextToSpeech tts; Model model; SpeechService speechService; boolean listening=false;
    List<String> items = new ArrayList<>();
    List<String> quantities = new ArrayList<>();
    int index=0;
    String mode = "halawiyat";
    String GRAMMAR="[\"صفر\",\"واحد\",\"واحدة\",\"اثنين\",\"اثنان\",\"ثنتين\",\"ثلاثة\",\"ثلاث\",\"اربعة\",\"أربعة\",\"اربع\",\"خمسة\",\"خمس\",\"ستة\",\"ست\",\"سبعة\",\"سبع\",\"ثمانية\",\"ثمان\",\"تسعة\",\"تسع\",\"عشرة\",\"عشر\",\"عشرين\",\"ثلاثين\",\"اربعين\",\"خمسين\",\"ستين\",\"سبعين\",\"ثمانين\",\"تسعين\",\"مئة\",\"مائة\",\"مئتين\",\"الف\",\"و\",\"نص\",\"ونص\",\"تخطي\",\"رجوع\",\"انهاء\",\"إنهاء\",\"كرر\"]";
    String[] halawiyat={"بقلاوة","بسبوسة 150","بسبوسة 300","رايفلو ابيض","رايفلو شوكولاته","عين الجمل","طرمبة","سويس رول ابيض","سويس رول شوكولاته","كرواسون","غريبات","كعك سمسم","لادو هندي","قلصات مشكل","كب كيك شوكولاته","كيك انجليزي صغير","كيك انجليزي وسط","معمول عادي","معمول فاخر","بسكويت قلب طبقتين","كيس شابورة","بيتي فور","دونات منوعة","جاتو صغير","جاتو مثلث تريليتشي","تورتة 3000","تورتة 4000","تورتة 5000","بيتزا","مطايب رانجيل","كيك اسفنجي صغير","كيك اسفنجي وسط","بيتي فور شوكولاته","جاتو مثلث لوتس","تورتة ميني كيك"};
    String[] ice={"سطل ايسكريم شوكولاته","سطل ايسكريم توفي","سطل ايسكريم فراولة","سطل ايسكريم كيوي","سطل ايسكريم نسكافيه","سطل ايسكريم توت","سطل ايسكريم فستق","سطل ايسكريم فانيليا","سطل ايسكريم منجا","سطل ايسكريم كراميل","سطل ايسكريم سنكرس","سطل ايسكريم كيندر بوينو","سطل ايسكريم لوتس","سطل ايسكريم اناناس","سطل ايسكريم بندق","سطل ايسكريم اوريو","سطل ايسكريم كابتشينو","سطل ايسكريم جالكسي","حليب صافي 200 ملي","حليب صافي 250 ملي","حليب صافي 330 ملي","حليب شوكولاته 200 ملي","حليب فراولة 200 ملي","عصير توت 200 ملي","عصير توت 250 ملي","عصير اناناس 200 ملي","عصير اناناس 250 ملي","شراب شعير طبيعي 330 ملي","شراب شعير طبيعي 500 ملي","حليب بالموز 200 ملي"};

    @Override protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState); setContentView(R.layout.main);
        itemText=findViewById(R.id.item_text); resultText=findViewById(R.id.result_text);
        startHalawiyatBtn=findViewById(R.id.start_halawiyat_btn); startIceBtn=findViewById(R.id.start_ice_btn);
        downloadBtn=findViewById(R.id.download_btn); restoreFileBtn=findViewById(R.id.restore_file_btn); restoreBtn=findViewById(R.id.restore_btn);
        if(ContextCompat.checkSelfPermission(this,Manifest.permission.RECORD_AUDIO)!=PackageManager.PERMISSION_GRANTED) ActivityCompat.requestPermissions(this,new String[]{Manifest.permission.RECORD_AUDIO},1);
        tts=new TextToSpeech(this,s->{ if(s==TextToSpeech.SUCCESS){ tts.setLanguage(new Locale("ar")); }});
        itemText.setText("جرد فرع صدام"); resultText.setText("اختر: حلويات أو اسكريم");
        startHalawiyatBtn.setOnClickListener(v-> startJard("halawiyat"));
        startIceBtn.setOnClickListener(v-> startJard("ice"));
        downloadBtn.setOnClickListener(v->{ resultText.setText("جاري التحميل... 0%"); new DownloadTask().execute("https://alphacephei.com/vosk/models/vosk-model-ar-mgb2-0.4.zip"); });
        restoreFileBtn.setOnClickListener(v->{
            Intent intent=new Intent(Intent.ACTION_GET_CONTENT);
            intent.setType("*/*");
            intent.addCategory(Intent.CATEGORY_OPENABLE);
            startActivityForResult(Intent.createChooser(intent,"اختر ملف الموديل من التنزيلات"),100);
        });
        restoreBtn.setOnClickListener(v-> exportPDF());
    }

    @Override protected void onActivityResult(int requestCode, int resultCode, Intent data){
        super.onActivityResult(requestCode,resultCode,data);
        if(requestCode==100 && resultCode==RESULT_OK && data!=null){
            resultText.setText("جاري فك الضغط من الملف... انتظر");
            new Thread(()->{
                try{
                    InputStream in=getContentResolver().openInputStream(data.getData());
                    File outDir=new File(getExternalFilesDir(null),"model-ar");
                    ZipInputStream zin=new ZipInputStream(in);
                    ZipEntry e; byte[] buf=new byte[4096]; int len;
                    while((e=zin.getNextEntry())!=null){
                        String name=e.getName();
                        if(name.contains("/")) name=name.substring(name.indexOf("/")+1);
                        if(name.isEmpty()) continue;
                        File f=new File(outDir,name);
                        if(e.isDirectory()){ f.mkdirs(); continue; }
                        f.getParentFile().mkdirs();
                        FileOutputStream fo=new FileOutputStream(f);
                        while((len=zin.read(buf))>0) fo.write(buf,0,len);
                        fo.close();
                    }
                    zin.close();
                    runOnUiThread(()->{ resultText.setText("تمت الاستعادة! اضغط ابدأ الآن"); speak("تمت الاستعادة","DONE"); });
                }catch(Exception ex){ runOnUiThread(()-> resultText.setText("فشل الاستعادة: "+ex.getMessage())); }
            }).start();
        }
    }

    void startJard(String m) {
        if (listening) { stopListening(); return; }
        File f=new File(getExternalFilesDir(null),"model-ar");
        if(!f.exists()){Toast.makeText(this,"استعد الموديل من الملفات أولاً",Toast.LENGTH_LONG).show(); return;}
        mode = m;
        items.clear(); quantities.clear();
        if (mode.equals("halawiyat")) items.addAll(Arrays.asList(halawiyat)); else items.addAll(Arrays.asList(ice));
        for(int i=0;i<items.size();i++) quantities.add("");
        loadSaved();
        index=0;
        new InitTask().execute(f.getAbsolutePath());
    }
    void loadSaved(){ String s=getSharedPreferences("jard_"+mode,MODE_PRIVATE).getString("q",""); if(!s.isEmpty()){ String[] p=s.split(","); for(int i=0;i<p.length && i<quantities.size();i++) quantities.set(i,p[i]); } }
    void save(){ StringBuilder sb=new StringBuilder(); for(String q:quantities) sb.append(q).append(","); getSharedPreferences("jard_"+mode,MODE_PRIVATE).edit().putString("q",sb.toString()).apply(); }

    void speakStart(){
        String startText = mode.equals("halawiyat") ? "بدء جرد الحلويات" : "بدء جرد الاسكريم";
        itemText.setText(startText); resultText.setText(startText);
        speak(startText,"START");
        setListenerFor("START", () -> speakItem());
    }
    void speakItem(){
        String item=items.get(index);
        itemText.setText(item+"  ("+(index+1)+"/"+items.size()+")");
        resultText.setText("قل العدد حق: "+item);
        speak(item,"ITEM");
        setListenerFor("ITEM", () -> startListeningOnly());
    }
    void setListenerFor(String wantId, Runnable run){
        tts.setOnUtteranceProgressListener(new UtteranceProgressListener(){
            public void onStart(String id){}
            public void onDone(String id){ if(id.equals(wantId)) runOnUiThread(run); }
            public void onError(String id){}
        });
    }
    void speak(String t,String id){ if(tts!=null) tts.speak(t,TextToSpeech.QUEUE_FLUSH,null,id); }
    void startListeningOnly(){
        try{
            Recognizer rec=new Recognizer(model,16000.0f,GRAMMAR);
            speechService=new SpeechService(rec,16000.0f);
            speechService.startListening(this);
            listening=true;
        }catch(Exception e){ resultText.setText("خطأ: "+e.getMessage()); }
    }
    void stopListening(){ if(speechService!=null){speechService.stop(); speechService=null;} listening=false; }

    double parseNumber(String text){
        text=text.trim().replace("أ","ا").replace("إ","ا").replace("ة","ه");
        if(text.equals("نص")||text.equals("ونص")) return 0.5;
        if(text.contains("واحد ونص")) return 1.5; if(text.contains("اثنين ونص")) return 2.5; if(text.contains("ثلاثه ونص")) return 3.5;
        Map<String,Integer> ones=new HashMap<>(); ones.put("صفر",0); ones.put("واحد",1); ones.put("واحده",1); ones.put("اثنين",2); ones.put("اثنان",2); ones.put("ثنتين",2); ones.put("ثلاثه",3); ones.put("ثلاث",3); ones.put("اربعه",4); ones.put("اربع",4); ones.put("خمسه",5); ones.put("خمس",5); ones.put("سته",6); ones.put("ست",6); ones.put("سبعه",7); ones.put("سبع",7); ones.put("ثمانيه",8); ones.put("ثمان",8); ones.put("تسعه",9); ones.put("تسع",9); ones.put("عشره",10); ones.put("عشر",10);
        Map<String,Integer> tens=new HashMap<>(); tens.put("عشرين",20); tens.put("ثلاثين",30); tens.put("اربعين",40); tens.put("خمسين",50); tens.put("ستين",60); tens.put("سبعين",70); tens.put("ثمانين",80); tens.put("تسعين",90); tens.put("ميه",100); tens.put("مئه",100); tens.put("مايه",100); tens.put("مئتين",200); tens.put("الف",1000);
        if(ones.containsKey(text)) return ones.get(text); if(tens.containsKey(text)) return tens.get(text);
        if(text.contains("و")){ String[] p=text.split("و"); int total=0; boolean ok=false; for(String s:p){ s=s.trim(); if(ones.containsKey(s)){total+=ones.get(s); ok=true;} else if(tens.containsKey(s)){total+=tens.get(s); ok=true;} } if(ok) return total; }
        try{ return Double.parseDouble(text.replace("٠","0").replace("١","1").replace("٢","2").replace("٣","3").replace("٤","4").replace("٥","5").replace("٦","6").replace("٧","7").replace("٨","8").replace("٩","9")); }catch(Exception e){}
        return -1;
    }

    class InitTask extends AsyncTask<String,Void,Model>{ protected Model doInBackground(String... p){ try{return new Model(p[0]);}catch(Exception e){return null;} } protected void onPostExecute(Model m){ if(m==null){resultText.setText("فشل فتح الموديل"); return;} model=m; speakStart(); } }
    class DownloadTask extends AsyncTask<String,Integer,Boolean>{ protected Boolean doInBackground(String... urls){ try{ File outDir=new File(getExternalFilesDir(null),"model-ar"); File zipFile=new File(getExternalFilesDir(null),"model.zip"); java.net.URLConnection conn=new URL(urls[0]).openConnection(); int total=conn.getContentLength(); InputStream in=conn.getInputStream(); FileOutputStream out=new FileOutputStream(zipFile); byte[] buf=new byte[4096]; int len; long d=0; while((len=in.read(buf))>0){out.write(buf,0,len); d+=len; if(total>0) publishProgress((int)(d*100/total));} out.close(); in.close(); ZipInputStream zin=new ZipInputStream(new FileInputStream(zipFile)); ZipEntry e; while((e=zin.getNextEntry())!=null){ String name=e.getName(); if(name.contains("/")) name=name.substring(name.indexOf("/")+1); if(name.isEmpty()) continue; File f=new File(outDir,name); if(e.isDirectory()){f.mkdirs(); continue;} f.getParentFile().mkdirs(); FileOutputStream fo=new FileOutputStream(f); while((len=zin.read(buf))>0) fo.write(buf,0,len); fo.close();} zin.close(); zipFile.delete(); return true; }catch(Exception ex){ex.printStackTrace(); return false;} } protected void onProgressUpdate(Integer... v){resultText.setText("جاري التحميل... "+v[0]+"%");} protected void onPostExecute(Boolean ok){resultText.setText(ok?"تم التحميل! اضغط ابدأ الآن":"فشل التحميل"); if(ok) speak("تم التحميل","DONE");} }

    @Override public void onResult(String hyp){
        try{
            String text=new JSONObject(hyp).getString("text");
            if(text.isEmpty()) return;
            if(text.contains("تخطي")){ quantities.set(index,"0"); save(); nextItem(); return; }
            if(text.contains("رجوع")){ if(index>0) index--; stopListening(); speakItem(); return; }
            if(text.contains("كرر")){ stopListening(); speakItem(); return; }
            if(text.contains("انهاء")){ stopListening(); speak("تم حفظ المتوفر كاملا","DONE"); resultText.setText("تم الجرد - اضغط تصدير PDF"); return; }
            double num=parseNumber(text);
            if(num<0){
                resultText.setText("ما فهمت: "+text+" - قلها مرة ثانية");
                stopListening();
                speak("ما فهمت العدد، قله مرة ثانية","RETRY");
                setListenerFor("RETRY", () -> startListeningOnly());
                return;
            }
            String ns=(num==(int)num)?String.valueOf((int)num):String.valueOf(num);
            quantities.set(index,ns); save();
            resultText.setText(items.get(index)+" = "+ns);
            stopListening();
            speak(ns+" تم","CONFIRM");
            setListenerFor("CONFIRM", () -> nextItem());
        }catch(Exception e){}
    }
    void nextItem(){
        index++;
        if(index>=items.size()){
            speak("تم حفظ المتوفر كاملا","DONE");
            resultText.setText("تم الجرد كامل - اضغط تصدير PDF");
            itemText.setText("تم الجرد كامل");
            stopListening(); return;
        }
        speakItem();
    }
    void exportPDF(){
        try{
            PdfDocument doc=new PdfDocument(); Paint paint=new Paint(); paint.setTextSize(14); paint.setTextAlign(Paint.Align.RIGHT);
            PdfDocument.PageInfo info=new PdfDocument.PageInfo.Builder(595,842,1).create(); PdfDocument.Page page=doc.startPage(info); Canvas c=page.getCanvas(); int y=60;
            c.drawText("متوفر أصناف الحلويات والاسكريم لفرع صدام",500,y,paint); y+=30; c.drawText("م | بيان الصنف | المتوفر",500,y,paint); y+=20;
            List<String> all=new ArrayList<>(); all.addAll(Arrays.asList(halawiyat)); all.addAll(Arrays.asList(ice));
            for(int i=0;i<all.size();i++){
                if(y>800){ doc.finishPage(page); page=doc.startPage(info); c=page.getCanvas(); y=60; }
                String q="";
                if(i<halawiyat.length){ String s=getSharedPreferences("jard_halawiyat",MODE_PRIVATE).getString("q",""); String[] p=s.split(","); if(i<p.length) q=p[i]; }
                else { String s=getSharedPreferences("jard_ice",MODE_PRIVATE).getString("q",""); String[] p=s.split(","); int j=i-halawiyat.length; if(j<p.length) q=p[j]; }
                c.drawText((i+1)+" | "+all.get(i)+" | "+q,500,y,paint); y+=18;
            }
            doc.finishPage(page); File f=new File(Environment.getExternalStoragePublicDirectory(Environment.DIRECTORY_DOWNLOADS),"جرد_صدام.pdf"); doc.writeTo(new FileOutputStream(f)); doc.close();
            Toast.makeText(this,"تم حفظ PDF في التنزيلات",Toast.LENGTH_LONG).show(); speak("تم حفظ الملف","DONE");
        }catch(Exception e){ Toast.makeText(this,"خطأ PDF: "+e.getMessage(),Toast.LENGTH_LONG).show(); }
    }
    @Override public void onPartialResult(String hyp){}
    @Override public void onFinalResult(String hyp){ onResult(hyp); }
    @Override public void onError(Exception e){ resultText.setText("خطأ: "+e.getMessage()); }
    @Override public void onTimeout(){ stopListening(); speakItem(); }
    @Override protected void onDestroy(){ super.onDestroy(); if(speechService!=null) speechService.cancel(); if(tts!=null){tts.stop(); tts.shutdown();} }
}
