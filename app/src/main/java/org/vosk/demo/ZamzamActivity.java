package org.vosk.demo;

import android.os.Bundle;
import android.view.View;
import android.widget.TextView;
import android.widget.Toast;

import androidx.appcompat.app.AppCompatActivity;

import java.text.SimpleDateFormat;
import java.util.Date;
import java.util.Locale;

/**
 * نقطة البداية الأصلية لتطبيق زمزم.
 * تُنقل وظائف الأقسام من إصدار HTML 5.2 إلى Java على مراحل.
 */
public class ZamzamActivity extends AppCompatActivity implements View.OnClickListener {

    private static final int[] ACTION_IDS = {
            R.id.action_booking,
            R.id.action_calculator,
            R.id.action_notifications,
            R.id.action_stock,
            R.id.action_orders,
            R.id.action_saved_orders,
            R.id.action_stock_history,
            R.id.action_sales,
            R.id.action_reports,
            R.id.action_settings,
            R.id.action_usage,
            R.id.action_developer
    };

    private static final String[] ACTION_NAMES = {
            "الحجوزات",
            "حاسبة زمزم",
            "الإشعارات",
            "تسجيل المتوفر",
            "الطلبيات",
            "محفوظات الطلبات",
            "محفوظات المتوفر",
            "حركة المبيعات",
            "التقارير والجداول والطباعة",
            "الإعدادات",
            "سجل الاستخدام",
            "معلومات المطور"
    };

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_zamzam);

        for (int id : ACTION_IDS) {
            View view = findViewById(id);
            if (view != null) view.setOnClickListener(this);
        }

        TextView date = findViewById(R.id.home_date);
        if (date != null) {
            SimpleDateFormat format =
                    new SimpleDateFormat("EEEE، d/MM/yyyy", new Locale("ar"));
            date.setText(format.format(new Date()));
        }
    }

    @Override
    public void onClick(View view) {
        for (int i = 0; i < ACTION_IDS.length; i++) {
            if (view.getId() == ACTION_IDS[i]) {
                Toast.makeText(this,
                        "قسم " + ACTION_NAMES[i] + " ضمن مراحل التحويل إلى Java.",
                        Toast.LENGTH_SHORT).show();
                return;
            }
        }
    }
}
