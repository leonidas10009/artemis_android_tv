package com.limelight.utils;

import android.app.Activity;
import android.app.AlertDialog;
import android.util.TypedValue;
import android.view.View;
import android.widget.ArrayAdapter;
import android.widget.ListView;
import android.widget.TextView;

import com.limelight.R;

import java.util.List;

/**
 * TV-friendly action dialog.
 *
 * <p>Bottom sheets are a phone/tablet pattern: their rows are usually not
 * focusable and a D-pad cannot reach them. This dialog uses a plain, centred
 * AlertDialog list, the same pattern as the in-game menu, with a large row
 * layout and an explicit selection highlight.</p>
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

        AlertDialog.Builder builder = new AlertDialog.Builder(activity)
                .setTitle(title)
                .setAdapter(adapter, (dialog, which) -> {
                    Runnable action = items.get(which).action;
                    dialog.dismiss();
                    if (action != null) {
                        action.run();
                    }
                });

        if (subtitle != null && subtitle.length() > 0) {
            builder.setMessage(subtitle);
        }

        final AlertDialog dialog = builder.create();
        dialog.setOnDismissListener(d -> {
            if (onDismiss != null) {
                onDismiss.run();
            }
        });
        dialog.show();

        TextView titleView = dialog.findViewById(android.R.id.title);
        if (titleView != null) {
            titleView.setTextSize(TypedValue.COMPLEX_UNIT_SP, 24);
        }
        TextView messageView = dialog.findViewById(android.R.id.message);
        if (messageView != null) {
            messageView.setTextSize(TypedValue.COMPLEX_UNIT_SP, 16);
        }

        ListView listView = dialog.getListView();
        if (listView != null) {
            listView.setSelector(R.drawable.tv_dialog_selector);
            listView.setDrawSelectorOnTop(false);
            listView.setFocusable(true);
            listView.requestFocus();
        }
    }
}
