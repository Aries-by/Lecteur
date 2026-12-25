package com.uc.office.reader;

import android.app.Activity;
import android.app.Dialog;
import android.graphics.Color;
import android.graphics.drawable.ColorDrawable;
import android.text.TextUtils;
import android.view.Gravity;
import android.view.View;
import android.view.ViewGroup;
import android.view.Window;
import android.view.WindowManager;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;

/**
 * iOS-style in-app dialogs (rounded grouped card, centered text, tinted actions)
 * used instead of the platform AlertDialog so popups match the rest of the UI
 * in both light and dark themes.
 */
public final class IosDialog {
    public interface Action {
        void run();
    }

    public interface ChoiceAction {
        void onChoice(int index);
    }

    private IosDialog() {
    }

    private static void showSized(Activity a, Dialog d) {
        d.show();
        Window w = d.getWindow();
        if (w == null) {
            return;
        }
        w.setBackgroundDrawable(new ColorDrawable(Color.TRANSPARENT));
        w.addFlags(WindowManager.LayoutParams.FLAG_DIM_BEHIND);
        WindowManager.LayoutParams lp = w.getAttributes();
        lp.dimAmount = 0.38f;
        int screen = a.getResources().getDisplayMetrics().widthPixels;
        int width = (int) (screen * 0.84f);
        int max = IosUi.dp(a, 360);
        if (width > max) {
            width = max;
        }
        if (width > screen - IosUi.dp(a, 40)) {
            width = screen - IosUi.dp(a, 40);
        }
        lp.width = width;
        lp.height = WindowManager.LayoutParams.WRAP_CONTENT;
        lp.gravity = Gravity.CENTER;
        w.setAttributes(lp);
    }

    private static View divider(Activity a) {
        View v = new View(a);
        v.setLayoutParams(new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, Math.max(1, IosUi.dp(a, 0.5f))));
        v.setBackgroundColor(IosUi.SEPARATOR);
        return v;
    }

    /** Bounded-height scroll container so long release notes never push actions off screen. */
    private static class MaxHeightScrollView extends ScrollView {
        private final int maxHeight;

        MaxHeightScrollView(Activity a, int maxHeight) {
            super(a);
            this.maxHeight = maxHeight;
            setFillViewport(false);
            setOverScrollMode(View.OVER_SCROLL_IF_CONTENT_SCROLLS);
            setVerticalScrollBarEnabled(false);
        }

        @Override
        protected void onMeasure(int widthMeasureSpec, int heightMeasureSpec) {
            super.onMeasure(widthMeasureSpec, heightMeasureSpec);
            if (getMeasuredHeight() > maxHeight) {
                int spec = View.MeasureSpec.makeMeasureSpec(maxHeight, View.MeasureSpec.EXACTLY);
                super.onMeasure(widthMeasureSpec, spec);
            }
        }
    }

    private static void addMessage(Activity a, LinearLayout card, String message) {
        if (TextUtils.isEmpty(message)) {
            return;
        }
        TextView m = IosUi.text(a, message, 14, IosUi.LABEL2, 400);
        m.setGravity(Gravity.CENTER);
        m.setLineSpacing(IosUi.dp(a, 3), 1f);
        m.setPadding(IosUi.dp(a, 22), 0, IosUi.dp(a, 22), IosUi.dp(a, 20));

        if (message.length() > 140) {
            MaxHeightScrollView scroll = new MaxHeightScrollView(a, IosUi.dp(a, 230));
            scroll.addView(m, new ScrollView.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT));
            card.addView(scroll, new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT));
        } else {
            card.addView(m, new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT));
        }
    }

    private static TextView actionButton(final Activity a, final Dialog d, final String label,
                                         final int color, final Action action) {
        TextView btn = IosUi.text(a, label, 16.5f, color, 400);
        btn.setGravity(Gravity.CENTER);
        btn.setLayoutParams(new LinearLayout.LayoutParams(0, IosUi.dp(a, 52), 1f));
        btn.setContentDescription(label);
        IosUi.bindPress(btn);
        btn.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                d.dismiss();
                if (action != null) {
                    action.run();
                }
            }
        });
        return btn;
    }

    /** Single-action alert. */
    public static void alert(Activity a, String title, String message,
                             String positiveText, final Action onPositive) {
        IosUi.configure(a);
        final Dialog d = new Dialog(a);
        d.requestWindowFeature(Window.FEATURE_NO_TITLE);

        LinearLayout card = new LinearLayout(a);
        card.setOrientation(LinearLayout.VERTICAL);
        card.setBackground(IosUi.rounded(IosUi.CARD, 22, a));
        card.setClipToOutline(true);

        TextView t = IosUi.text(a, title, 18, IosUi.LABEL, 600);
        t.setGravity(Gravity.CENTER);
        t.setPadding(IosUi.dp(a, 22), IosUi.dp(a, 22), IosUi.dp(a, 22), TextUtils.isEmpty(message) ? IosUi.dp(a, 18) : IosUi.dp(a, 8));
        card.addView(t, new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT));

        addMessage(a, card, message);

        card.addView(divider(a));
        card.addView(actionButton(a, d, positiveText == null ? "好" : positiveText, IosUi.TINT, new Action() {
            @Override
            public void run() {
                if (onPositive != null) {
                    onPositive.run();
                }
            }
        }));

        d.setContentView(card);
        d.setCanceledOnTouchOutside(true);
        showSized(a, d);
    }

    /** Two-action confirm dialog: cancel on the left, confirm on the right. */
    public static void confirm(Activity a, String title, String message,
                               String positiveText, boolean destructive, final Action onPositive,
                               String negativeText) {
        IosUi.configure(a);
        final Dialog d = new Dialog(a);
        d.requestWindowFeature(Window.FEATURE_NO_TITLE);

        LinearLayout card = new LinearLayout(a);
        card.setOrientation(LinearLayout.VERTICAL);
        card.setBackground(IosUi.rounded(IosUi.CARD, 22, a));
        card.setClipToOutline(true);

        TextView t = IosUi.text(a, title, 18, IosUi.LABEL, 600);
        t.setGravity(Gravity.CENTER);
        t.setPadding(IosUi.dp(a, 22), IosUi.dp(a, 22), IosUi.dp(a, 22), TextUtils.isEmpty(message) ? IosUi.dp(a, 18) : IosUi.dp(a, 8));
        card.addView(t, new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT));

        addMessage(a, card, message);

        card.addView(divider(a));
        LinearLayout buttons = new LinearLayout(a);
        buttons.setOrientation(LinearLayout.HORIZONTAL);
        buttons.addView(actionButton(a, d, negativeText == null ? "取消" : negativeText, IosUi.TINT, null));

        View v = new View(a);
        v.setLayoutParams(new LinearLayout.LayoutParams(Math.max(1, IosUi.dp(a, 0.5f)), IosUi.dp(a, 52)));
        v.setBackgroundColor(IosUi.SEPARATOR);
        buttons.addView(v);
        buttons.addView(actionButton(a, d, positiveText == null ? "确定" : positiveText,
                destructive ? IosUi.RED : IosUi.TINT, new Action() {
                    @Override
                    public void run() {
                        if (onPositive != null) {
                            onPositive.run();
                        }
                    }
                }));
        card.addView(buttons);

        d.setContentView(card);
        d.setCanceledOnTouchOutside(true);
        showSized(a, d);
    }

    /** Single-choice list dialog (used for the appearance theme picker). */
    public static void choose(Activity a, String title, String[] options, int selected,
                              final ChoiceAction onChoice) {
        IosUi.configure(a);
        final Dialog d = new Dialog(a);
        d.requestWindowFeature(Window.FEATURE_NO_TITLE);

        LinearLayout card = new LinearLayout(a);
        card.setOrientation(LinearLayout.VERTICAL);
        card.setBackground(IosUi.rounded(IosUi.CARD, 22, a));
        card.setClipToOutline(true);

        TextView t = IosUi.text(a, title, 13, IosUi.LABEL2, 400);
        t.setGravity(Gravity.CENTER);
        t.setPadding(IosUi.dp(a, 16), IosUi.dp(a, 14), IosUi.dp(a, 16), IosUi.dp(a, 10));
        card.addView(t, new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT));
        card.addView(divider(a));

        for (int i = 0; i < options.length; i++) {
            final int index = i;
            LinearLayout row = new LinearLayout(a);
            row.setOrientation(LinearLayout.HORIZONTAL);
            row.setGravity(Gravity.CENTER_VERTICAL);
            row.setPadding(IosUi.dp(a, 18), 0, IosUi.dp(a, 16), 0);
            row.setMinimumHeight(IosUi.dp(a, 52));
            row.setContentDescription(options[i]);
            IosUi.bindPress(row);
            row.setOnClickListener(new View.OnClickListener() {
                @Override
                public void onClick(View v) {
                    d.dismiss();
                    if (onChoice != null) {
                        onChoice.onChoice(index);
                    }
                }
            });

            boolean active = i == selected;
            TextView opt = IosUi.text(a, options[i], 16, IosUi.LABEL, active ? 600 : 400);
            row.addView(opt, new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));
            if (active) {
                TextView check = IosUi.text(a, "✓", 18, IosUi.TINT, 600);
                row.addView(check);
            }
            card.addView(row, new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, IosUi.dp(a, 52)));
            if (i < options.length - 1) {
                card.addView(divider(a));
            }
        }

        card.addView(divider(a));
        TextView cancel = IosUi.text(a, "取消", 16, IosUi.TINT, 600);
        cancel.setGravity(Gravity.CENTER);
        cancel.setLayoutParams(new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, IosUi.dp(a, 52)));
        cancel.setContentDescription("取消");
        IosUi.bindPress(cancel);
        cancel.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                d.dismiss();
            }
        });
        card.addView(cancel);

        d.setContentView(card);
        d.setCanceledOnTouchOutside(true);
        showSized(a, d);
    }
}
