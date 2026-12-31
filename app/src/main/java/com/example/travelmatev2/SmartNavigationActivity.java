package com.example.travelmatev2;

import android.Manifest;
import android.content.ActivityNotFoundException;
import android.content.Intent;
import android.content.pm.PackageManager;
import android.graphics.Color;
import android.location.Address;
import android.location.Geocoder;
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
import android.view.inputmethod.EditorInfo;
import android.widget.ProgressBar;
import android.widget.TextView;
import android.widget.Toast;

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
import com.google.android.material.chip.ChipGroup;
import com.google.android.material.dialog.MaterialAlertDialogBuilder;
import com.google.android.material.textfield.TextInputEditText;
import com.google.android.material.textfield.TextInputLayout;

import java.util.List;
import java.util.Locale;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

public class SmartNavigationActivity extends AppCompatActivity
        implements LocationListener {

    private static final long LOCATION_TIMEOUT = 20000L;
    private static final long MAX_LOCATION_AGE = 300000L;
    private static final long UPDATE_INTERVAL = 3000L;
    private static final float UPDATE_DISTANCE = 5f;

    private TextView txtNavigationLocation;
    private TextView txtNavigationCoordinates;
    private TextView txtNavigationGpsStatus;

    private ProgressBar navigationLocationProgress;
    private MaterialButton btnEnableNavigationLocation;
    private MaterialButton btnViewCurrentLocation;
    private MaterialButton btnShareCurrentLocation;

    private TextInputLayout inputDestinationLayout;
    private TextInputEditText edtNavigationDestination;
    private ChipGroup chipNavigationMode;

    private LocationManager locationManager;
    private Location currentLocation;

    private boolean requestingLocation;
    private boolean permissionRequested;
    private boolean permissionRequestInProgress;
    private boolean activityResumed;

    private int geocodingRequestId;

    private final Handler handler = new Handler(Looper.getMainLooper());

    private final ExecutorService geocodingExecutor =
            Executors.newSingleThreadExecutor();

    private ActivityResultLauncher<String[]> permissionLauncher;

    private final Runnable locationTimeoutRunnable = () -> {
        requestingLocation = false;
        navigationLocationProgress.setVisibility(View.GONE);

        if (hasUsableLocation()) {
            setGpsStatus("Last known location",
                    R.color.dashboard_warning);
        } else {
            clearLocation();
            txtNavigationLocation.setText("Unable to obtain location");
            setGpsStatus("Location unavailable",
                    R.color.dashboard_error);

            btnEnableNavigationLocation.setText("Retry Location");
            btnEnableNavigationLocation.setVisibility(View.VISIBLE);
        }
    };

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);

        EdgeToEdge.enable(
                this,
                SystemBarStyle.dark(Color.TRANSPARENT),
                SystemBarStyle.dark(Color.TRANSPARENT));

        setContentView(R.layout.activity_smart_navigation);

        locationManager = (LocationManager)
                getSystemService(LOCATION_SERVICE);

        if (savedInstanceState != null) {
            permissionRequested = savedInstanceState.getBoolean(
                    "permission_requested", false);
        }

        registerPermissionLauncher();
        initialiseViews();
        configureWindowInsets();
        configureAccessibility();
        configureClickListeners();
        updateLocationActions();
    }

    private void initialiseViews() {
        txtNavigationLocation =
                findViewById(R.id.txtNavigationLocation);

        txtNavigationCoordinates =
                findViewById(R.id.txtNavigationCoordinates);

        txtNavigationGpsStatus =
                findViewById(R.id.txtNavigationGpsStatus);

        navigationLocationProgress =
                findViewById(R.id.navigationLocationProgress);

        btnEnableNavigationLocation =
                findViewById(R.id.btnEnableNavigationLocation);

        btnViewCurrentLocation =
                findViewById(R.id.btnViewCurrentLocation);

        btnShareCurrentLocation =
                findViewById(R.id.btnShareCurrentLocation);

        inputDestinationLayout =
                findViewById(R.id.inputDestinationLayout);

        edtNavigationDestination =
                findViewById(R.id.edtNavigationDestination);

        chipNavigationMode =
                findViewById(R.id.chipNavigationMode);

        chipNavigationMode.check(R.id.chipModeDriving);
    }

    private void configureWindowInsets() {
        View root = findViewById(R.id.navigationRoot);

        ViewCompat.setOnApplyWindowInsetsListener(root,
                (view, windowInsets) -> {

                    Insets insets = windowInsets.getInsets(
                            WindowInsetsCompat.Type.systemBars()
                                    | WindowInsetsCompat.Type.displayCutout()
                                    | WindowInsetsCompat.Type.ime());

                    view.setPadding(
                            insets.left,
                            insets.top,
                            insets.right,
                            insets.bottom);

                    return WindowInsetsCompat.CONSUMED;
                });

        ViewCompat.requestApplyInsets(root);
    }

    private void configureAccessibility() {
        int[] headings = {
                R.id.txtNavigationTitle,
                R.id.txtDestinationHeading,
                R.id.txtNearbyHeading,
                R.id.txtLocationToolsHeading
        };

        for (int id : headings) {
            ViewCompat.setAccessibilityHeading(
                    findViewById(id), true);
        }

        int[] cards = {
                R.id.cardNearbyHalal,
                R.id.cardNearbyMosque,
                R.id.cardNearbyAttractions,
                R.id.cardNearbyHotels,
                R.id.cardNearbyHospitals,
                R.id.cardNearbyTransport
        };

        for (int id : cards) {
            ViewCompat.setScreenReaderFocusable(
                    findViewById(id), true);
        }
    }

    private void configureClickListeners() {
        findViewById(R.id.btnNavigationBack)
                .setOnClickListener(view -> finish());

        findViewById(R.id.btnRefreshNavigationLocation)
                .setOnClickListener(view -> refreshLocation());

        btnEnableNavigationLocation.setOnClickListener(
                view -> handleLocationAction());

        findViewById(R.id.btnStartNavigation)
                .setOnClickListener(view -> startNavigation());

        findViewById(R.id.btnSearchDestination)
                .setOnClickListener(view -> searchDestination());

        findViewById(R.id.cardNearbyHalal)
                .setOnClickListener(view ->
                        searchNearby("halal restaurants"));

        findViewById(R.id.cardNearbyMosque)
                .setOnClickListener(view ->
                        searchNearby("mosques"));

        findViewById(R.id.cardNearbyAttractions)
                .setOnClickListener(view ->
                        searchNearby("tourist attractions"));

        findViewById(R.id.cardNearbyHotels)
                .setOnClickListener(view ->
                        searchNearby("hotels"));

        findViewById(R.id.cardNearbyHospitals)
                .setOnClickListener(view ->
                        searchNearby("hospitals"));

        findViewById(R.id.cardNearbyTransport)
                .setOnClickListener(view ->
                        searchNearby("public transport stations"));

        btnViewCurrentLocation.setOnClickListener(
                view -> viewCurrentLocation());

        btnShareCurrentLocation.setOnClickListener(
                view -> shareCurrentLocation());

        edtNavigationDestination.setOnEditorActionListener(
                (view, actionId, event) -> {
                    if (actionId == EditorInfo.IME_ACTION_SEARCH) {
                        searchDestination();
                        return true;
                    }

                    return false;
                });
    }

    private void registerPermissionLauncher() {
        permissionLauncher = registerForActivityResult(
                new ActivityResultContracts.RequestMultiplePermissions(),
                result -> {

                    permissionRequestInProgress = false;

                    if (hasLocationPermission()) {
                        if (activityResumed) {
                            startLocationUpdates();
                        }
                    } else {
                        showPermissionRequired();
                    }
                });
    }

    private boolean hasLocationPermission() {
        return hasPreciseLocationPermission()
                || ContextCompat.checkSelfPermission(
                this,
                Manifest.permission.ACCESS_COARSE_LOCATION)
                == PackageManager.PERMISSION_GRANTED;
    }

    private boolean hasPreciseLocationPermission() {
        return ContextCompat.checkSelfPermission(
                this,
                Manifest.permission.ACCESS_FINE_LOCATION)
                == PackageManager.PERMISSION_GRANTED;
    }

    private void requestLocationPermission() {
        if (permissionRequestInProgress) {
            return;
        }

        permissionRequested = true;
        permissionRequestInProgress = true;

        permissionLauncher.launch(new String[]{
                Manifest.permission.ACCESS_FINE_LOCATION,
                Manifest.permission.ACCESS_COARSE_LOCATION
        });
    }

    private boolean isLocationEnabled() {
        if (locationManager == null) {
            return false;
        }

        try {
            return locationManager.isProviderEnabled(
                    LocationManager.GPS_PROVIDER)
                    || locationManager.isProviderEnabled(
                    LocationManager.NETWORK_PROVIDER);

        } catch (Exception exception) {
            return false;
        }
    }

    private void refreshLocation() {
        if (!hasLocationPermission()) {
            handleLocationAction();
            return;
        }

        if (!isLocationEnabled()) {
            showLocationDisabled();
            return;
        }

        startLocationUpdates();
    }

    private void handleLocationAction() {
        if (!hasLocationPermission()) {
            boolean canRequestAgain =
                    shouldShowRequestPermissionRationale(
                            Manifest.permission.ACCESS_FINE_LOCATION)
                            || shouldShowRequestPermissionRationale(
                            Manifest.permission.ACCESS_COARSE_LOCATION);

            if (permissionRequested && !canRequestAgain) {
                showPermissionSettingsDialog();
            } else {
                requestLocationPermission();
            }

            return;
        }

        if (!isLocationEnabled()) {
            try {
                startActivity(new Intent(
                        Settings.ACTION_LOCATION_SOURCE_SETTINGS));

            } catch (ActivityNotFoundException exception) {
                showMessage("Unable to open location settings.");
            }

            return;
        }

        startLocationUpdates();
    }

    private void showPermissionSettingsDialog() {
        new MaterialAlertDialogBuilder(this)
                .setTitle("Location Permission")
                .setMessage("Allow location access in app settings "
                        + "to use GPS and nearby travel services.")
                .setPositiveButton("Open Settings",
                        (dialog, which) -> openAppSettings())
                .setNegativeButton("Cancel", null)
                .show();
    }

    private void openAppSettings() {
        Intent intent = new Intent(
                Settings.ACTION_APPLICATION_DETAILS_SETTINGS);

        intent.setData(Uri.parse(
                "package:" + getPackageName()));

        try {
            startActivity(intent);
        } catch (ActivityNotFoundException exception) {
            showMessage("Unable to open app settings.");
        }
    }

    private void showPermissionRequired() {
        stopLocationUpdates();
        clearLocation();

        txtNavigationLocation.setText("Location permission required");

        setGpsStatus("Permission denied",
                R.color.dashboard_error);

        btnEnableNavigationLocation.setText("Allow Location");
        btnEnableNavigationLocation.setVisibility(View.VISIBLE);
    }

    private void showLocationDisabled() {
        stopLocationUpdates();
        clearLocation();

        txtNavigationLocation.setText("Location services disabled");

        setGpsStatus("GPS disabled",
                R.color.dashboard_error);

        btnEnableNavigationLocation.setText("Enable Location");
        btnEnableNavigationLocation.setVisibility(View.VISIBLE);
    }

    private void startLocationUpdates() {
        if (!hasLocationPermission()) {
            showPermissionRequired();
            return;
        }

        if (!isLocationEnabled()) {
            showLocationDisabled();
            return;
        }

        stopLocationUpdates();

        if (!hasUsableLocation()) {
            clearLocation();
        }

        requestingLocation = true;

        navigationLocationProgress.setVisibility(View.VISIBLE);
        btnEnableNavigationLocation.setVisibility(View.GONE);

        if (!hasUsableLocation()) {
            txtNavigationLocation.setText("Detecting location...");
        }

        setGpsStatus("Searching...",
                R.color.dashboard_warning);

        Location cachedLocation = getBestLastKnownLocation();

        if (cachedLocation != null) {
            updateCurrentLocation(cachedLocation, true);
        }

        boolean providerRegistered = false;

        if (hasPreciseLocationPermission()) {
            providerRegistered = registerLocationProvider(
                    LocationManager.GPS_PROVIDER);
        }

        providerRegistered = registerLocationProvider(
                LocationManager.NETWORK_PROVIDER)
                || providerRegistered;

        if (!providerRegistered) {
            locationTimeoutRunnable.run();
            return;
        }

        handler.postDelayed(
                locationTimeoutRunnable, LOCATION_TIMEOUT);
    }

    private boolean registerLocationProvider(String provider) {
        try {
            if (locationManager.isProviderEnabled(provider)) {
                locationManager.requestLocationUpdates(
                        provider,
                        UPDATE_INTERVAL,
                        UPDATE_DISTANCE,
                        this,
                        Looper.getMainLooper());

                return true;
            }

        } catch (SecurityException | IllegalArgumentException exception) {
            return false;
        }

        return false;
    }

    private Location getBestLastKnownLocation() {
        Location bestLocation = null;

        try {
            List<String> providers =
                    locationManager.getProviders(true);

            for (String provider : providers) {
                Location location;

                try {
                    location = locationManager.getLastKnownLocation(
                            provider);
                } catch (SecurityException exception) {
                    continue;
                }

                if (!isUsableLocation(location)) {
                    continue;
                }

                if (bestLocation == null
                        || isBetterLocation(location, bestLocation)) {
                    bestLocation = location;
                }
            }

        } catch (Exception exception) {
            return bestLocation;
        }

        return bestLocation;
    }

    private boolean isUsableLocation(Location location) {
        if (location == null) {
            return false;
        }

        double latitude = location.getLatitude();
        double longitude = location.getLongitude();

        if (Double.isNaN(latitude)
                || Double.isNaN(longitude)
                || latitude < -90
                || latitude > 90
                || longitude < -180
                || longitude > 180) {
            return false;
        }

        long age = getLocationAge(location);

        return age >= 0 && age <= MAX_LOCATION_AGE;
    }

    private long getLocationAge(@NonNull Location location) {
        return (SystemClock.elapsedRealtimeNanos()
                - location.getElapsedRealtimeNanos()) / 1000000L;
    }

    private boolean hasUsableLocation() {
        return hasLocationPermission()
                && isLocationEnabled()
                && isUsableLocation(currentLocation);
    }

    private boolean isBetterLocation(
            @NonNull Location candidate,
            @NonNull Location previous) {

        long timeDifference =
                candidate.getElapsedRealtimeNanos()
                        - previous.getElapsedRealtimeNanos();

        if (timeDifference > 30000000000L) {
            return true;
        }

        if (timeDifference < -30000000000L) {
            return false;
        }

        if (candidate.hasAccuracy() && previous.hasAccuracy()) {
            float accuracyDifference =
                    candidate.getAccuracy() - previous.getAccuracy();

            if (accuracyDifference < 0) {
                return true;
            }

            return timeDifference > 0
                    && accuracyDifference <= 100f;
        }

        if (candidate.hasAccuracy() && !previous.hasAccuracy()) {
            return true;
        }

        return timeDifference > 0;
    }

    @Override
    public void onLocationChanged(@NonNull Location location) {
        if (!activityResumed
                || !hasLocationPermission()
                || !isUsableLocation(location)) {
            return;
        }

        if (hasUsableLocation()
                && !isBetterLocation(location, currentLocation)) {
            return;
        }

        boolean cached = getLocationAge(location) > 30000L;

        updateCurrentLocation(location, cached);

        if (!cached) {
            requestingLocation = false;

            handler.removeCallbacks(locationTimeoutRunnable);

            navigationLocationProgress.setVisibility(View.GONE);
            btnEnableNavigationLocation.setVisibility(View.GONE);
        }
    }

    private void updateCurrentLocation(
            @NonNull Location location,
            boolean cached) {

        Location previousLocation = currentLocation;

        currentLocation = new Location(location);

        txtNavigationCoordinates.setText(
                formatCoordinates(location));

        if (cached) {
            setGpsStatus("Last known location",
                    R.color.dashboard_warning);

        } else if (!hasPreciseLocationPermission()) {
            setGpsStatus("Approximate location",
                    R.color.dashboard_warning);

        } else {
            setGpsStatus("Location detected",
                    R.color.dashboard_success);
        }

        boolean addressUpdateRequired =
                previousLocation == null
                        || previousLocation.distanceTo(location) > 100f;

        if (addressUpdateRequired) {
            txtNavigationLocation.setText("Location detected");
            resolveLocationAddress(location);
        }

        updateLocationActions();
    }

    private String formatCoordinates(@NonNull Location location) {
        double latitude = location.getLatitude();
        double longitude = location.getLongitude();

        return String.format(
                Locale.US,
                "%.4f° %s, %.4f° %s",
                Math.abs(latitude),
                latitude >= 0 ? "N" : "S",
                Math.abs(longitude),
                longitude >= 0 ? "E" : "W");
    }

    private String getCoordinatePair(@NonNull Location location) {
        return String.format(
                Locale.US,
                "%.6f,%.6f",
                location.getLatitude(),
                location.getLongitude());
    }

    private void resolveLocationAddress(@NonNull Location location) {
        int requestId = ++geocodingRequestId;

        if (!Geocoder.isPresent()) {
            return;
        }

        double latitude = location.getLatitude();
        double longitude = location.getLongitude();

        geocodingExecutor.execute(() -> {
            String resolvedAddress = null;

            try {
                Geocoder geocoder =
                        new Geocoder(this, Locale.getDefault());

                resolvedAddress = findLocationAddress(
                        geocoder, latitude, longitude);

            } catch (Exception ignored) {
            }

            String finalAddress = resolvedAddress;

            runOnUiThread(() -> {
                if (isFinishing()
                        || isDestroyed()
                        || !activityResumed
                        || requestId != geocodingRequestId
                        || !hasUsableLocation()) {
                    return;
                }

                if (finalAddress != null
                        && !finalAddress.trim().isEmpty()) {
                    txtNavigationLocation.setText(finalAddress);
                }
            });
        });
    }

    @SuppressWarnings("deprecation")
    private String findLocationAddress(
            @NonNull Geocoder geocoder,
            double latitude,
            double longitude) throws Exception {

        List<Address> addresses =
                geocoder.getFromLocation(latitude, longitude, 1);

        if (addresses == null || addresses.isEmpty()) {
            return null;
        }

        Address address = addresses.get(0);

        String city = address.getLocality();

        if (city == null || city.trim().isEmpty()) {
            city = address.getSubAdminArea();
        }

        if (city == null || city.trim().isEmpty()) {
            city = address.getAdminArea();
        }

        String country = address.getCountryName();

        if (city != null && country != null) {
            return city.equalsIgnoreCase(country)
                    ? city : city + ", " + country;
        }

        if (city != null) {
            return city;
        }

        return country;
    }

    private void setGpsStatus(String status, int colorRes) {
        txtNavigationGpsStatus.setText(status);

        txtNavigationGpsStatus.setTextColor(
                ContextCompat.getColor(this, colorRes));
    }

    private void clearLocation() {
        currentLocation = null;
        geocodingRequestId++;

        txtNavigationCoordinates.setText(
                "Coordinates unavailable");

        updateLocationActions();
    }

    private void updateLocationActions() {
        boolean available = hasUsableLocation();

        btnViewCurrentLocation.setEnabled(available);
        btnShareCurrentLocation.setEnabled(available);

        btnViewCurrentLocation.setAlpha(
                available ? 1f : 0.5f);

        btnShareCurrentLocation.setAlpha(
                available ? 1f : 0.5f);
    }

    private String getDestination() {
        String destination =
                edtNavigationDestination.getText() == null
                        ? ""
                        : edtNavigationDestination.getText()
                        .toString().trim();

        if (destination.isEmpty()) {
            inputDestinationLayout.setError(
                    "Please enter a destination.");

            edtNavigationDestination.requestFocus();

            return null;
        }

        inputDestinationLayout.setError(null);

        return destination;
    }

    private String getTravelMode() {
        int selectedId =
                chipNavigationMode.getCheckedChipId();

        if (selectedId == R.id.chipModeWalking) {
            return "walking";
        }

        if (selectedId == R.id.chipModeTransit) {
            return "transit";
        }

        return "driving";
    }

    private void startNavigation() {
        String destination = getDestination();

        if (destination == null) {
            return;
        }

        Uri.Builder builder = Uri.parse(
                        "https://www.google.com/maps/dir/")
                .buildUpon()
                .appendQueryParameter("api", "1")
                .appendQueryParameter(
                        "destination", destination)
                .appendQueryParameter(
                        "travelmode", getTravelMode())
                .appendQueryParameter(
                        "dir_action", "navigate");

        if (hasUsableLocation()) {
            builder.appendQueryParameter(
                    "origin",
                    getCoordinatePair(currentLocation));
        }

        openMapsUrl(builder.build());
    }

    private void searchDestination() {
        String destination = getDestination();

        if (destination == null) {
            return;
        }

        Uri uri = Uri.parse(
                        "https://www.google.com/maps/search/")
                .buildUpon()
                .appendQueryParameter("api", "1")
                .appendQueryParameter("query", destination)
                .build();

        openMapsUrl(uri);
    }

    private void searchNearby(@NonNull String category) {
        if (!hasUsableLocation()) {
            showMessage("Current location is unavailable. "
                    + "Please refresh your location first.");

            refreshLocation();
            return;
        }

        String coordinates =
                getCoordinatePair(currentLocation);

        Uri geoUri = Uri.parse(
                "geo:" + coordinates
                        + "?q=" + Uri.encode(category));

        Intent mapsIntent = new Intent(
                Intent.ACTION_VIEW, geoUri);

        mapsIntent.setPackage("com.google.android.apps.maps");

        try {
            startActivity(mapsIntent);
            return;

        } catch (ActivityNotFoundException ignored) {
        }

        Uri fallbackUri = Uri.parse(
                        "https://www.google.com/maps/search/")
                .buildUpon()
                .appendQueryParameter("api", "1")
                .appendQueryParameter(
                        "query",
                        category + " near " + coordinates)
                .build();

        openMapsUrl(fallbackUri);
    }

    private void viewCurrentLocation() {
        if (!hasUsableLocation()) {
            showMessage("Current location is unavailable.");
            refreshLocation();
            return;
        }

        Uri uri = createLocationUrl(currentLocation);

        openMapsUrl(uri);
    }

    private Uri createLocationUrl(@NonNull Location location) {
        return Uri.parse(
                        "https://www.google.com/maps/search/")
                .buildUpon()
                .appendQueryParameter("api", "1")
                .appendQueryParameter(
                        "query", getCoordinatePair(location))
                .build();
    }

    private void shareCurrentLocation() {
        if (!hasUsableLocation()) {
            showMessage("Current location is unavailable.");
            refreshLocation();
            return;
        }

        Location location = new Location(currentLocation);

        String locationLabel =
                txtNavigationLocation.getText().toString();

        String shareText = "My location from TravelMate\n\n"
                + locationLabel + "\n"
                + formatCoordinates(location) + "\n\n"
                + createLocationUrl(location);

        Intent shareIntent = new Intent(Intent.ACTION_SEND);

        shareIntent.setType("text/plain");
        shareIntent.putExtra(
                Intent.EXTRA_SUBJECT, "My TravelMate Location");

        shareIntent.putExtra(Intent.EXTRA_TEXT, shareText);

        try {
            startActivity(Intent.createChooser(
                    shareIntent, "Share your location"));

        } catch (ActivityNotFoundException exception) {
            showMessage("No compatible sharing app found.");
        }
    }

    private void openMapsUrl(@NonNull Uri uri) {
        Intent mapsIntent = new Intent(
                Intent.ACTION_VIEW, uri);

        mapsIntent.setPackage("com.google.android.apps.maps");

        try {
            startActivity(mapsIntent);
            return;

        } catch (ActivityNotFoundException ignored) {
        }

        Intent browserIntent = new Intent(
                Intent.ACTION_VIEW, uri);

        try {
            startActivity(browserIntent);

        } catch (ActivityNotFoundException exception) {
            showMessage("No compatible maps app or browser found.");
        }
    }

    private void showMessage(@NonNull String message) {
        if (!isFinishing() && !isDestroyed()) {
            Toast.makeText(
                    this, message, Toast.LENGTH_LONG).show();
        }
    }

    @Override
    public void onProviderEnabled(@NonNull String provider) {
        if (activityResumed
                && hasLocationPermission()
                && !requestingLocation) {
            startLocationUpdates();
        }
    }

    @Override
    public void onProviderDisabled(@NonNull String provider) {
        if (!isLocationEnabled()) {
            showLocationDisabled();
        }
    }

    @Override
    @SuppressWarnings("deprecation")
    public void onStatusChanged(
            String provider, int status, Bundle extras) {
    }

    private void stopLocationUpdates() {
        handler.removeCallbacks(locationTimeoutRunnable);

        requestingLocation = false;

        if (locationManager != null) {
            try {
                locationManager.removeUpdates(this);
            } catch (Exception ignored) {
            }
        }

        if (navigationLocationProgress != null) {
            navigationLocationProgress.setVisibility(View.GONE);
        }
    }

    @Override
    protected void onResume() {
        super.onResume();

        activityResumed = true;

        if (permissionRequestInProgress) {
            return;
        }

        if (hasLocationPermission()) {
            startLocationUpdates();

        } else if (!permissionRequested) {
            requestLocationPermission();

        } else {
            showPermissionRequired();
        }
    }

    @Override
    protected void onPause() {
        activityResumed = false;

        stopLocationUpdates();

        super.onPause();
    }

    @Override
    protected void onSaveInstanceState(@NonNull Bundle outState) {
        outState.putBoolean(
                "permission_requested", permissionRequested);

        super.onSaveInstanceState(outState);
    }

    @Override
    protected void onDestroy() {
        stopLocationUpdates();

        geocodingRequestId++;

        handler.removeCallbacksAndMessages(null);

        geocodingExecutor.shutdownNow();

        super.onDestroy();
    }
}
