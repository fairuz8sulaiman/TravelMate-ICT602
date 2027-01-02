package com.example.travelmatev2;

import android.Manifest;
import android.annotation.SuppressLint;
import android.content.Context;
import android.content.Intent;
import android.content.pm.PackageManager;
import android.location.Address;
import android.location.Geocoder;
import android.location.Location;
import android.location.LocationListener;
import android.location.LocationManager;
import android.net.Uri;
import android.os.Handler;
import android.os.Looper;
import android.os.SystemClock;
import android.provider.Settings;
import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.ImageButton;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.activity.result.ActivityResultLauncher;
import androidx.activity.result.contract.ActivityResultContracts;
import androidx.core.content.ContextCompat;
import androidx.appcompat.app.AlertDialog;
import androidx.core.view.ViewCompat;
import androidx.fragment.app.Fragment;

import com.google.android.material.dialog.MaterialAlertDialogBuilder;
import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.auth.FirebaseUser;

import java.util.List;
import java.util.Locale;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;

public class HomeFragment extends Fragment {

    private static final long LOCATION_TIMEOUT_MS = 25000L;
    private static final long FRESH_LOCATION_MS = 60000L;
    private static final long MAX_CACHED_LOCATION_MS = 5 * 60 * 1000L;
    private static final String LOCATION_PREFS = "home_location_preferences";
    private static final String LOCATION_PERMISSION_ASKED = "location_permission_asked";

    private final Handler locationHandler = new Handler(Looper.getMainLooper());
    private final ExecutorService geocoderExecutor = Executors.newSingleThreadExecutor();
    private Future<?> geocoderTask;
    private LocationManager locationManager;
    private LocationListener locationListener;
    private Runnable locationTimeout;
    private Location cachedLocation;
    private int locationRequestId;
    private boolean permissionInProgress;

    private final ActivityResultLauncher<String[]> locationPermissionLauncher =
            registerForActivityResult(
                    new ActivityResultContracts.RequestMultiplePermissions(),
                    result -> {
                        permissionInProgress = false;
                        if (!canUseLocationUi()) {
                            return;
                        }
                        if (hasLocationPermission()) {
                            startLocationRequest(false);
                        } else {
                            setLocationStatus(
                                    "Location permission denied",
                                    "Tap refresh to allow location access."
                            );
                        }
                    }
            );

    private FirebaseAuth firebaseAuth;

    private TextView txtDashboardWelcome;
    private TextView txtCurrentLocation;
    private TextView txtLocationDescription;

    private ImageButton btnDashboardProfile;
    private ImageButton btnRefreshLocation;

    private View cardSmartNavigation;
    private View cardCameraTranslator;
    private View cardVoiceTranslator;
    private View cardQiblahFinder;
    private View cardCurrencyConverter;
    private View cardMyJourney;

    private AlertDialog activeDialog;

    public HomeFragment() {
    }

    @Nullable
    @Override
    public View onCreateView(
            @NonNull LayoutInflater inflater,
            @Nullable ViewGroup container,
            @Nullable Bundle savedInstanceState
    ) {
        return inflater.inflate(
                R.layout.fragment_home,
                container,
                false
        );
    }

    @Override
    public void onViewCreated(
            @NonNull View view,
            @Nullable Bundle savedInstanceState
    ) {
        super.onViewCreated(view, savedInstanceState);

        firebaseAuth = FirebaseAuth.getInstance();

        initialiseViews(view);
        setupDefaultDashboard();
        setupClickListeners();
        setupAccessibility(view);
        updatePersonalizedGreeting();
    }

    private void initialiseViews(@NonNull View view) {
        txtDashboardWelcome =
                view.findViewById(R.id.txtDashboardWelcome);

        txtCurrentLocation =
                view.findViewById(R.id.txtCurrentLocation);

        txtLocationDescription =
                view.findViewById(R.id.txtLocationDescription);

        btnDashboardProfile =
                view.findViewById(R.id.btnDashboardProfile);

        btnRefreshLocation =
                view.findViewById(R.id.btnRefreshLocation);

        cardSmartNavigation =
                view.findViewById(R.id.cardSmartNavigation);

        cardCameraTranslator =
                view.findViewById(R.id.cardCameraTranslator);

        cardVoiceTranslator =
                view.findViewById(R.id.cardVoiceTranslator);

        cardQiblahFinder =
                view.findViewById(R.id.cardQiblahFinder);

        cardCurrencyConverter =
                view.findViewById(R.id.cardCurrencyConverter);

        cardMyJourney =
                view.findViewById(R.id.cardMyJourney);
    }

    private void setupDefaultDashboard() {
        txtDashboardWelcome.setText(
                R.string.dashboard_welcome
        );

        txtCurrentLocation.setText(
                R.string.dashboard_location_default
        );

        txtLocationDescription.setText(
                R.string.dashboard_location_description
        );
    }

    private void setupClickListeners() {
        btnDashboardProfile.setOnClickListener(
                view -> openProfile()
        );

        btnRefreshLocation.setOnClickListener(
                view -> refreshCurrentLocation()
        );

        cardSmartNavigation.setOnClickListener(
                view -> openSmartNavigation()
        );

        cardCameraTranslator.setOnClickListener(
                view -> openCameraTranslator()
        );

        cardVoiceTranslator.setOnClickListener(
                view -> openVoiceTranslator()
        );

        cardQiblahFinder.setOnClickListener(
                view -> openQiblahFinder()
        );

        cardCurrencyConverter.setOnClickListener(
                view -> openCurrencyConverter()
        );

        cardMyJourney.setOnClickListener(
                view -> openMyJourney()
        );
    }

    private void setupAccessibility(@NonNull View view) {
        int[] headingIds = {
                R.id.txtDashboardTitle,
                R.id.txtLocationLabel,
                R.id.txtTravelEssentials,
                R.id.txtTravelUtilities,
                R.id.txtMyJourney
        };

        for (int id : headingIds) {
            View heading = view.findViewById(id);

            if (heading != null) {
                ViewCompat.setAccessibilityHeading(
                        heading,
                        true
                );
            }
        }

        View[] dashboardCards = {
                cardSmartNavigation,
                cardCameraTranslator,
                cardVoiceTranslator,
                cardQiblahFinder,
                cardCurrencyConverter,
                cardMyJourney
        };

        for (View card : dashboardCards) {
            if (card != null) {
                ViewCompat.setScreenReaderFocusable(
                        card,
                        true
                );
            }
        }

        txtCurrentLocation.setAccessibilityLiveRegion(
                View.ACCESSIBILITY_LIVE_REGION_POLITE
        );
    }

    private void updatePersonalizedGreeting() {
        if (txtDashboardWelcome == null || !isAdded()) {
            return;
        }

        if (firebaseAuth == null) {
            firebaseAuth = FirebaseAuth.getInstance();
        }

        FirebaseUser currentUser =
                firebaseAuth.getCurrentUser();

        if (currentUser == null) {
            txtDashboardWelcome.setText(
                    R.string.dashboard_welcome
            );
            return;
        }

        String displayName = currentUser.getDisplayName();

        if (displayName == null
                || displayName.trim().isEmpty()) {

            txtDashboardWelcome.setText(
                    R.string.dashboard_welcome
            );
            return;
        }

        String greeting =
                "Welcome, " + displayName.trim() + "!";

        txtDashboardWelcome.setText(greeting);
    }

    private void openProfile() {
        if (!canInteract()) {
            return;
        }

        if (getActivity() instanceof MainActivity) {
            MainActivity mainActivity =
                    (MainActivity) getActivity();

            mainActivity.navigateToTab(R.id.nav_profile);
        }
    }

    private void refreshCurrentLocation() {
        updateCurrentLocation(true);
    }

    private boolean canUseLocationUi() {
        return canInteract() && isResumed() && !isHidden()
                && txtCurrentLocation != null
                && txtLocationDescription != null;
    }

    private boolean hasFineLocationPermission() {
        return isAdded() && ContextCompat.checkSelfPermission(
                requireContext(), Manifest.permission.ACCESS_FINE_LOCATION
        ) == PackageManager.PERMISSION_GRANTED;
    }

    private boolean hasLocationPermission() {
        return isAdded() && (hasFineLocationPermission()
                || ContextCompat.checkSelfPermission(
                requireContext(), Manifest.permission.ACCESS_COARSE_LOCATION
        ) == PackageManager.PERMISSION_GRANTED);
    }

    private boolean wasPermissionRequested() {
        return requireContext().getSharedPreferences(
                LOCATION_PREFS, Context.MODE_PRIVATE
        ).getBoolean(LOCATION_PERMISSION_ASKED, false);
    }

    private void requestLocationPermission() {
        if (permissionInProgress || !canUseLocationUi()) {
            return;
        }

        requireContext().getSharedPreferences(
                LOCATION_PREFS, Context.MODE_PRIVATE
        ).edit().putBoolean(LOCATION_PERMISSION_ASKED, true).apply();

        permissionInProgress = true;
        locationPermissionLauncher.launch(new String[]{
                Manifest.permission.ACCESS_FINE_LOCATION,
                Manifest.permission.ACCESS_COARSE_LOCATION
        });
    }

    private void updateCurrentLocation(boolean userInitiated) {
        if (!canUseLocationUi() || permissionInProgress) {
            return;
        }

        if (!hasLocationPermission()) {
            cancelLocationWork();
            setLocationStatus(
                    "Location unavailable",
                    "Allow location access to detect your current location."
            );

            boolean requested = wasPermissionRequested();
            if (!requested || (userInitiated &&
                    (shouldShowRequestPermissionRationale(Manifest.permission.ACCESS_FINE_LOCATION)
                            || shouldShowRequestPermissionRationale(
                            Manifest.permission.ACCESS_COARSE_LOCATION)))) {
                requestLocationPermission();
            } else if (userInitiated) {
                showLocationSettingsDialog(
                        "Location permission required",
                        "Allow location access in TravelMate app settings.",
                        new Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS,
                                Uri.fromParts("package",
                                        requireContext().getPackageName(), null))
                );
            }
            return;
        }

        if (userInitiated || locationListener == null) {
            startLocationRequest(userInitiated);
        }
    }

    @SuppressLint("MissingPermission")
    private void startLocationRequest(boolean userInitiated) {
        if (!canUseLocationUi() || !hasLocationPermission()) {
            return;
        }

        cancelLocationWork();
        locationManager = (LocationManager) requireContext()
                .getSystemService(Context.LOCATION_SERVICE);

        if (locationManager == null) {
            setLocationStatus(
                    "Location unavailable",
                    "Location services are not available on this device."
            );
            return;
        }

        boolean gpsEnabled = isProviderEnabled(LocationManager.GPS_PROVIDER);
        boolean networkEnabled = isProviderEnabled(LocationManager.NETWORK_PROVIDER);

        if (!gpsEnabled && !networkEnabled) {
            setLocationStatus(
                    "Location is turned off",
                    "Enable Location or tap refresh to open settings."
            );
            if (userInitiated) {
                showLocationSettingsDialog(
                        "Enable location",
                        "Turn on Location in your phone settings, then return to TravelMate.",
                        new Intent(Settings.ACTION_LOCATION_SOURCE_SETTINGS)
                );
            }
            return;
        }

        boolean useGps = gpsEnabled && hasFineLocationPermission();
        boolean useNetwork = networkEnabled;

        if (!useGps && !useNetwork) {
            setLocationStatus(
                    "Location unavailable",
                    "Enable network location or allow precise location, then try again."
            );
            if (userInitiated) {
                showLocationSettingsDialog(
                        "Location settings",
                        "Enable network location or allow precise location for TravelMate.",
                        new Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS,
                                Uri.fromParts("package",
                                        requireContext().getPackageName(), null))
                );
            }
            return;
        }

        setLocationStatus(
                "Detecting your location...",
                "Please wait while TravelMate obtains your location."
        );

        if (useGps) {
            rememberLastKnownLocation(LocationManager.GPS_PROVIDER);
        }
        if (useNetwork) {
            rememberLastKnownLocation(LocationManager.NETWORK_PROVIDER);
        }

        final int requestId = locationRequestId;

        locationListener = new LocationListener() {
            @Override
            public void onLocationChanged(@NonNull Location location) {
                if (!isCurrentRequest(requestId) || locationListener != this) {
                    return;
                }

                rememberLocation(location);
                if (isRecentLocation(location, FRESH_LOCATION_MS)) {
                    finishLocationRequest(location, false);
                }
            }

            @Override
            public void onProviderEnabled(@NonNull String provider) {
            }

            @Override
            public void onProviderDisabled(@NonNull String provider) {
            }

            @Override
            public void onStatusChanged(String provider, int status, Bundle extras) {
            }
        };

        boolean registered = false;
        if (useGps) {
            registered = registerLocationProvider(LocationManager.GPS_PROVIDER);
        }
        if (useNetwork) {
            registered = registerLocationProvider(LocationManager.NETWORK_PROVIDER)
                    || registered;
        }

        if (!registered) {
            stopLocationUpdates();
            if (isRecentLocation(cachedLocation, MAX_CACHED_LOCATION_MS)) {
                finishLocationRequest(cachedLocation, true);
            } else {
                setLocationStatus(
                        "Location unavailable",
                        "Unable to access location services. Tap refresh to retry."
                );
            }
            return;
        }

        locationTimeout = () -> {
            if (!isCurrentRequest(requestId) || locationListener == null) {
                return;
            }

            if (isRecentLocation(cachedLocation, MAX_CACHED_LOCATION_MS)) {
                finishLocationRequest(cachedLocation, true);
            } else {
                stopLocationUpdates();
                setLocationStatus(
                        "Location unavailable",
                        "No location fix yet. Move near an open area or tap refresh."
                );
            }
        };
        locationHandler.postDelayed(locationTimeout, LOCATION_TIMEOUT_MS);
    }

    private boolean isProviderEnabled(String provider) {
        try {
            return locationManager != null
                    && locationManager.isProviderEnabled(provider);
        } catch (IllegalArgumentException | SecurityException exception) {
            return false;
        }
    }

    @SuppressLint("MissingPermission")
    private boolean registerLocationProvider(String provider) {
        if (locationManager == null || !hasLocationPermission()) {
            return false;
        }

        try {
            locationManager.requestLocationUpdates(
                    provider,
                    1000L,
                    0f,
                    locationListener,
                    Looper.getMainLooper()
            );
            return true;
        } catch (IllegalArgumentException | SecurityException exception) {
            return false;
        }
    }

    @SuppressLint("MissingPermission")
    private void rememberLastKnownLocation(String provider) {
        if (locationManager == null || !hasLocationPermission()) {
            return;
        }

        try {
            rememberLocation(locationManager.getLastKnownLocation(provider));
        } catch (IllegalArgumentException | SecurityException ignored) {
        }
    }

    private void rememberLocation(@Nullable Location location) {
        if (!isRecentLocation(location, MAX_CACHED_LOCATION_MS)) {
            return;
        }

        if (cachedLocation == null || location.getElapsedRealtimeNanos()
                >= cachedLocation.getElapsedRealtimeNanos()) {
            cachedLocation = new Location(location);
        }
    }

    private boolean isRecentLocation(@Nullable Location location, long maxAgeMs) {
        if (location == null) {
            return false;
        }

        long ageMs = (SystemClock.elapsedRealtimeNanos()
                - location.getElapsedRealtimeNanos()) / 1000000L;

        return ageMs >= 0 && ageMs <= maxAgeMs;
    }

    private void finishLocationRequest(@NonNull Location location, boolean lastKnown) {
        stopLocationUpdates();
        if (!canUseLocationUi() || !hasLocationPermission()) {
            return;
        }

        final Location result = new Location(location);
        final int requestId = locationRequestId;
        final boolean approximate = !hasFineLocationPermission()
                || (result.hasAccuracy() && result.getAccuracy() > 1000f);

        final String status;
        if (lastKnown) {
            status = approximate
                    ? "Last known approximate location"
                    : "Last known location. Tap refresh to update.";
        } else {
            status = approximate
                    ? "Approximate location detected"
                    : "Location detected";
        }

        String coordinates = String.format(
                Locale.US,
                approximate ? "%.3f, %.3f" : "%.4f, %.4f",
                result.getLatitude(),
                result.getLongitude()
        );

        setLocationStatus(coordinates, status);

        final Context appContext = requireContext().getApplicationContext();

        if (!Geocoder.isPresent()) {
            return;
        }

        geocoderTask = geocoderExecutor.submit(() -> {
            String placeName = reverseGeocode(appContext, result);
            if (placeName == null || Thread.currentThread().isInterrupted()) {
                return;
            }

            locationHandler.post(() -> {
                if (isCurrentRequest(requestId) && hasLocationPermission()) {
                    setLocationStatus(placeName, status);
                }
            });
        });
    }

    @Nullable
    @SuppressWarnings("deprecation")
    private String reverseGeocode(Context context, Location location) {
        try {
            Geocoder geocoder = new Geocoder(context, Locale.getDefault());
            List<Address> addresses = geocoder.getFromLocation(
                    location.getLatitude(), location.getLongitude(), 1);

            if (addresses == null || addresses.isEmpty()) {
                return null;
            }

            Address address = addresses.get(0);
            String city = firstNonBlank(
                    address.getLocality(),
                    address.getSubAdminArea(),
                    address.getAdminArea()
            );
            String state = address.getAdminArea();

            if (city != null && state != null
                    && !city.equalsIgnoreCase(state)) {
                return city + ", " + state;
            }

            return firstNonBlank(city, address.getCountryName());
        } catch (Exception exception) {
            return null;
        }
    }

    @Nullable
    private String firstNonBlank(String... values) {
        for (String value : values) {
            if (value != null && !value.trim().isEmpty()) {
                return value.trim();
            }
        }
        return null;
    }

    private boolean isCurrentRequest(int requestId) {
        return requestId == locationRequestId && canUseLocationUi();
    }

    private void setLocationStatus(String location, String description) {
        if (!canUseLocationUi()) {
            return;
        }
        txtCurrentLocation.setText(location);
        txtLocationDescription.setText(description);
    }

    private void stopLocationUpdates() {
        if (locationTimeout != null) {
            locationHandler.removeCallbacks(locationTimeout);
            locationTimeout = null;
        }

        if (locationManager != null && locationListener != null) {
            try {
                locationManager.removeUpdates(locationListener);
            } catch (SecurityException ignored) {
            }
        }

        locationListener = null;
        locationManager = null;
    }

    private void cancelLocationWork() {
        locationRequestId++;
        stopLocationUpdates();
        if (geocoderTask != null) {
            geocoderTask.cancel(true);
            geocoderTask = null;
        }
        locationHandler.removeCallbacksAndMessages(null);
        cachedLocation = null;
    }

    private void showLocationSettingsDialog(
            String title, String message, Intent settingsIntent
    ) {
        if (!canUseLocationUi()
                || (activeDialog != null && activeDialog.isShowing())) {
            return;
        }

        activeDialog = new MaterialAlertDialogBuilder(requireContext())
                .setTitle(title)
                .setMessage(message)
                .setNegativeButton(android.R.string.cancel, null)
                .setPositiveButton("Open settings", (dialog, which) -> {
                    if (canInteract()) {
                        try {
                            startActivity(settingsIntent);
                        } catch (android.content.ActivityNotFoundException exception) {
                            setLocationStatus(
                                    "Location unavailable",
                                    "Open your phone settings to enable location."
                            );
                        }
                    }
                })
                .create();

        activeDialog.setOnDismissListener(dialog -> activeDialog = null);
        activeDialog.show();
    }

    private void openSmartNavigation() {
        openFeatureActivity(
                SmartNavigationActivity.class
        );
    }

    private void openCameraTranslator() {
        openFeatureActivity(
                CameraTranslatorActivity.class
        );
    }

    private void openVoiceTranslator() {
        openFeatureActivity(
                VoiceTranslatorActivity.class
        );
    }

    private void openQiblahFinder() {
        openFeatureActivity(
                QiblahFinderActivity.class
        );
    }

    private void openCurrencyConverter() {
        openFeatureActivity(
                CurrencyConverterActivity.class
        );
    }

    private void openMyJourney() {
        if (!canInteract()) {
            return;
        }

        if (getActivity() instanceof MainActivity) {
            MainActivity mainActivity =
                    (MainActivity) getActivity();

            mainActivity.navigateToTab(R.id.nav_trips);
        }
    }

    private void openFeatureActivity(
            @NonNull Class<?> activityClass
    ) {
        if (!canInteract()) {
            return;
        }

        Intent intent = new Intent(
                requireContext(),
                activityClass
        );

        startActivity(intent);
    }

    private boolean canInteract() {
        return isAdded()
                && getView() != null
                && getActivity() != null
                && !getActivity().isFinishing()
                && !getActivity().isDestroyed();
    }

    @Override
    public void onResume() {
        super.onResume();
        updatePersonalizedGreeting();
        updateCurrentLocation(false);
    }

    @Override
    public void onPause() {
        cancelLocationWork();
        super.onPause();
    }

    @Override
    public void onHiddenChanged(boolean hidden) {
        super.onHiddenChanged(hidden);

        if (!hidden) {
            updatePersonalizedGreeting();
            updateCurrentLocation(false);
        } else {
            cancelLocationWork();
        }
    }

    private void clearClickListeners() {
        View[] clickableViews = {
                btnDashboardProfile,
                btnRefreshLocation,
                cardSmartNavigation,
                cardCameraTranslator,
                cardVoiceTranslator,
                cardQiblahFinder,
                cardCurrencyConverter,
                cardMyJourney
        };

        for (View view : clickableViews) {
            if (view != null) {
                view.setOnClickListener(null);
            }
        }
    }

    @Override
    public void onDestroyView() {
        cancelLocationWork();
        if (activeDialog != null) {
            activeDialog.setOnDismissListener(null);
            activeDialog.dismiss();
            activeDialog = null;
        }

        clearClickListeners();

        txtDashboardWelcome = null;
        txtCurrentLocation = null;
        txtLocationDescription = null;

        btnDashboardProfile = null;
        btnRefreshLocation = null;

        cardSmartNavigation = null;
        cardCameraTranslator = null;
        cardVoiceTranslator = null;
        cardQiblahFinder = null;
        cardCurrencyConverter = null;
        cardMyJourney = null;

        firebaseAuth = null;

        super.onDestroyView();
    }
    @Override
    public void onDestroy() {
        cancelLocationWork();
        geocoderExecutor.shutdownNow();
        super.onDestroy();
    }
}
