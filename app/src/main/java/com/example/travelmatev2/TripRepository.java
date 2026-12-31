package com.example.travelmatev2;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;

import com.google.android.gms.tasks.Task;
import com.google.android.gms.tasks.Tasks;
import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.auth.FirebaseUser;
import com.google.firebase.firestore.CollectionReference;
import com.google.firebase.firestore.DocumentReference;
import com.google.firebase.firestore.DocumentSnapshot;
import com.google.firebase.firestore.FieldValue;
import com.google.firebase.firestore.FirebaseFirestore;
import com.google.firebase.firestore.FirebaseFirestoreException;
import com.google.firebase.firestore.ListenerRegistration;
import com.google.firebase.firestore.MetadataChanges;
import com.google.firebase.firestore.Query;

import java.text.ParsePosition;
import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Collections;
import java.util.Date;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;

public final class TripRepository {

    public static final int MAX_DESTINATION_LENGTH = 100;
    public static final int MAX_NOTES_LENGTH = 2000;

    private static final String COLLECTION_USERS = "users";
    private static final String COLLECTION_TRIPS = "trips";

    private final FirebaseAuth firebaseAuth;
    private final FirebaseFirestore firestore;

    private static class InstanceHolder {
        private static final TripRepository INSTANCE =
                new TripRepository();
    }

    private TripRepository() {
        firebaseAuth = FirebaseAuth.getInstance();
        firestore = FirebaseFirestore.getInstance();
    }

    public static TripRepository getInstance() {
        return InstanceHolder.INSTANCE;
    }

    public interface TripsListener {

        void onTripsChanged(
                @NonNull List<Trip> trips,
                boolean fromCache,
                boolean hasPendingWrites
        );

        void onError(@NonNull String message);
    }

    public boolean isSignedIn() {
        return firebaseAuth.getCurrentUser() != null;
    }

    @Nullable
    public String getCurrentUserId() {

        FirebaseUser user = firebaseAuth.getCurrentUser();

        return user != null ? user.getUid() : null;
    }

    private boolean isCurrentUser(@NonNull String userId) {

        FirebaseUser user = firebaseAuth.getCurrentUser();

        return user != null
                && userId.equals(user.getUid());
    }

    private CollectionReference getTripsCollection(
            @NonNull String userId) {

        return firestore.collection(COLLECTION_USERS)
                .document(userId)
                .collection(COLLECTION_TRIPS);
    }

    private Query getTripsQuery(@NonNull String userId) {

        return getTripsCollection(userId)
                .orderBy(
                        "departureDate",
                        Query.Direction.ASCENDING
                );
    }

    @NonNull
    public Task<String> createTrip(@NonNull Trip trip) {

        String userId = getCurrentUserId();

        if (userId == null) {
            return authenticationRequired();
        }

        String validationError = validateTrip(trip);

        if (validationError != null) {
            return Tasks.forException(
                    new IllegalArgumentException(validationError)
            );
        }

        DocumentReference document =
                getTripsCollection(userId).document();

        Map<String, Object> data = buildTripData(trip);

        data.put("createdAt", FieldValue.serverTimestamp());
        data.put("updatedAt", FieldValue.serverTimestamp());

        return document.set(data)
                .continueWithTask(task -> {

                    if (!task.isSuccessful()) {
                        return Tasks.forException(
                                getTaskException(task)
                        );
                    }

                    if (!isCurrentUser(userId)) {
                        return authenticationRequired();
                    }

                    return Tasks.forResult(document.getId());
                });
    }

    @NonNull
    public Task<Trip> getTrip(@NonNull String tripId) {

        String userId = getCurrentUserId();

        if (userId == null) {
            return authenticationRequired();
        }

        if (!isValidTripId(tripId)) {
            return invalidTripId();
        }

        return getTripsCollection(userId)
                .document(tripId)
                .get()
                .continueWithTask(task -> {

                    if (!task.isSuccessful()) {
                        return Tasks.forException(
                                getTaskException(task)
                        );
                    }

                    if (!isCurrentUser(userId)) {
                        return authenticationRequired();
                    }

                    DocumentSnapshot document = task.getResult();

                    if (document == null || !document.exists()) {
                        return Tasks.forException(
                                new IllegalStateException(
                                        "Trip not found."
                                )
                        );
                    }

                    Trip trip = document.toObject(Trip.class);

                    if (trip == null) {
                        return Tasks.forException(
                                new IllegalStateException(
                                        "Unable to read trip information."
                                )
                        );
                    }

                    trip.setTripId(document.getId());

                    return Tasks.forResult(trip);
                });
    }

    @NonNull
    public Task<List<Trip>> getTrips() {

        String userId = getCurrentUserId();

        if (userId == null) {
            return authenticationRequired();
        }

        return getTripsQuery(userId)
                .get()
                .continueWithTask(task -> {

                    if (!task.isSuccessful()) {
                        return Tasks.forException(
                                getTaskException(task)
                        );
                    }

                    if (!isCurrentUser(userId)) {
                        return authenticationRequired();
                    }

                    List<Trip> trips = new ArrayList<>();

                    for (DocumentSnapshot document :
                            task.getResult().getDocuments()) {

                        Trip trip = document.toObject(Trip.class);

                        if (trip != null) {
                            trip.setTripId(document.getId());
                            trips.add(trip);
                        }
                    }

                    return Tasks.forResult(
                            Collections.unmodifiableList(trips)
                    );
                });
    }

    @NonNull
    public Task<Void> updateTrip(@NonNull Trip trip) {

        String userId = getCurrentUserId();

        if (userId == null) {
            return authenticationRequired();
        }

        String tripId = trip.getTripId();

        if (!isValidTripId(tripId)) {
            return invalidTripId();
        }

        String validationError = validateTrip(trip);

        if (validationError != null) {
            return Tasks.forException(
                    new IllegalArgumentException(validationError)
            );
        }

        Map<String, Object> data = buildTripData(trip);

        data.put("updatedAt", FieldValue.serverTimestamp());

        return getTripsCollection(userId)
                .document(tripId)
                .update(data)
                .continueWithTask(task -> {

                    if (!task.isSuccessful()) {
                        return Tasks.forException(
                                getTaskException(task)
                        );
                    }

                    if (!isCurrentUser(userId)) {
                        return authenticationRequired();
                    }

                    return Tasks.<Void>forResult(null);
                });
    }

    @NonNull
    public Task<Void> deleteTrip(@NonNull String tripId) {

        String userId = getCurrentUserId();

        if (userId == null) {
            return authenticationRequired();
        }

        if (!isValidTripId(tripId)) {
            return invalidTripId();
        }

        return getTripsCollection(userId)
                .document(tripId)
                .delete()
                .continueWithTask(task -> {

                    if (!task.isSuccessful()) {
                        return Tasks.forException(
                                getTaskException(task)
                        );
                    }

                    if (!isCurrentUser(userId)) {
                        return authenticationRequired();
                    }

                    return Tasks.<Void>forResult(null);
                });
    }

    @NonNull
    public ListenerRegistration observeTrips(
            @NonNull TripsListener listener) {

        String userId = getCurrentUserId();

        if (userId == null) {

            listener.onError(
                    "Please sign in to access your trips."
            );

            return () -> {};
        }

        return getTripsQuery(userId)
                .addSnapshotListener(
                        MetadataChanges.INCLUDE,
                        (snapshot, error) -> {

                            if (!isCurrentUser(userId)) {

                                listener.onError(
                                        "Your session has changed. Please sign in again."
                                );

                                return;
                            }

                            if (error != null) {

                                listener.onError(
                                        getErrorMessage(error)
                                );

                                return;
                            }

                            if (snapshot == null) {

                                listener.onError(
                                        "Unable to load your trips."
                                );

                                return;
                            }

                            List<Trip> trips = new ArrayList<>();

                            try {

                                for (DocumentSnapshot document :
                                        snapshot.getDocuments()) {

                                    Trip trip =
                                            document.toObject(Trip.class);

                                    if (trip != null) {

                                        trip.setTripId(
                                                document.getId()
                                        );

                                        trips.add(trip);
                                    }
                                }

                            } catch (RuntimeException exception) {

                                listener.onError(
                                        "Unable to read saved trip information."
                                );

                                return;
                            }

                            listener.onTripsChanged(
                                    Collections.unmodifiableList(trips),
                                    snapshot.getMetadata().isFromCache(),
                                    snapshot.getMetadata().hasPendingWrites()
                            );
                        }
                );
    }

    private Map<String, Object> buildTripData(
            @NonNull Trip trip) {

        Map<String, Object> data = new HashMap<>();

        data.put(
                "destination",
                normalizeText(trip.getDestination())
        );

        data.put(
                "departureDate",
                normalizeText(trip.getDepartureDate())
        );

        data.put(
                "returnDate",
                normalizeText(trip.getReturnDate())
        );

        data.put(
                "notes",
                normalizeText(trip.getNotes())
        );

        return data;
    }

    @Nullable
    public String validateTrip(@Nullable Trip trip) {

        if (trip == null) {
            return "Trip information is required.";
        }

        String destination =
                normalizeText(trip.getDestination());

        String departureDate =
                normalizeText(trip.getDepartureDate());

        String returnDate =
                normalizeText(trip.getReturnDate());

        String notes =
                normalizeText(trip.getNotes());

        if (destination.isEmpty()) {
            return "Please enter a destination.";
        }

        if (destination.length() > MAX_DESTINATION_LENGTH) {
            return "Destination must not exceed 100 characters.";
        }

        if (!isValidDate(departureDate)) {
            return "Please select a valid departure date.";
        }

        if (!isValidDate(returnDate)) {
            return "Please select a valid return date.";
        }

        if (departureDate.compareTo(returnDate) > 0) {
            return "Return date cannot be before departure date.";
        }

        if (notes.length() > MAX_NOTES_LENGTH) {
            return "Travel notes must not exceed 2,000 characters.";
        }

        return null;
    }

    public static boolean isValidDate(
            @Nullable String value) {

        if (value == null
                || !value.matches("[0-9]{4}-[0-9]{2}-[0-9]{2}")
                || value.startsWith("0000")) {

            return false;
        }

        SimpleDateFormat formatter =
                new SimpleDateFormat(
                        "yyyy-MM-dd",
                        Locale.US
                );

        formatter.setLenient(false);

        ParsePosition position = new ParsePosition(0);

        Date date = formatter.parse(value, position);

        return date != null
                && position.getIndex() == value.length();
    }

    @NonNull
    public static String getTodayDate() {

        SimpleDateFormat formatter =
                new SimpleDateFormat(
                        "yyyy-MM-dd",
                        Locale.US
                );

        return formatter.format(new Date());
    }

    public int countUpcomingTrips(
            @Nullable List<Trip> trips) {

        if (trips == null) {
            return 0;
        }

        String today = getTodayDate();

        int count = 0;

        for (Trip trip : trips) {

            if (trip != null && trip.isUpcoming(today)) {
                count++;
            }
        }

        return count;
    }

    public int countOngoingTrips(
            @Nullable List<Trip> trips) {

        if (trips == null) {
            return 0;
        }

        String today = getTodayDate();

        int count = 0;

        for (Trip trip : trips) {

            if (trip != null && trip.isOngoing(today)) {
                count++;
            }
        }

        return count;
    }

    public int countCompletedTrips(
            @Nullable List<Trip> trips) {

        if (trips == null) {
            return 0;
        }

        String today = getTodayDate();

        int count = 0;

        for (Trip trip : trips) {

            if (trip != null && trip.isCompleted(today)) {
                count++;
            }
        }

        return count;
    }

    private boolean isValidTripId(
            @Nullable String tripId) {

        return tripId != null
                && tripId.matches("[A-Za-z0-9]{20}");
    }

    @NonNull
    private String normalizeText(
            @Nullable String value) {

        return value == null ? "" : value.trim();
    }

    @NonNull
    private static <T> Task<T> authenticationRequired() {

        return Tasks.forException(
                new IllegalStateException(
                        "Please sign in to access your trips."
                )
        );
    }

    @NonNull
    private static <T> Task<T> invalidTripId() {

        return Tasks.forException(
                new IllegalArgumentException(
                        "Invalid trip information."
                )
        );
    }

    @NonNull
    private static Exception getTaskException(
            @NonNull Task<?> task) {

        Exception exception = task.getException();

        return exception != null
                ? exception
                : new IllegalStateException(
                "Unable to complete the request."
        );
    }

    @NonNull
    public static String getErrorMessage(
            @Nullable Exception exception) {

        if (exception instanceof FirebaseFirestoreException) {

            FirebaseFirestoreException firestoreException =
                    (FirebaseFirestoreException) exception;

            switch (firestoreException.getCode()) {

                case PERMISSION_DENIED:
                    return "You do not have permission to access this trip.";

                case UNAUTHENTICATED:
                    return "Please sign in again to continue.";

                case UNAVAILABLE:
                    return "Unable to connect. Please check your internet connection.";

                case DEADLINE_EXCEEDED:
                    return "The request timed out. Please try again.";

                case NOT_FOUND:
                    return "The selected trip could not be found.";

                case RESOURCE_EXHAUSTED:
                    return "The service is temporarily busy. Please try again later.";

                case ABORTED:
                    return "The operation was interrupted. Please try again.";

                case CANCELLED:
                    return "The operation was cancelled.";

                case INVALID_ARGUMENT:
                    return "Please check your trip information.";

                default:
                    return "Unable to complete the request. Please try again.";
            }
        }

        if (exception instanceof IllegalArgumentException
                || exception instanceof IllegalStateException) {

            String message = exception.getMessage();

            if (message != null && !message.trim().isEmpty()) {
                return message;
            }
        }

        return "Something went wrong. Please try again.";
    }
}
