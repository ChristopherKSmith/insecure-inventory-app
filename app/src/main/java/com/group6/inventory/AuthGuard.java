package com.group6.inventory;

import android.app.Activity;
import android.content.Intent;

import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.auth.FirebaseUser;

/**
 * Centralizes the authentication check for protected activities.
 *
 * <p>Manifest restrictions prevent other apps from launching protected screens, while this
 * runtime check prevents navigation to those screens without a verified Firebase session.</p>
 */
public final class AuthGuard {

    private AuthGuard() {
    }

    public static FirebaseUser requireVerifiedUser(Activity activity) {
        FirebaseUser user = FirebaseAuth.getInstance().getCurrentUser();
        if (user == null || !user.isEmailVerified()) {
            // Clear the task so the Back button cannot reopen a protected activity.
            if (activity.isFinishing()) {
                return null;
            }
            Intent login = new Intent(activity, LoginActivity.class);
            login.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_CLEAR_TASK);
            activity.startActivity(login);
            activity.finish();
            return null;
        }
        return user;
    }
}
