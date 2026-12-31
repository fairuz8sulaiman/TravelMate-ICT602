package com.example.travelmatev2;

import android.Manifest;
import android.annotation.SuppressLint;
import android.content.Intent;
import android.content.pm.PackageManager;
import android.graphics.Color;
import android.hardware.GeomagneticField;
import android.hardware.Sensor;
import android.hardware.SensorEvent;
import android.hardware.SensorEventListener;
import android.hardware.SensorManager;
import android.location.Location;
import android.location.LocationListener;
import android.location.LocationManager;
import android.net.Uri;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.os.SystemClock;
import android.provider.Settings;
import android.view.View;
import android.widget.ImageButton;
import android.widget.ProgressBar;
import android.widget.TextView;

import androidx.activity.EdgeToEdge;
import androidx.activity.SystemBarStyle;
import androidx.activity.result.ActivityResultLauncher;
import androidx.activity.result.contract.ActivityResultContracts;
import androidx.annotation.NonNull;
import androidx.appcompat.app.AppCompatActivity;
import androidx.core.content.ContextCompat;
import androidx.core.graphics.Insets;
import androidx.core.view.ViewCompat;
import androidx.core.view.WindowInsetsCompat;

import com.google.android.material.button.MaterialButton;
import com.google.android.material.dialog.MaterialAlertDialogBuilder;

import java.util.Locale;

/**
 * TravelMate - Qiblah Finder Activity
 * ICT602 Group Project
 * JAVON GROUP
 *
 * FT-04D - GPS and Sensor Implementation
 *
 * Hardware:
 * - GPS / Network Location
 * - Accelerometer
 * - Magnetometer
 *
 * Processing:
 * - Great-circle Qiblah bearing
 * - Magnetic declination correction
 * - Device orientation
 * - Real-time alignment feedback
 */
public class QiblahFinderActivity extends AppCompatActivity
        implements SensorEventListener, LocationListener {

    // ==========================================
    // KAABA COORDINATES
    // ==========================================

    private static final double KAABA_LATITUDE = 21.4225;

    private static final double KAABA_LONGITUDE = 39.8262;

    // ==========================================
    // CONFIGURATION
    // ==========================================

    private static final long LOCATION_TIMEOUT = 20000L;

    private static final long MAX_CACHED_LOCATION_AGE =
            5 * 60 * 1000L;

    private static final long LOCATION_UPDATE_INTERVAL =
            3000L;

    private static final long SENSOR_TIMEOUT = 3000L;

    private static final float LOCATION_UPDATE_DISTANCE =
            5f;

    private static final float SENSOR_FILTER_ALPHA = 0.20f;

    private static final float MAX_TILT_DEGREES = 25f;

    private static final long UI_UPDATE_INTERVAL = 150L;

    // ==========================================
    // UI COMPONENTS
    // ==========================================

    private TextView txtQiblahLocation;
    private TextView txtQiblahCoordinates;
    private TextView txtQiblahBearing;
    private TextView txtQiblahDirection;
    private TextView txtQiblahHeading;
    private TextView txtQiblahAlignment;
    private TextView txtQiblahAlignmentDescription;
    private TextView txtQiblahSensorAccuracy;
    private TextView txtQiblahGpsStatus;

    private ImageButton btnQiblahBack;
    private ImageButton btnRefreshQiblahLocation;

    private MaterialButton btnEnableQiblahLocation;

    private ProgressBar qiblahLocationProgress;

    private QiblahCompassView qiblahCompassView;

    // ==========================================
    // ANDROID HARDWARE SERVICES
    // ==========================================

    private LocationManager locationManager;

    private SensorManager sensorManager;

    private Sensor accelerometer;

    private Sensor magnetometer;

    // ==========================================
    // SENSOR DATA
    // ==========================================

    private final float[] gravity = new float[3];

    private final float[] magneticField = new float[3];

    private final float[] rotationMatrix = new float[9];

    private final float[] orientation = new float[3];

    private boolean hasGravity = false;

    private boolean hasMagneticField = false;

    private boolean sensorsAvailable = false;

    private boolean sensorsRegistered = false;

    private boolean sensorReliable = false;

    private boolean phoneFlat = false;

    private int magneticAccuracy = -1;

    private long lastGravityTime = 0L;

    private long lastMagneticTime = 0L;

    private long lastUiUpdate = 0L;

    // ==========================================
    // LOCATION AND QIBLAH STATE
    // ==========================================

    private Location currentLocation;

    private float qiblahBearing = Float.NaN;

    private float magneticDeclination = 0f;

    private boolean locationUpdatesActive = false;

    private boolean permissionRequested = false;

    private boolean permissionRequestInProgress = false;

    private boolean activityResumed = false;

    private boolean locationLoading = false;

    // ==========================================
    // MAIN THREAD HANDLER
    // ==========================================

    private final Handler handler =
            new Handler(Looper.getMainLooper());

    // ==========================================
    // LOCATION TIMEOUT
    // ==========================================

    private final Runnable locationTimeoutRunnable = () -> {

        if (!activityResumed || !locationLoading) {
            return;
        }

        locationLoading = false;

        qiblahLocationProgress.setVisibility(View.GONE);

        if (currentLocation == null) {

            txtQiblahLocation.setText(
                    "Unable to obtain location"
            );

            txtQiblahGpsStatus.setText("No fix");

            setStatusColor(
                    txtQiblahGpsStatus,
                    R.color.dashboard_warning
            );

            btnEnableQiblahLocation.setText(
                    "Retry Location"
            );

            btnEnableQiblahLocation.setVisibility(
                    View.VISIBLE
            );

            updateAlignmentUi();

        } else {

            txtQiblahGpsStatus.setText("Cached");

            setStatusColor(
                    txtQiblahGpsStatus,
                    R.color.dashboard_warning
            );
        }
    };

    // ==========================================
    // SENSOR FRESHNESS CHECK
    // ==========================================

    private final Runnable sensorWatchdog = new Runnable() {

        @Override
        public void run() {

            if (!activityResumed) {
                return;
            }

            long now = SystemClock.elapsedRealtime();

            if (sensorsRegistered
                    && (now - lastGravityTime > SENSOR_TIMEOUT
                    || now - lastMagneticTime > SENSOR_TIMEOUT)) {

                sensorReliable = false;

                qiblahCompassView.clearDeviceHeading();

                txtQiblahHeading.setText(
                        "Phone heading: --°"
                );

                txtQiblahSensorAccuracy.setText(
                        "Waiting..."
                );

                setStatusColor(
                        txtQiblahSensorAccuracy,
                        R.color.dashboard_warning
                );

                updateAlignmentUi();
            }

            handler.postDelayed(this, 1000L);
        }
    };

    // ==========================================
    // RUNTIME LOCATION PERMISSION
    // ==========================================

    private final ActivityResultLauncher<String[]>
            locationPermissionLauncher =
            registerForActivityResult(
                    new ActivityResultContracts
                            .RequestMultiplePermissions(),
                    result -> {

                        permissionRequestInProgress = false;

                        if (hasLocationPermission()) {

                            if (activityResumed) {
                                startLocationUpdates(true);
                            }

                        } else {

                            showLocationPermissionRequired();
                        }
                    }
            );

    // ==========================================
    // ACTIVITY CREATION
    // ==========================================

    @Override
    protected void onCreate(Bundle savedInstanceState) {

        super.onCreate(savedInstanceState);

        EdgeToEdge.enable(
                this,
                SystemBarStyle.dark(Color.TRANSPARENT),
                SystemBarStyle.dark(Color.TRANSPARENT)
        );

        setContentView(
                R.layout.activity_qiblah_finder
        );

        initialiseViews();

        configureWindowInsets();

        initialiseHardware();

        configureClickListeners();

        configureAccessibility();

        if (savedInstanceState != null) {

            permissionRequested =
                    savedInstanceState.getBoolean(
                            "permission_requested",
                            false
                    );
        }

        updateAlignmentUi();
    }

    // ==========================================
    // INITIALISE VIEW REFERENCES
    // ==========================================

    private void initialiseViews() {

        txtQiblahLocation =
                findViewById(R.id.txtQiblahLocation);

        txtQiblahCoordinates =
                findViewById(R.id.txtQiblahCoordinates);

        txtQiblahBearing =
                findViewById(R.id.txtQiblahBearing);

        txtQiblahDirection =
                findViewById(R.id.txtQiblahDirection);

        txtQiblahHeading =
                findViewById(R.id.txtQiblahHeading);

        txtQiblahAlignment =
                findViewById(R.id.txtQiblahAlignment);

        txtQiblahAlignmentDescription =
                findViewById(
                        R.id.txtQiblahAlignmentDescription
                );

        txtQiblahSensorAccuracy =
                findViewById(
                        R.id.txtQiblahSensorAccuracy
                );

        txtQiblahGpsStatus =
                findViewById(R.id.txtQiblahGpsStatus);

        btnQiblahBack =
                findViewById(R.id.btnQiblahBack);

        btnRefreshQiblahLocation =
                findViewById(
                        R.id.btnRefreshQiblahLocation
                );

        btnEnableQiblahLocation =
                findViewById(
                        R.id.btnEnableQiblahLocation
                );

        qiblahLocationProgress =
                findViewById(
                        R.id.qiblahLocationProgress
                );

        qiblahCompassView =
                findViewById(R.id.qiblahCompassView);
    }

    // ==========================================
    // SYSTEM BAR INSETS
    // ==========================================

    private void configureWindowInsets() {

        View root = findViewById(R.id.qiblahRoot);

        ViewCompat.setOnApplyWindowInsetsListener(
                root,
                (view, windowInsets) -> {

                    Insets insets =
                            windowInsets.getInsets(
                                    WindowInsetsCompat.Type
                                            .systemBars()
                                            | WindowInsetsCompat.Type
                                            .displayCutout()
                            );

                    view.setPadding(
                            insets.left,
                            insets.top,
                            insets.right,
                            insets.bottom
                    );

                    return WindowInsetsCompat.CONSUMED;
                }
        );

        ViewCompat.requestApplyInsets(root);
    }

    // ==========================================
    // INITIALISE HARDWARE
    // ==========================================

    private void initialiseHardware() {

        locationManager =
                (LocationManager) getSystemService(
                        LOCATION_SERVICE
                );

        sensorManager =
                (SensorManager) getSystemService(
                        SENSOR_SERVICE
                );

        if (sensorManager != null) {

            accelerometer =
                    sensorManager.getDefaultSensor(
                            Sensor.TYPE_ACCELEROMETER
                    );

            magnetometer =
                    sensorManager.getDefaultSensor(
                            Sensor.TYPE_MAGNETIC_FIELD
                    );
        }

        sensorsAvailable =
                accelerometer != null
                        && magnetometer != null;

        if (!sensorsAvailable) {

            showSensorUnavailable();
        }
    }

    // ==========================================
    // CLICK LISTENERS
    // ==========================================

    private void configureClickListeners() {

        btnQiblahBack.setOnClickListener(
                view -> finish()
        );

        btnRefreshQiblahLocation.setOnClickListener(
                view -> handleLocationAction()
        );

        btnEnableQiblahLocation.setOnClickListener(
                view -> handleLocationAction()
        );
    }

    // ==========================================
    // ACCESSIBILITY
    // ==========================================

    private void configureAccessibility() {

        ViewCompat.setAccessibilityHeading(
                findViewById(R.id.txtQiblahTitle),
                true
        );
    }

    // ==========================================
    // ACTIVITY RESUME
    // ==========================================

    @Override
    protected void onResume() {

        super.onResume();

        activityResumed = true;

        registerCompassSensors();

        handler.removeCallbacks(sensorWatchdog);

        handler.postDelayed(sensorWatchdog, 1000L);

        if (hasLocationPermission()) {

            startLocationUpdates(false);

        } else {

            showLocationPermissionRequired();

            if (!permissionRequested
                    && !permissionRequestInProgress) {

                requestLocationPermission();
            }
        }
    }

    // ==========================================
    // ACTIVITY PAUSE
    // ==========================================

    @Override
    protected void onPause() {

        activityResumed = false;

        unregisterCompassSensors();

        stopLocationUpdates();

        handler.removeCallbacks(sensorWatchdog);

        super.onPause();
    }

    // ==========================================
    // SAVE ACTIVITY STATE
    // ==========================================

    @Override
    protected void onSaveInstanceState(
            @NonNull Bundle outState) {

        outState.putBoolean(
                "permission_requested",
                permissionRequested
        );

        super.onSaveInstanceState(outState);
    }

    // ==========================================
    // ACTIVITY CLEANUP
    // ==========================================

    @Override
    protected void onDestroy() {

        unregisterCompassSensors();

        stopLocationUpdates();

        handler.removeCallbacksAndMessages(null);

        super.onDestroy();
    }

    // ==========================================
    // LOCATION PERMISSION CHECK
    // ==========================================

    private boolean hasLocationPermission() {

        return hasFineLocationPermission()
                || ContextCompat.checkSelfPermission(
                this,
                Manifest.permission.ACCESS_COARSE_LOCATION
        ) == PackageManager.PERMISSION_GRANTED;
    }

    private boolean hasFineLocationPermission() {

        return ContextCompat.checkSelfPermission(
                this,
                Manifest.permission.ACCESS_FINE_LOCATION
        ) == PackageManager.PERMISSION_GRANTED;
    }

    // ==========================================
    // REQUEST LOCATION PERMISSION
    // ==========================================

    private void requestLocationPermission() {

        if (permissionRequestInProgress) {
            return;
        }

        permissionRequested = true;

        permissionRequestInProgress = true;

        locationPermissionLauncher.launch(
                new String[]{
                        Manifest.permission.ACCESS_FINE_LOCATION,
                        Manifest.permission.ACCESS_COARSE_LOCATION
                }
        );
    }

    // ==========================================
    // LOCATION ACTION
    // ==========================================

    private void handleLocationAction() {

        if (!hasLocationPermission()) {

            boolean showRationale =
                    shouldShowRequestPermissionRationale(
                            Manifest.permission.ACCESS_FINE_LOCATION
                    )
                            || shouldShowRequestPermissionRationale(
                            Manifest.permission.ACCESS_COARSE_LOCATION
                    );

            if (permissionRequested && !showRationale) {

                showPermissionSettingsDialog();

            } else {

                requestLocationPermission();
            }

            return;
        }

        if (!isLocationProviderAvailable()) {

            openLocationSettings();

            return;
        }

        startLocationUpdates(true);
    }

    // ==========================================
    // PERMISSION REQUIRED STATE
    // ==========================================

    private void showLocationPermissionRequired() {

        stopLocationUpdates();

        clearLocationData();

        txtQiblahLocation.setText(
                "Location permission required"
        );

        txtQiblahGpsStatus.setText(
                "Permission needed"
        );

        setStatusColor(
                txtQiblahGpsStatus,
                R.color.dashboard_warning
        );

        btnEnableQiblahLocation.setText(
                "Allow Location Access"
        );

        btnEnableQiblahLocation.setVisibility(
                View.VISIBLE
        );

        updateAlignmentUi();
    }

    // ==========================================
    // APP PERMISSION SETTINGS
    // ==========================================

    private void showPermissionSettingsDialog() {

        new MaterialAlertDialogBuilder(this)
                .setTitle("Location Permission")
                .setMessage(
                        "TravelMate needs your location "
                                + "to calculate the direction "
                                + "towards the Holy Kaaba. "
                                + "Enable location permission "
                                + "in the application settings."
                )
                .setPositiveButton(
                        "Open Settings",
                        (dialog, which) -> {

                            Intent intent = new Intent(
                                    Settings.ACTION_APPLICATION_DETAILS_SETTINGS
                            );

                            intent.setData(
                                    Uri.parse(
                                            "package:" + getPackageName()
                                    )
                            );

                            startActivity(intent);
                        }
                )
                .setNegativeButton("Cancel", null)
                .show();
    }

    // ==========================================
    // DEVICE LOCATION SETTINGS
    // ==========================================

    private void openLocationSettings() {

        startActivity(
                new Intent(
                        Settings.ACTION_LOCATION_SOURCE_SETTINGS
                )
        );
    }

    // ==========================================
    // LOCATION PROVIDER CHECK
    // ==========================================

    private boolean isProviderEnabled(String provider) {

        if (locationManager == null) {
            return false;
        }

        try {

            return locationManager.isProviderEnabled(
                    provider
            );

        } catch (Exception exception) {

            return false;
        }
    }

    private boolean isLocationProviderAvailable() {

        boolean gpsAvailable =
                hasFineLocationPermission()
                        && isProviderEnabled(
                        LocationManager.GPS_PROVIDER
                );

        boolean networkAvailable =
                isProviderEnabled(
                        LocationManager.NETWORK_PROVIDER
                );

        return gpsAvailable || networkAvailable;
    }

    // ==========================================
    // START LOCATION UPDATES
    // ==========================================

    @SuppressLint("MissingPermission")
    private void startLocationUpdates(boolean forceRefresh) {

        if (!activityResumed) {
            return;
        }

        if (!hasLocationPermission()) {

            showLocationPermissionRequired();

            return;
        }

        if (locationManager == null
                || !isLocationProviderAvailable()) {

            showLocationDisabled();

            return;
        }

        if (locationUpdatesActive && !forceRefresh) {
            return;
        }

        stopLocationUpdates();

        clearLocationData();

        locationLoading = true;

        qiblahLocationProgress.setVisibility(
                View.VISIBLE
        );

        btnEnableQiblahLocation.setVisibility(
                View.GONE
        );

        txtQiblahLocation.setText(
                "Acquiring current location..."
        );

        txtQiblahGpsStatus.setText("Searching...");

        setStatusColor(
                txtQiblahGpsStatus,
                R.color.dashboard_warning
        );

        // Use a recent cached location while
        // waiting for a fresh provider update.

        Location cachedLocation =
                getBestLastKnownLocation();

        if (cachedLocation != null) {

            applyLocation(cachedLocation, true);
        }

        boolean registered = false;

        // GPS requires precise location permission.

        if (hasFineLocationPermission()
                && isProviderEnabled(
                LocationManager.GPS_PROVIDER
        )) {

            try {

                locationManager.requestLocationUpdates(
                        LocationManager.GPS_PROVIDER,
                        LOCATION_UPDATE_INTERVAL,
                        LOCATION_UPDATE_DISTANCE,
                        this,
                        Looper.getMainLooper()
                );

                registered = true;

            } catch (SecurityException
                     | IllegalArgumentException ignored) {
                // Try network provider instead.
            }
        }

        // Network provider supports approximate location.

        if (isProviderEnabled(
                LocationManager.NETWORK_PROVIDER
        )) {

            try {

                locationManager.requestLocationUpdates(
                        LocationManager.NETWORK_PROVIDER,
                        LOCATION_UPDATE_INTERVAL,
                        LOCATION_UPDATE_DISTANCE,
                        this,
                        Looper.getMainLooper()
                );

                registered = true;

            } catch (SecurityException
                     | IllegalArgumentException ignored) {
                // Provider may be unavailable.
            }
        }

        locationUpdatesActive = registered;

        if (!registered) {

            handler.removeCallbacks(
                    locationTimeoutRunnable
            );

            locationTimeoutRunnable.run();

            return;
        }

        handler.removeCallbacks(
                locationTimeoutRunnable
        );

        handler.postDelayed(
                locationTimeoutRunnable,
                LOCATION_TIMEOUT
        );
    }

    // ==========================================
    // STOP LOCATION UPDATES
    // ==========================================

    private void stopLocationUpdates() {

        handler.removeCallbacks(
                locationTimeoutRunnable
        );

        if (locationManager != null) {

            try {

                locationManager.removeUpdates(this);

            } catch (Exception ignored) {
                // Safe lifecycle cleanup.
            }
        }

        locationUpdatesActive = false;

        locationLoading = false;

        if (qiblahLocationProgress != null) {

            qiblahLocationProgress.setVisibility(
                    View.GONE
            );
        }
    }

    // ==========================================
    // LAST KNOWN LOCATION
    // ==========================================

    @SuppressLint("MissingPermission")
    private Location getBestLastKnownLocation() {

        if (!hasLocationPermission()
                || locationManager == null) {

            return null;
        }

        Location bestLocation = null;

        String[] providers = {
                LocationManager.GPS_PROVIDER,
                LocationManager.NETWORK_PROVIDER
        };

        for (String provider : providers) {

            if (!isProviderEnabled(provider)) {
                continue;
            }

            if (LocationManager.GPS_PROVIDER.equals(provider)
                    && !hasFineLocationPermission()) {

                continue;
            }

            try {

                Location candidate =
                        locationManager.getLastKnownLocation(
                                provider
                        );

                if (candidate == null
                        || !isValidLocation(candidate)) {

                    continue;
                }

                if (getLocationAge(candidate)
                        > MAX_CACHED_LOCATION_AGE) {

                    continue;
                }

                if (isBetterLocation(
                        candidate,
                        bestLocation
                )) {

                    bestLocation = candidate;
                }

            } catch (SecurityException
                     | IllegalArgumentException ignored) {
                // Continue with another provider.
            }
        }

        return bestLocation;
    }

    // ==========================================
    // LOCATION AGE
    // ==========================================

    private long getLocationAge(Location location) {

        long elapsedNanos =
                SystemClock.elapsedRealtimeNanos()
                        - location.getElapsedRealtimeNanos();

        return Math.max(
                0L,
                elapsedNanos / 1000000L
        );
    }

    // ==========================================
    // LOCATION VALIDATION
    // ==========================================

    private boolean isValidLocation(Location location) {

        if (location == null) {
            return false;
        }

        double latitude = location.getLatitude();

        double longitude = location.getLongitude();

        return !Double.isNaN(latitude)
                && !Double.isNaN(longitude)
                && latitude >= -90
                && latitude <= 90
                && longitude >= -180
                && longitude <= 180;
    }

    // ==========================================
    // COMPARE LOCATION QUALITY
    // ==========================================

    private boolean isBetterLocation(
            Location candidate,
            Location previous) {

        if (previous == null) {
            return true;
        }

        long timeDifference =
                candidate.getElapsedRealtimeNanos()
                        - previous.getElapsedRealtimeNanos();

        if (timeDifference > 30000000000L) {
            return true;
        }

        if (timeDifference < -30000000000L) {
            return false;
        }

        if (candidate.hasAccuracy()
                && previous.hasAccuracy()) {

            if (candidate.getAccuracy()
                    < previous.getAccuracy()) {

                return true;
            }

            return timeDifference >= 0
                    && candidate.getAccuracy()
                    <= previous.getAccuracy() + 20f;
        }

        return timeDifference >= 0;
    }

    // ==========================================
    // LIVE LOCATION CALLBACK
    // ==========================================

    @Override
    public void onLocationChanged(
            @NonNull Location location) {

        if (!activityResumed
                || !hasLocationPermission()
                || !isValidLocation(location)) {

            return;
        }

        long age = getLocationAge(location);

        if (age > MAX_CACHED_LOCATION_AGE) {
            return;
        }

        boolean cached = age > 30000L;

        if (isBetterLocation(
                location,
                currentLocation
        )) {

            applyLocation(location, cached);

        } else if (!cached && currentLocation != null) {

            // A fresh provider fix was received, but
            // the previous location is more accurate.

            finishLocationLoading();
        }
    }

    // ==========================================
    // APPLY LOCATION AND CALCULATE QIBLAH
    // ==========================================

    private void applyLocation(
            Location location,
            boolean cached) {

        currentLocation = new Location(location);

        double latitude = location.getLatitude();

        double longitude = location.getLongitude();

        qiblahBearing =
                calculateQiblahBearing(
                        latitude,
                        longitude
                );

        // Correct magnetic north to true north.

        GeomagneticField geomagneticField =
                new GeomagneticField(
                        (float) latitude,
                        (float) longitude,
                        location.hasAltitude()
                                ? (float) location.getAltitude()
                                : 0f,
                        System.currentTimeMillis()
                );

        magneticDeclination =
                geomagneticField.getDeclination();

        qiblahCompassView.setQiblahBearing(
                qiblahBearing
        );

        // Coordinates are displayed directly.
        // No internet geocoding is required.

        txtQiblahLocation.setText(
                cached
                        ? "Last known location"
                        : "Current location detected"
        );

        txtQiblahCoordinates.setText(
                formatCoordinates(
                        latitude,
                        longitude
                )
        );

        if (Float.isNaN(qiblahBearing)) {

            txtQiblahBearing.setText("--°");

            txtQiblahDirection.setText(
                    "Bearing undefined at this location"
            );

        } else {

            txtQiblahBearing.setText(
                    String.format(
                            Locale.US,
                            "%.1f°",
                            qiblahBearing
                    )
            );

            txtQiblahDirection.setText(
                    getDirectionName(qiblahBearing)
            );
        }

        if (cached) {

            txtQiblahGpsStatus.setText("Cached");

            setStatusColor(
                    txtQiblahGpsStatus,
                    R.color.dashboard_warning
            );

        } else {

            finishLocationLoading();

            boolean gps =
                    LocationManager.GPS_PROVIDER.equals(
                            location.getProvider()
                    );

            txtQiblahGpsStatus.setText(
                    gps
                            ? "GPS fix"
                            : "Network fix"
            );

            setStatusColor(
                    txtQiblahGpsStatus,
                    R.color.dashboard_success
            );
        }

        updateCompassOrientation();

        updateAlignmentUi();
    }

    // ==========================================
    // FINISH LOCATION LOADING
    // ==========================================

    private void finishLocationLoading() {

        locationLoading = false;

        handler.removeCallbacks(
                locationTimeoutRunnable
        );

        qiblahLocationProgress.setVisibility(
                View.GONE
        );

        btnEnableQiblahLocation.setVisibility(
                View.GONE
        );
    }

    // ==========================================
    // LOCATION PROVIDER CALLBACKS
    // ==========================================

    @Override
    public void onProviderEnabled(
            @NonNull String provider) {

        if (activityResumed
                && hasLocationPermission()) {

            startLocationUpdates(true);
        }
    }

    @Override
    public void onProviderDisabled(
            @NonNull String provider) {

        if (!activityResumed) {
            return;
        }

        if (!isLocationProviderAvailable()) {

            showLocationDisabled();

        } else {

            startLocationUpdates(true);
        }
    }

    @Override
    public void onStatusChanged(
            String provider,
            int status,
            Bundle extras) {

        // Legacy callback for older Android versions.
    }

    // ==========================================
    // LOCATION DISABLED STATE
    // ==========================================

    private void showLocationDisabled() {

        stopLocationUpdates();

        clearLocationData();

        txtQiblahLocation.setText(
                "Location services unavailable"
        );

        txtQiblahGpsStatus.setText("Unavailable");

        setStatusColor(
                txtQiblahGpsStatus,
                R.color.dashboard_error
        );

        btnEnableQiblahLocation.setText(
                "Enable Location"
        );

        btnEnableQiblahLocation.setVisibility(
                View.VISIBLE
        );

        updateAlignmentUi();
    }

    // ==========================================
    // CLEAR LOCATION DATA
    // ==========================================

    private void clearLocationData() {

        currentLocation = null;

        qiblahBearing = Float.NaN;

        magneticDeclination = 0f;

        qiblahCompassView.clearQiblahBearing();

        qiblahCompassView.clearDeviceHeading();

        txtQiblahBearing.setText("--°");

        txtQiblahDirection.setText(
                "Direction unavailable"
        );

        txtQiblahCoordinates.setText(
                "Coordinates unavailable"
        );

        txtQiblahHeading.setText(
                "Phone heading: --°"
        );

        updateAlignmentUi();
    }

    // ==========================================
    // QIBLAH BEARING CALCULATION
    // ==========================================

    private float calculateQiblahBearing(
            double latitude,
            double longitude) {

        double userLat =
                Math.toRadians(latitude);

        double kaabaLat =
                Math.toRadians(KAABA_LATITUDE);

        double longitudeDifference =
                Math.toRadians(
                        KAABA_LONGITUDE - longitude
                );

        double y =
                Math.sin(longitudeDifference)
                        * Math.cos(kaabaLat);

        double x =
                Math.cos(userLat)
                        * Math.sin(kaabaLat)
                        - Math.sin(userLat)
                        * Math.cos(kaabaLat)
                        * Math.cos(longitudeDifference);

        // Bearing is undefined at the destination
        // or its exact antipodal point.

        if (Math.hypot(x, y) < 1e-10) {
            return Float.NaN;
        }

        double bearing =
                Math.toDegrees(
                        Math.atan2(y, x)
                );

        return normalizeAngle((float) bearing);
    }

    // ==========================================
    // REGISTER HARDWARE SENSORS
    // ==========================================

    private void registerCompassSensors() {

        if (!sensorsAvailable
                || sensorManager == null) {

            showSensorUnavailable();

            return;
        }

        if (sensorsRegistered) {
            return;
        }

        hasGravity = false;

        hasMagneticField = false;

        sensorReliable = false;

        magneticAccuracy = -1;

        phoneFlat = false;

        lastGravityTime =
                SystemClock.elapsedRealtime();

        lastMagneticTime = lastGravityTime;

        qiblahCompassView.clearDeviceHeading();

        boolean accelerometerRegistered =
                sensorManager.registerListener(
                        this,
                        accelerometer,
                        SensorManager.SENSOR_DELAY_UI
                );

        boolean magnetometerRegistered =
                sensorManager.registerListener(
                        this,
                        magnetometer,
                        SensorManager.SENSOR_DELAY_UI
                );

        sensorsRegistered =
                accelerometerRegistered
                        && magnetometerRegistered;

        if (!sensorsRegistered) {

            sensorManager.unregisterListener(this);

            showSensorUnavailable();

        } else {

            txtQiblahSensorAccuracy.setText(
                    "Checking..."
            );

            setStatusColor(
                    txtQiblahSensorAccuracy,
                    R.color.dashboard_warning
            );
        }
    }

    // ==========================================
    // UNREGISTER HARDWARE SENSORS
    // ==========================================

    private void unregisterCompassSensors() {

        if (sensorManager != null) {

            sensorManager.unregisterListener(this);
        }

        sensorsRegistered = false;

        hasGravity = false;

        hasMagneticField = false;

        sensorReliable = false;

        if (qiblahCompassView != null) {

            qiblahCompassView.clearDeviceHeading();
        }
    }

    // ==========================================
    // SENSOR DATA CALLBACK
    // ==========================================

    @Override
    public void onSensorChanged(
            SensorEvent event) {

        if (!activityResumed
                || !sensorsRegistered) {

            return;
        }

        int sensorType =
                event.sensor.getType();

        long now =
                SystemClock.elapsedRealtime();

        if (sensorType == Sensor.TYPE_ACCELEROMETER) {

            filterSensorValues(
                    event.values,
                    gravity,
                    hasGravity
            );

            hasGravity = true;

            lastGravityTime = now;

        } else if (
                sensorType == Sensor.TYPE_MAGNETIC_FIELD
        ) {

            filterSensorValues(
                    event.values,
                    magneticField,
                    hasMagneticField
            );

            hasMagneticField = true;

            lastMagneticTime = now;

            magneticAccuracy = event.accuracy;
        }

        if (hasGravity && hasMagneticField) {

            updateCompassOrientation();
        }
    }

    // ==========================================
    // LOW-PASS SENSOR FILTER
    // ==========================================

    private void filterSensorValues(
            float[] input,
            float[] output,
            boolean initialized) {

        for (int i = 0; i < 3; i++) {

            if (!initialized) {

                output[i] = input[i];

            } else {

                output[i] =
                        output[i]
                                + SENSOR_FILTER_ALPHA
                                * (input[i] - output[i]);
            }
        }
    }

    // ==========================================
    // SENSOR ACCURACY CALLBACK
    // ==========================================

    @Override
    public void onAccuracyChanged(
            Sensor sensor,
            int accuracy) {

        if (sensor.getType()
                == Sensor.TYPE_MAGNETIC_FIELD) {

            magneticAccuracy = accuracy;

            if (activityResumed) {

                updateCompassOrientation();
            }
        }
    }

    // ==========================================
    // CALCULATE LIVE COMPASS ORIENTATION
    // ==========================================

    private void updateCompassOrientation() {

        if (!sensorsRegistered
                || !hasGravity
                || !hasMagneticField) {

            return;
        }

        long now =
                SystemClock.elapsedRealtime();

        if (now - lastGravityTime > SENSOR_TIMEOUT
                || now - lastMagneticTime > SENSOR_TIMEOUT) {

            sensorReliable = false;

            qiblahCompassView.clearDeviceHeading();

            updateAlignmentUi();

            return;
        }

        boolean validRotation =
                SensorManager.getRotationMatrix(
                        rotationMatrix,
                        null,
                        gravity,
                        magneticField
                );

        if (!validRotation) {

            sensorReliable = false;

            qiblahCompassView.clearDeviceHeading();

            txtQiblahHeading.setText(
                    "Phone heading: --°"
            );

            txtQiblahSensorAccuracy.setText(
                    "Unreliable"
            );

            setStatusColor(
                    txtQiblahSensorAccuracy,
                    R.color.dashboard_warning
            );

            updateAlignmentUi();

            return;
        }

        SensorManager.getOrientation(
                rotationMatrix,
                orientation
        );

        float magneticHeading =
                normalizeAngle(
                        (float) Math.toDegrees(
                                orientation[0]
                        )
                );

        float pitch =
                (float) Math.toDegrees(
                        orientation[1]
                );

        float roll =
                (float) Math.toDegrees(
                        orientation[2]
                );

        phoneFlat =
                Math.abs(pitch) <= MAX_TILT_DEGREES
                        && Math.abs(roll) <= MAX_TILT_DEGREES;

        sensorReliable =
                magneticAccuracy
                        >= SensorManager.SENSOR_STATUS_ACCURACY_MEDIUM
                        && phoneFlat
                        && currentLocation != null;

        // Convert magnetic heading to true heading.
        // Do not display true heading without location.

        if (currentLocation != null) {

            float trueHeading =
                    normalizeAngle(
                            magneticHeading
                                    + magneticDeclination
                    );

            qiblahCompassView.setDeviceHeading(
                    trueHeading
            );

            qiblahCompassView.setSensorReliable(
                    sensorReliable
            );

        } else {

            qiblahCompassView.clearDeviceHeading();
        }

        // Limit TextView refresh frequency.

        if (now - lastUiUpdate
                < UI_UPDATE_INTERVAL) {

            return;
        }

        lastUiUpdate = now;

        updateSensorAccuracyUi();

        if (qiblahCompassView.hasDeviceHeading()) {

            float displayedHeading =
                    qiblahCompassView.getDeviceHeading();

            txtQiblahHeading.setText(
                    String.format(
                            Locale.US,
                            "Phone heading: %.1f° %s",
                            displayedHeading,
                            getShortDirection(
                                    displayedHeading
                            )
                    )
            );

        } else {

            txtQiblahHeading.setText(
                    "Phone heading: --°"
            );
        }

        updateAlignmentUi();
    }

    // ==========================================
    // SENSOR ACCURACY DISPLAY
    // ==========================================

    private void updateSensorAccuracyUi() {

        if (!sensorsAvailable
                || !sensorsRegistered) {

            showSensorUnavailable();

            return;
        }

        switch (magneticAccuracy) {

            case SensorManager.SENSOR_STATUS_ACCURACY_HIGH:

                txtQiblahSensorAccuracy.setText("High");

                setStatusColor(
                        txtQiblahSensorAccuracy,
                        R.color.dashboard_success
                );

                break;

            case SensorManager.SENSOR_STATUS_ACCURACY_MEDIUM:

                txtQiblahSensorAccuracy.setText("Medium");

                setStatusColor(
                        txtQiblahSensorAccuracy,
                        R.color.dashboard_gold
                );

                break;

            case SensorManager.SENSOR_STATUS_ACCURACY_LOW:

                txtQiblahSensorAccuracy.setText("Low");

                setStatusColor(
                        txtQiblahSensorAccuracy,
                        R.color.dashboard_warning
                );

                break;

            case SensorManager.SENSOR_STATUS_UNRELIABLE:

                txtQiblahSensorAccuracy.setText(
                        "Unreliable"
                );

                setStatusColor(
                        txtQiblahSensorAccuracy,
                        R.color.dashboard_error
                );

                break;

            default:

                txtQiblahSensorAccuracy.setText(
                        "Checking..."
                );

                setStatusColor(
                        txtQiblahSensorAccuracy,
                        R.color.dashboard_warning
                );

                break;
        }
    }

    // ==========================================
    // SENSOR UNAVAILABLE FALLBACK
    // ==========================================

    private void showSensorUnavailable() {

        sensorReliable = false;

        qiblahCompassView.clearDeviceHeading();

        txtQiblahSensorAccuracy.setText(
                "Unavailable"
        );

        setStatusColor(
                txtQiblahSensorAccuracy,
                R.color.dashboard_error
        );

        txtQiblahHeading.setText(
                "Phone heading: unavailable"
        );

        updateAlignmentUi();
    }

    // ==========================================
    // ALIGNMENT STATUS
    // ==========================================

    private void updateAlignmentUi() {

        if (txtQiblahAlignment == null) {
            return;
        }

        if (currentLocation == null) {

            setAlignmentMessage(
                    "Waiting for location",
                    "Location is required to calculate Qiblah.",
                    R.color.dashboard_warning
            );

            return;
        }

        if (Float.isNaN(qiblahBearing)) {

            setAlignmentMessage(
                    "Bearing unavailable",
                    "A unique Qiblah bearing cannot be calculated here.",
                    R.color.dashboard_warning
            );

            return;
        }

        if (!sensorsAvailable
                || !sensorsRegistered) {

            setAlignmentMessage(
                    "Compass sensor unavailable",
                    "Use the displayed bearing with a separate compass.",
                    R.color.dashboard_warning
            );

            return;
        }

        if (!qiblahCompassView.hasDeviceHeading()) {

            setAlignmentMessage(
                    "Waiting for compass",
                    "Keep your phone flat and away from magnets.",
                    R.color.dashboard_warning
            );

            return;
        }

        if (!phoneFlat) {

            setAlignmentMessage(
                    "Hold your phone flat",
                    "Place the screen facing upwards for better accuracy.",
                    R.color.dashboard_warning
            );

            return;
        }

        if (!sensorReliable) {

            setAlignmentMessage(
                    "Calibrate compass",
                    "Move your phone in a figure-eight motion.",
                    R.color.dashboard_warning
            );

            return;
        }

        float relativeAngle =
                qiblahCompassView.getRelativeQiblahAngle();

        if (Float.isNaN(relativeAngle)) {
            return;
        }

        if (qiblahCompassView.isFacingQiblah()) {

            setAlignmentMessage(
                    "Facing Qiblah",
                    "Aligned within the compass tolerance of ±5°.",
                    R.color.dashboard_success
            );

        } else {

            String rotationDirection =
                    relativeAngle > 0f
                            ? "right"
                            : "left";

            setAlignmentMessage(
                    String.format(
                            Locale.US,
                            "Rotate %s %.1f°",
                            rotationDirection,
                            Math.abs(relativeAngle)
                    ),
                    "Turn your phone towards the gold arrow.",
                    R.color.dashboard_gold
            );
        }
    }

    // ==========================================
    // ALIGNMENT MESSAGE HELPER
    // ==========================================

    private void setAlignmentMessage(
            String title,
            String description,
            int colorResource) {

        txtQiblahAlignment.setText(title);

        txtQiblahAlignmentDescription.setText(
                description
        );

        setStatusColor(
                txtQiblahAlignment,
                colorResource
        );
    }

    // ==========================================
    // FORMAT LOCATION COORDINATES
    // ==========================================

    private String formatCoordinates(
            double latitude,
            double longitude) {

        String latitudeDirection =
                latitude >= 0 ? "N" : "S";

        String longitudeDirection =
                longitude >= 0 ? "E" : "W";

        return String.format(
                Locale.US,
                "%.4f° %s, %.4f° %s",
                Math.abs(latitude),
                latitudeDirection,
                Math.abs(longitude),
                longitudeDirection
        );
    }

    // ==========================================
    // FULL COMPASS DIRECTION
    // ==========================================

    private String getDirectionName(float bearing) {

        String[] directions = {
                "North",
                "North-Northeast",
                "Northeast",
                "East-Northeast",
                "East",
                "East-Southeast",
                "Southeast",
                "South-Southeast",
                "South",
                "South-Southwest",
                "Southwest",
                "West-Southwest",
                "West",
                "West-Northwest",
                "Northwest",
                "North-Northwest"
        };

        int index =
                Math.round(
                        normalizeAngle(bearing) / 22.5f
                ) % 16;

        return directions[index];
    }

    // ==========================================
    // SHORT COMPASS DIRECTION
    // ==========================================

    private String getShortDirection(float bearing) {

        String[] directions = {
                "N", "NE", "E", "SE",
                "S", "SW", "W", "NW"
        };

        int index =
                Math.round(
                        normalizeAngle(bearing) / 45f
                ) % 8;

        return directions[index];
    }

    // ==========================================
    // STATUS COLOUR HELPER
    // ==========================================

    private void setStatusColor(
            TextView textView,
            int colorResource) {

        textView.setTextColor(
                ContextCompat.getColor(
                        this,
                        colorResource
                )
        );
    }

    // ==========================================
    // NORMALIZE ANGLE
    // ==========================================

    private static float normalizeAngle(float angle) {

        return ((angle % 360f) + 360f) % 360f;
    }
}
