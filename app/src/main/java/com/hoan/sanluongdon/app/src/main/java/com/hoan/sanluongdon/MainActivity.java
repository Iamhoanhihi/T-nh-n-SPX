package com.hoan.sanluongdon;

import android.content.SharedPreferences;
import android.os.Bundle;
import android.text.Editable;
import android.text.TextWatcher;
import android.view.LayoutInflater;
import android.view.View;
import android.widget.Button;
import android.widget.EditText;
import android.widget.LinearLayout;
import android.widget.TextView;
import android.widget.Toast;

import androidx.appcompat.app.AlertDialog;
import androidx.appcompat.app.AppCompatActivity;

import java.text.DecimalFormat;
import java.text.DecimalFormatSymbols;
import java.util.Locale;

public class MainActivity extends AppCompatActivity {

    private static final String PREFS_NAME = "SPX_SAN_LUONG_PREFS";
    private EditText[] etCounts = new EditText[8];
    private TextView[] tvFees = new TextView[8];
    private TextView[] tvTierInfos = new TextView[8];

    private TextView tvTotalOrders;
    private TextView tvTotalMoney;
    private DecimalFormat moneyFormat;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_main);

        DecimalFormatSymbols symbols = new DecimalFormatSymbols(Locale.getDefault());
        symbols.setGroupingSeparator('.');
        moneyFormat = new DecimalFormat("#,###", symbols);

        tvTotalOrders = findViewById(R.id.tvTotalOrders);
        tvTotalMoney = findViewById(R.id.tvTotalMoney);
        LinearLayout containerWeights = findViewById(R.id.containerWeights);
        Button btnReset = findViewById(R.id.btnReset);

        SharedPreferences prefs = getSharedPreferences(PREFS_NAME, MODE_PRIVATE);

        for (int i = 0; i < 8; i++) {
            final int index = i;
            View row = LayoutInflater.from(this).inflate(R.layout.item_weight_row, containerWeights, false);

            TextView tvWeightLabel = row.findViewById(R.id.tvWeightLabel);
            etCounts[i] = row.findViewById(R.id.etOrderCount);
            tvFees[i] = row.findViewById(R.id.tvRowFee);
            tvTierInfos[i] = row.findViewById(R.id.tvTierInfo);
            Button btnPlus1 = row.findViewById(R.id.btnPlus1);
            Button btnMinus1 = row.findViewById(R.id.btnMinus1);

            tvWeightLabel.setText(FeeTable5.WEIGHT_LABELS[i]);

            int savedVal = prefs.getInt("weight_" + i, 0);
            if (savedVal > 0) {
                etCounts[i].setText(String.valueOf(savedVal));
            }

            btnPlus1.setOnClickListener(v -> adjustCount(index, 1));
            btnMinus1.setOnClickListener(v -> adjustCount(index, -1));

            etCounts[i].addTextChangedListener(new TextWatcher() {
                @Override
                public void beforeTextChanged(CharSequence s, int start, int count, int after) {}

                @Override
                public void onTextChanged(CharSequence s, int start, int before, int count) {}

                @Override
                public void afterTextChanged(Editable s) {
                    recalculateAll();
                }
            });

            containerWeights.addView(row);
        }

        btnReset.setOnClickListener(v -> {
            new AlertDialog.Builder(this)
                    .setTitle("Xóa dữ liệu tháng")
                    .setMessage("Đặt lại toàn bộ số đơn các mức kg về 0?")
                    .setPositiveButton("Đồng ý", (dialog, which) -> {
                        for (int i = 0; i < 8; i++) {
                            etCounts[i].setText("");
                        }
                        recalculateAll();
                        Toast.makeText(this, "Đã đặt lại về 0", Toast.LENGTH_SHORT).show();
                    })
                    .setNegativeButton("Hủy", null)
                    .show();
        });

        recalculateAll();
    }

    private void adjustCount(int index, int delta) {
        int current = getIntValue(etCounts[index]);
        int next = Math.max(0, current + delta);
        etCounts[index].setText(next == 0 ? "" : String.valueOf(next));
        etCounts[index].setSelection(etCounts[index].getText().length());
    }

    private int getIntValue(EditText et) {
        String str = et.getText().toString().trim();
        if (str.isEmpty()) return 0;
        try {
            return Integer.parseInt(str);
        } catch (NumberFormatException e) {
            return 0;
        }
    }

    private void recalculateAll() {
        int totalOrders = 0;
        long totalMoney = 0;
        SharedPreferences.Editor editor = getSharedPreferences(PREFS_NAME, MODE_PRIVATE).edit();

        for (int i = 0; i < 8; i++) {
            int count = getIntValue(etCounts[i]);
            editor.putInt("weight_" + i, count);
            totalOrders += count;

            FeeTable5.CalculationResult res = FeeTable5.calculateByWeight(count, i);
            totalMoney += res.feeVnd;

            tvFees[i].setText(moneyFormat.format(res.feeVnd) + " đ");

            if (count == 0) {
                tvTierInfos[i].setText("Mốc 1-14: +" + moneyFormat.format(res.nextTierGainVnd) + "đ");
            } else if (res.ordersToNextTier > 0) {
                tvTierInfos[i].setText("Mốc " + res.tierRange + " | Thiếu " + res.ordersToNextTier + " đơn (+" + moneyFormat.format(res.nextTierGainVnd) + "đ)");
            } else {
                tvTierInfos[i].setText("Mốc " + res.tierRange + " (Tối đa)");
            }
        }

        editor.apply();
        tvTotalOrders.setText(moneyFormat.format(totalOrders) + " đơn");
        tvTotalMoney.setText(moneyFormat.format(totalMoney) + " đ");
    }
}
