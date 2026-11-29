package com.limelight;

import android.app.Application;

import com.limelight.profiles.ProfilesManager;

public class ArtemisApplication extends Application {
    @Override
    public void onCreate() {
        super.onCreate();
        ProfilesManager profilesManager = ProfilesManager.getInstance();
        if (!profilesManager.load(this)) {
            // A Toast here is unsafe: Application.onCreate can run before any
            // Activity/context UI is available (and breaks in unit tests/early boot).
            LimeLog.warning("Unable to load profiles at application startup");
        }
    }
}
