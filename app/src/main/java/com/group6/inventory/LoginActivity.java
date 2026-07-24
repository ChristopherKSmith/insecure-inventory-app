package com.group6.inventory;

import android.content.Intent;
import android.os.Bundle;
import android.util.Patterns;
import android.widget.Button;
import android.widget.EditText;
import android.widget.Toast;

import androidx.appcompat.app.AppCompatActivity;

import com.google.firebase.FirebaseNetworkException;
import com.google.firebase.FirebaseTooManyRequestsException;
import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.auth.FirebaseAuthInvalidCredentialsException;
import com.google.firebase.auth.FirebaseUser;

/**
 * Authenticates users with Firebase Authentication.
 *
 * <p>This activity no longer reads or compares passwords from SQLite. Firebase manages
 * credentials, session persistence, throttling, and password-reset links.</p>
 */
public class LoginActivity extends AppCompatActivity {

    private Button loginButton;
    private Button forgotPasswordButton;
    private EditText emailInput;
    private EditText passwordInput;
    private FirebaseAuth firebaseAuth;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_login);

        loginButton = findViewById(R.id.signinButton);
        Button registerButton = findViewById(R.id.registerButton);
        forgotPasswordButton = findViewById(R.id.forgotPasswordButton);
        emailInput = findViewById(R.id.editTextEmailAddress);
        passwordInput = findViewById(R.id.editTextPassword);
        firebaseAuth = FirebaseAuth.getInstance();

        loginButton.setOnClickListener(view -> signIn());
        registerButton.setOnClickListener(view ->
                startActivity(new Intent(this, RegisterActivity.class)));
        forgotPasswordButton.setOnClickListener(view -> sendPasswordReset());
    }

    @Override
    protected void onStart() {
        super.onStart();
        FirebaseUser user = firebaseAuth.getCurrentUser();
        // Restore an existing verified Firebase session when the app is reopened.
        if (user != null && user.isEmailVerified()) {
            openInventory(user);
        }
    }

    private void signIn() {
        String email = emailInput.getText().toString().trim();
        String password = passwordInput.getText().toString();

        if (!Patterns.EMAIL_ADDRESS.matcher(email).matches()) {
            emailInput.setError("Enter a valid email address");
            emailInput.requestFocus();
            return;
        }
        if (password.isEmpty()) {
            passwordInput.setError("Password is required");
            passwordInput.requestFocus();
            return;
        }

        loginButton.setEnabled(false);
        // The password is passed only to the Firebase SDK and is never persisted by this app.
        firebaseAuth.signInWithEmailAndPassword(email, password)
                .addOnCompleteListener(this, task -> {
                    loginButton.setEnabled(true);
                    if (!task.isSuccessful()) {
                        showSignInError(task.getException());
                        return;
                    }

                    FirebaseUser user = firebaseAuth.getCurrentUser();
                    if (user == null) {
                        Toast.makeText(this, "Sign-in failed. Try again.", Toast.LENGTH_LONG).show();
                        return;
                    }
                    if (!user.isEmailVerified()) {
                        // Do not allow an unverified account to reach protected activities.
                        firebaseAuth.signOut();
                        Toast.makeText(this, "Verify your email before signing in.", Toast.LENGTH_LONG).show();
                        return;
                    }

                    openInventory(user);
                });
    }

    private void openInventory(FirebaseUser user) {
        Intent intent = new Intent(this, ItemsListActivity.class);
        startActivity(intent);
        finish();
    }

    private void sendPasswordReset() {
        String email = emailInput.getText().toString().trim();
        if (!Patterns.EMAIL_ADDRESS.matcher(email).matches()) {
            emailInput.setError("Enter your account email first");
            emailInput.requestFocus();
            return;
        }

        forgotPasswordButton.setEnabled(false);
        firebaseAuth.sendPasswordResetEmail(email).addOnCompleteListener(task -> {
            forgotPasswordButton.setEnabled(true);
            // Use the same response whether the account exists to reduce email enumeration.
            Toast.makeText(
                    this,
                    "If an account exists for that email, a password-reset message has been sent.",
                    Toast.LENGTH_LONG
            ).show();
        });
    }

    private void showSignInError(Exception exception) {
        String message;
        if (exception instanceof FirebaseTooManyRequestsException) {
            message = "Too many attempts. Wait a moment and try again.";
        } else if (exception instanceof FirebaseNetworkException) {
            message = "No network connection. Check your connection and try again.";
        } else if (exception instanceof FirebaseAuthInvalidCredentialsException) {
            message = "Incorrect email or password.";
        } else {
            message = "Unable to sign in. Check your credentials and try again.";
        }
        Toast.makeText(this, message, Toast.LENGTH_LONG).show();
    }
}
