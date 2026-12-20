package com.hajs110208.hpespoofer;

import android.app.Activity;
import android.content.Context;
import android.content.SharedPreferences;
import android.graphics.Typeface;
import android.os.Bundle;
import android.text.InputType;
import android.view.Gravity;
import android.view.View;
import android.view.ViewGroup;
import android.widget.Button;
import android.widget.EditText;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;
import android.widget.Toast;

/** Edits the two settings the hook reads: the target package list and the Build fields. */
public class MainActivity extends Activity {
    private EditText targets;
    private EditText spoof;

    @Override
    @SuppressWarnings("deprecation")
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);

        float dp = getResources().getDisplayMetrics().density;
        int pad = (int) (16 * dp);

        LinearLayout column = new LinearLayout(this);
        column.setOrientation(LinearLayout.VERTICAL);
        column.setPadding(pad, pad, pad, pad);

        column.addView(text(getString(R.string.intro), false, pad));

        column.addView(text(getString(R.string.targets_label), true, pad / 2));
        targets = editor(prefs().getString(Config.KEY_TARGETS, Config.DEFAULT_TARGETS));
        column.addView(targets);

        column.addView(text(getString(R.string.spoof_label), true, pad / 2));
        spoof = editor(prefs().getString(Config.KEY_SPOOF, Config.DEFAULT_SPOOF));
        column.addView(spoof);

        LinearLayout buttons = new LinearLayout(this);
        buttons.setOrientation(LinearLayout.HORIZONTAL);
        buttons.setGravity(Gravity.END);
        buttons.setPadding(0, pad / 2, 0, 0);
        Button reset = new Button(this);
        reset.setText(R.string.reset);
        reset.setOnClickListener(v -> {
            targets.setText(Config.DEFAULT_TARGETS);
            spoof.setText(Config.DEFAULT_SPOOF);
        });
        Button save = new Button(this);
        save.setText(R.string.save);
        save.setOnClickListener(v -> save());
        buttons.addView(reset);
        buttons.addView(save);
        column.addView(buttons);

        ScrollView scroll = new ScrollView(this);
        scroll.setFillViewport(true);
        scroll.addView(column);
        // targetSdk 35 draws edge to edge, so keep the content out of the system bars.
        scroll.setOnApplyWindowInsetsListener((v, insets) -> {
            v.setPadding(insets.getSystemWindowInsetLeft(), insets.getSystemWindowInsetTop(),
                    insets.getSystemWindowInsetRight(), insets.getSystemWindowInsetBottom());
            return insets;
        });
        setContentView(scroll);
    }

    /** World readable so hooked apps can read it; LSPosed allows this for active modules. */
    @SuppressWarnings({"deprecation", "WorldReadableFiles"})
    private SharedPreferences prefs() {
        try {
            return getSharedPreferences(Config.PREFS, Context.MODE_WORLD_READABLE);
        } catch (SecurityException e) {
            return getSharedPreferences(Config.PREFS, Context.MODE_PRIVATE);
        }
    }

    private void save() {
        boolean readable = true;
        SharedPreferences p;
        try {
            p = getSharedPreferences(Config.PREFS, Context.MODE_WORLD_READABLE);
        } catch (SecurityException e) {
            p = getSharedPreferences(Config.PREFS, Context.MODE_PRIVATE);
            readable = false;
        }
        p.edit()
                .putString(Config.KEY_TARGETS, targets.getText().toString())
                .putString(Config.KEY_SPOOF, spoof.getText().toString())
                .apply();
        Toast.makeText(this, readable ? R.string.saved : R.string.saved_private,
                Toast.LENGTH_LONG).show();
    }

    private TextView text(String s, boolean bold, int bottomPad) {
        TextView t = new TextView(this);
        t.setText(s);
        t.setTextSize(bold ? 14 : 15);
        if (bold) t.setTypeface(Typeface.DEFAULT_BOLD);
        t.setPadding(0, 0, 0, bottomPad);
        return t;
    }

    private EditText editor(String value) {
        EditText e = new EditText(this);
        e.setText(value);
        e.setTypeface(Typeface.MONOSPACE);
        e.setTextSize(13);
        e.setHorizontallyScrolling(true);
        e.setGravity(Gravity.TOP | Gravity.START);
        e.setMinLines(5);
        e.setInputType(InputType.TYPE_CLASS_TEXT | InputType.TYPE_TEXT_FLAG_MULTI_LINE
                | InputType.TYPE_TEXT_FLAG_NO_SUGGESTIONS);
        e.setLayoutParams(new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT));
        return e;
    }
}
