package com.example.tilecalculator;

import android.app.*;
import android.os.Bundle;
import android.content.*;
import android.graphics.Color;
import android.graphics.Typeface;
import android.graphics.drawable.GradientDrawable;
import android.text.InputType;
import android.view.*;
import android.view.inputmethod.InputMethodManager;
import android.widget.*;

import java.text.DecimalFormat;
import java.text.SimpleDateFormat;
import java.util.*;

public class MainActivity extends Activity {

    private Spinner pitchSpinner;
    private Spinner sizeSpinner;
    private EditText widthInput;
    private EditText heightInput;
    private TextView resultView;
    private String lastResult = "";
    private SharedPreferences prefs;

    private static final String HISTORY_KEY = "history";

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);

        prefs = getSharedPreferences("tile_calc", MODE_PRIVATE);

        Window window = getWindow();
        window.setBackgroundDrawableResource(android.R.color.transparent);
        window.addFlags(WindowManager.LayoutParams.FLAG_DIM_BEHIND);
        WindowManager.LayoutParams params = window.getAttributes();
        params.dimAmount = 0.55f;
        window.setAttributes(params);

        setContentView(buildPopup());
    }

    @Override
    protected void onStart() {
        super.onStart();

        Window window = getWindow();
        DisplayMetricsHolder metrics = new DisplayMetricsHolder(this);
        int width = Math.min(metrics.screenWidth - dp(32), dp(460));
        window.setLayout(width, WindowManager.LayoutParams.WRAP_CONTENT);
        window.setGravity(Gravity.CENTER);
    }

    private View buildPopup() {
        LinearLayout card = new LinearLayout(this);
        card.setOrientation(LinearLayout.VERTICAL);
        card.setPadding(dp(20), dp(18), dp(20), dp(18));
        card.setBackground(rounded(Color.WHITE, 22));

        LinearLayout titleRow = new LinearLayout(this);
        titleRow.setOrientation(LinearLayout.HORIZONTAL);
        titleRow.setGravity(Gravity.CENTER_VERTICAL);

        TextView title = new TextView(this);
        title.setText("LED 타일 계산");
        title.setTextSize(24);
        title.setTypeface(Typeface.DEFAULT, Typeface.BOLD);
        title.setTextColor(Color.rgb(20, 24, 32));
        titleRow.addView(title, new LinearLayout.LayoutParams(0, -2, 1));

        TextView close = new TextView(this);
        close.setText("✕");
        close.setTextSize(22);
        close.setGravity(Gravity.CENTER);
        close.setTextColor(Color.DKGRAY);
        close.setPadding(dp(12), dp(6), dp(4), dp(6));
        close.setOnClickListener(v -> finish());
        titleRow.addView(close);

        card.addView(titleRow);

        TextView desc = new TextView(this);
        desc.setText("타일 제원과 설치 크기를 선택하세요.");
        desc.setTextSize(14);
        desc.setTextColor(Color.GRAY);
        desc.setPadding(0, dp(4), 0, dp(12));
        card.addView(desc);

        card.addView(label("픽셀 피치"));
        pitchSpinner = spinner(new String[]{"1.9mm", "2.9mm", "3.9mm"});
        card.addView(pitchSpinner);

        card.addView(label("타일 크기"));
        sizeSpinner = spinner(new String[]{"500×500mm", "500×1000mm"});
        card.addView(sizeSpinner);

        LinearLayout inputRow = new LinearLayout(this);
        inputRow.setOrientation(LinearLayout.HORIZONTAL);

        LinearLayout widthBox = new LinearLayout(this);
        widthBox.setOrientation(LinearLayout.VERTICAL);
        widthBox.addView(label("설치 가로 (m)"));
        widthInput = numberInput("예: 6");
        widthBox.addView(widthInput);

        LinearLayout heightBox = new LinearLayout(this);
        heightBox.setOrientation(LinearLayout.VERTICAL);
        heightBox.setPadding(dp(10), 0, 0, 0);
        heightBox.addView(label("설치 세로 (m)"));
        heightInput = numberInput("예: 4");
        heightBox.addView(heightInput);

        inputRow.addView(widthBox, new LinearLayout.LayoutParams(0, -2, 1));
        inputRow.addView(heightBox, new LinearLayout.LayoutParams(0, -2, 1));

        card.addView(inputRow);

        Button calculate = new Button(this);
        calculate.setText("계산하기");
        calculate.setTextSize(17);
        calculate.setTypeface(Typeface.DEFAULT, Typeface.BOLD);
        calculate.setTextColor(Color.WHITE);
        calculate.setAllCaps(false);
        calculate.setBackground(rounded(Color.rgb(37, 99, 235), 14));

        LinearLayout.LayoutParams calcLp = new LinearLayout.LayoutParams(-1, dp(54));
        calcLp.setMargins(0, dp(16), 0, 0);
        card.addView(calculate, calcLp);

        resultView = new TextView(this);
        resultView.setText("계산 결과가 여기에 표시됩니다.");
        resultView.setTextSize(16);
        resultView.setTextColor(Color.GRAY);
        resultView.setLineSpacing(0, 1.15f);
        resultView.setPadding(dp(16), dp(15), dp(16), dp(15));
        resultView.setBackground(rounded(Color.rgb(245, 247, 251), 14));

        LinearLayout.LayoutParams resultLp = new LinearLayout.LayoutParams(-1, -2);
        resultLp.setMargins(0, dp(14), 0, 0);
        card.addView(resultView, resultLp);

        LinearLayout actionRow = new LinearLayout(this);
        actionRow.setOrientation(LinearLayout.HORIZONTAL);

        Button copy = secondaryButton("결과 복사");
        Button save = secondaryButton("기록 저장");
        Button history = secondaryButton("기록 보기");

        actionRow.addView(copy, new LinearLayout.LayoutParams(0, dp(48), 1));
        actionRow.addView(save, withLeftMargin(new LinearLayout.LayoutParams(0, dp(48), 1), dp(7)));
        actionRow.addView(history, withLeftMargin(new LinearLayout.LayoutParams(0, dp(48), 1), dp(7)));

        LinearLayout.LayoutParams actionLp = new LinearLayout.LayoutParams(-1, -2);
        actionLp.setMargins(0, dp(10), 0, 0);
        card.addView(actionRow, actionLp);

        calculate.setOnClickListener(v -> calculate());
        copy.setOnClickListener(v -> copyResult());
        save.setOnClickListener(v -> saveHistory());
        history.setOnClickListener(v -> showHistory());

        return card;
    }

    private void calculate() {
        hideKeyboard();

        String widthText = widthInput.getText().toString().trim();
        String heightText = heightInput.getText().toString().trim();

        if (widthText.isEmpty() || heightText.isEmpty()) {
            toast("가로와 세로 길이를 입력하세요.");
            return;
        }

        double installWidth;
        double installHeight;

        try {
            installWidth = Double.parseDouble(widthText);
            installHeight = Double.parseDouble(heightText);
        } catch (Exception e) {
            toast("숫자를 정확히 입력하세요.");
            return;
        }

        if (installWidth <= 0 || installHeight <= 0) {
            toast("0보다 큰 값을 입력하세요.");
            return;
        }

        String pitch = pitchSpinner.getSelectedItem().toString();
        String tileSize = sizeSpinner.getSelectedItem().toString();

        double tileWidthM = 0.5;
        double tileHeightM;
        int pixelWidth;
        int pixelHeight;
        int wattsPerTile;
        int tilesPerBox;

        if (tileSize.equals("500×1000mm")) {
            tileHeightM = 1.0;
            wattsPerTile = 300;
            tilesPerBox = 14;

            if (pitch.equals("1.9mm")) {
                pixelWidth = 256;
                pixelHeight = 512;
            } else if (pitch.equals("2.9mm")) {
                pixelWidth = 168;
                pixelHeight = 336;
            } else {
                pixelWidth = 128;
                pixelHeight = 256;
            }
        } else {
            tileHeightM = 0.5;
            wattsPerTile = 150;
            tilesPerBox = 28;

            if (pitch.equals("1.9mm")) {
                pixelWidth = 256;
                pixelHeight = 256;
            } else if (pitch.equals("2.9mm")) {
                pixelWidth = 168;
                pixelHeight = 168;
            } else {
                pixelWidth = 128;
                pixelHeight = 128;
            }
        }

        int horizontalTiles = (int)Math.ceil(installWidth / tileWidthM);
        int verticalTiles = (int)Math.ceil(installHeight / tileHeightM);
        int totalTiles = horizontalTiles * verticalTiles;

        int boxes = (int)Math.ceil(totalTiles / (double)tilesPerBox);
        int remainingTiles = boxes * tilesPerBox - totalTiles;

        long totalPixelWidth = (long)horizontalTiles * pixelWidth;
        long totalPixelHeight = (long)verticalTiles * pixelHeight;
        long totalWatts = (long)totalTiles * wattsPerTile;

        lastResult =
                "피치 / 타일 : " + pitch + " / " + tileSize + "\n" +
                "설치 크기 : " + trim(installWidth) + "m × " + trim(installHeight) + "m\n" +
                "타일 배열 : " + horizontalTiles + "장 × " + verticalTiles + "장\n\n" +
                "가로 × 세로 픽셀 : " +
                formatInteger(totalPixelWidth) + "px × " +
                formatInteger(totalPixelHeight) + "px\n" +
                "총 타일 : " + totalTiles + "장\n" +
                "필요 박스 : " + boxes + "박스\n" +
                "사용 후 남는 타일 : " + remainingTiles + "장\n" +
                "소비전력 : " + formatPower(totalWatts);

        resultView.setText(lastResult);
        resultView.setTextColor(Color.rgb(20, 24, 32));
    }

    private void copyResult() {
        if (lastResult.isEmpty()) {
            toast("먼저 계산하세요.");
            return;
        }

        ClipboardManager clipboard =
                (ClipboardManager)getSystemService(CLIPBOARD_SERVICE);
        clipboard.setPrimaryClip(
                ClipData.newPlainText("LED 타일 계산 결과", lastResult)
        );
        toast("결과를 복사했습니다.");
    }

    private void saveHistory() {
        if (lastResult.isEmpty()) {
            toast("먼저 계산하세요.");
            return;
        }

        String time = new SimpleDateFormat(
                "yyyy.MM.dd HH:mm", Locale.KOREA
        ).format(new Date());

        String entry = time + "\n" + lastResult;
        String old = prefs.getString(HISTORY_KEY, "");
        String updated = entry + (old.isEmpty() ? "" : "\n---ENTRY---\n" + old);

        prefs.edit().putString(HISTORY_KEY, updated).apply();
        toast("기록에 저장했습니다.");
    }

    private void showHistory() {
        String data = prefs.getString(HISTORY_KEY, "");

        if (data.isEmpty()) {
            new AlertDialog.Builder(this)
                    .setTitle("계산 기록")
                    .setMessage("저장된 기록이 없습니다.")
                    .setPositiveButton("확인", null)
                    .show();
            return;
        }

        String[] entries = data.split("\n---ENTRY---\n");
        String[] titles = new String[entries.length];

        for (int i = 0; i < entries.length; i++) {
            String[] lines = entries[i].split("\n");
            titles[i] = lines.length > 1
                    ? lines[0] + "\n" + lines[1]
                    : entries[i];
        }

        new AlertDialog.Builder(this)
                .setTitle("계산 기록")
                .setItems(titles, (dialog, which) -> showHistoryEntry(entries[which]))
                .setNeutralButton("전체 삭제", (dialog, which) -> confirmClearHistory())
                .setNegativeButton("닫기", null)
                .show();
    }

    private void showHistoryEntry(String entry) {
        new AlertDialog.Builder(this)
                .setTitle("계산 기록")
                .setMessage(entry)
                .setPositiveButton("복사", (dialog, which) -> {
                    ClipboardManager clipboard =
                            (ClipboardManager)getSystemService(CLIPBOARD_SERVICE);
                    clipboard.setPrimaryClip(
                            ClipData.newPlainText("LED 타일 계산 기록", entry)
                    );
                    toast("기록을 복사했습니다.");
                })
                .setNegativeButton("닫기", null)
                .show();
    }

    private void confirmClearHistory() {
        new AlertDialog.Builder(this)
                .setTitle("기록 전체 삭제")
                .setMessage("저장된 계산 기록을 전부 삭제할까요?")
                .setNegativeButton("취소", null)
                .setPositiveButton("삭제", (dialog, which) -> {
                    prefs.edit().remove(HISTORY_KEY).apply();
                    toast("기록을 삭제했습니다.");
                })
                .show();
    }

    private Spinner spinner(String[] values) {
        Spinner spinner = new Spinner(this);
        ArrayAdapter<String> adapter = new ArrayAdapter<>(
                this,
                android.R.layout.simple_spinner_dropdown_item,
                values
        );
        spinner.setAdapter(adapter);
        spinner.setPadding(dp(10), 0, dp(8), 0);
        spinner.setBackground(rounded(Color.rgb(245, 247, 251), 12));
        spinner.setLayoutParams(new LinearLayout.LayoutParams(-1, dp(52)));
        return spinner;
    }

    private TextView label(String text) {
        TextView label = new TextView(this);
        label.setText(text);
        label.setTextSize(14);
        label.setTypeface(Typeface.DEFAULT, Typeface.BOLD);
        label.setTextColor(Color.rgb(70, 75, 85));
        label.setPadding(0, dp(9), 0, dp(5));
        return label;
    }

    private EditText numberInput(String hint) {
        EditText input = new EditText(this);
        input.setHint(hint);
        input.setTextSize(17);
        input.setSingleLine(true);
        input.setInputType(
                InputType.TYPE_CLASS_NUMBER |
                InputType.TYPE_NUMBER_FLAG_DECIMAL
        );
        input.setPadding(dp(12), 0, dp(12), 0);
        input.setBackground(rounded(Color.rgb(245, 247, 251), 12));
        input.setLayoutParams(new LinearLayout.LayoutParams(-1, dp(52)));
        return input;
    }

    private Button secondaryButton(String text) {
        Button button = new Button(this);
        button.setText(text);
        button.setTextSize(13);
        button.setAllCaps(false);
        button.setTextColor(Color.rgb(35, 45, 65));
        button.setBackground(rounded(Color.rgb(235, 239, 247), 12));
        return button;
    }

    private LinearLayout.LayoutParams withLeftMargin(
            LinearLayout.LayoutParams params,
            int margin
    ) {
        params.setMargins(margin, 0, 0, 0);
        return params;
    }

    private GradientDrawable rounded(int color, int radiusDp) {
        GradientDrawable drawable = new GradientDrawable();
        drawable.setColor(color);
        drawable.setCornerRadius(dp(radiusDp));
        return drawable;
    }

    private void hideKeyboard() {
        View focus = getCurrentFocus();
        if (focus != null) {
            InputMethodManager manager =
                    (InputMethodManager)getSystemService(INPUT_METHOD_SERVICE);
            manager.hideSoftInputFromWindow(focus.getWindowToken(), 0);
            focus.clearFocus();
        }
    }

    private String trim(double value) {
        if (value == Math.rint(value)) {
            return String.valueOf((int)value);
        }
        return new DecimalFormat("0.##").format(value);
    }

    private String formatInteger(long value) {
        return new DecimalFormat("#,###").format(value);
    }

    private String formatPower(long watts) {
        DecimalFormat format = new DecimalFormat("#,##0.##");
        if (watts >= 1000) {
            return format.format(watts / 1000.0) + "kW";
        }
        return format.format(watts) + "W";
    }

    private int dp(int value) {
        return (int)(
                value * getResources().getDisplayMetrics().density + 0.5f
        );
    }

    private void toast(String message) {
        Toast.makeText(this, message, Toast.LENGTH_SHORT).show();
    }

    private static class DisplayMetricsHolder {
        final int screenWidth;

        DisplayMetricsHolder(Context context) {
            screenWidth = context.getResources()
                    .getDisplayMetrics().widthPixels;
        }
    }
}
