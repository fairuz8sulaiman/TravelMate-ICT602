package com.example.travelmatev2;

import android.content.Context;
import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.Paint;
import android.graphics.Path;
import android.graphics.Typeface;
import android.util.AttributeSet;
import android.view.View;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;

/**
 * TravelMate - Premium Qiblah Compass View
 * ICT602 Group Project
 * JAVON GROUP
 *
 * FT-04B - Custom Compass Component
 *
 * Responsibilities:
 * 1. Draw a premium digital compass.
 * 2. Display cardinal and intercardinal directions.
 * 3. Rotate the compass using true device heading.
 * 4. Display the relative Qiblah direction.
 * 5. Provide visual alignment feedback.
 * 6. Handle unavailable sensor and location data.
 */
public class QiblahCompassView extends View {

    // ==========================================
    // PREMIUM COLOUR PALETTE
    // ==========================================

    private static final int COLOR_BACKGROUND =
            Color.parseColor("#172338");

    private static final int COLOR_NAVY =
            Color.parseColor("#101827");

    private static final int COLOR_GOLD =
            Color.parseColor("#D4AF37");

    private static final int COLOR_LIGHT_GOLD =
            Color.parseColor("#FFE7A0");

    private static final int COLOR_DARK_GOLD =
            Color.parseColor("#A67C2D");

    private static final int COLOR_WHITE =
            Color.parseColor("#F8FAFC");

    private static final int COLOR_MUTED =
            Color.parseColor("#94A3B8");

    private static final int COLOR_BORDER =
            Color.parseColor("#35445A");

    private static final int COLOR_SECONDARY =
            Color.parseColor("#64748B");

    private static final int COLOR_SUCCESS =
            Color.parseColor("#4ADE80");

    // ==========================================
    // COMPASS CONFIGURATION
    // ==========================================

    private static final float ALIGNMENT_THRESHOLD = 5f;

    private static final float HEADING_SMOOTHING = 0.18f;

    private static final String[] DIRECTIONS = {
            "N", "NE", "E", "SE",
            "S", "SW", "W", "NW"
    };

    // ==========================================
    // DRAWING COMPONENTS
    // ==========================================

    private final Paint paint =
            new Paint(Paint.ANTI_ALIAS_FLAG);

    private final Path path = new Path();

    // ==========================================
    // COMPASS STATE
    // ==========================================

    private float deviceHeading = 0f;

    private float qiblahBearing = 0f;

    private boolean headingAvailable = false;

    private boolean qiblahAvailable = false;

    private boolean sensorReliable = false;

    // ==========================================
    // CONSTRUCTORS
    // ==========================================

    public QiblahCompassView(Context context) {
        super(context);
        initialise();
    }

    public QiblahCompassView(
            Context context,
            @Nullable AttributeSet attrs) {

        super(context, attrs);
        initialise();
    }

    public QiblahCompassView(
            Context context,
            @Nullable AttributeSet attrs,
            int defStyleAttr) {

        super(context, attrs, defStyleAttr);
        initialise();
    }

    // ==========================================
    // INITIALISATION
    // ==========================================

    private void initialise() {

        paint.setStrokeCap(Paint.Cap.ROUND);
        paint.setStrokeJoin(Paint.Join.ROUND);

        setImportantForAccessibility(
                IMPORTANT_FOR_ACCESSIBILITY_YES
        );

        updateAccessibilityDescription();
    }

    // ==========================================
    // UPDATE DEVICE HEADING
    // ==========================================

    /**
     * Receives true-north heading in degrees.
     * Must be called on the main thread.
     */
    public void setDeviceHeading(float heading) {

        if (Float.isNaN(heading)
                || Float.isInfinite(heading)) {

            clearDeviceHeading();
            return;
        }

        float normalizedHeading =
                normalizeAngle(heading);

        if (!headingAvailable) {

            deviceHeading = normalizedHeading;

        } else {

            float difference = shortestAngle(
                    normalizedHeading - deviceHeading
            );

            deviceHeading = normalizeAngle(
                    deviceHeading
                            + difference * HEADING_SMOOTHING
            );
        }

        headingAvailable = true;

        postInvalidateOnAnimation();
    }

    // ==========================================
    // UPDATE QIBLAH BEARING
    // ==========================================

    /**
     * Receives Qiblah bearing relative to true north.
     */
    public void setQiblahBearing(float bearing) {

        if (Float.isNaN(bearing)
                || Float.isInfinite(bearing)) {

            clearQiblahBearing();
            return;
        }

        qiblahBearing = normalizeAngle(bearing);

        qiblahAvailable = true;

        updateAccessibilityDescription();

        postInvalidateOnAnimation();
    }

    // ==========================================
    // SENSOR ACCURACY
    // ==========================================

    public void setSensorReliable(boolean reliable) {

        if (sensorReliable == reliable) {
            return;
        }

        sensorReliable = reliable;

        updateAccessibilityDescription();

        postInvalidateOnAnimation();
    }

    // ==========================================
    // CLEAR UNAVAILABLE HEADING
    // ==========================================

    public void clearDeviceHeading() {

        headingAvailable = false;

        sensorReliable = false;

        deviceHeading = 0f;

        updateAccessibilityDescription();

        invalidate();
    }

    // ==========================================
    // CLEAR UNAVAILABLE QIBLAH
    // ==========================================

    public void clearQiblahBearing() {

        qiblahAvailable = false;

        qiblahBearing = 0f;

        updateAccessibilityDescription();

        invalidate();
    }

    // ==========================================
    // RESET COMPASS
    // ==========================================

    public void resetCompass() {

        deviceHeading = 0f;

        qiblahBearing = 0f;

        headingAvailable = false;

        qiblahAvailable = false;

        sensorReliable = false;

        updateAccessibilityDescription();

        invalidate();
    }

    // ==========================================
    // PUBLIC STATE GETTERS
    // ==========================================

    public float getDeviceHeading() {
        return deviceHeading;
    }

    public float getQiblahBearing() {
        return qiblahBearing;
    }

    public boolean hasDeviceHeading() {
        return headingAvailable;
    }

    public boolean hasQiblahBearing() {
        return qiblahAvailable;
    }

    public float getRelativeQiblahAngle() {

        if (!headingAvailable || !qiblahAvailable) {
            return Float.NaN;
        }

        return shortestAngle(
                qiblahBearing - deviceHeading
        );
    }

    public boolean isFacingQiblah() {

        if (!headingAvailable
                || !qiblahAvailable
                || !sensorReliable) {

            return false;
        }

        return Math.abs(getRelativeQiblahAngle())
                <= ALIGNMENT_THRESHOLD;
    }

    // ==========================================
    // VIEW MEASUREMENT
    // ==========================================

    @Override
    protected void onMeasure(
            int widthMeasureSpec,
            int heightMeasureSpec) {

        int desiredSize = Math.round(
                320f * getResources()
                        .getDisplayMetrics().density
        );

        int desiredWidth = desiredSize
                + getPaddingLeft()
                + getPaddingRight();

        int desiredHeight = desiredSize
                + getPaddingTop()
                + getPaddingBottom();

        int width = resolveSize(
                desiredWidth,
                widthMeasureSpec
        );

        int height = resolveSize(
                desiredHeight,
                heightMeasureSpec
        );

        setMeasuredDimension(width, height);
    }

    // ==========================================
    // MAIN DRAWING METHOD
    // ==========================================

    @Override
    protected void onDraw(@NonNull Canvas canvas) {

        super.onDraw(canvas);

        float availableWidth =
                getWidth()
                        - getPaddingLeft()
                        - getPaddingRight();

        float availableHeight =
                getHeight()
                        - getPaddingTop()
                        - getPaddingBottom();

        float size = Math.min(
                availableWidth,
                availableHeight
        );

        if (size <= 0f) {
            return;
        }

        float centerX =
                getPaddingLeft() + availableWidth / 2f;

        float centerY =
                getPaddingTop() + availableHeight / 2f;

        float radius = size * 0.44f;

        drawCompassBackground(
                canvas,
                centerX,
                centerY,
                radius
        );

        drawCompassScale(
                canvas,
                centerX,
                centerY,
                radius
        );

        drawDirectionLabels(
                canvas,
                centerX,
                centerY,
                radius
        );

        drawHeadingMarker(
                canvas,
                centerX,
                centerY,
                radius
        );

        if (headingAvailable && qiblahAvailable) {

            drawQiblahNeedle(
                    canvas,
                    centerX,
                    centerY,
                    radius
            );

        } else {

            drawWaitingState(
                    canvas,
                    centerX,
                    centerY,
                    radius
            );
        }

        drawCompassBranding(
                canvas,
                centerX,
                centerY,
                radius
        );
    }

    // ==========================================
    // DRAW PREMIUM BACKGROUND
    // ==========================================

    private void drawCompassBackground(
            Canvas canvas,
            float cx,
            float cy,
            float radius) {

        // Main compass surface.

        paint.setStyle(Paint.Style.FILL);
        paint.setColor(COLOR_BACKGROUND);

        canvas.drawCircle(
                cx,
                cy,
                radius,
                paint
        );

        // Outer gold or green border.

        paint.setStyle(Paint.Style.STROKE);

        paint.setStrokeWidth(radius * 0.016f);

        paint.setColor(
                isFacingQiblah()
                        ? COLOR_SUCCESS
                        : COLOR_GOLD
        );

        canvas.drawCircle(
                cx,
                cy,
                radius,
                paint
        );

        // Inner decorative ring.

        paint.setColor(COLOR_BORDER);

        paint.setStrokeWidth(radius * 0.008f);

        canvas.drawCircle(
                cx,
                cy,
                radius * 0.80f,
                paint
        );

        // Centre decorative ring.

        paint.setColor(COLOR_BORDER);

        paint.setStrokeWidth(radius * 0.005f);

        canvas.drawCircle(
                cx,
                cy,
                radius * 0.53f,
                paint
        );

        paint.setStyle(Paint.Style.FILL);
    }

    // ==========================================
    // DRAW ROTATING COMPASS SCALE
    // ==========================================

    private void drawCompassScale(
            Canvas canvas,
            float cx,
            float cy,
            float radius) {

        canvas.save();

        canvas.rotate(
                -deviceHeading,
                cx,
                cy
        );

        for (int angle = 0;
             angle < 360;
             angle += 5) {

            boolean cardinal =
                    angle % 90 == 0;

            boolean major =
                    angle % 30 == 0;

            float outerRadius =
                    radius * 0.95f;

            float innerRadius;

            if (cardinal) {

                innerRadius = radius * 0.83f;

                paint.setColor(COLOR_GOLD);

                paint.setStrokeWidth(
                        radius * 0.018f
                );

            } else if (major) {

                innerRadius = radius * 0.87f;

                paint.setColor(COLOR_MUTED);

                paint.setStrokeWidth(
                        radius * 0.012f
                );

            } else {

                innerRadius = radius * 0.91f;

                paint.setColor(COLOR_SECONDARY);

                paint.setStrokeWidth(
                        radius * 0.006f
                );
            }

            double radians =
                    Math.toRadians(angle);

            float startX = cx + (float)
                    (Math.sin(radians) * innerRadius);

            float startY = cy - (float)
                    (Math.cos(radians) * innerRadius);

            float endX = cx + (float)
                    (Math.sin(radians) * outerRadius);

            float endY = cy - (float)
                    (Math.cos(radians) * outerRadius);

            canvas.drawLine(
                    startX,
                    startY,
                    endX,
                    endY,
                    paint
            );
        }

        canvas.restore();
    }

    // ==========================================
    // DRAW DIRECTION LABELS
    // ==========================================

    private void drawDirectionLabels(
            Canvas canvas,
            float cx,
            float cy,
            float radius) {

        paint.setStyle(Paint.Style.FILL);

        paint.setTextAlign(Paint.Align.CENTER);

        for (int i = 0;
             i < DIRECTIONS.length;
             i++) {

            boolean cardinal = i % 2 == 0;

            float angle =
                    i * 45f - deviceHeading;

            double radians =
                    Math.toRadians(angle);

            float labelRadius =
                    radius * 0.70f;

            float x = cx + (float)
                    (Math.sin(radians) * labelRadius);

            float y = cy - (float)
                    (Math.cos(radians) * labelRadius);

            paint.setTypeface(
                    cardinal
                            ? Typeface.DEFAULT_BOLD
                            : Typeface.DEFAULT
            );

            paint.setTextSize(
                    cardinal
                            ? radius * 0.13f
                            : radius * 0.085f
            );

            paint.setColor(
                    i == 0
                            ? COLOR_GOLD
                            : cardinal
                            ? COLOR_WHITE
                            : COLOR_MUTED
            );

            float baseline = y
                    - (paint.ascent()
                    + paint.descent()) / 2f;

            canvas.drawText(
                    DIRECTIONS[i],
                    x,
                    baseline,
                    paint
            );
        }
    }

    // ==========================================
    // DRAW FIXED PHONE HEADING MARKER
    // ==========================================

    private void drawHeadingMarker(
            Canvas canvas,
            float cx,
            float cy,
            float radius) {

        paint.setStyle(Paint.Style.FILL);

        paint.setColor(
                isFacingQiblah()
                        ? COLOR_SUCCESS
                        : COLOR_WHITE
        );

        path.reset();

        path.moveTo(
                cx - radius * 0.045f,
                cy - radius * 1.075f
        );

        path.lineTo(
                cx + radius * 0.045f,
                cy - radius * 1.075f
        );

        path.lineTo(
                cx,
                cy - radius * 1.015f
        );

        path.close();

        canvas.drawPath(path, paint);
    }

    // ==========================================
    // DRAW LIVE QIBLAH NEEDLE
    // ==========================================

    private void drawQiblahNeedle(
            Canvas canvas,
            float cx,
            float cy,
            float radius) {

        float relativeAngle =
                getRelativeQiblahAngle();

        boolean aligned =
                isFacingQiblah();

        canvas.save();

        canvas.rotate(
                relativeAngle,
                cx,
                cy
        );

        paint.setStyle(Paint.Style.FILL);

        // Main forward needle.

        paint.setColor(
                aligned
                        ? COLOR_SUCCESS
                        : sensorReliable
                        ? COLOR_GOLD
                        : COLOR_MUTED
        );

        path.reset();

        path.moveTo(
                cx,
                cy - radius * 0.68f
        );

        path.lineTo(
                cx + radius * 0.15f,
                cy + radius * 0.12f
        );

        path.lineTo(
                cx,
                cy + radius * 0.035f
        );

        path.lineTo(
                cx - radius * 0.15f,
                cy + radius * 0.12f
        );

        path.close();

        canvas.drawPath(path, paint);

        // Premium needle highlight.

        paint.setColor(
                aligned
                        ? Color.parseColor("#BBF7D0")
                        : sensorReliable
                        ? COLOR_LIGHT_GOLD
                        : COLOR_WHITE
        );

        path.reset();

        path.moveTo(
                cx,
                cy - radius * 0.68f
        );

        path.lineTo(
                cx,
                cy + radius * 0.035f
        );

        path.lineTo(
                cx - radius * 0.15f,
                cy + radius * 0.12f
        );

        path.close();

        canvas.drawPath(path, paint);

        // Rear needle.

        paint.setColor(COLOR_SECONDARY);

        path.reset();

        path.moveTo(
                cx,
                cy + radius * 0.035f
        );

        path.lineTo(
                cx + radius * 0.105f,
                cy + radius * 0.49f
        );

        path.lineTo(
                cx,
                cy + radius * 0.39f
        );

        path.lineTo(
                cx - radius * 0.105f,
                cy + radius * 0.49f
        );

        path.close();

        canvas.drawPath(path, paint);

        canvas.restore();

        // Centre pivot.

        paint.setColor(COLOR_NAVY);

        canvas.drawCircle(
                cx,
                cy,
                radius * 0.075f,
                paint
        );

        paint.setColor(
                aligned
                        ? COLOR_SUCCESS
                        : COLOR_DARK_GOLD
        );

        canvas.drawCircle(
                cx,
                cy,
                radius * 0.052f,
                paint
        );

        paint.setColor(COLOR_LIGHT_GOLD);

        canvas.drawCircle(
                cx,
                cy,
                radius * 0.022f,
                paint
        );
    }

    // ==========================================
    // DRAW WAITING STATE
    // ==========================================

    private void drawWaitingState(
            Canvas canvas,
            float cx,
            float cy,
            float radius) {

        paint.setStyle(Paint.Style.FILL);

        paint.setColor(COLOR_NAVY);

        canvas.drawCircle(
                cx,
                cy,
                radius * 0.48f,
                paint
        );

        paint.setTextAlign(Paint.Align.CENTER);

        paint.setTypeface(Typeface.DEFAULT_BOLD);

        paint.setTextSize(radius * 0.10f);

        paint.setColor(COLOR_GOLD);

        String title;

        String subtitle;

        if (!qiblahAvailable) {

            title = "Waiting for";

            subtitle = "location";

        } else {

            title = "Waiting for";

            subtitle = "compass sensor";
        }

        canvas.drawText(
                title,
                cx,
                cy - radius * 0.045f,
                paint
        );

        paint.setColor(COLOR_MUTED);

        paint.setTypeface(Typeface.DEFAULT);

        paint.setTextSize(radius * 0.085f);

        canvas.drawText(
                subtitle,
                cx,
                cy + radius * 0.09f,
                paint
        );
    }

    // ==========================================
    // DRAW TRAVELMATE BRANDING
    // ==========================================

    private void drawCompassBranding(
            Canvas canvas,
            float cx,
            float cy,
            float radius) {

        paint.setStyle(Paint.Style.FILL);

        paint.setTextAlign(Paint.Align.CENTER);

        paint.setTypeface(Typeface.DEFAULT_BOLD);

        paint.setTextSize(radius * 0.075f);

        paint.setColor(COLOR_GOLD);

        canvas.drawText(
                "TRAVELMATE \u2022 QIBLAH",
                cx,
                cy + radius * 1.10f,
                paint
        );
    }

    // ==========================================
    // ACCESSIBILITY DESCRIPTION
    // ==========================================

    private void updateAccessibilityDescription() {

        if (!qiblahAvailable) {

            setContentDescription(
                    "Qiblah compass. Waiting for location."
            );

        } else if (!headingAvailable) {

            setContentDescription(
                    "Qiblah compass. Bearing "
                            + Math.round(qiblahBearing)
                            + " degrees. Waiting for compass sensor."
            );

        } else if (!sensorReliable) {

            setContentDescription(
                    "Qiblah compass. Sensor accuracy is low."
            );

        } else {

            setContentDescription(
                    "Qiblah compass. Bearing "
                            + Math.round(qiblahBearing)
                            + " degrees from true north."
            );
        }
    }

    // ==========================================
    // ANGLE UTILITIES
    // ==========================================

    private static float normalizeAngle(float angle) {

        return ((angle % 360f) + 360f) % 360f;
    }

    private static float shortestAngle(float angle) {

        return normalizeAngle(angle + 180f) - 180f;
    }
}
