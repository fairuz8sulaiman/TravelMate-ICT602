package com.example.travelmatev2;

import android.animation.ObjectAnimator;
import android.content.Intent;
import android.graphics.Color;
import android.os.Build;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.view.View;
import android.view.Window;
import android.view.animation.AccelerateDecelerateInterpolator;
import android.view.animation.LinearInterpolator;
import android.widget.ImageView;
import android.widget.ProgressBar;
import android.widget.TextView;

import androidx.appcompat.app.AppCompatActivity;
import androidx.core.graphics.Insets;
import androidx.core.view.ViewCompat;
import androidx.core.view.WindowCompat;
import androidx.core.view.WindowInsetsCompat;
import androidx.core.view.WindowInsetsControllerCompat;

public class SplashActivity extends AppCompatActivity {

    // ==========================================
    // SPLASH SCREEN CONFIGURATION
    // ==========================================

    private static final long SPLASH_DURATION = 2500L;
    private static final long LOGO_DURATION = 1000L;

    private View splashRoot;

    private ImageView imgSplashLogo;
    private View goldDivider;

    private TextView txtSplashTagline;
    private TextView txtSplashLoading;
    private TextView txtSplashProject;
    private TextView txtSplashVersion;

    private ProgressBar splashProgressBar;

    private ObjectAnimator progressAnimator;

    private final Handler splashHandler =
            new Handler(Looper.getMainLooper());

    private boolean hasNavigated = false;

    private final Runnable navigationRunnable =
            this::navigateToMainActivity;

    // ==========================================
    // ACTIVITY INITIALIZATION
    // ==========================================

    @Override
    protected void onCreate(Bundle savedInstanceState) {

        super.onCreate(savedInstanceState);

        configureSystemBars();

        setContentView(R.layout.activity_splash);

        initializeViews();

        applyWindowInsets();

        prepareAnimation();

        startSplashAnimation();

        startLoadingAnimation();

        splashHandler.postDelayed(
                navigationRunnable,
                SPLASH_DURATION
        );
    }

    // ==========================================
    // PREMIUM STATUS AND NAVIGATION BARS
    // ==========================================

    private void configureSystemBars() {

        Window window = getWindow();

        // Enable edge-to-edge display.

        WindowCompat.setDecorFitsSystemWindows(
                window,
                false
        );

        // Transparent system bar backgrounds.

        window.setStatusBarColor(Color.TRANSPARENT);

        window.setNavigationBarColor(Color.TRANSPARENT);

        // Remove automatic contrast scrims
        // for the dark navy splash background.

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {

            window.setStatusBarContrastEnforced(false);

            window.setNavigationBarContrastEnforced(false);
        }

        // Use light icons on the dark background.

        WindowInsetsControllerCompat controller =
                WindowCompat.getInsetsController(
                        window,
                        window.getDecorView()
                );

        controller.setAppearanceLightStatusBars(false);

        controller.setAppearanceLightNavigationBars(false);
    }

    // ==========================================
    // SAFE SCREEN INSETS
    // ==========================================

    private void applyWindowInsets() {

        final int initialLeft = splashRoot.getPaddingLeft();
        final int initialTop = splashRoot.getPaddingTop();
        final int initialRight = splashRoot.getPaddingRight();
        final int initialBottom = splashRoot.getPaddingBottom();

        ViewCompat.setOnApplyWindowInsetsListener(
                splashRoot,
                (view, windowInsets) -> {

                    Insets safeInsets = windowInsets.getInsets(
                            WindowInsetsCompat.Type.systemBars()
                                    | WindowInsetsCompat.Type.displayCutout()
                    );

                    view.setPadding(
                            initialLeft + safeInsets.left,
                            initialTop + safeInsets.top,
                            initialRight + safeInsets.right,
                            initialBottom + safeInsets.bottom
                    );

                    return windowInsets;
                }
        );

        ViewCompat.requestApplyInsets(splashRoot);
    }

    // ==========================================
    // INITIALIZE XML COMPONENTS
    // ==========================================

    private void initializeViews() {

        splashRoot =
                findViewById(R.id.splashRoot);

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
    // PREPARE INITIAL ANIMATION STATE
    // ==========================================

    private void prepareAnimation() {

        imgSplashLogo.setAlpha(0f);
        imgSplashLogo.setScaleX(0.90f);
        imgSplashLogo.setScaleY(0.90f);

        goldDivider.setAlpha(0f);

        txtSplashTagline.setAlpha(0f);
        txtSplashTagline.setTranslationY(12f);

        txtSplashLoading.setAlpha(0f);

        txtSplashProject.setAlpha(0f);
        txtSplashVersion.setAlpha(0f);

        splashProgressBar.setProgress(0);
    }

    // ==========================================
    // PREMIUM SPLASH ANIMATION
    // ==========================================

    private void startSplashAnimation() {

        // Official logo fade and zoom.

        imgSplashLogo.animate()
                .alpha(1f)
                .scaleX(1f)
                .scaleY(1f)
                .setDuration(LOGO_DURATION)
                .setInterpolator(
                        new AccelerateDecelerateInterpolator()
                )
                .start();

        // Gold divider.

        goldDivider.animate()
                .alpha(0.7f)
                .setStartDelay(300L)
                .setDuration(600L)
                .start();

        // TravelMate tagline.

        txtSplashTagline.animate()
                .alpha(1f)
                .translationY(0f)
                .setStartDelay(400L)
                .setDuration(700L)
                .setInterpolator(
                        new AccelerateDecelerateInterpolator()
                )
                .start();

        // Loading message.

        txtSplashLoading.animate()
                .alpha(1f)
                .setStartDelay(500L)
                .setDuration(600L)
                .start();

        // JAVON GROUP.

        txtSplashProject.animate()
                .alpha(1f)
                .setStartDelay(600L)
                .setDuration(700L)
                .start();

        // Application version.

        txtSplashVersion.animate()
                .alpha(1f)
                .setStartDelay(600L)
                .setDuration(700L)
                .start();
    }

    // ==========================================
    // ANIMATED GOLD LOADING BAR
    // ==========================================

    private void startLoadingAnimation() {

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
    // NAVIGATE TO MAIN ACTIVITY
    // ==========================================

    private void navigateToMainActivity() {

        if (hasNavigated || isFinishing() || isDestroyed()) {
            return;
        }

        hasNavigated = true;

        if (progressAnimator != null) {
            progressAnimator.cancel();
        }

        splashProgressBar.setProgress(100);

        Intent intent = new Intent(
                SplashActivity.this,
                MainActivity.class
        );

        startActivity(intent);

        finish();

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
        }

        if (imgSplashLogo != null) {
            imgSplashLogo.animate().cancel();
        }

        if (goldDivider != null) {
            goldDivider.animate().cancel();
        }

        if (txtSplashTagline != null) {
            txtSplashTagline.animate().cancel();
        }

        if (txtSplashLoading != null) {
            txtSplashLoading.animate().cancel();
        }

        if (txtSplashProject != null) {
            txtSplashProject.animate().cancel();
        }

        if (txtSplashVersion != null) {
            txtSplashVersion.animate().cancel();
        }

        super.onDestroy();
    }
}
