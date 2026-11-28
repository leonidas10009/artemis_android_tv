package com.limelight.utils;

import android.content.Context;
import android.content.pm.PackageManager;
import android.content.res.Configuration;
import android.view.KeyEvent;
import android.view.View;
import android.widget.AbsListView;
import android.widget.AdapterView;

/**
 * Small TV-specific helpers. Kept separate from the streaming code so the
 * D-pad behaviour can be audited and changed without touching input/video.
 */
public final class TvUiHelper {

    /** How long the OK/Enter/A key must be held to open the context actions. */
    private static final long LONG_PRESS_TIMEOUT_MS = 550;

    private TvUiHelper() {
    }

    public interface SelectionAction {
        void run(int position);
    }

    /**
     * True when the current device is an Android TV / Leanback device.
     * Some inexpensive boxes only advertise Leanback, hence the double check.
     */
    public static boolean isTv(Context context) {
        if (context == null) {
            return false;
        }

        PackageManager pm = context.getPackageManager();
        if (pm != null && (pm.hasSystemFeature(PackageManager.FEATURE_TELEVISION) ||
                pm.hasSystemFeature(PackageManager.FEATURE_LEANBACK))) {
            return true;
        }

        try {
            android.app.UiModeManager modeManager =
                    (android.app.UiModeManager) context.getSystemService(Context.UI_MODE_SERVICE);
            return modeManager != null &&
                    modeManager.getCurrentModeType() == Configuration.UI_MODE_TYPE_TELEVISION;
        } catch (Exception e) {
            return false;
        }
    }

    /**
     * Adds TV context actions to an AdapterView:
     * <ul>
     *   <li>Hold OK / Enter / gamepad A for 550 ms.</li>
     *   <li>Press Menu or gamepad Y as an immediate alternative.</li>
     * </ul>
     * A normal short OK press is left untouched so the view still performs its
     * regular click action.
     */
    public static void installHoldActions(final AbsListView listView,
                                          final SelectionAction action) {
        if (listView == null || action == null) {
            return;
        }

        final boolean[] fired = { false };
        final Runnable longPress = new Runnable() {
            @Override
            public void run() {
                if (!listView.hasFocus()) {
                    return;
                }
                int position = listView.getSelectedItemPosition();
                if (position != AdapterView.INVALID_POSITION) {
                    fired[0] = true;
                    action.run(position);
                }
            }
        };

        listView.setOnKeyListener(new View.OnKeyListener() {
            @Override
            public boolean onKey(View v, int keyCode, KeyEvent event) {
                if (isConfirmKey(keyCode)) {
                    if (event.getAction() == KeyEvent.ACTION_DOWN && event.getRepeatCount() == 0) {
                        fired[0] = false;
                        v.removeCallbacks(longPress);
                        v.postDelayed(longPress, LONG_PRESS_TIMEOUT_MS);
                        // Let the AdapterView keep its normal selection/click handling.
                        return false;
                    }

                    if (event.getAction() == KeyEvent.ACTION_UP) {
                        v.removeCallbacks(longPress);
                        if (fired[0]) {
                            fired[0] = false;
                            // The long press already opened the actions; swallow the click.
                            return true;
                        }
                    }
                    return false;
                }

                if (keyCode == KeyEvent.KEYCODE_MENU || keyCode == KeyEvent.KEYCODE_BUTTON_Y) {
                    if (event.getAction() == KeyEvent.ACTION_UP && event.getRepeatCount() == 0) {
                        int position = listView.getSelectedItemPosition();
                        if (position != AdapterView.INVALID_POSITION) {
                            action.run(position);
                        }
                    }
                    return true;
                }

                return false;
            }
        });
    }

    private static boolean isConfirmKey(int keyCode) {
        return keyCode == KeyEvent.KEYCODE_DPAD_CENTER ||
                keyCode == KeyEvent.KEYCODE_ENTER ||
                keyCode == KeyEvent.KEYCODE_NUMPAD_ENTER ||
                keyCode == KeyEvent.KEYCODE_BUTTON_A;
    }
}
