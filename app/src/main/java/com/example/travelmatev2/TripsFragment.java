package com.example.travelmatev2;

import android.app.DatePickerDialog;
import android.content.Context;
import android.graphics.Color;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.view.LayoutInflater;
import android.view.View;
import android.view.WindowManager;
import android.view.inputmethod.InputMethodManager;
import android.widget.ImageButton;
import android.widget.TextView;
import android.widget.Toast;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.appcompat.app.AlertDialog;
import androidx.core.content.ContextCompat;
import androidx.core.view.ViewCompat;
import androidx.fragment.app.Fragment;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import com.google.android.gms.tasks.Task;
import com.google.android.material.button.MaterialButton;
import com.google.android.material.dialog.MaterialAlertDialogBuilder;
import com.google.android.material.textfield.TextInputEditText;
import com.google.android.material.textfield.TextInputLayout;
import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.firestore.ListenerRegistration;

import java.util.ArrayList;
import java.util.Calendar;
import java.util.List;
import java.util.Locale;

public class TripsFragment extends Fragment
        implements TripAdapter.OnTripActionListener {

    private static final long WRITE_WAIT_TIMEOUT = 5000L;
    private static final long STATUS_REFRESH_INTERVAL = 60000L;

    private final Handler mainHandler =
            new Handler(Looper.getMainLooper());

    private final List<Trip> currentTrips =
            new ArrayList<>();

    private TripRepository repository;
    private TripAdapter tripAdapter;
    private FirebaseAuth firebaseAuth;

    private ListenerRegistration tripsRegistration;
    private FirebaseAuth.AuthStateListener authStateListener;

    private String observedUserId;

    private int listenerGeneration;
    private int viewGeneration;

    private boolean hasLoadedTrips;
    private boolean fromCache;
    private boolean hasPendingWrites;
    private boolean operationInProgress;
    private boolean observing;

    private TextView txtTotalTrips;
    private TextView txtUpcomingTrips;
    private TextView txtOngoingTrips;
    private TextView txtCompletedTrips;
    private TextView txtTripsCount;

    private TextView txtTripsSyncStatus;
    private TextView txtTripsSyncDescription;
    private TextView txtTripsOfflineTitle;
    private TextView txtTripsOfflineDescription;
    private TextView txtTripsError;
    private TextView txtTripsEmptyTitle;
    private TextView txtTripsEmptyDescription;

    private View viewTripsSyncIndicator;
    private View layoutTripsLoading;
    private View layoutTripsEmpty;
    private View layoutTripsOffline;
    private View layoutTripsError;

    private MaterialButton btnAddTrip;
    private MaterialButton btnCreateFirstTrip;
    private MaterialButton btnRetryTrips;

    private ImageButton btnRefreshTrips;
    private RecyclerView recyclerViewTrips;

    private AlertDialog activeDialog;
    private DatePickerDialog activeDatePicker;

    private final Runnable statusRefreshRunnable =
            new Runnable() {

                @Override
                public void run() {

                    if (!canInteract() || !observing) {
                        return;
                    }

                    updateTripStatistics();

                    if (tripAdapter != null) {
                        tripAdapter.refreshTripStatuses();
                    }

                    mainHandler.postDelayed(
                            this,
                            STATUS_REFRESH_INTERVAL
                    );
                }
            };

    public TripsFragment() {
        super(R.layout.fragment_trips);
    }

    @Override
    public void onViewCreated(
            @NonNull View view,
            @Nullable Bundle savedInstanceState) {

        super.onViewCreated(view, savedInstanceState);

        viewGeneration++;

        repository = TripRepository.getInstance();
        firebaseAuth = FirebaseAuth.getInstance();

        initialiseViews(view);
        configureRecyclerView();
        configureAccessibility(view);
        configureClickListeners();

        resetTripData();
        showLoadingState();
        updateActionAvailability();
    }

    private void initialiseViews(@NonNull View view) {

        txtTotalTrips = view.findViewById(
                R.id.txtTotalTrips
        );

        txtUpcomingTrips = view.findViewById(
                R.id.txtUpcomingTrips
        );

        txtOngoingTrips = view.findViewById(
                R.id.txtOngoingTrips
        );

        txtCompletedTrips = view.findViewById(
                R.id.txtCompletedTrips
        );

        txtTripsCount = view.findViewById(
                R.id.txtTripsCount
        );

        txtTripsSyncStatus = view.findViewById(
                R.id.txtTripsSyncStatus
        );

        txtTripsSyncDescription = view.findViewById(
                R.id.txtTripsSyncDescription
        );

        txtTripsOfflineTitle = view.findViewById(
                R.id.txtTripsOfflineTitle
        );

        txtTripsOfflineDescription = view.findViewById(
                R.id.txtTripsOfflineDescription
        );

        txtTripsError = view.findViewById(
                R.id.txtTripsError
        );

        txtTripsEmptyTitle = view.findViewById(
                R.id.txtTripsEmptyTitle
        );

        txtTripsEmptyDescription = view.findViewById(
                R.id.txtTripsEmptyDescription
        );

        viewTripsSyncIndicator = view.findViewById(
                R.id.viewTripsSyncIndicator
        );

        layoutTripsLoading = view.findViewById(
                R.id.layoutTripsLoading
        );

        layoutTripsEmpty = view.findViewById(
                R.id.layoutTripsEmpty
        );

        layoutTripsOffline = view.findViewById(
                R.id.layoutTripsOffline
        );

        layoutTripsError = view.findViewById(
                R.id.layoutTripsError
        );

        btnAddTrip = view.findViewById(
                R.id.btnAddTrip
        );

        btnCreateFirstTrip = view.findViewById(
                R.id.btnCreateFirstTrip
        );

        btnRetryTrips = view.findViewById(
                R.id.btnRetryTrips
        );

        btnRefreshTrips = view.findViewById(
                R.id.btnRefreshTrips
        );

        recyclerViewTrips = view.findViewById(
                R.id.recyclerViewTrips
        );
    }

    private void configureRecyclerView() {

        tripAdapter = new TripAdapter(this);

        recyclerViewTrips.setLayoutManager(
                new LinearLayoutManager(requireContext())
        );

        recyclerViewTrips.setHasFixedSize(false);
        recyclerViewTrips.setNestedScrollingEnabled(false);
        recyclerViewTrips.setAdapter(tripAdapter);
    }

    private void configureAccessibility(
            @NonNull View view) {

        int[] headingIds = {
                R.id.txtTripsTitle,
                R.id.txtTripsOverviewHeading,
                R.id.txtTripsListHeading,
                R.id.txtTripsInformationHeading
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

        txtTripsSyncStatus.setAccessibilityLiveRegion(
                View.ACCESSIBILITY_LIVE_REGION_POLITE
        );

        txtTripsError.setAccessibilityLiveRegion(
                View.ACCESSIBILITY_LIVE_REGION_ASSERTIVE
        );
    }

    private void configureClickListeners() {

        btnAddTrip.setOnClickListener(
                view -> showTripDialog(null)
        );

        btnCreateFirstTrip.setOnClickListener(
                view -> showTripDialog(null)
        );

        btnRefreshTrips.setOnClickListener(
                view -> refreshTrips()
        );

        btnRetryTrips.setOnClickListener(
                view -> refreshTrips()
        );
    }

    @Override
    public void onResume() {

        super.onResume();

        if (!canInteract()) {
            return;
        }

        registerAuthListener();
        startObservingTrips(false);

        updateTripStatistics();

        if (tripAdapter != null) {
            tripAdapter.refreshTripStatuses();
        }

        mainHandler.removeCallbacks(
                statusRefreshRunnable
        );

        mainHandler.postDelayed(
                statusRefreshRunnable,
                STATUS_REFRESH_INTERVAL
        );
    }

    @Override
    public void onPause() {

        stopObservingTrips();
        unregisterAuthListener();

        mainHandler.removeCallbacks(
                statusRefreshRunnable
        );

        dismissActiveDialogs();

        super.onPause();
    }

    private void registerAuthListener() {

        if (firebaseAuth == null
                || authStateListener != null) {

            return;
        }

        authStateListener = auth -> {

            if (!canInteract()) {
                return;
            }

            String userId =
                    repository.getCurrentUserId();

            if (!sameUser(observedUserId, userId)) {

                stopObservingTrips();
                dismissActiveDialogs();

                resetTripData();

                observedUserId = userId;

                startObservingTrips(true);
            }
        };

        firebaseAuth.addAuthStateListener(
                authStateListener
        );
    }

    private void unregisterAuthListener() {

        if (firebaseAuth != null
                && authStateListener != null) {

            firebaseAuth.removeAuthStateListener(
                    authStateListener
            );
        }

        authStateListener = null;
    }

    private void startObservingTrips(
            boolean forceRefresh) {

        if (!canInteract() || repository == null) {
            return;
        }

        String userId =
                repository.getCurrentUserId();

        if (userId == null) {

            stopObservingTrips();
            resetTripData();

            observedUserId = null;

            showSignedOutState();

            return;
        }

        if (!sameUser(observedUserId, userId)) {

            stopObservingTrips();
            resetTripData();

            observedUserId = userId;
        }

        if (observing && !forceRefresh) {
            return;
        }

        stopObservingTrips();

        observing = true;

        if (!hasLoadedTrips) {
            showLoadingState();
        }

        updateActionAvailability();

        final int generation =
                ++listenerGeneration;

        final String expectedUserId = userId;

        tripsRegistration = repository.observeTrips(
                new TripRepository.TripsListener() {

                    @Override
                    public void onTripsChanged(
                            @NonNull List<Trip> trips,
                            boolean cached,
                            boolean pendingWrites) {

                        if (!isValidListener(
                                generation,
                                expectedUserId)) {

                            return;
                        }

                        currentTrips.clear();

                        for (Trip trip : trips) {

                            if (trip != null) {
                                currentTrips.add(trip);
                            }
                        }

                        fromCache = cached;
                        hasPendingWrites = pendingWrites;
                        hasLoadedTrips = true;

                        tripAdapter.submitTrips(
                                currentTrips
                        );

                        updateTripStatistics();
                        updateSyncStatus();
                        renderTripContent();
                        updateActionAvailability();
                    }

                    @Override
                    public void onError(
                            @NonNull String message) {

                        if (!isValidListener(
                                generation,
                                expectedUserId)) {

                            return;
                        }

                        stopObservingTrips();

                        showErrorState(message);
                        updateActionAvailability();
                    }
                }
        );
    }

    private boolean isValidListener(
            int generation,
            @NonNull String userId) {

        return canInteract()
                && observing
                && generation == listenerGeneration
                && isCurrentUser(userId);
    }

    private void stopObservingTrips() {

        listenerGeneration++;

        observing = false;

        if (tripsRegistration != null) {

            tripsRegistration.remove();

            tripsRegistration = null;
        }
    }

    private void refreshTrips() {

        if (!canInteract()) {
            return;
        }

        if (!repository.isSignedIn()) {

            showSignedOutState();

            return;
        }

        if (!hasLoadedTrips) {
            showLoadingState();
        } else {

            setSyncStatus(
                    "Refreshing trips",
                    "Checking for updated travel records...",
                    R.color.dashboard_warning
            );
        }

        startObservingTrips(true);
    }

    private void resetTripData() {

        currentTrips.clear();

        hasLoadedTrips = false;
        fromCache = false;
        hasPendingWrites = false;

        if (tripAdapter != null) {
            tripAdapter.submitTrips(null);
        }

        updateTripStatistics();
    }

    private void updateTripStatistics() {

        if (txtTotalTrips == null
                || repository == null) {

            return;
        }

        int total = currentTrips.size();

        int upcoming = 0;
        int ongoing = 0;
        int completed = 0;

        String today = TripRepository.getTodayDate();

        for (Trip trip : currentTrips) {

            if (trip == null) {
                continue;
            }

            String departure =
                    trip.getDepartureDate();

            String returnDate =
                    trip.getReturnDate();

            if (!TripRepository.isValidDate(departure)
                    || !TripRepository.isValidDate(returnDate)
                    || departure.compareTo(returnDate) > 0) {

                continue;
            }

            switch (trip.getStatus(today)) {

                case "Upcoming":
                    upcoming++;
                    break;

                case "Ongoing":
                    ongoing++;
                    break;

                case "Completed":
                    completed++;
                    break;

                default:
                    break;
            }
        }

        setStatistic(
                txtTotalTrips,
                total,
                "Total trips"
        );

        setStatistic(
                txtUpcomingTrips,
                upcoming,
                "Upcoming trips"
        );

        setStatistic(
                txtOngoingTrips,
                ongoing,
                "Ongoing trips"
        );

        setStatistic(
                txtCompletedTrips,
                completed,
                "Completed trips"
        );

        txtTripsCount.setText(
                total == 1
                        ? "1 trip"
                        : total + " trips"
        );
    }

    private void setStatistic(
            @NonNull TextView view,
            int value,
            @NonNull String label) {

        String text = String.valueOf(value);

        if (!text.contentEquals(view.getText())) {
            view.setText(text);
        }

        view.setContentDescription(
                label + ": " + value
        );
    }

    private void showLoadingState() {

        if (!canInteract()) {
            return;
        }

        layoutTripsLoading.setVisibility(View.VISIBLE);
        layoutTripsEmpty.setVisibility(View.GONE);
        layoutTripsError.setVisibility(View.GONE);
        layoutTripsOffline.setVisibility(View.GONE);

        recyclerViewTrips.setVisibility(View.GONE);

        setSyncStatus(
                "Connecting to your account",
                "Retrieving your saved travel records...",
                R.color.dashboard_warning
        );
    }

    private void renderTripContent() {

        if (!canInteract()) {
            return;
        }

        layoutTripsLoading.setVisibility(View.GONE);
        layoutTripsError.setVisibility(View.GONE);

        if (currentTrips.isEmpty()) {

            recyclerViewTrips.setVisibility(View.GONE);
            layoutTripsEmpty.setVisibility(View.VISIBLE);

            if (fromCache) {

                txtTripsEmptyTitle.setText(
                        "No locally available trips"
                );

                txtTripsEmptyDescription.setText(
                        "Connect to the internet to check your saved travel records."
                );

            } else {

                txtTripsEmptyTitle.setText(
                        "Your adventure awaits"
                );

                txtTripsEmptyDescription.setText(
                        "Create your first trip and start planning your next adventure."
                );
            }

        } else {

            layoutTripsEmpty.setVisibility(View.GONE);
            recyclerViewTrips.setVisibility(View.VISIBLE);
        }
    }

    private void showSignedOutState() {

        if (!canInteract()) {
            return;
        }

        layoutTripsLoading.setVisibility(View.GONE);
        layoutTripsEmpty.setVisibility(View.GONE);
        layoutTripsOffline.setVisibility(View.GONE);
        recyclerViewTrips.setVisibility(View.GONE);

        layoutTripsError.setVisibility(View.VISIBLE);

        txtTripsError.setText(
                "Please sign in to access your personal travel records."
        );

        setSyncStatus(
                "Not signed in",
                "Your travel records are linked to your account.",
                R.color.dashboard_warning
        );

        updateActionAvailability();
    }

    private void showErrorState(
            @NonNull String message) {

        if (!canInteract()) {
            return;
        }

        layoutTripsLoading.setVisibility(View.GONE);
        layoutTripsEmpty.setVisibility(View.GONE);
        layoutTripsError.setVisibility(View.VISIBLE);
        layoutTripsOffline.setVisibility(View.GONE);

        txtTripsError.setText(message);

        recyclerViewTrips.setVisibility(
                currentTrips.isEmpty()
                        ? View.GONE
                        : View.VISIBLE
        );

        setSyncStatus(
                "Synchronization unavailable",
                "Refresh your travel records to try again.",
                R.color.dashboard_error
        );
    }

    private void updateSyncStatus() {

        if (!canInteract()) {
            return;
        }

        if (hasPendingWrites) {

            setSyncStatus(
                    "Changes pending",
                    "Waiting for confirmation from Cloud Firestore.",
                    R.color.dashboard_warning
            );

            layoutTripsOffline.setVisibility(View.VISIBLE);

            txtTripsOfflineTitle.setText(
                    "Synchronization Pending"
            );

            txtTripsOfflineDescription.setText(
                    "Your recent changes are awaiting server confirmation."
            );

        } else if (fromCache) {

            setSyncStatus(
                    "Showing cached records",
                    "Server synchronization is not yet confirmed.",
                    R.color.dashboard_warning
            );

            layoutTripsOffline.setVisibility(View.VISIBLE);

            txtTripsOfflineTitle.setText(
                    "Cached Travel Records"
            );

            txtTripsOfflineDescription.setText(
                    "Showing locally available trips. Connect to the internet to receive the latest updates."
            );

        } else {

            layoutTripsOffline.setVisibility(View.GONE);

            setSyncStatus(
                    "All trips synchronized",
                    "Your travel records are up to date.",
                    R.color.dashboard_success
            );
        }
    }

    private void setSyncStatus(
            @NonNull String title,
            @NonNull String description,
            int colorResource) {

        if (!canInteract()) {
            return;
        }

        int color = ContextCompat.getColor(
                requireContext(),
                colorResource
        );

        txtTripsSyncStatus.setText(title);
        txtTripsSyncStatus.setTextColor(color);

        txtTripsSyncDescription.setText(description);

        viewTripsSyncIndicator.setBackgroundColor(color);
    }

    private void updateActionAvailability() {

        if (!canInteract() || repository == null) {
            return;
        }

        boolean signedIn =
                repository.isSignedIn();

        boolean canModify = signedIn
                && observing
                && !operationInProgress
                && !hasPendingWrites;

        btnAddTrip.setEnabled(canModify);
        btnCreateFirstTrip.setEnabled(canModify);

        btnRefreshTrips.setEnabled(signedIn);
        btnRetryTrips.setEnabled(signedIn);

        if (tripAdapter != null) {

            tripAdapter.setActionsEnabled(
                    canModify
            );
        }
    }

    @Override
    public void onEditTrip(@NonNull Trip trip) {

        showTripDialog(trip);
    }

    @Override
    public void onDeleteTrip(@NonNull Trip trip) {

        if (!canModifyTrips()) {
            return;
        }

        showDeleteConfirmation(trip);
    }

    private boolean canModifyTrips() {

        if (!canInteract()
                || repository == null) {

            return false;
        }

        if (!repository.isSignedIn()) {

            showToast(
                    "Please sign in to manage your trips."
            );

            return false;
        }

        if (operationInProgress || hasPendingWrites) {

            showToast(
                    "Please wait for your previous changes to synchronize."
            );

            return false;
        }

        if (!observing
                || !isCurrentUser(observedUserId)) {

            showToast(
                    "Please refresh your travel records."
            );

            return false;
        }

        return true;
    }

    private void showTripDialog(
            @Nullable Trip existingTrip) {

        if (!canModifyTrips()) {
            return;
        }

        if (activeDialog != null
                && activeDialog.isShowing()) {

            return;
        }

        String userId =
                repository.getCurrentUserId();

        if (userId == null) {
            return;
        }

        View dialogView = LayoutInflater
                .from(requireContext())
                .inflate(
                        R.layout.dialog_trip,
                        null,
                        false
                );

        TripForm form = new TripForm(
                dialogView,
                existingTrip,
                userId
        );

        AlertDialog dialog =
                new MaterialAlertDialogBuilder(
                        requireContext()
                )
                        .setView(dialogView)
                        .setCancelable(true)
                        .create();

        form.dialog = dialog;

        activeDialog = dialog;

        configureTripForm(form);

        dialog.setOnDismissListener(ignored -> {

            if (activeDialog == dialog) {
                activeDialog = null;
            }

            if (activeDatePicker != null) {

                activeDatePicker.dismiss();

                activeDatePicker = null;
            }
        });

        dialog.show();

        if (dialog.getWindow() != null) {

            dialog.getWindow().setSoftInputMode(
                    WindowManager.LayoutParams
                            .SOFT_INPUT_ADJUST_RESIZE
                            | WindowManager.LayoutParams
                            .SOFT_INPUT_STATE_ALWAYS_HIDDEN
            );
        }
    }

    private void configureTripForm(
            @NonNull TripForm form) {

        boolean editMode =
                form.existingTrip != null;

        form.title.setText(
                editMode
                        ? "Edit Trip"
                        : "Add New Trip"
        );

        form.subtitle.setText(
                editMode
                        ? "Update your travel information."
                        : "Plan your next adventure."
        );

        form.btnSave.setText(
                editMode
                        ? "Update Trip"
                        : "Save Trip"
        );

        ViewCompat.setAccessibilityHeading(
                form.title,
                true
        );

        int[] headingIds = {
                R.id.txtTripDetailsHeading,
                R.id.txtTripDatesHeading,
                R.id.txtTripNotesHeading
        };

        for (int id : headingIds) {

            View heading =
                    form.root.findViewById(id);

            if (heading != null) {

                ViewCompat.setAccessibilityHeading(
                        heading,
                        true
                );
            }
        }

        if (editMode) {

            Trip trip = form.existingTrip;

            form.edtDestination.setText(
                    normalizeText(
                            trip.getDestination()
                    )
            );

            form.edtNotes.setText(
                    normalizeText(
                            trip.getNotes()
                    )
            );

            form.departureDate =
                    normalizeText(
                            trip.getDepartureDate()
                    );

            form.returnDate =
                    normalizeText(
                            trip.getReturnDate()
                    );

        } else {

            form.departureDate = "";
            form.returnDate = "";
        }

        updateFormDates(form);

        form.edtDeparture.setOnClickListener(
                view -> showDatePicker(form, true)
        );

        form.inputDeparture.setEndIconOnClickListener(
                view -> showDatePicker(form, true)
        );

        form.edtReturn.setOnClickListener(
                view -> showDatePicker(form, false)
        );

        form.inputReturn.setEndIconOnClickListener(
                view -> showDatePicker(form, false)
        );

        form.btnCancel.setOnClickListener(view -> {

            if (!form.saving
                    && form.dialog != null) {

                form.dialog.dismiss();
            }
        });

        form.btnSave.setOnClickListener(
                view -> saveTrip(form)
        );
    }

    private void showDatePicker(
            @NonNull TripForm form,
            boolean selectingDeparture) {

        if (!canInteract()
                || form.saving
                || form.dialog == null
                || !form.dialog.isShowing()
                || !isCurrentUser(form.userId)) {

            return;
        }

        if (activeDatePicker != null
                && activeDatePicker.isShowing()) {

            return;
        }

        hideKeyboard(form.root);

        Calendar selectedDate =
                Calendar.getInstance();

        String initialDate = selectingDeparture
                ? form.departureDate
                : form.returnDate;

        if (!TripRepository.isValidDate(initialDate)
                && !selectingDeparture) {

            initialDate = form.departureDate;
        }

        if (TripRepository.isValidDate(initialDate)) {

            String[] parts = initialDate.split("-");

            selectedDate.set(
                    Integer.parseInt(parts[0]),
                    Integer.parseInt(parts[1]) - 1,
                    Integer.parseInt(parts[2])
            );
        }

        DatePickerDialog picker =
                new DatePickerDialog(
                        requireContext(),
                        (datePicker, year, month, day) -> {

                            if (!canInteract()
                                    || form.dialog == null
                                    || !form.dialog.isShowing()
                                    || !isCurrentUser(form.userId)) {

                                return;
                            }

                            String value = String.format(
                                    Locale.US,
                                    "%04d-%02d-%02d",
                                    year,
                                    month + 1,
                                    day
                            );

                            if (selectingDeparture) {

                                form.departureDate = value;

                                if (TripRepository.isValidDate(
                                        form.returnDate)
                                        && form.returnDate
                                        .compareTo(value) < 0) {

                                    form.returnDate = "";
                                }

                            } else {

                                form.returnDate = value;
                            }

                            clearFormErrors(form);
                            updateFormDates(form);
                        },
                        selectedDate.get(Calendar.YEAR),
                        selectedDate.get(Calendar.MONTH),
                        selectedDate.get(Calendar.DAY_OF_MONTH)
                );

        if (!selectingDeparture
                && TripRepository.isValidDate(
                form.departureDate)) {

            String[] parts =
                    form.departureDate.split("-");

            Calendar minimum =
                    Calendar.getInstance();

            minimum.clear();

            minimum.set(
                    Integer.parseInt(parts[0]),
                    Integer.parseInt(parts[1]) - 1,
                    Integer.parseInt(parts[2]),
                    0,
                    0,
                    0
            );

            picker.getDatePicker().setMinDate(
                    minimum.getTimeInMillis()
            );
        }

        picker.setTitle(
                selectingDeparture
                        ? "Select departure date"
                        : "Select return date"
        );

        activeDatePicker = picker;

        picker.setOnDismissListener(ignored -> {

            if (activeDatePicker == picker) {
                activeDatePicker = null;
            }
        });

        picker.show();
    }

    private void updateFormDates(
            @NonNull TripForm form) {

        form.edtDeparture.setText(
                TripRepository.isValidDate(
                        form.departureDate
                )
                        ? TripAdapter.formatDisplayDate(
                        form.departureDate
                )
                        : ""
        );

        form.edtReturn.setText(
                TripRepository.isValidDate(
                        form.returnDate
                )
                        ? TripAdapter.formatDisplayDate(
                        form.returnDate
                )
                        : ""
        );

        long duration =
                TripAdapter.calculateDurationDays(
                        form.departureDate,
                        form.returnDate
                );

        form.duration.setText(
                duration > 0
                        ? TripAdapter.formatDuration(
                        form.departureDate,
                        form.returnDate
                )
                        : "—"
        );
    }

    private void saveTrip(@NonNull TripForm form) {

        if (form.saving
                || !canModifyTrips()
                || !isCurrentUser(form.userId)) {

            return;
        }

        clearFormErrors(form);

        String destination =
                readInput(form.edtDestination);

        String notes =
                readInput(form.edtNotes);

        Trip trip = new Trip(
                destination,
                form.departureDate,
                form.returnDate,
                notes
        );

        if (form.existingTrip != null) {

            trip.setTripId(
                    form.existingTrip.getTripId()
            );
        }

        if (!validateForm(form, trip)) {
            return;
        }

        hideKeyboard(form.root);

        form.saving = true;

        operationInProgress = true;

        setFormLoading(form, true);
        updateActionAvailability();

        boolean editMode =
                form.existingTrip != null;

        Task<?> task = editMode
                ? repository.updateTrip(trip)
                : repository.createTrip(trip);

        final int generation = viewGeneration;
        final String userId = form.userId;

        final Runnable timeout = () -> {

            if (!isValidOperation(
                    generation,
                    userId)
                    || task.isComplete()) {

                return;
            }

            if (form.dialog != null
                    && form.dialog.isShowing()) {

                form.dialog.dismiss();
            }

            showToast(
                    "Trip request submitted. Waiting for server confirmation."
            );
        };

        mainHandler.postDelayed(
                timeout,
                WRITE_WAIT_TIMEOUT
        );

        task.addOnCompleteListener(result -> {

            mainHandler.removeCallbacks(timeout);

            operationInProgress = false;

            if (!isValidOperation(
                    generation,
                    userId)) {

                if (canInteract()) {
                    updateActionAvailability();
                }

                return;
            }

            form.saving = false;

            boolean dialogVisible =
                    form.dialog != null
                            && form.dialog.isShowing();

            if (result.isSuccessful()) {

                if (dialogVisible) {
                    form.dialog.dismiss();
                }

                showToast(
                        editMode
                                ? "Trip updated successfully."
                                : "Trip saved successfully."
                );

            } else {

                String message =
                        TripRepository.getErrorMessage(
                                result.getException()
                        );

                if (dialogVisible) {

                    setFormLoading(form, false);
                    showFormError(form, message);

                } else {

                    showToast(message);
                }
            }

            updateActionAvailability();
        });
    }

    private boolean validateForm(
            @NonNull TripForm form,
            @NonNull Trip trip) {

        String destination =
                normalizeText(trip.getDestination());

        String notes =
                normalizeText(trip.getNotes());

        if (destination.isEmpty()) {

            form.inputDestination.setError(
                    "Please enter a destination."
            );

            form.edtDestination.requestFocus();

            return false;
        }

        if (destination.length()
                > TripRepository.MAX_DESTINATION_LENGTH) {

            form.inputDestination.setError(
                    "Maximum 100 characters."
            );

            return false;
        }

        if (!TripRepository.isValidDate(
                form.departureDate)) {

            form.inputDeparture.setError(
                    "Please select a departure date."
            );

            return false;
        }

        if (!TripRepository.isValidDate(
                form.returnDate)) {

            form.inputReturn.setError(
                    "Please select a return date."
            );

            return false;
        }

        if (form.departureDate
                .compareTo(form.returnDate) > 0) {

            form.inputReturn.setError(
                    "Return date cannot be before departure date."
            );

            return false;
        }

        if (notes.length()
                > TripRepository.MAX_NOTES_LENGTH) {

            form.inputNotes.setError(
                    "Maximum 2,000 characters."
            );

            return false;
        }

        String validationError =
                repository.validateTrip(trip);

        if (validationError != null) {

            showFormError(
                    form,
                    validationError
            );

            return false;
        }

        return true;
    }

    private void clearFormErrors(
            @NonNull TripForm form) {

        form.inputDestination.setError(null);
        form.inputDeparture.setError(null);
        form.inputReturn.setError(null);
        form.inputNotes.setError(null);

        form.errorContainer.setVisibility(View.GONE);
    }

    private void showFormError(
            @NonNull TripForm form,
            @NonNull String message) {

        form.errorMessage.setText(message);

        form.errorContainer.setVisibility(
                View.VISIBLE
        );
    }

    private void setFormLoading(
            @NonNull TripForm form,
            boolean loading) {

        form.loadingContainer.setVisibility(
                loading ? View.VISIBLE : View.GONE
        );

        form.inputDestination.setEnabled(!loading);
        form.inputDeparture.setEnabled(!loading);
        form.inputReturn.setEnabled(!loading);
        form.inputNotes.setEnabled(!loading);

        form.edtDeparture.setEnabled(!loading);
        form.edtReturn.setEnabled(!loading);

        form.btnSave.setEnabled(!loading);
        form.btnCancel.setEnabled(!loading);

        if (form.dialog != null) {

            form.dialog.setCancelable(!loading);

            form.dialog.setCanceledOnTouchOutside(
                    !loading
            );
        }
    }

    private void showDeleteConfirmation(
            @NonNull Trip trip) {

        if (!canModifyTrips()) {
            return;
        }

        if (activeDialog != null
                && activeDialog.isShowing()) {

            return;
        }

        String userId =
                repository.getCurrentUserId();

        String tripId = trip.getTripId();

        if (userId == null
                || tripId == null
                || tripId.isEmpty()) {

            showToast("Invalid trip information.");

            return;
        }

        String destination =
                normalizeText(
                        trip.getDestination()
                );

        if (destination.isEmpty()) {
            destination = "this destination";
        }

        AlertDialog dialog =
                new MaterialAlertDialogBuilder(
                        requireContext()
                )
                        .setTitle("Delete Trip")
                        .setMessage(
                                "Are you sure you want to delete your trip to "
                                        + destination
                                        + "? This action cannot be undone."
                        )
                        .setNegativeButton(
                                "Cancel",
                                (ignored, which) -> {
                                }
                        )
                        .setPositiveButton(
                                "Delete",
                                (ignored, which) ->
                                        deleteTrip(
                                                tripId,
                                                userId
                                        )
                        )
                        .create();

        activeDialog = dialog;

        dialog.setOnDismissListener(ignored -> {

            if (activeDialog == dialog) {
                activeDialog = null;
            }
        });

        dialog.show();

        dialog.getButton(
                AlertDialog.BUTTON_POSITIVE
        ).setTextColor(
                ContextCompat.getColor(
                        requireContext(),
                        R.color.dashboard_error
                )
        );
    }

    private void deleteTrip(
            @NonNull String tripId,
            @NonNull String userId) {

        if (!canModifyTrips()
                || !isCurrentUser(userId)) {

            return;
        }

        operationInProgress = true;

        updateActionAvailability();

        final int generation = viewGeneration;

        Task<Void> task =
                repository.deleteTrip(tripId);

        Runnable timeout = () -> {

            if (!isValidOperation(
                    generation,
                    userId)
                    || task.isComplete()) {

                return;
            }

            showToast(
                    "Delete request submitted. Waiting for server confirmation."
            );
        };

        mainHandler.postDelayed(
                timeout,
                WRITE_WAIT_TIMEOUT
        );

        task.addOnCompleteListener(result -> {

            mainHandler.removeCallbacks(timeout);

            operationInProgress = false;

            if (!isValidOperation(
                    generation,
                    userId)) {

                if (canInteract()) {
                    updateActionAvailability();
                }

                return;
            }

            if (result.isSuccessful()) {

                showToast(
                        "Trip deleted successfully."
                );

            } else {

                showToast(
                        TripRepository.getErrorMessage(
                                result.getException()
                        )
                );
            }

            updateActionAvailability();
        });
    }

    private boolean isValidOperation(
            int generation,
            @NonNull String userId) {

        return canInteract()
                && generation == viewGeneration
                && isCurrentUser(userId);
    }

    private boolean isCurrentUser(
            @Nullable String userId) {

        return repository != null
                && userId != null
                && userId.equals(
                repository.getCurrentUserId()
        );
    }

    private boolean sameUser(
            @Nullable String first,
            @Nullable String second) {

        if (first == null) {
            return second == null;
        }

        return first.equals(second);
    }

    @NonNull
    private String readInput(
            @NonNull TextInputEditText input) {

        return input.getText() == null
                ? ""
                : input.getText().toString().trim();
    }

    @NonNull
    private String normalizeText(
            @Nullable String value) {

        return value == null
                ? ""
                : value.trim();
    }

    private void hideKeyboard(
            @NonNull View view) {

        Context context = getContext();

        if (context == null) {
            return;
        }

        InputMethodManager manager =
                (InputMethodManager)
                        context.getSystemService(
                                Context.INPUT_METHOD_SERVICE
                        );

        if (manager != null) {

            manager.hideSoftInputFromWindow(
                    view.getWindowToken(),
                    0
            );
        }

        view.clearFocus();
    }

    private void showToast(
            @NonNull String message) {

        if (!canInteract()) {
            return;
        }

        Toast.makeText(
                requireContext(),
                message,
                Toast.LENGTH_SHORT
        ).show();
    }

    private boolean canInteract() {

        return isAdded()
                && getView() != null
                && getActivity() != null
                && !getActivity().isFinishing()
                && !getActivity().isDestroyed();
    }

    private void dismissActiveDialogs() {

        if (activeDatePicker != null) {

            activeDatePicker.dismiss();

            activeDatePicker = null;
        }

        if (activeDialog != null) {

            activeDialog.dismiss();

            activeDialog = null;
        }
    }

    @Override
    public void onDestroyView() {

        viewGeneration++;

        stopObservingTrips();
        unregisterAuthListener();
        dismissActiveDialogs();

        mainHandler.removeCallbacksAndMessages(null);

        if (btnAddTrip != null) {
            btnAddTrip.setOnClickListener(null);
        }

        if (btnCreateFirstTrip != null) {
            btnCreateFirstTrip.setOnClickListener(null);
        }

        if (btnRetryTrips != null) {
            btnRetryTrips.setOnClickListener(null);
        }

        if (btnRefreshTrips != null) {
            btnRefreshTrips.setOnClickListener(null);
        }

        if (recyclerViewTrips != null) {
            recyclerViewTrips.setAdapter(null);
        }

        currentTrips.clear();

        tripAdapter = null;
        recyclerViewTrips = null;

        txtTotalTrips = null;
        txtUpcomingTrips = null;
        txtOngoingTrips = null;
        txtCompletedTrips = null;
        txtTripsCount = null;

        txtTripsSyncStatus = null;
        txtTripsSyncDescription = null;
        txtTripsOfflineTitle = null;
        txtTripsOfflineDescription = null;
        txtTripsError = null;
        txtTripsEmptyTitle = null;
        txtTripsEmptyDescription = null;

        viewTripsSyncIndicator = null;
        layoutTripsLoading = null;
        layoutTripsEmpty = null;
        layoutTripsOffline = null;
        layoutTripsError = null;

        btnAddTrip = null;
        btnCreateFirstTrip = null;
        btnRetryTrips = null;
        btnRefreshTrips = null;

        observedUserId = null;

        hasLoadedTrips = false;
        fromCache = false;
        hasPendingWrites = false;

        repository = null;
        firebaseAuth = null;

        super.onDestroyView();
    }

    private static final class TripForm {

        final View root;

        final Trip existingTrip;
        final String userId;

        final TextView title;
        final TextView subtitle;
        final TextView duration;
        final TextView errorMessage;

        final TextInputLayout inputDestination;
        final TextInputLayout inputDeparture;
        final TextInputLayout inputReturn;
        final TextInputLayout inputNotes;

        final TextInputEditText edtDestination;
        final TextInputEditText edtDeparture;
        final TextInputEditText edtReturn;
        final TextInputEditText edtNotes;

        final MaterialButton btnSave;
        final MaterialButton btnCancel;

        final View errorContainer;
        final View loadingContainer;

        String departureDate = "";
        String returnDate = "";

        boolean saving;

        AlertDialog dialog;

        TripForm(
                @NonNull View root,
                @Nullable Trip existingTrip,
                @NonNull String userId) {

            this.root = root;
            this.existingTrip = existingTrip;
            this.userId = userId;

            title = root.findViewById(
                    R.id.txtTripDialogTitle
            );

            subtitle = root.findViewById(
                    R.id.txtTripDialogSubtitle
            );

            duration = root.findViewById(
                    R.id.txtTripDialogDuration
            );

            errorMessage = root.findViewById(
                    R.id.txtTripDialogError
            );

            inputDestination = root.findViewById(
                    R.id.inputTripDestination
            );

            inputDeparture = root.findViewById(
                    R.id.inputTripDepartureDate
            );

            inputReturn = root.findViewById(
                    R.id.inputTripReturnDate
            );

            inputNotes = root.findViewById(
                    R.id.inputTripNotes
            );

            edtDestination = root.findViewById(
                    R.id.edtTripDestination
            );

            edtDeparture = root.findViewById(
                    R.id.edtTripDepartureDate
            );

            edtReturn = root.findViewById(
                    R.id.edtTripReturnDate
            );

            edtNotes = root.findViewById(
                    R.id.edtTripNotes
            );

            btnSave = root.findViewById(
                    R.id.btnSaveTrip
            );

            btnCancel = root.findViewById(
                    R.id.btnCancelTrip
            );

            errorContainer = root.findViewById(
                    R.id.layoutTripDialogError
            );

            loadingContainer = root.findViewById(
                    R.id.layoutTripDialogLoading
            );
        }
    }
}
