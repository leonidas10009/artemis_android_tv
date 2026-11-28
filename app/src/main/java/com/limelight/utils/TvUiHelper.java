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

    public interface UpHandler {
        boolean onUpFromTop(android.widget.AbsListView listView);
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
        installHoldActions(listView, action, null);
    }

    public static void installHoldActions(final AbsListView listView,
                                          final SelectionAction action,
                                          final UpHandler upHandler) {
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
                // Let UP escape the first grid row and reach the action row.
                if (keyCode == KeyEvent.KEYCODE_DPAD_UP &&
                        event.getAction() == KeyEvent.ACTION_DOWN &&
                        upHandler != null &&
                        listView instanceof android.widget.GridView) {
                    android.widget.GridView grid = (android.widget.GridView) listView;
                    int position = grid.getSelectedItemPosition();
                    if (position == AdapterView.INVALID_POSITION) {
                        position = grid.getFirstVisiblePosition();
                    }
                    int columns = grid.getNumColumns();
                    if (columns <= 0) {
                        int available = grid.getWidth() - grid.getPaddingLeft() - grid.getPaddingRight();
                        int columnWidth = grid.getColumnWidth();
                        int spacing = grid.getHorizontalSpacing();
                        columns = columnWidth > 0
                                ? Math.max(1, (available + spacing) / (columnWidth + spacing))
                                : 1;
                    }
                    int first = grid.getFirstVisiblePosition();
                    if (position >= first && position < first + columns) {
                        if (upHandler.onUpFromTop(grid)) {
                            return true;
                        }
                    }
                }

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

    /**
     * Maps gamepad UI keys to the keys Android widgets already understand:
     * A -> DPAD_CENTER (click) and B -> BACK.
     *
     * <p>Activity-level dispatch uses this for normal screens; dialogs use
     * {@link #installDialogKeyHandling(android.app.AlertDialog)} because their
     * key events do not pass through the Activity's dispatch method.</p>
     */
    public static KeyEvent remapUiKey(KeyEvent event) {
        if (event == null) {
            return null;
        }

        int keyCode = event.getKeyCode();
        int mappedKeyCode;
        if (keyCode == KeyEvent.KEYCODE_BUTTON_A) {
            mappedKeyCode = KeyEvent.KEYCODE_DPAD_CENTER;
        } else {
            return event;
        }

        return new KeyEvent(
                event.getDownTime(),
                event.getEventTime(),
                event.getAction(),
                mappedKeyCode,
                event.getRepeatCount(),
                event.getMetaState(),
                event.getDeviceId(),
                event.getScanCode(),
                event.getFlags(),
                event.getSource());
    }

    /**
     * Gamepad B is not BACK on all Android builds, so call the Activity's
     * back handler directly on key-up. Returns true when the event is consumed.
     */
    public static boolean handleUiBackKey(android.app.Activity activity, KeyEvent event) {
        if (activity == null || event == null) {
            return false;
        }
        if (event.getKeyCode() == KeyEvent.KEYCODE_BUTTON_B) {
            if (event.getAction() == KeyEvent.ACTION_UP) {
                activity.onBackPressed();
            }
            return true;
        }
        return false;
    }

    /**
     * Makes gamepad A click the focused dialog item and gamepad B dismiss the
     * dialog. Safe to call for every dialog in the TV edition.
     */
    public static void installDialogKeyHandling(final android.app.Dialog dialog) {        if (dialog == null) {
            return;
        }

        dialog.setOnKeyListener((d, keyCode, event) -> {
            if (keyCode == KeyEvent.KEYCODE_BUTTON_B) {
                if (event.getAction() == KeyEvent.ACTION_UP) {
                    dialog.dismiss();
                }
                return true;
            }

            if (keyCode == KeyEvent.KEYCODE_BUTTON_A) {
                KeyEvent mapped = new KeyEvent(
                        event.getDownTime(),
                        event.getEventTime(),
                        event.getAction(),
                        KeyEvent.KEYCODE_DPAD_CENTER,
                        event.getRepeatCount(),
                        event.getMetaState(),
                        event.getDeviceId(),
                        event.getScanCode(),
                        event.getFlags(),
                        event.getSource());
                return dialog.dispatchKeyEvent(mapped);
            }

            return false;
        });
    }

    /**
     * Explicitly handles OK/Enter/A and B on an AlertDialog ListView. Some
     * TV boxes and emulators stay in touch mode, where ListView may ignore
     * DPAD_CENTER even when the list is focused.
     */
    public static void installTvListKeyHandling(final android.widget.ListView listView,
                                                final Runnable onCancel) {
        if (listView == null) {
            return;
        }

        final boolean[] confirmDown = { false };

        listView.setOnKeyListener((v, keyCode, event) -> {
            if (keyCode == KeyEvent.KEYCODE_BUTTON_B) {
                if (event.getAction() == KeyEvent.ACTION_UP && onCancel != null) {
                    onCancel.run();
                }
                return true;
            }

            if (keyCode == KeyEvent.KEYCODE_DPAD_CENTER ||
                    keyCode == KeyEvent.KEYCODE_ENTER ||
                    keyCode == KeyEvent.KEYCODE_NUMPAD_ENTER ||
                    keyCode == KeyEvent.KEYCODE_BUTTON_A) {
                if (event.getAction() == KeyEvent.ACTION_DOWN) {
                    confirmDown[0] = true;
                    return true;
                }

                if (event.getAction() == KeyEvent.ACTION_UP) {
                    // Ignore the key-up that can leak from the GridView long
                    // press that opened this dialog: it has no matching down.
                    if (!confirmDown[0]) {
                        return true;
                    }
                    confirmDown[0] = false;

                    int position = listView.getSelectedItemPosition();
                    if (position == AdapterView.INVALID_POSITION) {
                        position = 0;
                    }
                    int childIndex = position - listView.getFirstVisiblePosition();
                    android.view.View child = listView.getChildAt(childIndex);
                    listView.performItemClick(child, position,
                            listView.getItemIdAtPosition(position));
                }
                return true;
            }

            return false;
        });
    }
}
