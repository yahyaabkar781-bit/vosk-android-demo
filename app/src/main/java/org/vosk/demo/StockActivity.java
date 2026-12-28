package org.vosk.demo;

import android.app.AlertDialog;
import android.os.Bundle;
import android.content.SharedPreferences;
import android.graphics.Typeface;
import android.view.Gravity;
import android.view.View;
import android.widget.*;
import androidx.appcompat.app.AppCompatActivity;
import java.text.SimpleDateFormat;
import java.util.*;

public class StockActivity extends AppCompatActivity {
    private static final String PREF="zamzam_native_stock_v1";
    private final ArrayList<String> ice=new ArrayList<>(Arrays.asList(
        "سطل ايسكريم شوكولاته 5400 ج","سطل ايسكريم توفي 5400 ج","سطل ايسكريم فراوله 5400 ج","سطل ايسكريم كيوي *5400 ج","سطل ايسكريم نسكافيه *5400 ج","سطل ايسكريم توت *5400 ج","سطل ايسكريم فستق *5400 ج","سطل ايسكريم فانيليا * 540","سطل ايسكريم منجا*54","سطل ايسكريم كاراميل *5400 ج","سطل ايسكريم سنكرس * 5400 ج","سطل ايسكريم كيندر بوينو *5400 ج","سطل ايسكريم لوتس *5400 ج","سطل ايسكريم اناناس*5400 ج","سطل ايسكريم بندق *5400 ج","سطل ايسكريم اوريو *5400 ج","سطل ايسكريم كابتشينو *5400 ج","سطل ايسكريم جلاكسي *5400 ج","حليب صافي 200 ملي","حليب صافي 250 ملي","حليب صافي 330 ملي","حليب شوكولاته *200 ملي","حليب فراوله * 200 ملي","عصير توت *200 ملي","عصير توت* 250 ملي","عصير اناناس *200 ملي","عصير اناناس * 250 ملي","شراب شعير طبيعي * 330 ملي","شراب شعير طبيبي * 500 ملي","حليب بالموز * 200 ملي"));
    private final ArrayList<String> sweet=new ArrayList<>(Arrays.asList(
        "بقلاوة *200*60 ح","بسبوسه 150*28","بسبوسه 300*7","رايفلو ابيض *100 ح","رايفلو شوكولاته *100 ح","عين الجمل* 150 ح","طرمبه*100*90 ح","سويس رول ابيض *27 ح","سويس رول شوكلاته *27 ح","كرواسون *30 ح","غريبات *120 ح","كعك سمسم *140","لادو هندي *120 ح","قلصات مشكل *120 ح","كب كيك شوكولاته *30 ح","كيك انجليزي صغير* 25","كيك انجليزي وسط *10","معمول عادي","معمول فاخر*","بسكويت قلب طبقتين 120 ح","كيس شابورة *40 ح","بيتي فور *120 ح","دونات منوعه","جاتو صغير *15 ح","جاتو مثلث&(تريلييه)","تورته 3000","تورته 4000","تورته 5000","بيتزاء *100*50","مطايب رانجيل *100 ح","كيك اسفنجي صغير *20 ح","كيك اسفنجي وسط *40 ح","بيتي فور شوكولاته *120 ح","جاتو مثلث لوتس *8 ح","تورتة ميني كيك"));
    private String category="sweet";
    private LinearLayout rows;
    private TextView counter, title;
    private final HashMap<String,EditText> inputs=new HashMap<>();
    private SharedPreferences prefs;

    @Override public void onCreate(Bundle b){super.onCreate(b);setContentView(R.layout.activity_stock);prefs=getSharedPreferences(PREF,MODE_PRIVATE);
        rows=findViewById(R.id.stock_rows); counter=findViewById(R.id.stock_counter); title=findViewById(R.id.stock_title);
        findViewById(R.id.stock_sweet).setOnClickListener(v->showCategory("sweet"));
        findViewById(R.id.stock_ice).setOnClickListener(v->showCategory("ice"));
        findViewById(R.id.stock_save).setOnClickListener(v->saveStock());
        findViewById(R.id.stock_clear).setOnClickListener(v->clearCurrent());
        findViewById(R.id.stock_home).setOnClickListener(v->finish());
        showCategory("sweet");
    }
    private ArrayList<String> items(){return category.equals("ice")?ice:sweet;}
    private String key(String item){return category+"_"+item;}
    private void showCategory(String c){category=c; inputs.clear();rows.removeAllViews();title.setText(c.equals("ice")?"تسجيل متوفر الآيسكريم":"تسجيل متوفر الحلويات");
        ArrayList<String> list=items();
        for(int i=0;i<list.size();i++){final String item=list.get(i);LinearLayout card=new LinearLayout(this);card.setOrientation(LinearLayout.VERTICAL);card.setPadding(12,10,12,10);card.setBackgroundColor(0xFFFFFFFF);
            LinearLayout.LayoutParams cp=new LinearLayout.LayoutParams(-1,-2);cp.setMargins(0,0,0,9);card.setLayoutParams(cp);
            TextView name=new TextView(this);name.setText((i+1)+"- "+item);name.setTextColor(0xFF123B52);name.setTextSize(16);name.setTypeface(null,Typeface.BOLD);card.addView(name);
            LinearLayout line=new LinearLayout(this);line.setGravity(Gravity.CENTER_VERTICAL);line.setOrientation(LinearLayout.HORIZONTAL);
            TextView label=new TextView(this);label.setText("الكمية الموجودة: ");label.setTextColor(0xFF333333);line.addView(label);
            EditText edit=new EditText(this);edit.setSingleLine(true);edit.setInputType(8194);edit.setTextSize(16);edit.setHint("0");edit.setText(prefs.getString(key(item),""));LinearLayout.LayoutParams ep=new LinearLayout.LayoutParams(0,-2,1);edit.setLayoutParams(ep);line.addView(edit);inputs.put(item,edit);
            if(category.equals("ice") && i<18){String[] fr={"0.1","0.2","0.3","0.4","0.5","0.6","0.7","0.8","0.9"};for(String f:fr){Button x=new Button(this);x.setText(f);x.setTextSize(9);x.setMinWidth(0);x.setPadding(2,0,2,0);x.setOnClickListener(v->edit.setText(f));line.addView(x);}}
            card.addView(line);rows.addView(card);
        }
        counter.setText("عدد الأصناف: "+list.size());
    }
    private void saveStock(){SharedPreferences.Editor e=prefs.edit();for(String item:items()){EditText in=inputs.get(item);String value=in==null?"":in.getText().toString().trim();e.putString(key(item),value);}String date=new SimpleDateFormat("yyyy-MM-dd HH:mm",Locale.getDefault()).format(new Date());e.putString("last_saved_"+category,date);e.apply();new AlertDialog.Builder(this).setTitle("تم الحفظ").setMessage("تم حفظ كشف "+(category.equals("ice")?"الآيسكريم":"الحلويات")+" على هذا الجهاز.").setPositiveButton("حسناً",null).show();}
    private void clearCurrent(){new AlertDialog.Builder(this).setTitle("تصفير القسم").setMessage("هل تريد مسح كميات هذا القسم؟").setNegativeButton("إلغاء",null).setPositiveButton("مسح", (d,w)->{for(String item:items()){prefs.edit().remove(key(item)).apply();}showCategory(category);}).show();}
}