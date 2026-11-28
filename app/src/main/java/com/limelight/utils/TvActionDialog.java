package com.limelight.utils;

import android.app.Activity;
import android.app.AlertDialog;
import android.graphics.Typeface;
import android.util.TypedValue;
import android.widget.ArrayAdapter;
import android.widget.LinearLayout;
import android.widget.ListView;
import android.widget.TextView;

import androidx.core.content.ContextCompat;

import com.limelight.R;

import java.util.List;

/**
 * TV-friendly action dialog.
 *
 * <p>Bottom sheets are a phone/tablet pattern: their rows are usually not
 * focusable and a D-pad cannot reach them. This dialog uses a plain, centred
 * AlertDialog list, the same pattern as the in-game menu, with a large row
 * layout and an explicit selection highlight.</p>
 *
 * <p>Note: an AlertDialog cannot show a message and a list at the same time
 * (the message replaces the list), so the status is rendered as a custom
 * subtitle in the title panel instead of with {@code setMessage()}.</p>
 */
public final class TvActionDialog {

    public static final class Item {
        public final CharSequence label;
        public final Runnable action;

        public Item(CharSequence label, Runnable action) {
            this.label = label;
            this.action = action;
        }
    }

    private TvActionDialog() {
    }

    public static void show(final Activity activity,
                            CharSequence title,
                            CharSequence subtitle,
                            List<Item> items,
                            final Runnable onDismiss) {
        if (activity == null || activity.isFinishing() || items == null || items.isEmpty()) {
            return;
        }

        CharSequence[] labels = new CharSequence[items.size()];
        for (int i = 0; i < items.size(); i++) {
            labels[i] = items.get(i).label;
        }

        ArrayAdapter<CharSequence> adapter = new ArrayAdapter<>(
                activity, R.layout.tv_dialog_item, R.id.tv_dialog_item_text, labels);

        float density = activity.getResources().getDisplayMetrics().density;
        int pad = (int) (24 * density);

        LinearLayout header = new LinearLayout(activity);
        header.setOrientation(LinearLayout.VERTICAL);
        header.setPadding(pad, pad, pad, pad / 2);

        TextView titleView = new TextView(activity);
        titleView.setText(title);
        titleView.setTextColor(ContextCompat.getColor(activity, R.color.artemis_text));
        titleView.setTextSize(TypedValue.COMPLEX_UNIT_SP, 24);
        titleView.setTypeface(Typeface.DEFAULT_BOLD);
        header.addView(titleView);

        if (subtitle != null && subtitle.length() > 0) {
            TextView subtitleView = new TextView(activity);
            subtitleView.setText(subtitle);
            subtitleView.setTextColor(ContextCompat.getColor(activity, R.color.artemis_text_muted));
            subtitleView.setTextSize(TypedValue.COMPLEX_UNIT_SP, 16);
            LinearLayout.LayoutParams params = new LinearLayout.LayoutParams(
                    LinearLayout.LayoutParams.WRAP_CONTENT,
                    LinearLayout.LayoutParams.WRAP_CONTENT);
            params.topMargin = (int) (4 * density);
            header.addView(subtitleView, params);
        }

        AlertDialog.Builder builder = new AlertDialog.Builder(activity)
                .setCustomTitle(header)
                .setAdapter(adapter, (dialog, which) -> {
                    Runnable action = items.get(which).action;
                    dialog.dismiss();
                    if (action != null) {
                        action.run();
                    }
                });

        final AlertDialog dialog = builder.create();
        dialog.setOnDismissListener(d -> {
            if (onDismiss != null) {
                onDismiss.run();
            }
        });
        if (dialog.getWindow() != null) {
            dialog.getWindow().setBackgroundDrawableResource(R.drawable.bg_tv_dialog);
            dialog.getWindow().setDimAmount(0.65f);
        }
        dialog.show();
        TvUiHelper.installDialogKeyHandling(dialog);

        ListView listView = dialog.getListView();
        if (listView != null) {
            listView.setSelector(R.drawable.tv_dialog_selector);
            listView.setDrawSelectorOnTop(false);
            listView.setFocusable(true);
            if (listView.getSelectedItemPosition() == ListView.INVALID_POSITION) {
                listView.setSelection(0);
            }
            listView.requestFocus();
            TvUiHelper.installTvListKeyHandling(listView, dialog::dismiss);
        }
    }
}
