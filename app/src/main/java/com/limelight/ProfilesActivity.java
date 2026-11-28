package com.limelight;

import android.content.Intent;
import android.os.Bundle;
import android.view.KeyEvent;
import android.view.View;

import androidx.appcompat.app.AppCompatActivity;
import androidx.recyclerview.widget.GridLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import com.limelight.profiles.ProfilesAdapter;
import com.limelight.profiles.ProfilesManager;
import com.limelight.utils.TvUiHelper;
import com.limelight.utils.UiHelper;

public class ProfilesActivity extends AppCompatActivity implements ProfilesManager.ProfileChangeListener {
    private ProfilesAdapter adapter;
    private RecyclerView recyclerView;
    private View emptyState;

    @Override
    public boolean dispatchKeyEvent(KeyEvent event) {
        if (TvUiHelper.handleUiBackKey(this, event)) {
            return true;
        }
        return super.dispatchKeyEvent(TvUiHelper.remapUiKey(event));
    }

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_profiles);

        // Setup RecyclerView
        recyclerView = findViewById(R.id.profilesRecyclerView);
        int spanCount = 1;
        if (getResources().getConfiguration().smallestScreenWidthDp >= 900) {
            spanCount = 3;
        } else if (UiHelper.isTablet(this)) {
            spanCount = 2;
        }
        recyclerView.setLayoutManager(new GridLayoutManager(this, spanCount));
        UiHelper.applyTabletContentWidth(this, recyclerView);

        adapter = new ProfilesAdapter(this);
        recyclerView.setAdapter(adapter);

        // Setup empty state
        emptyState = findViewById(R.id.emptyState);

        // Setup the "New profile" button (TV build; no FAB)
        View addProfileButton = findViewById(R.id.addProfileButton);
        if (addProfileButton != null) {
            addProfileButton.setOnClickListener(v -> {
                Intent intent = new Intent(this, EditProfileActivity.class);
                startActivity(intent);
            });
        }

        // Register for profile changes
        ProfilesManager.getInstance().addListener(this);

        updateUI();

        UiHelper.notifyNewRootView(this);

        if (ProfilesManager.getInstance().getProfiles().isEmpty()) {
            if (addProfileButton != null) {
                addProfileButton.requestFocus();
            }
        } else {
            recyclerView.requestFocus();
        }
    }

    @Override
    protected void onDestroy() {
        super.onDestroy();
        ProfilesManager.getInstance().removeListener(this);
    }

    @Override
    public void onProfilesChanged() {
        runOnUiThread(this::updateUI);
    }

    private void updateUI() {
        int profileCount = ProfilesManager.getInstance().getProfiles().size();
        if (profileCount == 0) {
            recyclerView.setVisibility(View.GONE);
            emptyState.setVisibility(View.VISIBLE);
        } else {
            recyclerView.setVisibility(View.VISIBLE);
            emptyState.setVisibility(View.GONE);
        }
        adapter.notifyDataSetChanged();
    }
}