package com.example.travelmatev2;

import android.content.Context;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.core.content.ContextCompat;
import androidx.core.view.ViewCompat;
import androidx.recyclerview.widget.DiffUtil;
import androidx.recyclerview.widget.ListAdapter;
import androidx.recyclerview.widget.RecyclerView;

import com.google.android.material.button.MaterialButton;

import java.text.ParsePosition;
import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Date;
import java.util.List;
import java.util.Locale;
import java.util.Objects;
import java.util.TimeZone;
import java.util.concurrent.TimeUnit;

public final class TripAdapter
        extends ListAdapter<Trip, TripAdapter.TripViewHolder> {

    public interface OnTripActionListener {

        void onEditTrip(@NonNull Trip trip);

        void onDeleteTrip(@NonNull Trip trip);
    }

    private final OnTripActionListener actionListener;

    private boolean actionsEnabled = true;

    private static final DiffUtil.ItemCallback<Trip> DIFF_CALLBACK =
            new DiffUtil.ItemCallback<Trip>() {

                @Override
                public boolean areItemsTheSame(
                        @NonNull Trip oldItem,
                        @NonNull Trip newItem) {

                    String oldId = oldItem.getTripId();
                    String newId = newItem.getTripId();

                    if (oldId == null || newId == null) {
                        return oldItem == newItem;
                    }

                    return oldId.equals(newId);
                }

                @Override
                public boolean areContentsTheSame(
                        @NonNull Trip oldItem,
                        @NonNull Trip newItem) {

                    return Objects.equals(
                            oldItem.getDestination(),
                            newItem.getDestination()
                    ) && Objects.equals(
                            oldItem.getDepartureDate(),
                            newItem.getDepartureDate()
                    ) && Objects.equals(
                            oldItem.getReturnDate(),
                            newItem.getReturnDate()
                    ) && Objects.equals(
                            oldItem.getNotes(),
                            newItem.getNotes()
                    ) && Objects.equals(
                            oldItem.getCreatedAt(),
                            newItem.getCreatedAt()
                    ) && Objects.equals(
                            oldItem.getUpdatedAt(),
                            newItem.getUpdatedAt()
                    );
                }
            };

    public TripAdapter(
            @NonNull OnTripActionListener actionListener) {

        super(DIFF_CALLBACK);

        this.actionListener = actionListener;
    }

    public void submitTrips(@Nullable List<Trip> trips) {

        List<Trip> safeTrips = new ArrayList<>();

        if (trips != null) {

            for (Trip trip : trips) {

                if (trip != null) {
                    safeTrips.add(copyTrip(trip));
                }
            }
        }

        submitList(safeTrips);
    }

    @NonNull
    private Trip copyTrip(@NonNull Trip source) {

        Trip copy = new Trip(
                source.getDestination(),
                source.getDepartureDate(),
                source.getReturnDate(),
                source.getNotes()
        );

        copy.setTripId(source.getTripId());
        copy.setCreatedAt(source.getCreatedAt());
        copy.setUpdatedAt(source.getUpdatedAt());

        return copy;
    }

    public void setActionsEnabled(boolean enabled) {

        if (actionsEnabled == enabled) {
            return;
        }

        actionsEnabled = enabled;

        if (getItemCount() > 0) {
            notifyItemRangeChanged(0, getItemCount());
        }
    }

    public void refreshTripStatuses() {

        if (getItemCount() > 0) {
            notifyItemRangeChanged(0, getItemCount());
        }
    }

    @NonNull
    @Override
    public TripViewHolder onCreateViewHolder(
            @NonNull ViewGroup parent,
            int viewType) {

        View view = LayoutInflater
                .from(parent.getContext())
                .inflate(
                        R.layout.item_trip,
                        parent,
                        false
                );

        return new TripViewHolder(view);
    }

    @Override
    public void onBindViewHolder(
            @NonNull TripViewHolder holder,
            int position) {

        holder.bind(getItem(position));
    }

    @Override
    public void onViewRecycled(
            @NonNull TripViewHolder holder) {

        holder.clear();

        super.onViewRecycled(holder);
    }

    public final class TripViewHolder
            extends RecyclerView.ViewHolder {

        private final TextView txtDestination;
        private final TextView txtStatus;
        private final TextView txtDepartureDate;
        private final TextView txtReturnDate;
        private final TextView txtDuration;
        private final TextView txtNotes;

        private final View statusIndicator;
        private final View layoutNotes;

        private final MaterialButton btnEdit;
        private final MaterialButton btnDelete;

        public TripViewHolder(@NonNull View itemView) {

            super(itemView);

            txtDestination = itemView.findViewById(
                    R.id.txtTripDestination
            );

            txtStatus = itemView.findViewById(
                    R.id.txtTripStatus
            );

            txtDepartureDate = itemView.findViewById(
                    R.id.txtTripDepartureDate
            );

            txtReturnDate = itemView.findViewById(
                    R.id.txtTripReturnDate
            );

            txtDuration = itemView.findViewById(
                    R.id.txtTripDuration
            );

            txtNotes = itemView.findViewById(
                    R.id.txtTripNotes
            );

            statusIndicator = itemView.findViewById(
                    R.id.viewTripStatusIndicator
            );

            layoutNotes = itemView.findViewById(
                    R.id.layoutTripNotes
            );

            btnEdit = itemView.findViewById(
                    R.id.btnEditTrip
            );

            btnDelete = itemView.findViewById(
                    R.id.btnDeleteTrip
            );

            ViewCompat.setAccessibilityHeading(
                    txtDestination,
                    true
            );
        }

        private void bind(@NonNull Trip trip) {

            Context context = itemView.getContext();

            String destination = normalizeText(
                    trip.getDestination()
            );

            if (destination.isEmpty()) {
                destination = "Unknown destination";
            }

            String departure = normalizeText(
                    trip.getDepartureDate()
            );

            String returnDate = normalizeText(
                    trip.getReturnDate()
            );

            String notes = normalizeText(
                    trip.getNotes()
            );

            String formattedDeparture =
                    formatDisplayDate(departure);

            String formattedReturn =
                    formatDisplayDate(returnDate);

            String duration = formatDuration(
                    departure,
                    returnDate
            );

            String status = resolveTripStatus(
                    trip,
                    departure,
                    returnDate
            );

            txtDestination.setText(destination);
            txtDepartureDate.setText(formattedDeparture);
            txtReturnDate.setText(formattedReturn);
            txtDuration.setText(duration);
            txtStatus.setText(status);

            int statusColor = resolveStatusColor(
                    context,
                    status
            );

            txtStatus.setTextColor(statusColor);

            statusIndicator.setBackgroundColor(
                    statusColor
            );

            if (notes.isEmpty()) {

                txtNotes.setText("");
                layoutNotes.setVisibility(View.GONE);

            } else {

                txtNotes.setText(notes);
                layoutNotes.setVisibility(View.VISIBLE);
            }

            boolean canModify = actionsEnabled
                    && isValidTripId(trip.getTripId());

            btnEdit.setEnabled(canModify);
            btnDelete.setEnabled(canModify);

            configureAccessibility(
                    destination,
                    status,
                    formattedDeparture,
                    formattedReturn,
                    duration
            );

            btnEdit.setOnClickListener(
                    view -> dispatchEdit()
            );

            btnDelete.setOnClickListener(
                    view -> dispatchDelete()
            );
        }

        private void dispatchEdit() {

            int position = getBindingAdapterPosition();

            if (!actionsEnabled
                    || position == RecyclerView.NO_POSITION) {

                return;
            }

            Trip trip = getItem(position);

            if (isValidTripId(trip.getTripId())) {
                actionListener.onEditTrip(copyTrip(trip));
            }
        }

        private void dispatchDelete() {

            int position = getBindingAdapterPosition();

            if (!actionsEnabled
                    || position == RecyclerView.NO_POSITION) {

                return;
            }

            Trip trip = getItem(position);

            if (isValidTripId(trip.getTripId())) {
                actionListener.onDeleteTrip(copyTrip(trip));
            }
        }

        private void configureAccessibility(
                @NonNull String destination,
                @NonNull String status,
                @NonNull String departure,
                @NonNull String returnDate,
                @NonNull String duration) {

            txtStatus.setContentDescription(
                    "Trip status: " + status
            );

            txtDepartureDate.setContentDescription(
                    "Departure date: " + departure
            );

            txtReturnDate.setContentDescription(
                    "Return date: " + returnDate
            );

            txtDuration.setContentDescription(
                    "Travel duration: " + duration
            );

            btnEdit.setContentDescription(
                    "Edit trip to " + destination
            );

            btnDelete.setContentDescription(
                    "Delete trip to " + destination
            );
        }

        private void clear() {

            btnEdit.setOnClickListener(null);
            btnDelete.setOnClickListener(null);

            btnEdit.setEnabled(false);
            btnDelete.setEnabled(false);

            btnEdit.setContentDescription(null);
            btnDelete.setContentDescription(null);

            txtDestination.setText("");
            txtStatus.setText("");
            txtDepartureDate.setText("");
            txtReturnDate.setText("");
            txtDuration.setText("");
            txtNotes.setText("");

            txtStatus.setContentDescription(null);
            txtDepartureDate.setContentDescription(null);
            txtReturnDate.setContentDescription(null);
            txtDuration.setContentDescription(null);

            layoutNotes.setVisibility(View.GONE);
        }
    }

    @NonNull
    private static String resolveTripStatus(
            @NonNull Trip trip,
            @NonNull String departure,
            @NonNull String returnDate) {

        if (!TripRepository.isValidDate(departure)
                || !TripRepository.isValidDate(returnDate)
                || departure.compareTo(returnDate) > 0) {

            return "Unknown";
        }

        return trip.getStatus(
                TripRepository.getTodayDate()
        );
    }

    private static int resolveStatusColor(
            @NonNull Context context,
            @NonNull String status) {

        int colorResource;

        switch (status) {

            case "Upcoming":
                colorResource = R.color.dashboard_info;
                break;

            case "Ongoing":
                colorResource = R.color.dashboard_warning;
                break;

            case "Completed":
                colorResource = R.color.dashboard_success;
                break;

            default:
                colorResource = R.color.dashboard_text_muted;
                break;
        }

        return ContextCompat.getColor(
                context,
                colorResource
        );
    }

    @NonNull
    public static String formatDisplayDate(
            @Nullable String value) {

        Date date = parseUtcDate(value);

        if (date == null) {
            return "Not available";
        }

        SimpleDateFormat formatter =
                new SimpleDateFormat(
                        "dd MMM yyyy",
                        Locale.ENGLISH
                );

        formatter.setTimeZone(
                TimeZone.getTimeZone("UTC")
        );

        return formatter.format(date);
    }

    public static long calculateDurationDays(
            @Nullable String departure,
            @Nullable String returnDate) {

        Date start = parseUtcDate(departure);
        Date end = parseUtcDate(returnDate);

        if (start == null
                || end == null
                || end.before(start)) {

            return 0;
        }

        long difference =
                end.getTime() - start.getTime();

        return TimeUnit.MILLISECONDS.toDays(
                difference
        ) + 1;
    }

    @NonNull
    public static String formatDuration(
            @Nullable String departure,
            @Nullable String returnDate) {

        long days = calculateDurationDays(
                departure,
                returnDate
        );

        if (days <= 0) {
            return "Not available";
        }

        if (days == 1) {
            return "1 day";
        }

        return String.format(
                Locale.ENGLISH,
                "%,d days",
                days
        );
    }

    @Nullable
    private static Date parseUtcDate(
            @Nullable String value) {

        if (value == null) {
            return null;
        }

        String normalized = value.trim();

        if (!normalized.matches(
                "[0-9]{4}-[0-9]{2}-[0-9]{2}"
        ) || normalized.startsWith("0000")) {

            return null;
        }

        SimpleDateFormat formatter =
                new SimpleDateFormat(
                        "yyyy-MM-dd",
                        Locale.US
                );

        formatter.setLenient(false);

        formatter.setTimeZone(
                TimeZone.getTimeZone("UTC")
        );

        ParsePosition position = new ParsePosition(0);

        Date date = formatter.parse(
                normalized,
                position
        );

        if (date == null
                || position.getIndex()
                != normalized.length()) {

            return null;
        }

        return date;
    }

    private static boolean isValidTripId(
            @Nullable String tripId) {

        return tripId != null
                && tripId.matches("[A-Za-z0-9]{20}");
    }

    @NonNull
    private static String normalizeText(
            @Nullable String value) {

        return value == null
                ? ""
                : value.trim();
    }
}
