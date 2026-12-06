package com.limelight.utils;

import android.app.Activity;
import android.app.AlertDialog;
import android.graphics.Typeface;
import android.util.DisplayMetrics;
import android.util.TypedValue;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.view.Window;
import android.widget.BaseAdapter;
import android.widget.ImageView;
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
 * AlertDialog list, the same pattern as the in-game menu.</p>
 *
 * <p>Rows can now carry an icon, a helper line and a visual style (normal,
 * primary or danger), and non-selectable section headers can be inserted
 * between groups. That keeps the PC panel readable instead of a flat list
 * where power actions were mixed with pairing and network tools.</p>
 */
public final class TvActionDialog {

    public static final int STYLE_NORMAL = 0;
    public static final int STYLE_PRIMARY = 1;
    public static final int STYLE_DANGER = 2;

    private static final int TYPE_HEADER = 0;
    private static final int TYPE_ACTION = 1;

    public static final class Item {
        public final CharSequence label;
        public final CharSequence subtitle;
        public final int iconRes;
        public final int style;
        public final boolean header;
        public final boolean submenu;
        public final Runnable action;

        public Item(CharSequence label, Runnable action) {
            this(label, null, 0, STYLE_NORMAL, false, false, action);
        }

        public Item(CharSequence label, int iconRes, Runnable action) {
            this(label, null, iconRes, STYLE_NORMAL, false, false, action);
        }

        public Item(CharSequence label, int iconRes, int style, Runnable action) {
            this(label, null, iconRes, style, false, false, action);
        }

        public Item(CharSequence label, CharSequence subtitle, int iconRes,
                    int style, Runnable action) {
            this(label, subtitle, iconRes, style, false, false, action);
        }

        public Item(CharSequence label, CharSequence subtitle, int iconRes,
                    int style, boolean submenu, Runnable action) {
            this(label, subtitle, iconRes, style, submenu, false, action);
        }

        private Item(CharSequence label, CharSequence subtitle, int iconRes,
                     int style, boolean submenu, boolean header, Runnable action) {
            this.label = label;
            this.subtitle = subtitle;
            this.iconRes = iconRes;
            this.style = style;
            this.submenu = submenu;
            this.header = header;
            this.action = action;
        }

        /** A non-selectable, non-clickable group title. */
        public static Item section(CharSequence label) {
            return new Item(label, null, 0, STYLE_NORMAL, false, true, null);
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

        final ActionAdapter adapter = new ActionAdapter(activity, items);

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

        // A thin divider keeps the clipped top row of a scrolling list from
        // looking like it overlaps the fixed title.
        View divider = new View(activity);
        divider.setBackgroundColor(ContextCompat.getColor(activity, R.color.artemis_border));
        LinearLayout.LayoutParams dividerParams = new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, Math.max(1, (int) density));
        dividerParams.topMargin = (int) (12 * density);
        header.addView(divider, dividerParams);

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
            int firstSelectable = adapter.getFirstSelectablePosition();
            if (firstSelectable >= 0) {
                // Keep the section header above the first action visible
                // instead of scrolling it off with the initial selection.
                int offset = firstSelectable > 0 && items.get(firstSelectable - 1).header
                        ? (int) (48 * density) : 0;
                listView.setSelectionFromTop(firstSelectable, offset);
            }
            listView.requestFocus();
            TvUiHelper.installTvListKeyHandling(listView, dialog::dismiss);
        }

        // A TV panel has no system-bar inset to stop a tall ActionDialog, so a
        // long list (e.g. many host commands) can touch the overscan edge and
        // lose its rounded corners. Cap the height once the content is
        // measured, leaving the 5% safe area free at the top and bottom.
        if (TvUiHelper.isTv(activity) && dialog.getWindow() != null) {
            final Window window = dialog.getWindow();
            final View decorView = window.getDecorView();
            decorView.post(() -> {
                DisplayMetrics metrics = activity.getResources().getDisplayMetrics();
                int maxHeight = Math.round(metrics.heightPixels * 0.84f);
                if (decorView.getHeight() > maxHeight) {
                    window.setLayout(decorView.getWidth(), maxHeight);
                }
            });
        }
    }

    private static final class ActionAdapter extends BaseAdapter {
        private final Activity activity;
        private final List<Item> items;
        private final LayoutInflater inflater;

        ActionAdapter(Activity activity, List<Item> items) {
            this.activity = activity;
            this.items = items;
            this.inflater = LayoutInflater.from(activity);
        }

        int getFirstSelectablePosition() {
            for (int i = 0; i < items.size(); i++) {
                if (!items.get(i).header) {
                    return i;
                }
            }
            return -1;
        }

        @Override
        public int getCount() {
            return items.size();
        }

        @Override
        public Item getItem(int position) {
            return items.get(position);
        }

        @Override
        public long getItemId(int position) {
            return position;
        }

        @Override
        public int getViewTypeCount() {
            return 2;
        }

        @Override
        public int getItemViewType(int position) {
            return items.get(position).header ? TYPE_HEADER : TYPE_ACTION;
        }

        @Override
        public boolean areAllItemsEnabled() {
            return false;
        }

        @Override
        public boolean isEnabled(int position) {
            return !items.get(position).header;
        }

        @Override
        public View getView(int position, View convertView, ViewGroup parent) {
            Item item = items.get(position);

            if (item.header) {
                TextView header = convertView instanceof TextView
                        ? (TextView) convertView
                        : (TextView) inflater.inflate(R.layout.tv_dialog_section_header, parent, false);
                header.setText(item.label);
                return header;
            }

            View view = convertView != null && !(convertView instanceof TextView)
                    ? convertView
                    : inflater.inflate(R.layout.tv_dialog_action_item, parent, false);

            ImageView icon = view.findViewById(R.id.tv_dialog_action_icon);
            TextView title = view.findViewById(R.id.tv_dialog_action_title);
            TextView subtitle = view.findViewById(R.id.tv_dialog_action_subtitle);
            ImageView chevron = view.findViewById(R.id.tv_dialog_action_chevron);

            title.setText(item.label);

            int titleColor;
            int iconColor;
            switch (item.style) {
                case STYLE_PRIMARY:
                    titleColor = R.color.artemis_text;
                    iconColor = R.color.artemis_primary;
                    title.setTypeface(Typeface.DEFAULT, Typeface.BOLD);
                    break;
                case STYLE_DANGER:
                    titleColor = R.color.artemis_danger;
                    iconColor = R.color.artemis_danger;
                    title.setTypeface(Typeface.DEFAULT, Typeface.NORMAL);
                    break;
                case STYLE_NORMAL:
                default:
                    titleColor = R.color.artemis_text;
                    iconColor = R.color.artemis_text_muted;
                    title.setTypeface(Typeface.DEFAULT, Typeface.NORMAL);
                    break;
            }
            title.setTextColor(ContextCompat.getColor(activity, titleColor));

            if (item.subtitle != null && item.subtitle.length() > 0) {
                subtitle.setText(item.subtitle);
                subtitle.setVisibility(View.VISIBLE);
            } else {
                subtitle.setVisibility(View.GONE);
            }

            if (item.iconRes != 0) {
                icon.setImageResource(item.iconRes);
                icon.setColorFilter(ContextCompat.getColor(activity, iconColor));
                icon.setVisibility(View.VISIBLE);
            } else {
                // Keep the text aligned with rows that do have an icon.
                icon.setVisibility(View.INVISIBLE);
            }

            if (item.submenu) {
                chevron.setColorFilter(ContextCompat.getColor(activity, R.color.artemis_text_muted));
                chevron.setVisibility(View.VISIBLE);
            } else {
                chevron.setVisibility(View.GONE);
            }

            return view;
        }
    }
}
