package com.example.travelmatev2;

import android.content.Intent;
import android.graphics.Color;
import android.os.Bundle;
import android.util.Patterns;
import android.view.View;
import android.widget.ProgressBar;
import android.widget.TextView;
import android.widget.Toast;

import androidx.activity.EdgeToEdge;
import androidx.activity.SystemBarStyle;
import androidx.appcompat.app.AppCompatActivity;
import androidx.core.content.ContextCompat;
import androidx.core.graphics.Insets;
import androidx.core.view.ViewCompat;
import androidx.core.view.WindowInsetsCompat;

import com.google.android.material.button.MaterialButton;
import com.google.android.material.textfield.TextInputEditText;
import com.google.android.material.textfield.TextInputLayout;

import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.auth.FirebaseUser;
import com.google.firebase.auth.UserProfileChangeRequest;

/**
 * TravelMate - Firebase Authentication
 * ICT602 Group Project
 * JAVON GROUP
 *
 * FT-02C.3
 *
 * Supports:
 * - Email/password login
 * - New account registration
 * - Password reset
 * - Input validation
 * - Session management
 * - Loading and error feedback
 */
public class AuthActivity extends AppCompatActivity {

    public static final String EXTRA_REGISTER_MODE =
            "register_mode";

    private static final String STATE_REGISTER_MODE =
            "state_register_mode";

    private FirebaseAuth firebaseAuth;

    private TextView txtAuthTitle;
    private TextView txtAuthSubtitle;
    private TextView txtAuthMessage;
    private TextView btnForgotPassword;

    private TextInputLayout inputNameLayout;
    private TextInputLayout inputEmailLayout;
    private TextInputLayout inputPasswordLayout;
    private TextInputLayout inputConfirmPasswordLayout;

    private TextInputEditText edtAuthName;
    private TextInputEditText edtAuthEmail;
    private TextInputEditText edtAuthPassword;
    private TextInputEditText edtAuthConfirmPassword;

    private MaterialButton btnAuthSubmit;
    private MaterialButton btnAuthSwitchMode;

    private ProgressBar authProgressBar;

    private boolean registerMode = false;
    private boolean isLoading = false;
    private boolean hasNavigated = false;

    // ==========================================
    // ACTIVITY INITIALIZATION
    // ==========================================

    @Override
    protected void onCreate(Bundle savedInstanceState) {

        super.onCreate(savedInstanceState);

        firebaseAuth = FirebaseAuth.getInstance();

        if (firebaseAuth.getCurrentUser() != null) {
            navigateToDashboard();
            return;
        }

        EdgeToEdge.enable(
                this,
                SystemBarStyle.dark(Color.TRANSPARENT),
                SystemBarStyle.dark(Color.TRANSPARENT)
        );

        setContentView(R.layout.activity_auth);

        initialiseViews();

        applyWindowInsets();

        if (savedInstanceState != null) {

            registerMode = savedInstanceState.getBoolean(
                    STATE_REGISTER_MODE,
                    false
            );

        } else {

            registerMode = getIntent().getBooleanExtra(
                    EXTRA_REGISTER_MODE,
                    false
            );
        }

        updateAuthenticationMode();

        configureClickListeners();
    }

    // ==========================================
    // INITIALIZE VIEWS
    // ==========================================

    private void initialiseViews() {

        txtAuthTitle = findViewById(R.id.txtAuthTitle);
        txtAuthSubtitle = findViewById(R.id.txtAuthSubtitle);
        txtAuthMessage = findViewById(R.id.txtAuthMessage);

        btnForgotPassword =
                findViewById(R.id.btnForgotPassword);

        inputNameLayout =
                findViewById(R.id.inputNameLayout);

        inputEmailLayout =
                findViewById(R.id.inputEmailLayout);

        inputPasswordLayout =
                findViewById(R.id.inputPasswordLayout);

        inputConfirmPasswordLayout =
                findViewById(R.id.inputConfirmPasswordLayout);

        edtAuthName = findViewById(R.id.edtAuthName);

        edtAuthEmail = findViewById(R.id.edtAuthEmail);

        edtAuthPassword =
                findViewById(R.id.edtAuthPassword);

        edtAuthConfirmPassword =
                findViewById(R.id.edtAuthConfirmPassword);

        btnAuthSubmit =
                findViewById(R.id.btnAuthSubmit);

        btnAuthSwitchMode =
                findViewById(R.id.btnAuthSwitchMode);

        authProgressBar =
                findViewById(R.id.authProgressBar);

        ViewCompat.setAccessibilityHeading(
                txtAuthTitle,
                true
        );
    }

    // ==========================================
    // SAFE SYSTEM WINDOW INSETS
    // ==========================================

    private void applyWindowInsets() {

        View root = findViewById(R.id.authRoot);

        ViewCompat.setOnApplyWindowInsetsListener(
                root,
                (view, windowInsets) -> {

                    Insets insets = windowInsets.getInsets(
                            WindowInsetsCompat.Type.systemBars()
                                    | WindowInsetsCompat.Type.displayCutout()
                                    | WindowInsetsCompat.Type.ime()
                    );

                    view.setPadding(
                            insets.left,
                            insets.top,
                            insets.right,
                            insets.bottom
                    );

                    return windowInsets;
                }
        );

        ViewCompat.requestApplyInsets(root);
    }

    // ==========================================
    // CLICK LISTENERS
    // ==========================================

    private void configureClickListeners() {

        btnAuthSubmit.setOnClickListener(view -> {

            if (isLoading) {
                return;
            }

            if (registerMode) {
                registerUser();
            } else {
                loginUser();
            }
        });

        btnAuthSwitchMode.setOnClickListener(view -> {

            if (isLoading) {
                return;
            }

            registerMode = !registerMode;

            edtAuthPassword.setText("");
            edtAuthConfirmPassword.setText("");

            updateAuthenticationMode();
        });

        btnForgotPassword.setOnClickListener(view -> {

            if (!isLoading) {
                resetPassword();
            }
        });
    }

    // ==========================================
    // LOGIN / REGISTER UI MODE
    // ==========================================

    private void updateAuthenticationMode() {

        clearErrors();

        inputNameLayout.setVisibility(
                registerMode ? View.VISIBLE : View.GONE
        );

        inputConfirmPasswordLayout.setVisibility(
                registerMode ? View.VISIBLE : View.GONE
        );

        btnForgotPassword.setVisibility(
                registerMode ? View.GONE : View.VISIBLE
        );

        if (android.os.Build.VERSION.SDK_INT >= android.os.Build.VERSION_CODES.O) {
            edtAuthPassword.setAutofillHints(
                    registerMode ? "newPassword" : "password"
            );
        }

        if (registerMode) {

            txtAuthTitle.setText("Create Account");

            txtAuthSubtitle.setText(
                    "Start your next adventure with TravelMate."
            );

            btnAuthSubmit.setText("Create Account");

            btnAuthSwitchMode.setText(
                    "Already registered? Log In"
            );

        } else {

            txtAuthTitle.setText("Welcome Back");

            txtAuthSubtitle.setText(
                    "Sign in to continue your journey."
            );

            btnAuthSubmit.setText("Log In");

            btnAuthSwitchMode.setText(
                    "New here? Create an account"
            );
        }
    }

    // ==========================================
    // LOGIN WITH FIREBASE
    // ==========================================

    private void loginUser() {

        clearErrors();

        String email = getInput(edtAuthEmail).trim();
        String password = getInput(edtAuthPassword);

        if (!validateEmail(email)) {
            return;
        }

        if (password.isEmpty()) {

            inputPasswordLayout.setError(
                    "Please enter your password."
            );

            edtAuthPassword.requestFocus();

            return;
        }

        setLoading(true);

        firebaseAuth.signInWithEmailAndPassword(
                email,
                password
        ).addOnCompleteListener(task -> {

            if (!isActivityAvailable()) {
                return;
            }

            setLoading(false);

            if (task.isSuccessful()
                    && firebaseAuth.getCurrentUser() != null) {

                Toast.makeText(
                        this,
                        "Login successful.",
                        Toast.LENGTH_SHORT
                ).show();

                navigateToDashboard();

            } else {

                showMessage(
                        getFriendlyError(task.getException()),
                        false
                );
            }
        });
    }

    // ==========================================
    // REGISTER WITH FIREBASE
    // ==========================================

    private void registerUser() {

        clearErrors();

        String name = getInput(edtAuthName).trim();

        String email = getInput(edtAuthEmail).trim();

        String password = getInput(edtAuthPassword);

        String confirmPassword =
                getInput(edtAuthConfirmPassword);

        if (name.isEmpty()) {

            inputNameLayout.setError(
                    "Please enter your full name."
            );

            edtAuthName.requestFocus();

            return;
        }

        if (!validateEmail(email)) {
            return;
        }

        if (password.length() < 6) {

            inputPasswordLayout.setError(
                    "Password must contain at least 6 characters."
            );

            edtAuthPassword.requestFocus();

            return;
        }

        if (!password.equals(confirmPassword)) {

            inputConfirmPasswordLayout.setError(
                    "Passwords do not match."
            );

            edtAuthConfirmPassword.requestFocus();

            return;
        }

        setLoading(true);

        firebaseAuth.createUserWithEmailAndPassword(
                email,
                password
        ).addOnCompleteListener(task -> {

            if (!task.isSuccessful()) {

                if (isActivityAvailable()) {

                    setLoading(false);

                    showMessage(
                            getFriendlyError(task.getException()),
                            false
                    );
                }

                return;
            }

            FirebaseUser user = firebaseAuth.getCurrentUser();

            if (user == null) {

                if (isActivityAvailable()) {

                    setLoading(false);

                    showMessage(
                            "Account session unavailable. Please sign in.",
                            false
                    );
                }

                return;
            }

            UserProfileChangeRequest profileUpdates =
                    new UserProfileChangeRequest.Builder()
                            .setDisplayName(name)
                            .build();

            user.updateProfile(profileUpdates)
                    .addOnCompleteListener(profileTask -> {

                        if (!isActivityAvailable()) {
                            return;
                        }

                        setLoading(false);

                        String message = profileTask.isSuccessful()
                                ? "Account created successfully."
                                : "Account created. Your name could not be saved.";

                        Toast.makeText(
                                this,
                                message,
                                Toast.LENGTH_LONG
                        ).show();

                        navigateToDashboard();
                    });
        });
    }

    // ==========================================
    // FORGOT PASSWORD
    // ==========================================

    private void resetPassword() {

        clearErrors();

        String email = getInput(edtAuthEmail).trim();

        if (!validateEmail(email)) {
            return;
        }

        setLoading(true);

        firebaseAuth.sendPasswordResetEmail(email)
                .addOnCompleteListener(task -> {

                    if (!isActivityAvailable()) {
                        return;
                    }

                    setLoading(false);

                    if (task.isSuccessful()
                            || task.getException() instanceof
                            com.google.firebase.auth.FirebaseAuthInvalidUserException) {

                        showMessage(
                                "If an account exists for this email, "
                                        + "a password reset link will be sent. "
                                        + "Please check your inbox and spam folder.",
                                true
                        );

                    } else {

                        showMessage(
                                getFriendlyError(task.getException()),
                                false
                        );
                    }
                });
    }

    // ==========================================
    // INPUT VALIDATION
    // ==========================================

    private boolean validateEmail(String email) {

        if (email.isEmpty()) {

            inputEmailLayout.setError(
                    "Please enter your email address."
            );

            edtAuthEmail.requestFocus();

            return false;
        }

        if (!Patterns.EMAIL_ADDRESS.matcher(email).matches()) {

            inputEmailLayout.setError(
                    "Please enter a valid email address."
            );

            edtAuthEmail.requestFocus();

            return false;
        }

        return true;
    }

    private String getInput(TextInputEditText editText) {

        return editText.getText() == null
                ? ""
                : editText.getText().toString();
    }

    private void clearErrors() {

        inputNameLayout.setError(null);

        inputEmailLayout.setError(null);

        inputPasswordLayout.setError(null);

        inputConfirmPasswordLayout.setError(null);

        txtAuthMessage.setText("");

        txtAuthMessage.setVisibility(View.GONE);
    }

    // ==========================================
    // LOADING STATE
    // ==========================================

    private void setLoading(boolean loading) {

        isLoading = loading;

        authProgressBar.setVisibility(
                loading ? View.VISIBLE : View.GONE
        );

        btnAuthSubmit.setEnabled(!loading);

        btnAuthSwitchMode.setEnabled(!loading);

        btnForgotPassword.setEnabled(!loading);

        edtAuthName.setEnabled(!loading);

        edtAuthEmail.setEnabled(!loading);

        edtAuthPassword.setEnabled(!loading);

        edtAuthConfirmPassword.setEnabled(!loading);

        btnAuthSubmit.setText(
                loading
                        ? "Please wait..."
                        : registerMode
                        ? "Create Account"
                        : "Log In"
        );
    }

    // ==========================================
    // USER FEEDBACK
    // ==========================================

    private void showMessage(
            String message,
            boolean success
    ) {

        txtAuthMessage.setText(message);

        txtAuthMessage.setTextColor(
                ContextCompat.getColor(
                        this,
                        success
                                ? R.color.dashboard_success
                                : R.color.dashboard_error
                )
        );

        txtAuthMessage.setVisibility(View.VISIBLE);
    }

    private String getFriendlyError(Exception exception) {

        if (exception instanceof
                com.google.firebase.FirebaseNetworkException) {

            return "Network error. Please check your internet connection.";
        }

        if (exception instanceof
                com.google.firebase.FirebaseTooManyRequestsException) {

            return "Too many attempts. Please try again later.";
        }

        if (exception instanceof
                com.google.firebase.auth.FirebaseAuthWeakPasswordException) {

            return "Your password is too weak. Please choose a stronger password.";
        }

        if (exception instanceof
                com.google.firebase.auth.FirebaseAuthUserCollisionException) {

            return "Unable to create account. Try signing in or resetting your password.";
        }

        if (exception instanceof
                com.google.firebase.auth.FirebaseAuthInvalidCredentialsException
                || exception instanceof
                com.google.firebase.auth.FirebaseAuthInvalidUserException) {

            return "Unable to authenticate. Please check your email and password.";
        }

        return "Authentication failed. Please try again.";
    }

    // ==========================================
    // DASHBOARD NAVIGATION
    // ==========================================

    private void navigateToDashboard() {

        if (hasNavigated || !isActivityAvailable()) {
            return;
        }

        hasNavigated = true;

        Intent intent = new Intent(
                AuthActivity.this,
                MainActivity.class
        );

        intent.setFlags(
                Intent.FLAG_ACTIVITY_NEW_TASK
                        | Intent.FLAG_ACTIVITY_CLEAR_TASK
        );

        startActivity(intent);

        finish();
    }

    private boolean isActivityAvailable() {

        return !isFinishing() && !isDestroyed();
    }

    // ==========================================
    // SAVE UI STATE
    // ==========================================

    @Override
    protected void onSaveInstanceState(Bundle outState) {

        outState.putBoolean(
                STATE_REGISTER_MODE,
                registerMode
        );

        super.onSaveInstanceState(outState);
    }
}
