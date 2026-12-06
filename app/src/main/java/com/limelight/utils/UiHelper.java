package com.limelight.utils;

import android.app.Activity;
import android.app.AlertDialog;
import android.app.GameManager;
import android.app.GameState;
import android.app.LocaleManager;
import android.content.Context;
import android.content.DialogInterface;
import android.content.SharedPreferences;
import android.content.res.Configuration;
import android.graphics.Insets;
import android.os.Build;
import android.os.LocaleList;
import android.text.Html;
import android.text.method.LinkMovementMethod;
import android.util.DisplayMetrics;
import android.util.TypedValue;
import android.view.Gravity;
import android.view.View;
import android.view.ViewGroup;
import android.view.WindowInsets;
import android.view.WindowManager;
import android.widget.Button;
import android.widget.FrameLayout;
import android.widget.LinearLayout;
import android.widget.RelativeLayout;
import android.widget.TextView;
import android.widget.Toast;

import com.google.android.material.bottomsheet.BottomSheetDialog;
import com.limelight.AppView;
import com.limelight.Game;
import com.limelight.LimeLog;
import com.limelight.R;
import com.limelight.nvstream.http.ComputerDetails;
import com.limelight.preferences.PreferenceConfiguration;

import androidx.core.content.ContextCompat;

import java.util.Locale;

public class UiHelper {

    private static final int TV_VERTICAL_PADDING_DP = 24;
    private static final int TV_HORIZONTAL_PADDING_DP = 24;

    /**
     * Android TV overscan guideline: keep important content inside the inner
     * 90% of the panel (5% per edge). A fixed dp margin is not enough because
     * 4K TVs can keep the same 320 dpi density as 1080p panels: 24 dp is 2.5%
     * of a 1920 px panel but only 1.25% of a 3840 px one, which is why UI
     * elements close to the corners looked cropped on some 4K sets.
     */
    private static final float TV_OVERSCAN_FRACTION = 0.05f;

    private static void setGameModeStatus(Context context, boolean streaming, boolean interruptible) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            try {
                GameManager gameManager = context.getSystemService(GameManager.class);
                if (gameManager == null) {
                    LimeLog.warning("GameManager is null, maybe your system does not support it?");
                    return;
                }

                if (streaming) {
                    gameManager.setGameState(new GameState(false, interruptible ? GameState.MODE_GAMEPLAY_INTERRUPTIBLE : GameState.MODE_GAMEPLAY_UNINTERRUPTIBLE));
                }
                else {
                    gameManager.setGameState(new GameState(false, GameState.MODE_NONE));
                }
            } catch (Throwable t) {
                // Swallow any failure. Some OEM builds ship partial/incompatible GameManager impls.
            }
        }
    }

    public static void notifyStreamConnecting(Context context) {
        setGameModeStatus(context, true, true);
    }

    public static void notifyStreamConnected(Context context) {
        setGameModeStatus(context, true, false);
    }

    public static void notifyStreamEnteringPiP(Context context) {
        setGameModeStatus(context, true, true);
    }

    public static void notifyStreamExitingPiP(Context context) {
        setGameModeStatus(context, true, false);
    }

    public static void notifyStreamEnded(Context context) {
        setGameModeStatus(context, false, false);
    }

    public static void setLocale(Activity activity)
    {
        String locale = PreferenceConfiguration.readPreferences(activity).language;
        Configuration config = new Configuration(activity.getResources().getConfiguration());
        if (locale.equals(PreferenceConfiguration.DEFAULT_LANGUAGE)) {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                // On Android 13, migrate this non-default language setting into the OS native API
                LocaleManager localeManager = activity.getSystemService(LocaleManager.class);
                LocaleList systemLocales = localeManager.getSystemLocales();
                if (!systemLocales.isEmpty()) {
                    config.locale = systemLocales.get(0);
                }
            }
        } else {
            // We're handling some nasty non-standard devices which cannot set locale using system config correctly
            // Some locales include both language and country which must be separated
            // before calling the Locale constructor.
            if (locale.contains("-"))
            {
                config.locale = new Locale(locale.substring(0, locale.indexOf('-')),
                        locale.substring(locale.indexOf('-') + 1));
            }
            else
            {
                config.locale = new Locale(locale);
            }
        }

        activity.getResources().updateConfiguration(config, activity.getResources().getDisplayMetrics());
    }

    public static boolean isTablet(Context context) {
        return context.getResources().getConfiguration().smallestScreenWidthDp >= 600;
    }

    /**
     * Keeps action sheets readable on tablets without changing the phone layout.
     */
    public static void configureBottomSheetForTablets(Activity activity, BottomSheetDialog dialog) {
        if (!isTablet(activity)) {
            return;
        }

        dialog.setOnShowListener(ignored -> {
            View sheet = dialog.findViewById(com.google.android.material.R.id.design_bottom_sheet);
            if (sheet == null) {
                return;
            }

            int maxWidth = (int) activity.getResources().getDimension(R.dimen.artemis_sheet_max_width);
            int screenWidth = activity.getResources().getDisplayMetrics().widthPixels;
            int margin = (int) dpToPx(activity, 48);
            int width = Math.min(maxWidth, screenWidth - margin);

            ViewGroup.LayoutParams params = sheet.getLayoutParams();
            params.width = width;
            if (params instanceof FrameLayout.LayoutParams) {
                ((FrameLayout.LayoutParams) params).gravity = Gravity.BOTTOM | Gravity.CENTER_HORIZONTAL;
            }
            sheet.setLayoutParams(params);
            sheet.requestLayout();
        });
    }

    /**
     * Centers preference/profile content on tablets while leaving phones untouched.
     */
    public static void applyTabletContentWidth(Activity activity, View view) {
        if (!isTablet(activity) || view == null || view.getLayoutParams() == null) {
            return;
        }

        int maxWidth = (int) activity.getResources().getDimension(R.dimen.artemis_content_max_width);
        int screenWidth = activity.getResources().getDisplayMetrics().widthPixels;
        int margin = (int) dpToPx(activity, 64);
        int width = Math.min(maxWidth, screenWidth - margin);

        ViewGroup.LayoutParams params = view.getLayoutParams();
        params.width = width;
        if (params instanceof RelativeLayout.LayoutParams) {
            ((RelativeLayout.LayoutParams) params).addRule(RelativeLayout.CENTER_HORIZONTAL);
        } else if (params instanceof LinearLayout.LayoutParams) {
            ((LinearLayout.LayoutParams) params).gravity = Gravity.CENTER_HORIZONTAL;
        } else if (params instanceof FrameLayout.LayoutParams) {
            ((FrameLayout.LayoutParams) params).gravity = Gravity.CENTER_HORIZONTAL;
        }
        view.setLayoutParams(params);
    }

    public static void applyStatusBarPadding(View view) {
        if (view == null) {
            return;
        }

        // On TV the root content view already receives a resolution-aware
        // overscan margin (plus any real system-bar insets). Adding the
        // navigation-bar inset again here shrinks the grid and can eat the
        // bottom row, so leave the XML padding untouched.
        if (TvUiHelper.isTv(view.getContext())) {
            return;
        }

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            // This applies the padding that we omitted in notifyNewRootView() on Q
            view.setOnApplyWindowInsetsListener(new View.OnApplyWindowInsetsListener() {
                @Override
                public WindowInsets onApplyWindowInsets(View view, WindowInsets windowInsets) {
                    // Keep the layout's own bottom padding (grid spacing); only
                    // grow it when the system navigation bar needs more room.
                    view.setPadding(view.getPaddingLeft(),
                            view.getPaddingTop(),
                            view.getPaddingRight(),
                            Math.max(view.getPaddingBottom(),
                                    windowInsets.getTappableElementInsets().bottom));
                    return windowInsets;
                }
            });
            view.requestApplyInsets();
        }
    }

    public static void notifyNewRootView(final Activity activity)
    {
        View rootView = activity.findViewById(android.R.id.content);
        if (rootView == null) {
            return;
        }

        // Set GameState.MODE_NONE initially for all activities
        setGameModeStatus(activity, false, false);

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
            // Allow this non-streaming activity to layout under notches.
            //
            // We should NOT do this for the Game activity unless
            // the user specifically opts in, because it can obscure
            // parts of the streaming surface.
            activity.getWindow().getAttributes().layoutInDisplayCutoutMode =
                    WindowManager.LayoutParams.LAYOUT_IN_DISPLAY_CUTOUT_MODE_SHORT_EDGES;
        }

        // TvUiHelper also covers Leanback-only boxes whose UiModeManager does
        // not report UI_MODE_TYPE_TELEVISION (some Fire TV / OEM builds).
        if (TvUiHelper.isTv(activity)) {
            applyTvSafeArea(activity, rootView);
        }
        else if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            // Draw under the status bar on Android Q devices

            // Using getDecorView() here breaks the translucent status/navigation bar when gestures are disabled
            activity.findViewById(android.R.id.content).setOnApplyWindowInsetsListener(new View.OnApplyWindowInsetsListener() {
                @Override
                public WindowInsets onApplyWindowInsets(View view, WindowInsets windowInsets) {
                    // Use the tappable insets so we can draw under the status bar in gesture mode
                    Insets tappableInsets = windowInsets.getTappableElementInsets();
                    view.setPadding(tappableInsets.left,
                            tappableInsets.top,
                            tappableInsets.right,
                            tappableInsets.bottom);

                    // Show a translucent navigation bar if we can't tap there
                    if (tappableInsets.bottom != 0) {
                        activity.getWindow().addFlags(WindowManager.LayoutParams.FLAG_TRANSLUCENT_NAVIGATION);
                    }
                    else {
                        activity.getWindow().clearFlags(WindowManager.LayoutParams.FLAG_TRANSLUCENT_NAVIGATION);
                    }

                    return windowInsets;
                }
            });

            activity.getWindow().getDecorView().setSystemUiVisibility(View.SYSTEM_UI_FLAG_LAYOUT_STABLE | View.SYSTEM_UI_FLAG_LAYOUT_HIDE_NAVIGATION);
        }
    }

    /**
     * Applies the TV-safe area to the Activity content view.
     *
     * <p>The margin is derived from the physical panel size, not from a fixed
     * dp value, so 1080p and 4K TVs get the same visible 5% safety border even
     * when the manufacturer keeps the same 320 dpi density. Real system bars
     * and display cutouts are merged with the overscan margin.</p>
     */
    private static void applyTvSafeArea(final Activity activity, final View rootView) {
        final DisplayMetrics metrics = activity.getResources().getDisplayMetrics();
        final int[] safeArea = computeTvSafeAreaPixels(
                metrics.widthPixels, metrics.heightPixels, metrics.density);
        final int horizontalInset = safeArea[0];
        final int verticalInset = safeArea[1];

        rootView.setOnApplyWindowInsetsListener(new View.OnApplyWindowInsetsListener() {
            @Override
            public WindowInsets onApplyWindowInsets(View view, WindowInsets windowInsets) {
                int left = horizontalInset;
                int top = verticalInset;
                int right = horizontalInset;
                int bottom = verticalInset;

                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
                    Insets bars = windowInsets.getInsets(
                            WindowInsets.Type.systemBars() | WindowInsets.Type.displayCutout());
                    left = Math.max(left, bars.left);
                    top = Math.max(top, bars.top);
                    right = Math.max(right, bars.right);
                    bottom = Math.max(bottom, bars.bottom);
                }
                else {
                    //noinspection deprecation
                    left = Math.max(left, windowInsets.getSystemWindowInsetLeft());
                    //noinspection deprecation
                    top = Math.max(top, windowInsets.getSystemWindowInsetTop());
                    //noinspection deprecation
                    right = Math.max(right, windowInsets.getSystemWindowInsetRight());
                    //noinspection deprecation
                    bottom = Math.max(bottom, windowInsets.getSystemWindowInsetBottom());
                }

                view.setPadding(left, top, right, bottom);
                return windowInsets;
            }
        });
        rootView.requestApplyInsets();
    }

    /**
     * Calculates the horizontal/vertical TV safe-area margins in pixels.
     *
     * <p>Uses 5% of the physical panel size per edge, with a 24 dp minimum.
     * Kept separate from the window-insets code so it can be unit-tested
     * against the 1080p and 4K layouts.</p>
     *
     * @return a two-element array: {horizontal, vertical}
     */
    static int[] computeTvSafeAreaPixels(int widthPixels, int heightPixels, float density) {
        int minInset = Math.max(1, Math.round(
                Math.max(TV_HORIZONTAL_PADDING_DP, TV_VERTICAL_PADDING_DP) * density));
        int horizontal = Math.max(minInset, Math.round(widthPixels * TV_OVERSCAN_FRACTION));
        int vertical = Math.max(minInset, Math.round(heightPixels * TV_OVERSCAN_FRACTION));
        return new int[] { horizontal, vertical };
    }

    /**
     * Computes the horizontal/vertical border for the streaming surface.
     *
     * <p>The value is a percentage of the full panel size, so a 2 % setting
     * gives 38 x 22 px at 1080p and 77 x 43 px at 4K, keeping the video
     * centered without distorting its aspect ratio.</p>
     *
     * @return a two-element array: {horizontal, vertical}
     */
    public static int[] computeOverscanMargins(int widthPixels, int heightPixels,
                                               int percent) {
        int clamped = Math.max(0, Math.min(10, percent));
        return new int[] {
                Math.round(widthPixels * clamped / 100f),
                Math.round(heightPixels * clamped / 100f)
        };
    }

    public static void showDecoderCrashDialog(Activity activity) {
        final SharedPreferences prefs = activity.getSharedPreferences("DecoderTombstone", 0);
        final int crashCount = prefs.getInt("CrashCount", 0);
        int lastNotifiedCrashCount = prefs.getInt("LastNotifiedCrashCount", 0);

        // Remember the last crash count we notified at, so we don't
        // display the crash dialog every time the app is started until
        // they stream again
        if (crashCount != 0 && crashCount != lastNotifiedCrashCount) {
            if (crashCount % 3 == 0) {
                // At 3 consecutive crashes, we'll forcefully reset their settings
                PreferenceConfiguration.resetStreamingSettings(activity);
                Dialog.displayDialog(activity,
                        activity.getResources().getString(R.string.title_decoding_reset),
                        activity.getResources().getString(R.string.message_decoding_reset),
                        new Runnable() {
                            @Override
                            public void run() {
                                // Mark notification as acknowledged on dismissal
                                prefs.edit().putInt("LastNotifiedCrashCount", crashCount).apply();
                            }
                        });
            }
            else {
                Dialog.displayDialog(activity,
                        activity.getResources().getString(R.string.title_decoding_error),
                        activity.getResources().getString(R.string.message_decoding_error),
                        new Runnable() {
                            @Override
                            public void run() {
                                // Mark notification as acknowledged on dismissal
                                prefs.edit().putInt("LastNotifiedCrashCount", crashCount).apply();
                            }
                        });
            }
        }
    }

    public static <T> void displayConfirmationDialog(Activity parent, String title, String message, String btnYesText, String btnNoText, final Runnable onYes, final Runnable onNo) {
        DialogInterface.OnClickListener dialogClickListener = (dialog, which) -> {
            switch (which){
                case DialogInterface.BUTTON_POSITIVE:
                    if (onYes != null) {
                        onYes.run();
                    }
                    break;

                case DialogInterface.BUTTON_NEGATIVE:
                    if (onNo != null) {
                        onNo.run();
                    }
                    break;
            }
        };

        AlertDialog.Builder builder = new AlertDialog.Builder(parent);
        builder.setMessage(Html.fromHtml(message));
        if (title != null) {
            builder.setTitle(title);
        }
        if (btnYesText != null) {
            builder.setPositiveButton(btnYesText, dialogClickListener);
        }
        if (btnNoText != null) {
            builder.setNegativeButton(btnNoText, dialogClickListener);
        }
        AlertDialog dialog = builder.create();
        dialog.show();
        TvUiHelper.installDialogKeyHandling(dialog);
        if (TvUiHelper.isTv(parent)) {
            Button positive = dialog.getButton(AlertDialog.BUTTON_POSITIVE);
            Button negative = dialog.getButton(AlertDialog.BUTTON_NEGATIVE);
            styleTvConfirmationButton(parent, positive);
            styleTvConfirmationButton(parent, negative);

            // D-pad safety: a destructive confirmation starts on "Cancel".
            Button initialFocus = negative != null ? negative : positive;
            if (initialFocus != null) {
                initialFocus.requestFocus();
                initialFocus.post(initialFocus::requestFocus);
            }
        }
        ((TextView)dialog.findViewById(android.R.id.message)).setMovementMethod(LinkMovementMethod.getInstance());
    }

    private static void styleTvConfirmationButton(Activity parent, Button button) {
        if (button == null) {
            return;
        }
        button.setAllCaps(false);
        button.setTextSize(TypedValue.COMPLEX_UNIT_SP, 16);
        button.setTextColor(ContextCompat.getColorStateList(parent, R.color.tv_button_text));
        button.setBackgroundResource(R.drawable.tv_dialog_button_bg);
        int horizontal = (int) dpToPx(parent, 24);
        int vertical = (int) dpToPx(parent, 10);
        button.setPadding(horizontal, vertical, horizontal, vertical);
        button.setMinWidth((int) dpToPx(parent, 120));
        button.setMinHeight((int) dpToPx(parent, 48));
        button.setFocusable(true);
        button.setFocusableInTouchMode(true);
    }

    public static void displayVdisplayConfirmationDialog(Activity parent, ComputerDetails computer, final Runnable onYes, final Runnable onNo) {
        String message = computer.vDisplaySupported ?
                parent.getResources().getString(R.string.vdisplay_not_ready) :
                parent.getResources().getString(R.string.vdisplay_not_supported);
        UiHelper.displayConfirmationDialog(
                parent,
                null,
                message,
                parent.getResources().getString(R.string.proceed),
                parent.getResources().getString(R.string.cancel),
                onYes,
                onNo
        );
    }

    public static void displayQuitConfirmationDialog(Activity parent, final Runnable onYes, final Runnable onNo) {
        displayConfirmationDialog(
                parent,
                null,
                parent.getResources().getString(R.string.applist_quit_confirmation),
                parent.getResources().getString(R.string.yes),
                parent.getResources().getString(R.string.no),
                onYes,
                onNo
        );
    }

    public static void displayDeletePcConfirmationDialog(Activity parent, ComputerDetails computer, final Runnable onYes, final Runnable onNo) {
        displayConfirmationDialog(
                parent,
                computer.name,
                parent.getResources().getString(R.string.delete_pc_msg),
                parent.getResources().getString(R.string.yes),
                parent.getResources().getString(R.string.no),
                onYes,
                onNo
        );
    }

    public static float dpToPx(Context context, float dp) {
        return TypedValue.applyDimension(TypedValue.COMPLEX_UNIT_DIP, dp, context.getResources().getDisplayMetrics());
    }
}
