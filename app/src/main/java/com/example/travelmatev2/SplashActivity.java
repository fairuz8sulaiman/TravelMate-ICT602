package com.example.travelmatev2;

import android.animation.ObjectAnimator;
import android.content.Intent;
import android.graphics.Color;
import android.os.Build;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.view.View;
import android.view.animation.LinearInterpolator;
import android.widget.ImageView;
import android.widget.ProgressBar;
import android.widget.TextView;

import androidx.activity.EdgeToEdge;
import androidx.activity.SystemBarStyle;
import androidx.appcompat.app.AppCompatActivity;
import androidx.core.graphics.Insets;
import androidx.core.view.ViewCompat;
import androidx.core.view.WindowInsetsCompat;

import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.auth.FirebaseUser;

/**
 * TravelMate Premium Splash Screen
 * ICT602 Group Project
 * JAVON GROUP
 *
 * FT-02C.5 - Firebase Session Management
 */
public class SplashActivity extends AppCompatActivity {

    private static final long SPLASH_DURATION = 2500L;

    private final Handler splashHandler =
            new Handler(Looper.getMainLooper());

    private FirebaseAuth firebaseAuth;

    private ImageView imgSplashLogo;

    private View goldDivider;

    private TextView txtSplashTagline;
    private TextView txtSplashLoading;
    private TextView txtSplashProject;
    private TextView txtSplashVersion;

    private ProgressBar splashProgressBar;

    private ObjectAnimator progressAnimator;

    private boolean hasNavigated = false;

    // ==========================================
    // ACTIVITY INITIALIZATION
    // ==========================================

    @Override
    protected void onCreate(Bundle savedInstanceState) {

        super.onCreate(savedInstanceState);

        configureSystemBars();

        setContentView(R.layout.activity_splash);

        initialiseViews();

        applyWindowInsets();

        firebaseAuth = FirebaseAuth.getInstance();

        startSplashAnimations();

        startProgressAnimation();

        splashHandler.postDelayed(
                this::navigateToNextActivity,
                SPLASH_DURATION
        );
    }

    // ==========================================
    // INITIALIZE VIEWS
    // ==========================================

    private void initialiseViews() {

        imgSplashLogo =
                findViewById(R.id.imgSplashLogo);

        goldDivider =
                findViewById(R.id.goldDivider);

        txtSplashTagline =
                findViewById(R.id.txtSplashTagline);

        txtSplashLoading =
                findViewById(R.id.txtSplashLoading);

        txtSplashProject =
                findViewById(R.id.txtSplashProject);

        txtSplashVersion =
                findViewById(R.id.txtSplashVersion);

        splashProgressBar =
                findViewById(R.id.splashProgressBar);
    }

    // ==========================================
    // SYSTEM BAR CONFIGURATION
    // ==========================================

    private void configureSystemBars() {

        EdgeToEdge.enable(
                this,
                SystemBarStyle.dark(Color.TRANSPARENT),
                SystemBarStyle.dark(Color.TRANSPARENT)
        );
    }

    private void applyWindowInsets() {

        View root = findViewById(R.id.splashRoot);

        final int initialLeft = root.getPaddingLeft();
        final int initialTop = root.getPaddingTop();
        final int initialRight = root.getPaddingRight();
        final int initialBottom = root.getPaddingBottom();

        ViewCompat.setOnApplyWindowInsetsListener(
                root,
                (view, windowInsets) -> {

                    Insets insets = windowInsets.getInsets(
                            WindowInsetsCompat.Type.systemBars()
                                    | WindowInsetsCompat.Type.displayCutout()
                    );

                    view.setPadding(
                            initialLeft + insets.left,
                            initialTop + insets.top,
                            initialRight + insets.right,
                            initialBottom + insets.bottom
                    );

                    return new WindowInsetsCompat.Builder(
                            windowInsets
                    ).setInsets(
                            WindowInsetsCompat.Type.systemBars()
                                    | WindowInsetsCompat.Type.displayCutout(),
                            Insets.NONE
                    ).build();
                }
        );

        ViewCompat.requestApplyInsets(root);
    }

    // ==========================================
    // PREMIUM SPLASH ANIMATIONS
    // ==========================================

    private void startSplashAnimations() {

        imgSplashLogo.setAlpha(0f);
        imgSplashLogo.setScaleX(0.9f);
        imgSplashLogo.setScaleY(0.9f);

        imgSplashLogo.animate()
                .alpha(1f)
                .scaleX(1f)
                .scaleY(1f)
                .setDuration(1000L)
                .start();

        goldDivider.setAlpha(0f);

        goldDivider.animate()
                .alpha(0.7f)
                .setStartDelay(300L)
                .setDuration(600L)
                .start();

        txtSplashTagline.setAlpha(0f);
        txtSplashTagline.setTranslationY(12f);

        txtSplashTagline.animate()
                .alpha(1f)
                .translationY(0f)
                .setStartDelay(400L)
                .setDuration(700L)
                .start();

        txtSplashLoading.setAlpha(0f);

        txtSplashLoading.animate()
                .alpha(1f)
                .setStartDelay(500L)
                .setDuration(600L)
                .start();

        txtSplashProject.setAlpha(0f);

        txtSplashProject.animate()
                .alpha(1f)
                .setStartDelay(600L)
                .setDuration(700L)
                .start();

        txtSplashVersion.setAlpha(0f);

        txtSplashVersion.animate()
                .alpha(1f)
                .setStartDelay(600L)
                .setDuration(700L)
                .start();
    }

    // ==========================================
    // GOLD PROGRESS BAR
    // ==========================================

    private void startProgressAnimation() {

        splashProgressBar.setMax(100);
        splashProgressBar.setProgress(0);

        progressAnimator = ObjectAnimator.ofInt(
                splashProgressBar,
                "progress",
                0,
                100
        );

        progressAnimator.setDuration(SPLASH_DURATION);

        progressAnimator.setInterpolator(
                new LinearInterpolator()
        );

        progressAnimator.start();
    }

    // ==========================================
    // FIREBASE SESSION MANAGEMENT
    // ==========================================

    private void navigateToNextActivity() {

        if (hasNavigated
                || isFinishing()
                || isDestroyed()) {

            return;
        }

        hasNavigated = true;

        if (progressAnimator != null) {

            progressAnimator.cancel();
        }

        splashProgressBar.setProgress(100);

        FirebaseUser currentUser =
                firebaseAuth.getCurrentUser();

        Intent intent;

        if (currentUser != null) {

            // Existing Firebase session:
            // Open TravelMate Main Dashboard.

            intent = new Intent(
                    SplashActivity.this,
                    MainActivity.class
            );

        } else {

            // No Firebase session:
            // Open Login / Register screen.

            intent = new Intent(
                    SplashActivity.this,
                    AuthActivity.class
            );
        }

        intent.setFlags(
                Intent.FLAG_ACTIVITY_NEW_TASK
                        | Intent.FLAG_ACTIVITY_CLEAR_TASK
        );

        if (Build.VERSION.SDK_INT >= 34) {

            overrideActivityTransition(
                    OVERRIDE_TRANSITION_CLOSE,
                    android.R.anim.fade_in,
                    android.R.anim.fade_out
            );
        }

        startActivity(intent);

        finish();

        if (Build.VERSION.SDK_INT < 34) {

            applyLegacyFadeTransition();
        }
    }

    // ==========================================
    // LEGACY ANDROID TRANSITION
    // ==========================================

    @SuppressWarnings("deprecation")
    private void applyLegacyFadeTransition() {

        overridePendingTransition(
                android.R.anim.fade_in,
                android.R.anim.fade_out
        );
    }

    // ==========================================
    // ACTIVITY CLEANUP
    // ==========================================

    @Override
    protected void onDestroy() {

        splashHandler.removeCallbacksAndMessages(null);

        if (progressAnimator != null) {

            progressAnimator.cancel();

            progressAnimator = null;
        }

        cancelViewAnimation(imgSplashLogo);
        cancelViewAnimation(goldDivider);
        cancelViewAnimation(txtSplashTagline);
        cancelViewAnimation(txtSplashLoading);
        cancelViewAnimation(txtSplashProject);
        cancelViewAnimation(txtSplashVersion);

        super.onDestroy();
    }

    private void cancelViewAnimation(View view) {

        if (view != null) {

            view.animate().cancel();
        }
    }
}
