package com.limelight;

import java.io.FileNotFoundException;
import java.io.IOException;
import java.net.UnknownHostException;
import java.util.ArrayList;
import java.util.List;

import com.google.android.material.appbar.MaterialToolbar;
import com.limelight.binding.PlatformBinding;
import com.limelight.binding.crypto.AndroidCryptoProvider;
import com.limelight.computers.ComputerManagerListener;
import com.limelight.computers.ComputerManagerService;
import com.limelight.grid.PcGridAdapter;
import com.limelight.grid.assets.DiskAssetLoader;
import com.limelight.nvstream.http.ComputerDetails;
import com.limelight.nvstream.http.HostHttpResponseException;
import com.limelight.nvstream.http.NvApp;
import com.limelight.nvstream.http.NvHTTP;
import com.limelight.nvstream.http.PairingManager;
import com.limelight.nvstream.http.PairingManager.PairState;
import com.limelight.nvstream.wol.WakeOnLanSender;
import com.limelight.preferences.AddComputerManually;
import com.limelight.preferences.GlPreferences;
import com.limelight.preferences.PreferenceConfiguration;
import com.limelight.preferences.StreamSettings;
import com.limelight.profiles.ProfilesManager;
import com.limelight.ui.AdapterFragment;
import com.limelight.ui.AdapterFragmentCallbacks;
import com.limelight.ui.TvGridView;
import com.limelight.utils.Dialog;
import com.limelight.utils.HelpLauncher;
import com.limelight.utils.HostCommand;
import com.limelight.utils.ServerHelper;
import com.limelight.utils.ShortcutHelper;
import com.limelight.utils.TvActionDialog;
import com.limelight.utils.TvUiHelper;
import com.limelight.utils.UiHelper;

import android.app.ActivityManager;
import android.app.AlertDialog;
import android.app.Service;
import android.content.ComponentName;
import android.content.Context;
import android.content.Intent;
import android.content.ServiceConnection;
import android.content.res.ColorStateList;
import android.content.res.Configuration;
import android.net.Uri;
import android.opengl.GLSurfaceView;
import android.os.Build;
import android.os.Bundle;
import android.os.Handler;
import android.os.IBinder;
import android.os.Looper;
import android.provider.Settings;
import android.text.InputFilter;
import android.text.InputType;
import android.util.TypedValue;
import android.view.Gravity;
import android.view.KeyEvent;
import android.view.Menu;
import android.view.MenuItem;
import android.view.View;
import android.view.View.OnClickListener;
import android.view.ViewGroup;
import android.widget.AbsListView;
import android.widget.AdapterView;
import android.widget.AdapterView.OnItemClickListener;
import android.widget.EditText;
import android.widget.FrameLayout;
import android.widget.ImageButton;
import android.widget.LinearLayout;
import android.widget.ProgressBar;
import android.widget.RelativeLayout;
import android.widget.TextView;
import android.widget.Toast;
import android.widget.AdapterView.AdapterContextMenuInfo;

import androidx.appcompat.app.AppCompatActivity;
import androidx.appcompat.widget.SearchView;
import androidx.core.content.ContextCompat;
import androidx.core.widget.TextViewCompat;
import androidx.preference.PreferenceManager;

import org.xmlpull.v1.XmlPullParserException;

import javax.microedition.khronos.egl.EGLConfig;
import javax.microedition.khronos.opengles.GL10;

public class PcView extends AppCompatActivity implements AdapterFragmentCallbacks {
    private View noPcFoundLayout;
    private PcGridAdapter pcGridAdapter;
    private ShortcutHelper shortcutHelper;
    private volatile ComputerManagerService.ComputerManagerBinder managerBinder;
    private volatile boolean serviceBound;
    private AbsListView pcGridListView;
    private boolean initialFocusDone;
    private boolean freezeUpdates, runningPolling, inForeground, completeOnCreateCalled;
    private boolean hideHelpForFireTv;
    private ComputerDetails.AddressTuple pendingPairingAddress;
    private String pendingPairingPin, pendingPairingPassphrase;
    private final ServiceConnection serviceConnection = new ServiceConnection() {
        public void onServiceConnected(ComponentName className, IBinder binder) {
            final ComputerManagerService.ComputerManagerBinder localBinder =
                    ((ComputerManagerService.ComputerManagerBinder)binder);

            // Wait in a separate thread to avoid stalling the UI
            new Thread() {
                @Override
                public void run() {
                    // Wait for the binder to be ready
                    localBinder.waitForReady();

                    if (isFinishing() || isDestroyed()) {
                        runOnUiThread(() -> {
                            if (serviceBound) {
                                unbindService(serviceConnection);
                                serviceBound = false;
                            }
                        });
                        return;
                    }

                    // Now make the binder visible
                    managerBinder = localBinder;

                    // Start updates
                    startComputerUpdates();

                    // Force a keypair to be generated early to avoid discovery delays
                    new AndroidCryptoProvider(PcView.this).getClientCertificate();
                }
            }.start();
        }

        public void onServiceDisconnected(ComponentName className) {
            managerBinder = null;
        }
    };

    @Override
    public void onConfigurationChanged(Configuration newConfig) {
        super.onConfigurationChanged(newConfig);

        // Only reinitialize views if completeOnCreate() was called
        // before this callback. If it was not, completeOnCreate() will
        // handle initializing views with the config change accounted for.
        // This is not prone to races because both callbacks are invoked
        // in the main thread.
        if (completeOnCreateCalled) {
            // Reinitialize views just in case orientation changed
            initializeViews();
        }

        refreshProfileButton();
    }

    private final static int PAIR_ID = 2;
    private final static int UNPAIR_ID = 3;
    private final static int WOL_ID = 4;
    private final static int DELETE_ID = 5;
    private final static int RESUME_ID = 6;
    private final static int QUIT_ID = 7;
    private final static int VIEW_DETAILS_ID = 8;
    private final static int FULL_APP_LIST_ID = 9;
    private final static int TEST_NETWORK_ID = 10;
    private final static int GAMESTREAM_EOL_ID = 11;
    private final static int OPEN_MANAGEMENT_PAGE_ID = 20;
    private final static int PAIR_ID_OTP = 21;

    private void initializeViews() {
        setContentView(R.layout.activity_pc_view);

        UiHelper.notifyNewRootView(this);

        // Allow floating expanded PiP overlays while browsing PCs
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            setShouldDockBigOverlays(false);
        }

        // Set default preferences if we've never been run
        PreferenceManager.setDefaultValues(this, R.xml.preferences, false);

        // Set the correct layout for the PC grid
        pcGridAdapter.updateLayoutWithPreferences(this, PreferenceConfiguration.readPreferences(this));

        // Apollo 2026 top bar
        hideHelpForFireTv = getPackageManager().hasSystemFeature("amazon.hardware.fire_tv");
        MaterialToolbar toolbar = findViewById(R.id.toolbar);
        setSupportActionBar(toolbar);
        if (getSupportActionBar() != null) {
            getSupportActionBar().setTitle(getString(R.string.app_label));
            getSupportActionBar().setSubtitle(getString(R.string.apollo_2026) + " · v" + BuildConfig.VERSION_NAME);
        }

        View addPcButton = findViewById(R.id.tvAddPcButton);
        if (addPcButton != null) {
            addPcButton.setOnClickListener(v -> openAddComputer());
        }

        // The action row scrolls horizontally on narrow TVs, but the scroll
        // container itself must never become a D-pad focus stop.
        View actionScroll = findViewById(R.id.tvActionScroll);
        if (actionScroll != null) {
            actionScroll.setFocusable(false);
            actionScroll.setFocusableInTouchMode(false);
        }
        View settingsButton = findViewById(R.id.tvSettingsButton);
        if (settingsButton != null) {
            settingsButton.setOnClickListener(v -> openSettings());
        }
        View actionProfilesButton = findViewById(R.id.tvProfilesButton);
        if (actionProfilesButton != null) {
            actionProfilesButton.setOnClickListener(v -> openProfiles());
        }
        View emptyHelpButton = findViewById(R.id.tvEmptyHelpButton);
        if (emptyHelpButton != null) {
            emptyHelpButton.setOnClickListener(v -> openHelp());
        }
        View exitButton = findViewById(R.id.tvExitButton);
        if (exitButton != null) {
            exitButton.setOnClickListener(v -> finishAffinity());
        }

        getFragmentManager().beginTransaction()
            .replace(R.id.pcFragmentContainer, new AdapterFragment())
            .commitAllowingStateLoss();

        noPcFoundLayout = findViewById(R.id.no_pc_found_layout);
        updateNoPcFoundVisibility();
        pcGridAdapter.notifyDataSetChanged();
    }

    private void openSettings() {
        startActivity(new Intent(PcView.this, StreamSettings.class));
    }

    private void openAddComputer() {
        startActivity(new Intent(PcView.this, AddComputerManually.class));
    }

    private void openHelp() {
        HelpLauncher.launchSetupGuide(PcView.this);
    }

    private void openProfiles() {
        startActivity(new Intent(PcView.this, ProfilesActivity.class));
    }

    private void updateNoPcFoundVisibility() {
        if (noPcFoundLayout == null) {
            return;
        }

        boolean empty = pcGridAdapter.getCount() == 0;
        noPcFoundLayout.setVisibility(empty ? View.VISIBLE : View.GONE);

        TextView emptyText = findViewById(R.id.no_pc_found_text);
        ProgressBar emptySpinner = findViewById(R.id.pcs_loading);
        View emptyHelpButton = findViewById(R.id.tvEmptyHelpButton);
        if (emptyText != null) {
            emptyText.setText(pcGridAdapter.hasFilter() ? R.string.no_pcs_found : R.string.searching_pc);
        }
        if (emptySpinner != null) {
            emptySpinner.setVisibility(pcGridAdapter.hasFilter() ? View.GONE : View.VISIBLE);
        }
        if (emptyHelpButton != null) {
            // The setup guide is only useful when discovery found nothing,
            // not when the user's own search filter has no matches.
            emptyHelpButton.setVisibility(
                    !hideHelpForFireTv && !pcGridAdapter.hasFilter() ? View.VISIBLE : View.GONE);
        }

        updateInitialFocus();
    }

    @Override
    public boolean onCreateOptionsMenu(Menu menu) {
        getMenuInflater().inflate(R.menu.pc_view_menu, menu);

        MenuItem searchItem = menu.findItem(R.id.action_search);
        if (searchItem != null) {
            SearchView searchView = (SearchView) searchItem.getActionView();
            if (searchView != null) {
                searchView.setQueryHint(getString(R.string.action_search));
                searchView.setOnQueryTextListener(new SearchView.OnQueryTextListener() {
                    @Override
                    public boolean onQueryTextSubmit(String query) {
                        pcGridAdapter.setFilter(query);
                        updateNoPcFoundVisibility();
                        return true;
                    }

                    @Override
                    public boolean onQueryTextChange(String newText) {
                        pcGridAdapter.setFilter(newText);
                        updateNoPcFoundVisibility();
                        return true;
                    }
                });
            }
        }

        return true;
    }

    @Override
    public boolean dispatchKeyEvent(KeyEvent event) {
        if (TvUiHelper.handleUiBackKey(this, event)) {
            return true;
        }
        // Gamepad A -> click, for every focusable view in this screen.
        return super.dispatchKeyEvent(TvUiHelper.remapUiKey(event));
    }

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);

        // Assume we're in the foreground when created to avoid a race
        // between binding to CMS and onResume()
        inForeground = true;

        // Create a GLSurfaceView to fetch GLRenderer unless we have
        // a cached result already.
        final GlPreferences glPrefs = GlPreferences.readPreferences(this);
        if (!glPrefs.savedFingerprint.equals(Build.FINGERPRINT) || glPrefs.glRenderer.isEmpty()) {
            FrameLayout loadingRoot = new FrameLayout(this);
            loadingRoot.setBackgroundColor(ContextCompat.getColor(this, R.color.artemis_bg));

            GLSurfaceView surfaceView = new GLSurfaceView(this);
            surfaceView.setRenderer(new GLSurfaceView.Renderer() {
                @Override
                public void onSurfaceCreated(GL10 gl10, EGLConfig eglConfig) {
                    // Save the GLRenderer string so we don't need to do this next time
                    glPrefs.glRenderer = gl10.glGetString(GL10.GL_RENDERER);
                    glPrefs.savedFingerprint = Build.FINGERPRINT;
                    glPrefs.writePreferences();

                    LimeLog.info("Fetched GL Renderer: " + glPrefs.glRenderer);

                    runOnUiThread(new Runnable() {
                        @Override
                        public void run() {
                            completeOnCreate();
                        }
                    });
                }

                @Override
                public void onSurfaceChanged(GL10 gl10, int i, int i1) {
                }

                @Override
                public void onDrawFrame(GL10 gl10) {
                }
            });
            loadingRoot.addView(surfaceView, new FrameLayout.LayoutParams(
                    FrameLayout.LayoutParams.MATCH_PARENT,
                    FrameLayout.LayoutParams.MATCH_PARENT));

            // Visible feedback while the renderer is being queried. Without
            // this the TV showed a plain black GLSurfaceView on first start.
            ProgressBar glSpinner = new ProgressBar(this);
            glSpinner.setIndeterminate(true);
            glSpinner.setIndeterminateTintList(ColorStateList.valueOf(
                    ContextCompat.getColor(this, R.color.artemis_primary)));
            int spinnerSize = (int) (56 * getResources().getDisplayMetrics().density);
            loadingRoot.addView(glSpinner, new FrameLayout.LayoutParams(
                    spinnerSize, spinnerSize, Gravity.CENTER));

            setContentView(loadingRoot);

            // Fetching the renderer name is only an optimization. A device
            // that never delivers onSurfaceCreated must not stay on a black
            // screen, so open the real UI after a short timeout.
            new Handler(Looper.getMainLooper()).postDelayed(this::completeOnCreate, 2500);
        }
        else {
            LimeLog.info("Cached GL Renderer: " + glPrefs.glRenderer);
            completeOnCreate();
        }

        Intent intent = getIntent();

        String hostname = intent.getStringExtra("hostname");
        int port = intent.getIntExtra("port", NvHTTP.DEFAULT_HTTP_PORT);
        pendingPairingPin = intent.getStringExtra("pin");
        pendingPairingPassphrase = intent.getStringExtra("passphrase");

        if (hostname != null && pendingPairingPin != null && pendingPairingPassphrase != null) {
            pendingPairingAddress = new ComputerDetails.AddressTuple(hostname, port);
        } else {
            pendingPairingPin = null;
            pendingPairingPassphrase = null;
        }
    }

    private void completeOnCreate() {
        if (completeOnCreateCalled) {
            return;
        }
        completeOnCreateCalled = true;

        shortcutHelper = new ShortcutHelper(this);

        UiHelper.setLocale(this);

        // Bind to the computer manager service
        serviceBound = bindService(new Intent(PcView.this, ComputerManagerService.class), serviceConnection,
                Service.BIND_AUTO_CREATE);

        pcGridAdapter = new PcGridAdapter(this, PreferenceConfiguration.readPreferences(this));
        pcGridAdapter.setLoading(true);

        initializeViews();

        // Avoid an endless skeleton if the initial discovery never reports a host.
        new Handler(Looper.getMainLooper()).postDelayed(() -> {
            if (!isFinishing() && pcGridAdapter != null && pcGridAdapter.isLoading()) {
                pcGridAdapter.setLoading(false);
                updateNoPcFoundVisibility();
            }
        }, 4000);
    }

    private void startComputerUpdates() {
        // Only allow polling to start if we're bound to CMS, polling is not already running,
        // and our activity is in the foreground.
        if (managerBinder != null && !runningPolling && inForeground) {
            freezeUpdates = false;
            managerBinder.startPolling(new ComputerManagerListener() {
                @Override
                public void notifyComputerUpdated(final ComputerDetails details) {
                    if (!freezeUpdates) {
                        PcView.this.runOnUiThread(new Runnable() {
                            @Override
                            public void run() {
                                updateComputer(details);
                            }
                        });

                        // Add a launcher shortcut for this PC (off the main thread to prevent ANRs)
                        if (details.pairState == PairState.PAIRED) {
                            shortcutHelper.createAppViewShortcutForOnlineHost(details);
//                        } else
                        }
                            if (pendingPairingAddress != null) {
                            if (
                                details.state == ComputerDetails.State.ONLINE &&
                                details.activeAddress.equals(pendingPairingAddress)
                            ) {
                                PcView.this.runOnUiThread(() -> {
                                    doPair(details, pendingPairingPin, pendingPairingPassphrase);
                                    pendingPairingAddress = null;
                                    pendingPairingPin = null;
                                    pendingPairingPassphrase = null;
                                });
                            }
                        }
                    }
                }
            });
            runningPolling = true;
        }
    }

    private void stopComputerUpdates(boolean wait) {
        if (managerBinder != null) {
            if (!runningPolling) {
                return;
            }

            freezeUpdates = true;

            managerBinder.stopPolling();

            if (wait) {
                managerBinder.waitForPollingStopped();
            }

            runningPolling = false;
        }
    }

    private void refreshProfileButton() {
        if (getSupportActionBar() == null) {
            return;
        }

        String subtitle = getString(R.string.apollo_2026) + " · v" + BuildConfig.VERSION_NAME;
        String activeProfileName = ProfilesManager.getInstance().getActiveName();
        if (activeProfileName != null && !activeProfileName.isEmpty()) {
            subtitle = activeProfileName + " · " + subtitle;
        }
        getSupportActionBar().setSubtitle(subtitle);
    }

    @Override
    public void onDestroy() {
        super.onDestroy();

        if (serviceBound) {
            unbindService(serviceConnection);
            serviceBound = false;
        }
        managerBinder = null;
    }

    @Override
    protected void onResume() {
        super.onResume();

        // Display a decoder crash notification if we've returned after a crash
        UiHelper.showDecoderCrashDialog(this);

        refreshProfileButton();

        inForeground = true;
        startComputerUpdates();
    }

    @Override
    protected void onPause() {
        super.onPause();

        inForeground = false;
        stopComputerUpdates(false);
    }

    @Override
    protected void onStop() {
        super.onStop();

        Dialog.closeDialogs(this);
    }

    private void doPair(final ComputerDetails computer, String otp, String passphrase) {
        if (computer.state == ComputerDetails.State.OFFLINE || computer.activeAddress == null) {
            Toast.makeText(PcView.this, getResources().getString(R.string.pair_pc_offline), Toast.LENGTH_SHORT).show();
            return;
        }
        if (managerBinder == null) {
            Toast.makeText(PcView.this, getResources().getString(R.string.error_manager_not_running), Toast.LENGTH_LONG).show();
            return;
        }

        Toast.makeText(PcView.this, getResources().getString(R.string.pairing), Toast.LENGTH_SHORT).show();
        new Thread(new Runnable() {
            @Override
            public void run() {
                NvHTTP httpConn;
                String message;
                boolean success = false;
                try {
                    // Stop updates and wait while pairing
                    stopComputerUpdates(true);

                    httpConn = new NvHTTP(ServerHelper.getCurrentAddressFromComputer(computer),
                            computer.httpsPort, managerBinder.getUniqueId(), computer.serverCert,
                            PlatformBinding.getCryptoProvider(PcView.this));
                    if (httpConn.getPairState() == PairState.PAIRED) {
                        // Don't display any toast, but open the app list
                        message = null;
                        success = true;
                    }
                    else {
                        String pinStr = otp;
                        if (pinStr == null) {
                            pinStr = PairingManager.generatePinString();
                        }

                        // Spin the dialog off in a thread because it blocks
                        if (passphrase == null) {
                            Dialog.displayDialog(PcView.this, getResources().getString(R.string.pair_pairing_title),
                                    getResources().getString(R.string.pair_pairing_msg)+" "+pinStr+"\n\n"+
                                            getResources().getString(R.string.pair_pairing_help), false);
                        } else {
                            Dialog.displayDialog(PcView.this, getResources().getString(R.string.pair_pairing_title),
                                    getResources().getString(R.string.pair_otp_pairing_msg)+"\n\n"+
                                            getResources().getString(R.string.pair_otp_pairing_help), false);
                        }

                        PairingManager pm = httpConn.getPairingManager();

                        PairState pairState = pm.pair(httpConn.getServerInfo(true), pinStr, passphrase);
                        if (pairState == PairState.PIN_WRONG) {
                            message = getResources().getString(R.string.pair_incorrect_pin);
                        }
                        else if (pairState == PairState.FAILED) {
                            if (computer.runningGameId != 0) {
                                message = getResources().getString(R.string.pair_pc_ingame);
                            }
                            else {
                                message = getResources().getString(R.string.pair_fail);
                            }
                        }
                        else if (pairState == PairState.ALREADY_IN_PROGRESS) {
                            message = getResources().getString(R.string.pair_already_in_progress);
                        }
                        else if (pairState == PairState.PAIRED) {
                            // Just navigate to the app view without displaying a toast
                            message = null;
                            success = true;

                            // Pin this certificate for later HTTPS use
                            managerBinder.getComputer(computer.uuid).serverCert = pm.getPairedCert();

                            // Invalidate reachability information after pairing to force
                            // a refresh before reading pair state again
                            managerBinder.invalidateStateForComputer(computer.uuid);
                        }
                        else {
                            // Should be no other values
                            message = null;
                        }
                    }
                } catch (UnknownHostException e) {
                    message = getResources().getString(R.string.error_unknown_host);
                } catch (FileNotFoundException e) {
                    message = getResources().getString(R.string.error_404);
                } catch (XmlPullParserException | IOException e) {
                    e.printStackTrace();
                    message = e.getMessage();
                }

                Dialog.closeDialogs(PcView.this);

                final String toastMessage = message;
                final boolean toastSuccess = success;
                runOnUiThread(new Runnable() {
                    @Override
                    public void run() {
                        if (toastMessage != null) {
                            Toast.makeText(PcView.this, toastMessage, Toast.LENGTH_LONG).show();
                        }

                        if (toastSuccess) {
                            // Open the app list after a successful pairing attempt
                            doAppList(computer, true, false);
                        }
                        else {
                            // Start polling again if we're still in the foreground
                            startComputerUpdates();
                        }
                    }
                });
            }
        }).start();
    }

    private void doOTPPair(final ComputerDetails computer) {
        Context context = PcView.this;

        LinearLayout layout = new LinearLayout(context);
        layout.setOrientation(LinearLayout.VERTICAL);
        layout.setPadding(50, 40, 50, 40);

        final EditText otpInput = new EditText(context);
        otpInput.setHint("PIN");
        otpInput.setInputType(InputType.TYPE_CLASS_NUMBER);
        otpInput.setFilters(new InputFilter[] { new InputFilter.LengthFilter(4) });

        final EditText passphraseInput = new EditText(context);
        passphraseInput.setHint(getString(R.string.pair_passphrase_hint));
        passphraseInput.setInputType(InputType.TYPE_CLASS_TEXT | InputType.TYPE_TEXT_VARIATION_PASSWORD);

        layout.addView(otpInput);
        layout.addView(passphraseInput);

        AlertDialog.Builder dialogBuilder = new AlertDialog.Builder(context);
        dialogBuilder.setTitle(R.string.pcview_menu_pair_pc_otp);
        dialogBuilder.setView(layout);

        dialogBuilder.setPositiveButton(getString(R.string.proceed), null);

        dialogBuilder.setNegativeButton(getString(R.string.cancel), (dialog, which) -> dialog.dismiss());
        AlertDialog dialog = dialogBuilder.create();
        dialog.show();
        TvUiHelper.installDialogKeyHandling(dialog);

        dialog.getButton(AlertDialog.BUTTON_POSITIVE).setOnClickListener(v -> {
            String pin = otpInput.getText().toString();
            String passphrase = passphraseInput.getText().toString();
            if (pin.length() != 4) {
                Toast.makeText(context, getString(R.string.pair_pin_length_msg), Toast.LENGTH_SHORT).show();
                return;
            }
            if (passphrase.length() < 4 ) {
                Toast.makeText(context, getString(R.string.pair_passphrase_length_msg), Toast.LENGTH_SHORT).show();
                return;
            }
            doPair(computer, pin, passphrase);
            dialog.dismiss(); // Manually dismiss the dialog if the input is valid
        });
    }

    private void doWakeOnLan(final ComputerDetails computer) {
        if (computer.state == ComputerDetails.State.ONLINE) {
            Toast.makeText(PcView.this, getResources().getString(R.string.wol_pc_online), Toast.LENGTH_SHORT).show();
            return;
        }

        if (computer.macAddress == null) {
            Toast.makeText(PcView.this, getResources().getString(R.string.wol_no_mac), Toast.LENGTH_SHORT).show();
            return;
        }

        new Thread(new Runnable() {
            @Override
            public void run() {
                String message;
                try {
                    WakeOnLanSender.sendWolPacket(computer);
                    message = getResources().getString(R.string.wol_waking_msg);
                } catch (IOException e) {
                    message = getResources().getString(R.string.wol_fail);
                }

                final String toastMessage = message;
                runOnUiThread(new Runnable() {
                    @Override
                    public void run() {
                        Toast.makeText(PcView.this, toastMessage, Toast.LENGTH_LONG).show();
                    }
                });
            }
        }).start();
    }

    private void doUnpair(final ComputerDetails computer) {
        if (computer.state == ComputerDetails.State.OFFLINE || computer.activeAddress == null) {
            Toast.makeText(PcView.this, getResources().getString(R.string.error_pc_offline), Toast.LENGTH_SHORT).show();
            return;
        }
        if (managerBinder == null) {
            Toast.makeText(PcView.this, getResources().getString(R.string.error_manager_not_running), Toast.LENGTH_LONG).show();
            return;
        }

        Toast.makeText(PcView.this, getResources().getString(R.string.unpairing), Toast.LENGTH_SHORT).show();
        new Thread(new Runnable() {
            @Override
            public void run() {
                NvHTTP httpConn;
                String message;
                try {
                    httpConn = new NvHTTP(ServerHelper.getCurrentAddressFromComputer(computer),
                            computer.httpsPort, managerBinder.getUniqueId(), computer.serverCert,
                            PlatformBinding.getCryptoProvider(PcView.this));
                    if (httpConn.getPairState() == PairState.PAIRED) {
                        httpConn.unpair();
                        if (httpConn.getPairState() == PairState.NOT_PAIRED) {
                            message = getResources().getString(R.string.unpair_success);
                        }
                        else {
                            message = getResources().getString(R.string.unpair_fail);
                        }
                    }
                    else {
                        message = getResources().getString(R.string.unpair_error);
                    }
                } catch (UnknownHostException e) {
                    message = getResources().getString(R.string.error_unknown_host);
                } catch (FileNotFoundException e) {
                    message = getResources().getString(R.string.error_404);
                } catch (XmlPullParserException | IOException e) {
                    message = e.getMessage();
                    e.printStackTrace();
                }

                final String toastMessage = message;
                runOnUiThread(new Runnable() {
                    @Override
                    public void run() {
                        Toast.makeText(PcView.this, toastMessage, Toast.LENGTH_LONG).show();
                    }
                });
            }
        }).start();
    }

    private void doAppList(ComputerDetails computer, boolean newlyPaired, boolean showHiddenGames) {
        if (computer.state == ComputerDetails.State.OFFLINE) {
            Toast.makeText(PcView.this, getResources().getString(R.string.error_pc_offline), Toast.LENGTH_SHORT).show();
            return;
        }
        if (managerBinder == null) {
            Toast.makeText(PcView.this, getResources().getString(R.string.error_manager_not_running), Toast.LENGTH_LONG).show();
            return;
        }

        Intent i = new Intent(this, AppView.class);
        i.putExtra(AppView.NAME_EXTRA, computer.name);
        i.putExtra(AppView.UUID_EXTRA, computer.uuid);
        i.putExtra(AppView.NEW_PAIR_EXTRA, newlyPaired);
        i.putExtra(AppView.SHOW_HIDDEN_APPS_EXTRA, showHiddenGames);
        startActivity(i);
    }

    @Override
    public boolean onContextItemSelected(MenuItem item) {
        AdapterContextMenuInfo info = (AdapterContextMenuInfo) item.getMenuInfo();
        final ComputerObject computer = (ComputerObject) pcGridAdapter.getItem(info.position);
        if (computer == null) {
            return true;
        }
        return handlePcAction(item.getItemId(), computer);
    }

    private boolean handlePcAction(int actionId, final ComputerObject computer) {
        switch (actionId) {
            case PAIR_ID:
                doPair(computer.details, null, null);
                return true;

            case PAIR_ID_OTP:
                doOTPPair(computer.details);
                return true;

            case UNPAIR_ID:
                doUnpair(computer.details);
                return true;

            case WOL_ID:
                doWakeOnLan(computer.details);
                return true;

            case DELETE_ID:
                if (ActivityManager.isUserAMonkey()) {
                    LimeLog.info("Ignoring delete PC request from monkey");
                    return true;
                }
                UiHelper.displayDeletePcConfirmationDialog(this, computer.details, new Runnable() {
                    @Override
                    public void run() {
                        if (managerBinder == null) {
                            Toast.makeText(PcView.this, getResources().getString(R.string.error_manager_not_running), Toast.LENGTH_LONG).show();
                            return;
                        }
                        removeComputer(computer.details);
                    }
                }, null);
                return true;

            case FULL_APP_LIST_ID:
                doAppList(computer.details, false, true);
                return true;

            case RESUME_ID:
                if (managerBinder == null) {
                    Toast.makeText(PcView.this, getResources().getString(R.string.error_manager_not_running), Toast.LENGTH_LONG).show();
                    return true;
                }

                ServerHelper.doStart(this, new NvApp("app", null, computer.details.runningGameId, false), computer.details, managerBinder, false);
                return true;

            case QUIT_ID:
                if (managerBinder == null) {
                    Toast.makeText(PcView.this, getResources().getString(R.string.error_manager_not_running), Toast.LENGTH_LONG).show();
                    return true;
                }

                // Display a confirmation dialog first
                UiHelper.displayQuitConfirmationDialog(this, new Runnable() {
                    @Override
                    public void run() {
                        ServerHelper.doQuit(PcView.this, computer.details,
                                new NvApp("app", null, 0, false), managerBinder, null);
                    }
                }, null);
                return true;

            case VIEW_DETAILS_ID:
                Dialog.displayDialog(PcView.this, getResources().getString(R.string.title_details), computer.details.toString(), false);
                return true;

            case TEST_NETWORK_ID:
                ServerHelper.doNetworkTest(PcView.this);
                return true;

            case GAMESTREAM_EOL_ID:
                HelpLauncher.launchGameStreamEolFaq(PcView.this);
                return true;

            case OPEN_MANAGEMENT_PAGE_ID:
                String managementUrl = computer.guessManagementUrl();
                if (managementUrl == null) {
                    Toast.makeText(PcView.this, getResources().getString(R.string.pcview_error_no_management_url), Toast.LENGTH_LONG).show();
                } else {
                    HelpLauncher.launchUrl(PcView.this, managementUrl);
                }
                return true;

            default:
                return false;
        }
    }

    private void showPcActions(final ComputerObject computer) {
        stopComputerUpdates(false);

        final ComputerDetails details = computer.details;
        final boolean online = details.state == ComputerDetails.State.ONLINE;
        final boolean paired = details.pairState == PairState.PAIRED;
        List<TvActionDialog.Item> actions = new ArrayList<>();

        if (!online) {
            actions.add(TvActionDialog.Item.section(getString(R.string.pc_actions_section_start)));
            addPcAction(actions, computer, WOL_ID, R.string.pcview_menu_send_wol,
                    R.drawable.ic_wake, TvActionDialog.STYLE_PRIMARY);
        } else if (!paired) {
            actions.add(TvActionDialog.Item.section(getString(R.string.pc_actions_section_pair)));
            addPcAction(actions, computer, PAIR_ID_OTP, R.string.pcview_menu_pair_pc_otp,
                    R.drawable.ic_lock, TvActionDialog.STYLE_PRIMARY);
            addPcAction(actions, computer, PAIR_ID, R.string.pcview_menu_pair_pc,
                    R.drawable.ic_lock, TvActionDialog.STYLE_NORMAL);
            addPcAction(actions, computer,
                    details.nvidiaServer ? GAMESTREAM_EOL_ID : OPEN_MANAGEMENT_PAGE_ID,
                    details.nvidiaServer ? R.string.pcview_menu_eol : R.string.pcview_menu_open_management_page,
                    R.drawable.ic_settings, TvActionDialog.STYLE_NORMAL);
        } else {
            if (details.runningGameId != 0) {
                actions.add(TvActionDialog.Item.section(getString(R.string.pc_actions_section_session)));
                addPcAction(actions, computer, RESUME_ID, R.string.applist_menu_resume,
                        R.drawable.ic_play, TvActionDialog.STYLE_PRIMARY);
                addPcAction(actions, computer, QUIT_ID, R.string.applist_menu_quit,
                        R.drawable.ic_close, TvActionDialog.STYLE_DANGER);
            }

            actions.add(TvActionDialog.Item.section(getString(R.string.pc_actions_section_pc)));
            addPcAction(actions, computer, FULL_APP_LIST_ID, R.string.pcview_menu_app_list,
                    R.drawable.ic_apps, TvActionDialog.STYLE_NORMAL);
            addPcAction(actions, computer,
                    details.nvidiaServer ? GAMESTREAM_EOL_ID : OPEN_MANAGEMENT_PAGE_ID,
                    details.nvidiaServer ? R.string.pcview_menu_eol : R.string.pcview_menu_open_management_page,
                    R.drawable.ic_settings, TvActionDialog.STYLE_NORMAL);

            if (hasPowerCommands(details)) {
                actions.add(TvActionDialog.Item.section(getString(R.string.pc_actions_section_power)));
                actions.add(new TvActionDialog.Item(
                        getString(R.string.pc_actions_power_submenu),
                        getString(R.string.pc_actions_power_summary, details.serverCommands.size()),
                        R.drawable.ic_power,
                        TvActionDialog.STYLE_PRIMARY,
                        true,
                        () -> showPowerActions(computer)));
            }
        }

        actions.add(TvActionDialog.Item.section(getString(R.string.pc_actions_section_manage)));
        addPcAction(actions, computer, TEST_NETWORK_ID, R.string.pcview_menu_test_network,
                R.drawable.ic_network, TvActionDialog.STYLE_NORMAL);
        addPcAction(actions, computer, VIEW_DETAILS_ID, R.string.pcview_menu_details,
                R.drawable.ic_info, TvActionDialog.STYLE_NORMAL);
        if (online && paired) {
            addPcAction(actions, computer, UNPAIR_ID, R.string.pcview_menu_unpair_pc,
                    R.drawable.ic_lock, TvActionDialog.STYLE_NORMAL);
        }
        addPcAction(actions, computer, DELETE_ID, R.string.pcview_menu_delete_pc,
                R.drawable.ic_delete, TvActionDialog.STYLE_DANGER);

        TvActionDialog.show(this, details.name,
                getPcDialogSubtitle(details),
                actions, () -> startComputerUpdates());
    }

    private String getPcDialogSubtitle(ComputerDetails details) {
        String status = getString(getPcStatusString(details.state));
        if (details.state == ComputerDetails.State.ONLINE) {
            if (details.pairState != PairState.PAIRED) {
                status += " · " + getString(R.string.pc_status_not_paired);
            } else if (details.runningGameId != 0) {
                status += " · " + getString(R.string.pc_status_in_session);
            }
        }
        return status;
    }

    private void addPcAction(List<TvActionDialog.Item> actions,
                             final ComputerObject computer, final int actionId, int labelRes) {
        addPcAction(actions, computer, actionId, labelRes, 0, TvActionDialog.STYLE_NORMAL);
    }

    private void addPcAction(List<TvActionDialog.Item> actions,
                             final ComputerObject computer, final int actionId, int labelRes,
                             int iconRes, int style) {
        actions.add(new TvActionDialog.Item(getString(labelRes), iconRes, style,
                () -> handlePcAction(actionId, computer)));
    }

    private boolean hasPowerCommands(ComputerDetails details) {
        return details.state == ComputerDetails.State.ONLINE
                && details.pairState == PairState.PAIRED
                && details.activeAddress != null
                && details.serverCommands != null
                && !details.serverCommands.isEmpty();
    }

    /**
     * Second-level TV dialog with the commands configured on the host.
     * The host label is the primary text so the user always recognises the
     * exact command, while the icon and helper line explain what it does.
     */
    private void showPowerActions(final ComputerObject computer) {
        stopComputerUpdates(false);

        List<HostCommand> commands = HostCommand.classifyAll(computer.details.serverCommands);
        if (commands.isEmpty()) {
            Toast.makeText(this, R.string.power_no_commands, Toast.LENGTH_LONG).show();
            startComputerUpdates();
            return;
        }

        List<TvActionDialog.Item> actions = new ArrayList<>();
        for (final HostCommand command : commands) {
            int style = command.kind == HostCommand.Kind.SHUTDOWN
                    || command.kind == HostCommand.Kind.RESTART
                    ? TvActionDialog.STYLE_DANGER
                    : TvActionDialog.STYLE_NORMAL;
            actions.add(new TvActionDialog.Item(
                    command.label,
                    powerHelpText(command.kind),
                    powerIcon(command.kind),
                    style,
                    () -> confirmPowerCommand(computer, command)));
        }

        TvActionDialog.show(this,
                getString(R.string.power_dialog_title, computer.details.name),
                getString(R.string.power_dialog_subtitle),
                actions, () -> startComputerUpdates());
    }

    private int powerIcon(HostCommand.Kind kind) {
        switch (kind) {
            case RESTART:
                return R.drawable.ic_restart;
            case SLEEP:
                return R.drawable.ic_sleep;
            case LOGOFF:
                return R.drawable.ic_logout;
            case LOCK:
                return R.drawable.ic_lock;
            case OTHER:
                return R.drawable.ic_terminal;
            case CANCEL_SHUTDOWN:
            case SHUTDOWN:
            default:
                return R.drawable.ic_power;
        }
    }

    private String powerHelpText(HostCommand.Kind kind) {
        switch (kind) {
            case SHUTDOWN:
                return getString(R.string.power_help_shutdown);
            case RESTART:
                return getString(R.string.power_help_restart);
            case SLEEP:
                return getString(R.string.power_help_sleep);
            case LOGOFF:
                return getString(R.string.power_help_logoff);
            case LOCK:
                return getString(R.string.power_help_lock);
            case CANCEL_SHUTDOWN:
                return getString(R.string.power_help_cancel);
            case OTHER:
            default:
                return getString(R.string.power_help_other);
        }
    }

    private void confirmPowerCommand(final ComputerObject computer, final HostCommand command) {
        int messageRes;
        switch (command.kind) {
            case SHUTDOWN:
                messageRes = R.string.power_off_confirm_message;
                break;
            case RESTART:
                messageRes = R.string.power_reboot_confirm_message;
                break;
            case CANCEL_SHUTDOWN:
                messageRes = R.string.power_cancel_shutdown_message;
                break;
            case SLEEP:
                messageRes = R.string.power_sleep_confirm_message;
                break;
            case LOGOFF:
                messageRes = R.string.power_logoff_confirm_message;
                break;
            case LOCK:
                messageRes = R.string.power_lock_confirm_message;
                break;
            case OTHER:
            default:
                messageRes = R.string.power_generic_confirm_message;
                break;
        }

        UiHelper.displayConfirmationDialog(
                PcView.this,
                getString(R.string.power_confirm_title, command.label),
                getString(messageRes),
                getString(R.string.proceed),
                getString(R.string.cancel),
                () -> sendServerCommand(computer, command),
                null);
    }

    private void sendServerCommand(final ComputerObject computer, final HostCommand command) {
        if (managerBinder == null) {
            Toast.makeText(PcView.this, R.string.error_manager_not_running, Toast.LENGTH_LONG).show();
            return;
        }

        final ComputerDetails details = computer.details;
        final int commandIndex = command.index;
        final String commandLabel = command.label;
        new Thread(() -> {
            try {
                NvHTTP httpConn = new NvHTTP(ServerHelper.getCurrentAddressFromComputer(details),
                        details.httpsPort, managerBinder.getUniqueId(),
                        details.serverCert, PlatformBinding.getCryptoProvider(PcView.this));
                httpConn.sendServerCommand(commandIndex);
                runOnUiThread(() -> Toast.makeText(PcView.this,
                        getString(R.string.power_command_sent_named, commandLabel),
                        Toast.LENGTH_SHORT).show());
            } catch (HostHttpResponseException e) {
                runOnUiThread(() -> Toast.makeText(PcView.this,
                        R.string.power_permission_denied, Toast.LENGTH_LONG).show());
            } catch (Exception e) {
                runOnUiThread(() -> Toast.makeText(PcView.this,
                        getString(R.string.power_command_failed, String.valueOf(e.getMessage())),
                        Toast.LENGTH_LONG).show());
            }
        }).start();
    }

    private int getPcStatusString(ComputerDetails.State state) {
        switch (state) {
            case ONLINE:
                return R.string.pc_card_online;
            case OFFLINE:
                return R.string.pc_card_offline;
            case UNKNOWN:
            default:
                return R.string.pc_card_unknown;
        }
    }

    private int getPcStatusColor(ComputerDetails.State state) {
        switch (state) {
            case ONLINE:
                return R.color.artemis_success;
            case OFFLINE:
                return R.color.artemis_danger;
            case UNKNOWN:
            default:
                return R.color.artemis_warning;
        }
    }

    private void removeComputer(ComputerDetails details) {
        managerBinder.removeComputer(details);

        new DiskAssetLoader(this).deleteAssetsForComputer(details.uuid);

        // Delete hidden games preference value
        getSharedPreferences(AppView.HIDDEN_APPS_PREF_FILENAME, MODE_PRIVATE)
                .edit()
                .remove(details.uuid)
                .apply();

        for (ComputerObject computer : pcGridAdapter.getAllComputers()) {
            if (details.equals(computer.details)) {
                // Disable or delete shortcuts referencing this PC
                shortcutHelper.disableComputerShortcut(details,
                        getResources().getString(R.string.scut_deleted_pc));

                pcGridAdapter.removeComputer(computer);
                updateNoPcFoundVisibility();

                break;
            }
        }
    }

    private void updateComputer(ComputerDetails details) {
        ComputerObject existingEntry = null;

        for (ComputerObject computer : pcGridAdapter.getAllComputers()) {
            // Check if this is the same computer
            if (details.uuid.equals(computer.details.uuid)) {
                existingEntry = computer;
                break;
            }
        }

        if (existingEntry != null) {
            // Replace the information in the existing entry
            existingEntry.details = details;
        }
        else {
            // Add a new entry
            pcGridAdapter.addComputer(new ComputerObject(details));
        }

        pcGridAdapter.setLoading(false);
        updateNoPcFoundVisibility();

        // Notify the view that the data has changed
        pcGridAdapter.notifyDataSetChanged();
    }

    @Override
    public int getAdapterFragmentLayoutId() {
        return R.layout.pc_grid_view;
    }

    @Override
    public void receiveAbsListView(AbsListView listView) {
        pcGridListView = listView;
        listView.setAdapter(pcGridAdapter);
        listView.setOnItemClickListener(new OnItemClickListener() {
            @Override
            public void onItemClick(AdapterView<?> arg0, View arg1, int pos,
                                    long id) {
                ComputerObject computer = (ComputerObject) pcGridAdapter.getItem(pos);
                if (computer == null) {
                    return;
                }
                if (computer.details.state == ComputerDetails.State.UNKNOWN ||
                    computer.details.state == ComputerDetails.State.OFFLINE) {
                    // Show the actions sheet if a PC is offline or refreshing
                    showPcActions(computer);
                } else if (computer.details.pairState != PairState.PAIRED) {
                    // Pair an unpaired machine by default
                    doPair(computer.details, null, null);
                } else {
                    doAppList(computer.details, false, false);
                }
            }
        });
        listView.setOnItemLongClickListener((parent, view, position, id) -> {
            ComputerObject computer = (ComputerObject) pcGridAdapter.getItem(position);
            if (computer == null) {
                return true;
            }
            showPcActions(computer);
            return true;
        });
        // TV remotes have no touch long-press: hold OK (or press Menu/Y).
        TvUiHelper.installHoldActions(listView, position -> {
            ComputerObject computer = (ComputerObject) pcGridAdapter.getItem(position);
            if (computer != null) {
                showPcActions(computer);
            }
        });
        if (listView instanceof TvGridView) {
            ((TvGridView) listView).setUpFocusTarget(findViewById(R.id.tvAddPcButton));
        }
        UiHelper.applyStatusBarPadding(listView);
        updateInitialFocus();
        listView.post(this::updateInitialFocus);
    }

    private void updateInitialFocus() {
        if (pcGridListView == null || initialFocusDone) {
            return;
        }

        View focused = getCurrentFocus();
        if (pcGridAdapter.getCount() == 0) {
            if (focused == null) {
                View addButton = findViewById(R.id.tvAddPcButton);
                if (addButton != null) {
                    addButton.requestFocus();
                }
            }
            return;
        }

        if (focused == null || focused.getId() == R.id.tvAddPcButton) {
            pcGridListView.setSelection(0);
            pcGridListView.requestFocus();
            initialFocusDone = true;
        }
    }

    public static class ComputerObject {
        public ComputerDetails details;

        public ComputerObject(ComputerDetails details) {
            if (details == null) {
                throw new IllegalArgumentException("details must not be null");
            }
            this.details = details;
        }

        @Override
        public String toString() {
            return details.name;
        }
        public String guessManagementUrl() {
            if (details.activeAddress == null) return null;
            return "https://" + details.activeAddress.address + ":" + (details.guessExternalPort() + 1);
        }
    }
}
