package org.vosk.demo;

import android.os.Bundle;
import android.view.View;
import android.widget.TextView;
import android.widget.Toast;
import android.content.Intent;

import androidx.appcompat.app.AppCompatActivity;

import java.text.SimpleDateFormat;
import java.util.Date;
import java.util.Locale;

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
            "الحجز",
            "حاسبة زمزم",
            "الإشعارات",
            "تسجيل المتوفر",
            "الطلب",
            "محفوظات الطلبات",
            "محفوظات المتوفر",
            "حركة المبيعات",
            "تقارير وجداول وطباعة",
            "الإعدادات",
            "الاستخدام",
            "المطور"
    };

    private View moreItems;
    private TextView moreButton;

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
                    new SimpleDateFormat("EEEE | d/M/yyyy", new Locale("ar"));
            date.setText("اليوم / " + format.format(new Date()));
        }

        moreItems = findViewById(R.id.more_items);
        moreButton = findViewById(R.id.action_more);
        if (moreButton != null) {
            moreButton.setOnClickListener(v -> {
                boolean show = moreItems != null && moreItems.getVisibility() != View.VISIBLE;
                if (moreItems != null) moreItems.setVisibility(show ? View.VISIBLE : View.GONE);
                moreButton.setText(show ? "☷ المزيد －" : "☷ المزيد  ⌄");
            });
        }
    }

    @Override
    public void onClick(View view) {
        for (int i = 0; i < ACTION_IDS.length; i++) {
            if (view.getId() == ACTION_IDS[i]) {
                if (view.getId() == R.id.action_stock) {
                    startActivity(new Intent(this, StockActivity.class));
                } else {
                    Toast.makeText(this,
                            "قسم " + ACTION_NAMES[i] + " سنكمل برمجته في المرحلة التالية.",
                            Toast.LENGTH_SHORT).show();
                }
                return;
            }
        }
    }
}
