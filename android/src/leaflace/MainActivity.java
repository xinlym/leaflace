package leaflace;

import android.app.Activity;
import android.app.AlertDialog;
import android.content.ContentResolver;
import android.content.Intent;
import android.content.SharedPreferences;
import android.content.res.ColorStateList;
import android.content.res.Configuration;
import android.graphics.Rect;
import android.graphics.Typeface;
import android.graphics.drawable.GradientDrawable;
import android.graphics.drawable.StateListDrawable;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.text.Layout;
import android.text.SpannableString;
import android.text.style.TypefaceSpan;
import android.view.Gravity;
import android.view.View;
import android.widget.Button;
import android.widget.CheckBox;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;
import java.io.IOException;
import java.util.List;
import static android.graphics.Color.WHITE;
import static android.view.ViewGroup.LayoutParams.MATCH_PARENT;
import static android.view.ViewGroup.LayoutParams.WRAP_CONTENT;
import static leaflace.Words.Key.*;

public final class MainActivity extends Activity {
    private static final int FRONT = 1, BACK = 2, SAVE = 3;
    private static final int INK = 0xff242424, MUTED = 0xff595955, RULE = 0xffdeddd8;
    private static final int RUST = 0xff9b4329, FOCUS = 0xffa04c30;
    private SharedPreferences prefs;
    private Work work;
    private Words words;
    private ScrollView scroll;
    private LinearLayout paper, ledger;
    private TextView intro, heading, total, metadata, status;
    private Button language, front, back, export;
    private CheckBox reverse;
    private boolean stackPages;
    private List<Core.Source> rendered;

    /** Retain the selection and any in-flight operation across configuration changes. */
    private static final class Work {
        final Session session = new Session();
        MainActivity owner;

        void start(ContentResolver resolver, int action, Intent data) {
            boolean saving = action == SAVE;
            session.busy(saving ? WRITING : CHECKING);
            owner.render();
            List<Core.Source> pages = session.pages;
            new Thread(() -> {
                List<Core.Source> checked = null;
                Words.Key error = null;
                try {
                    if (saving) Documents.save(resolver, data.getData(), pages);
                    else checked = Documents.read(resolver, data);
                } catch (Core.Failure failure) {
                    error = failure.key;
                } catch (IOException | RuntimeException failure) {
                    error = saving ? WRITE_ERROR : READ_ERROR;
                }
                List<Core.Source> batch = checked;
                Words.Key result = error;
                new Handler(Looper.getMainLooper()).post(() -> {
                    if (saving) session.saved(result);
                    else session.selected(action == FRONT, batch, result);
                    if (owner != null) owner.render();
                });
            }, "LeafLace").start();
        }
    }

    @Override public Object onRetainNonConfigurationInstance() { return work; }

    @Override protected void onDestroy() {
        if (work.owner == this) work.owner = null;
        super.onDestroy();
    }

    @Override protected void onCreate(Bundle state) {
        super.onCreate(state);
        work = (Work) getLastNonConfigurationInstance();
        if (work == null) work = new Work();
        work.owner = this;
        prefs = getSharedPreferences("leaflace", MODE_PRIVATE);
        build();
        translate();
    }

    private void pick(int request) {
        Session s = work.session;
        if (s.busy() || (request == SAVE && !s.canExport())) return;
        try {
            startActivityForResult(request == SAVE ? Documents.archive() : Documents.images(), request);
        } catch (RuntimeException missingProvider) {
            s.message = request == SAVE ? WRITE_ERROR : READ_ERROR;
            render();
        }
    }

    @Override protected void onActivityResult(int request, int result, Intent data) {
        super.onActivityResult(request, result, data);
        if (result != RESULT_OK || request < FRONT || request > SAVE || work.session.busy()) return;
        // Process death while in the save picker also discards the temporary grants.
        if (request == SAVE && !work.session.canExport()) {
            work.session.message = READ_ERROR;
            render();
            return;
        }
        work.start(getApplicationContext().getContentResolver(), request, data);
    }

    private int dp(int value) {
        return Math.round(getResources().getDisplayMetrics().density * value);
    }

    private LinearLayout group(boolean column) {
        LinearLayout group = new LinearLayout(this);
        group.setOrientation(column ? LinearLayout.VERTICAL : LinearLayout.HORIZONTAL);
        return group;
    }

    private void add(LinearLayout parent, View child, int gap) {
        boolean column = parent.getOrientation() == LinearLayout.VERTICAL;
        LinearLayout.LayoutParams p = new LinearLayout.LayoutParams(column ? MATCH_PARENT : 0,
                WRAP_CONTENT, column ? 0 : 1);
        if (column) p.topMargin = dp(gap);
        else p.leftMargin = dp(gap);
        parent.addView(child, p);
    }

    private TextView format(TextView text, int size, int color, boolean strong) {
        text.setTypeface(Typeface.create(strong ? "sans-serif-medium" : "sans-serif", Typeface.NORMAL));
        text.setTextSize(size);
        text.setTextColor(color);
        text.setIncludeFontPadding(false);
        text.setBreakStrategy(Layout.BREAK_STRATEGY_SIMPLE);
        text.setLineSpacing(dp(2), 1);
        text.setSingleLine(false);
        text.setHorizontallyScrolling(false);
        return text;
    }

    private TextView label(int size, int color, boolean strong) {
        return format(new TextView(this), size, color, strong);
    }

    private GradientDrawable box(int color, int border, int stroke) {
        GradientDrawable shape = new GradientDrawable();
        shape.setColor(color);
        shape.setStroke(dp(stroke), border);
        shape.setCornerRadius(dp(8));
        return shape;
    }

    private void control(Button button, boolean primary, boolean outline) {
        format(button, 16, INK, true);
        button.setStateListAnimator(null);
        button.setAllCaps(false);
        button.setMinHeight(dp(48));
        button.setMinimumHeight(dp(48));
        button.setMinimumWidth(0);
        button.setMinWidth(0);
        int fill = primary ? INK : WHITE;
        int border = outline ? 0xffaaa9a3 : fill;
        int[] disabled = {-android.R.attr.state_enabled};
        StateListDrawable background = new StateListDrawable();
        background.addState(disabled, box(primary ? 0xffe6e5e2 : WHITE, outline ? RULE : WHITE, 1));
        background.addState(new int[]{android.R.attr.state_pressed},
                box(primary ? 0xff444444 : 0xffefeeeb, border, 1));
        background.addState(new int[]{android.R.attr.state_focused}, box(fill, FOCUS, 3));
        background.addState(new int[]{}, box(fill, border, 1));
        button.setBackgroundTintList(null);
        button.setBackground(background);
        button.setPadding(dp(8), dp(8), dp(8), dp(8));
        button.setTextColor(new ColorStateList(new int[][]{disabled, {}},
                new int[]{MUTED, primary ? WHITE : INK}));
        button.setOnFocusChangeListener((v, focused) -> {
            if (focused) v.post(() -> v.requestRectangleOnScreen(
                    new Rect(0, -dp(8), v.getWidth(), v.getHeight() + dp(8)), true));
        });
    }

    private Button button(boolean primary, Runnable action) {
        Button button = new Button(this);
        control(button, primary, !primary);
        button.setOnClickListener(v -> action.run());
        return button;
    }

    private void rule(LinearLayout parent, int gap) {
        View rule = new View(this);
        rule.setBackgroundColor(RULE);
        LinearLayout.LayoutParams p = new LinearLayout.LayoutParams(MATCH_PARENT, dp(1));
        p.topMargin = dp(gap);
        parent.addView(rule, p);
    }

    private void build() {
        Configuration cfg = getResources().getConfiguration();
        boolean stack = Session.stackInputs(cfg.screenWidthDp, cfg.fontScale);
        stackPages = Session.stackPages(cfg.screenWidthDp, cfg.fontScale);
        scroll = new ScrollView(this);
        scroll.setFillViewport(true);
        scroll.setBackgroundColor(WHITE);
        scroll.setOnApplyWindowInsetsListener((v, insets) -> {
            v.setPadding(insets.getSystemWindowInsetLeft(), insets.getSystemWindowInsetTop(),
                    insets.getSystemWindowInsetRight(), insets.getSystemWindowInsetBottom());
            return insets;
        });
        paper = group(true);
        paper.setBackgroundColor(WHITE);
        int edge = dp(Math.max(16, (cfg.screenWidthDp - 760) / 2));
        paper.setPadding(edge, dp(16), edge, dp(24));
        scroll.addView(paper, MATCH_PARENT, WRAP_CONTENT);
        setContentView(scroll);

        LinearLayout header = group(Session.stackHeader(cfg.screenWidthDp, cfg.fontScale));
        header.setGravity(Gravity.CENTER_VERTICAL);
        TextView title = label(24, INK, true);
        title.setText("LeafLace");
        add(header, title, 0);
        language = button(false, this::chooseLanguage);
        language.setTextSize(14);
        LinearLayout.LayoutParams languageSize = new LinearLayout.LayoutParams(WRAP_CONTENT, WRAP_CONTENT);
        if (header.getOrientation() == LinearLayout.VERTICAL) languageSize.topMargin = dp(8);
        else languageSize.leftMargin = dp(8);
        header.addView(language, languageSize);
        add(paper, header, 0);
        add(paper, intro = label(16, MUTED, false), 8);
        rule(paper, 16);

        LinearLayout inputs = group(stack);
        add(inputs, front = button(false, () -> pick(FRONT)), 0);
        add(inputs, back = button(false, () -> pick(BACK)), 8);
        add(paper, inputs, 16);
        reverse = new CheckBox(this);
        control(reverse, false, false);
        reverse.setButtonTintList(ColorStateList.valueOf(INK));
        reverse.setOnClickListener(v -> {
            work.session.toggle();
            render();
        });
        add(paper, reverse, 8);
        add(paper, export = button(true, () -> pick(SAVE)), 8);
        add(paper, metadata = label(14, MUTED, false), 8);

        LinearLayout preview = group(false);
        add(preview, heading = label(16, INK, true), 0);
        total = label(14, MUTED, false);
        total.setGravity(Gravity.END);
        add(preview, total, 8);
        add(paper, preview, 24);
        rule(paper, 8);
        add(paper, status = label(14, MUTED, false), 16);
        status.setAccessibilityLiveRegion(View.ACCESSIBILITY_LIVE_REGION_POLITE);
        add(paper, ledger = group(true), 0);
    }

    private void chooseLanguage() {
        new AlertDialog.Builder(this).setTitle(words.get(LANGUAGE))
                .setSingleChoiceItems(words.labels(), Session.language(prefs), (dialog, index) -> {
                    Session.choose(prefs, index);
                    dialog.dismiss();
                    translate();
                }).show();
    }

    private void translate() {
        int index = Session.language(prefs);
        words = new Words(Words.CODES[index], getResources().getConfiguration().getLocales().get(0));
        language.setText(words.get(LANGUAGE) + "  ·  " + words.labels()[index]);
        intro.setText(words.get(INTRO));
        reverse.setText(words.get(REVERSE));
        heading.setText(words.get(PREVIEW));
        export.setText(words.get(EXPORT));
        metadata.setText(words.get(METADATA));
        render();
    }

    private void count(Button button, Words.Key key, int n) {
        String name = words.get(key);
        SpannableString caption = new SpannableString(name + "  " + n);
        caption.setSpan(new TypefaceSpan("monospace"), name.length(), caption.length(), 0);
        button.setText(caption);
    }

    private void render() {
        Session s = work.session;
        count(front, PICK_FRONTS, s.fronts.size());
        count(back, PICK_BACKS, s.backs.size());
        reverse.setChecked(s.reverse);
        front.setEnabled(!s.busy());
        back.setEnabled(!s.busy());
        reverse.setEnabled(!s.busy());
        export.setEnabled(s.canExport());
        total.setText(words.get(PAGES).replace("{n}", Integer.toString(s.pages.size())));
        Words.Key message = s.message == null && s.pages.isEmpty() ? EMPTY : s.message;
        status.setVisibility(message == null ? View.GONE : View.VISIBLE);
        status.setText(message == null ? "" : words.get(message));
        status.setTextColor(s.busy() || message == SAVED || message == EMPTY ? MUTED : RUST);
        if (rendered == s.pages) return;
        rendered = s.pages;
        ledger.removeAllViews();
        for (int i = 0; i < rendered.size(); i += 2) {
            LinearLayout pair = group(stackPages);
            add(pair, page(i), 0);
            add(pair, page(i + 1), stackPages ? 8 : 16);
            add(ledger, pair, 16);
            rule(ledger, 16);
        }
    }

    private View page(int i) {
        LinearLayout row = group(false);
        TextView number = label(14, RUST, false);
        number.setTypeface(Typeface.MONOSPACE);
        number.setText(Core.number(i + 1));
        row.addView(number, WRAP_CONTENT, WRAP_CONTENT);
        TextView file = label(16, INK, false);
        file.setText(rendered.get(i).name());
        file.setTextDirection(View.TEXT_DIRECTION_FIRST_STRONG_LTR);
        add(row, file, 16);
        return row;
    }
}
