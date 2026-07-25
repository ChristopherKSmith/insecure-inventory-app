package com.group6.inventory;

import android.os.Bundle;
import android.util.Patterns;
import android.widget.Button;
import android.widget.EditText;
import android.widget.Toast;

import androidx.appcompat.app.AppCompatActivity;

import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.auth.FirebaseAuthInvalidCredentialsException;
import com.google.firebase.auth.FirebaseAuthUserCollisionException;
import com.google.firebase.auth.FirebaseAuthWeakPasswordException;
import com.google.firebase.auth.FirebaseUser;
import com.google.firebase.auth.UserProfileChangeRequest;

/**
 * Registers users with Firebase Authentication.
 *
 * <p>Passwords are sent directly to Firebase over TLS and are never stored in the local
 * SQLite database. New users must verify their email before accessing inventory.</p>
 */
public class RegisterActivity extends AppCompatActivity {

    private static final int MIN_PASSWORD_LENGTH = 12;

    private Button registerButton;
    private EditText nameInput;
    private EditText emailInput;
    private EditText passwordInput;
    private FirebaseAuth firebaseAuth;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_register);

        nameInput = findViewById(R.id.editTextPersonName);
        emailInput = findViewById(R.id.editTextEmailAddress);
        passwordInput = findViewById(R.id.editTextPassword);
        registerButton = findViewById(R.id.regSignupButton);
        Button cancelButton = findViewById(R.id.regCancelButton);
        firebaseAuth = FirebaseAuth.getInstance();

        registerButton.setOnClickListener(view -> registerUser());
        cancelButton.setOnClickListener(view -> finish());
    }

    private void registerUser() {
        String name = nameInput.getText().toString().trim();
        String email = emailInput.getText().toString().trim();
        String password = passwordInput.getText().toString();

        if (name.isEmpty()) {
            nameInput.setError("Name is required");
            nameInput.requestFocus();
            return;
        }
        if (!Patterns.EMAIL_ADDRESS.matcher(email).matches()) {
            emailInput.setError("Enter a valid email address");
            emailInput.requestFocus();
            return;
        }
        String passwordError = getPasswordValidationError(password);
        if (passwordError != null) {
            passwordInput.setError(passwordError);
            passwordInput.requestFocus();
            return;
        }

        registerButton.setEnabled(false);
        // Firebase enforces email uniqueness and securely stores the password credential.
        firebaseAuth.createUserWithEmailAndPassword(email, password)
                .addOnCompleteListener(this, task -> {
                    if (!task.isSuccessful()) {
                        registerButton.setEnabled(true);
                        showRegistrationError(task.getException());
                        return;
                    }

                    FirebaseUser user = firebaseAuth.getCurrentUser();
                    if (user == null) {
                        registerButton.setEnabled(true);
                        Toast.makeText(this, "Account was created, but sign-in failed. Try signing in.", Toast.LENGTH_LONG).show();
                        return;
                    }

                    saveDisplayNameAndSendVerification(user, name);
                });
    }

    /**
     * Applies the same password composition requirements configured for Firebase Authentication.
     * Server-side Firebase policy remains the authoritative control because client checks can be
     * bypassed by a modified application.
     */
    private String getPasswordValidationError(String password) {
        if (password.length() < MIN_PASSWORD_LENGTH) {
            return "Use at least " + MIN_PASSWORD_LENGTH + " characters";
        }

        boolean hasUppercase = false;
        boolean hasLowercase = false;
        boolean hasNumber = false;
        boolean hasSpecialCharacter = false;

        for (int index = 0; index < password.length(); index++) {
            char character = password.charAt(index);
            if (Character.isUpperCase(character)) {
                hasUppercase = true;
            } else if (Character.isLowerCase(character)) {
                hasLowercase = true;
            } else if (Character.isDigit(character)) {
                hasNumber = true;
            } else if (!Character.isWhitespace(character)) {
                hasSpecialCharacter = true;
            }
        }

        if (!hasUppercase) {
            return "Add at least one uppercase letter";
        }
        if (!hasLowercase) {
            return "Add at least one lowercase letter";
        }
        if (!hasNumber) {
            return "Add at least one number";
        }
        if (!hasSpecialCharacter) {
            return "Add at least one special character";
        }
        return null;
    }

    private void saveDisplayNameAndSendVerification(FirebaseUser user, String name) {
        // Firebase Auth stores only the profile name needed by the welcome message.
        UserProfileChangeRequest profile = new UserProfileChangeRequest.Builder()
                .setDisplayName(name)
                .build();

        user.updateProfile(profile).addOnCompleteListener(profileTask ->
                user.sendEmailVerification().addOnCompleteListener(verificationTask -> {
                    // Require the user to complete email verification before the first login.
                    firebaseAuth.signOut();

                    String message = verificationTask.isSuccessful()
                            ? "Account created. Check your email to verify your account."
                            : "Account created, but the verification email could not be sent. Try again from the login screen.";
                    Toast.makeText(this, message, Toast.LENGTH_LONG).show();
                    finish();
                }));
    }

    private void showRegistrationError(Exception exception) {
        String message;
        if (exception instanceof FirebaseAuthUserCollisionException) {
            message = "An account already exists for this email address.";
        } else if (exception instanceof FirebaseAuthWeakPasswordException) {
            message = "Choose a stronger password.";
        } else if (exception instanceof FirebaseAuthInvalidCredentialsException) {
            message = "Enter a valid email address.";
        } else {
            message = "Registration failed. Check your connection and try again.";
        }
        Toast.makeText(this, message, Toast.LENGTH_LONG).show();
    }
}
