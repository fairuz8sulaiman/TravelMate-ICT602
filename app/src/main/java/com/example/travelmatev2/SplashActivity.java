package com.example.travelmatev2;

import android.animation.ObjectAnimator;
import android.content.Intent;
import android.graphics.Color;
import android.os.Build;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.view.View;
import android.view.animation.AccelerateDecelerateInterpolator;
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

/**
 * TravelMate - Premium Splash Screen
 * ICT602 Group Project
 * JAVON GROUP
 * <p>
 * STEP 2H.4.1D.3B
 * AndroidX Edge-to-Edge and Activity Transition Refinement
 * <p>
 * Responsibilities:
 * 1. Display official TravelMate branding.
 * 2. Animate the premium splash screen.
 * 3. Display animated gold loading progress.
 * 4. Configure modern edge-to-edge display.
 * 5. Handle safe system window insets.
 * 6. Navigate safely to MainActivity.
 * 7. Maintain backward-compatible fade transitions.
 * 8. Clean up animations and callbacks.
 * <p>
 * Minimum SDK: API 24
 * Target SDK: API 35
 * Compile SDK: API 36
 */
public class SplashActivity extends AppCompatActivity {

    // ==========================================
    // SPLASH SCREEN CONFIGURATION
    // ==========================================

    private static final long SPLASH_DURATION = 2500L;

    private static final long LOGO_DURATION = 1000L;


    // ==========================================
    // VIEW REFERENCES
    // ==========================================

    private View splashRoot;

    private ImageView imgSplashLogo;

    private View goldDivider;

    private TextView txtSplashTagline;

    private TextView txtSplashLoading;

    private TextView txtSplashProject;

    private TextView txtSplashVersion;

    private ProgressBar splashProgressBar;


    // ==========================================
    // ANIMATION AND NAVIGATION STATE
    // ==========================================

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

    /**
     * Configures modern edge-to-edge display.
     * <p>
     * Uses light system bar icons to complement
     * the dark Premium Navy and Gold theme.
     * <p>
     * AndroidX manages platform compatibility.
     */
    private void configureSystemBars() {

        EdgeToEdge.enable(
                this,
                SystemBarStyle.dark(Color.TRANSPARENT),
                SystemBarStyle.dark(Color.TRANSPARENT)
        );
    }


    // ==========================================
    // SAFE SCREEN INSETS
    // ==========================================

    /**
     * Protects splash screen content from
     * system bars and display cutouts.
     * <p>
     * Preserves the original XML layout padding.
     */
    private void applyWindowInsets() {

        final int initialLeft =
                splashRoot.getPaddingLeft();

        final int initialTop =
                splashRoot.getPaddingTop();

        final int initialRight =
                splashRoot.getPaddingRight();

        final int initialBottom =
                splashRoot.getPaddingBottom();


        ViewCompat.setOnApplyWindowInsetsListener(
                splashRoot,
                (view, windowInsets) -> {

                    Insets safeInsets =
                            windowInsets.getInsets(

                                    WindowInsetsCompat
                                            .Type.systemBars()

                                            | WindowInsetsCompat
                                            .Type.displayCutout()
                            );

                    view.setPadding(

                            initialLeft
                                    + safeInsets.left,

                            initialTop
                                    + safeInsets.top,

                            initialRight
                                    + safeInsets.right,

                            initialBottom
                                    + safeInsets.bottom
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

        // Official logo.

        imgSplashLogo.setAlpha(0f);

        imgSplashLogo.setScaleX(0.90f);

        imgSplashLogo.setScaleY(0.90f);


        // Decorative gold divider.

        goldDivider.setAlpha(0f);


        // Application tagline.

        txtSplashTagline.setAlpha(0f);

        txtSplashTagline.setTranslationY(12f);


        // Loading message.

        txtSplashLoading.setAlpha(0f);


        // Project branding and application version.

        txtSplashProject.setAlpha(0f);

        txtSplashVersion.setAlpha(0f);


        // Initial loading progress.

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


        // Decorative gold divider.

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


        // JAVON GROUP branding.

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

        progressAnimator.setDuration(
                SPLASH_DURATION
        );

        progressAnimator.setInterpolator(
                new LinearInterpolator()
        );

        progressAnimator.start();
    }


    // ==========================================
    // NAVIGATE TO MAIN ACTIVITY
    // ==========================================

    /**
     * Navigates to the Main Dashboard after
     * the splash animation has completed.
     * <p>
     * Prevents duplicate navigation and
     * transactions after activity destruction.
     */
    private void navigateToMainActivity() {

        if (hasNavigated
                || isFinishing()
                || isDestroyed()) {

            return;
        }

        hasNavigated = true;


        // Complete the loading progress.

        if (progressAnimator != null) {

            progressAnimator.cancel();
        }

        splashProgressBar.setProgress(100);


        // Prepare MainActivity navigation.

        Intent intent = new Intent(

                SplashActivity.this,

                MainActivity.class
        );


        /*
         * Android 14 and above:
         * Configure the closing activity transition
         * before finishing SplashActivity.
         */

        if (Build.VERSION.SDK_INT
                >= Build.VERSION_CODES.UPSIDE_DOWN_CAKE) {

            overrideActivityTransition(

                    OVERRIDE_TRANSITION_CLOSE,

                    android.R.anim.fade_in,

                    android.R.anim.fade_out
            );
        }


        // Open the Main Dashboard.

        startActivity(intent);


        // Remove SplashActivity from the back stack.

        finish();


        /*
         * Android 7 through Android 13:
         * Retain the compatible legacy fade transition.
         */

        if (Build.VERSION.SDK_INT
                < Build.VERSION_CODES.UPSIDE_DOWN_CAKE) {

            applyLegacyFadeTransition();
        }
    }


    // ==========================================
    // LEGACY ACTIVITY TRANSITION COMPATIBILITY
    // ==========================================

    /**
     * Maintains fade transitions on API 24-33.
     * <p>
     * This deprecated method is intentionally
     * retained only for older Android versions.
     * <p>
     * Suppression is limited to this method.
     */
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

        // Remove pending navigation callbacks.

        splashHandler.removeCallbacksAndMessages(null);


        // Cancel loading progress animation.

        if (progressAnimator != null) {

            progressAnimator.cancel();

            progressAnimator = null;
        }


        // Cancel logo animation.

        if (imgSplashLogo != null) {

            imgSplashLogo.animate().cancel();
        }


        // Cancel gold divider animation.

        if (goldDivider != null) {

            goldDivider.animate().cancel();
        }


        // Cancel tagline animation.

        if (txtSplashTagline != null) {

            txtSplashTagline.animate().cancel();
        }


        // Cancel loading text animation.

        if (txtSplashLoading != null) {

            txtSplashLoading.animate().cancel();
        }


        // Cancel project branding animation.

        if (txtSplashProject != null) {

            txtSplashProject.animate().cancel();
        }


        // Cancel application version animation.

        if (txtSplashVersion != null) {

            txtSplashVersion.animate().cancel();
        }

        super.onDestroy();
    }
}
