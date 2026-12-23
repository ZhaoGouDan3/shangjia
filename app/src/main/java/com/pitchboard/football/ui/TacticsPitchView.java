package com.pitchboard.football.ui;

import android.content.Context;
import android.graphics.Bitmap;
import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.Paint;
import android.graphics.Path;
import android.graphics.PointF;
import android.graphics.RectF;
import android.util.AttributeSet;
import android.view.MotionEvent;
import android.view.View;

import androidx.annotation.Nullable;

import com.pitchboard.football.model.FormationPresets;
import com.pitchboard.football.model.FormationPresets.PlayerToken;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * Interactive custom football tactics pitch supporting player/ball drag-and-drop
 * and freehand tactical arrow drawing.
 */
public class TacticsPitchView extends View {

    private final Paint turfLightPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint turfDarkPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint linePaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint homePaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint awayPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint gkHomePaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint gkAwayPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint tokenBorderPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint avatarBgPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint avatarRingPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint avatarBitmapPaint = new Paint(Paint.ANTI_ALIAS_FLAG | Paint.FILTER_BITMAP_FLAG);
    private final Paint numberPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint labelPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint labelBgPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint yellowCardPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint redCardPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint cardStrokePaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint subUpPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint subDownPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint subTimePaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint goalCountPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint ballWhitePaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint ballDarkPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint strokePaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint arrowFillPaint = new Paint(Paint.ANTI_ALIAS_FLAG);

    private final List<PlayerToken> tokens = new ArrayList<>();
    private final Map<String, Bitmap> avatarBitmaps = new HashMap<>();
    private final List<List<PointF>> drawnStrokes = new ArrayList<>();
    private List<PointF> activeStroke = null;

    private float ballNx = 0.50f;
    private float ballNy = 0.50f;

    private boolean drawMode = false;
    private PlayerToken draggingToken = null;
    private boolean draggingBall = false;

    private final RectF pitchRect = new RectF();
    private float density;

    public TacticsPitchView(Context context) {
        super(context);
        init();
    }

    public TacticsPitchView(Context context, @Nullable AttributeSet attrs) {
        super(context, attrs);
        init();
    }

    public TacticsPitchView(Context context, @Nullable AttributeSet attrs, int defStyleAttr) {
        super(context, attrs, defStyleAttr);
        init();
    }

    private void init() {
        density = getResources().getDisplayMetrics().density;

        turfLightPaint.setColor(Color.parseColor("#1D874B"));
        turfDarkPaint.setColor(Color.parseColor("#177640"));

        linePaint.setColor(Color.argb(225, 255, 255, 255));
        linePaint.setStyle(Paint.Style.STROKE);
        linePaint.setStrokeWidth(2.0f * density);

        homePaint.setColor(Color.parseColor("#1E64EC"));
        awayPaint.setColor(Color.parseColor("#E03E3E"));
        gkHomePaint.setColor(Color.parseColor("#F5B82E"));
        gkAwayPaint.setColor(Color.parseColor("#00ACC1"));

        tokenBorderPaint.setColor(Color.WHITE);
        tokenBorderPaint.setStyle(Paint.Style.STROKE);
        tokenBorderPaint.setStrokeWidth(1.6f * density);

        avatarBgPaint.setColor(Color.parseColor("#EEF4F0"));
        avatarBgPaint.setStyle(Paint.Style.FILL);

        avatarRingPaint.setStyle(Paint.Style.STROKE);
        avatarRingPaint.setStrokeWidth(2.6f * density);

        numberPaint.setColor(Color.WHITE);
        numberPaint.setTextAlign(Paint.Align.CENTER);
        numberPaint.setFakeBoldText(true);
        numberPaint.setTextSize(11.5f * density);

        labelPaint.setColor(Color.WHITE);
        labelPaint.setTextAlign(Paint.Align.CENTER);
        labelPaint.setTextSize(9.5f * density);
        labelPaint.setFakeBoldText(true);

        labelBgPaint.setColor(Color.argb(170, 10, 28, 18));
        labelBgPaint.setStyle(Paint.Style.FILL);

        yellowCardPaint.setColor(Color.parseColor("#F6C026"));
        yellowCardPaint.setStyle(Paint.Style.FILL);

        redCardPaint.setColor(Color.parseColor("#E53935"));
        redCardPaint.setStyle(Paint.Style.FILL);

        cardStrokePaint.setColor(Color.argb(180, 20, 20, 20));
        cardStrokePaint.setStyle(Paint.Style.STROKE);
        cardStrokePaint.setStrokeWidth(0.8f * density);

        subUpPaint.setColor(Color.parseColor("#2ECC71"));
        subUpPaint.setStyle(Paint.Style.FILL_AND_STROKE);
        subUpPaint.setStrokeWidth(1.4f * density);
        subUpPaint.setStrokeCap(Paint.Cap.ROUND);
        subUpPaint.setStrokeJoin(Paint.Join.ROUND);

        subDownPaint.setColor(Color.parseColor("#FF5252"));
        subDownPaint.setStyle(Paint.Style.FILL_AND_STROKE);
        subDownPaint.setStrokeWidth(1.4f * density);
        subDownPaint.setStrokeCap(Paint.Cap.ROUND);
        subDownPaint.setStrokeJoin(Paint.Join.ROUND);

        subTimePaint.setColor(Color.WHITE);
        subTimePaint.setTextAlign(Paint.Align.LEFT);
        subTimePaint.setTextSize(8.2f * density);
        subTimePaint.setFakeBoldText(true);

        goalCountPaint.setColor(Color.WHITE);
        goalCountPaint.setTextAlign(Paint.Align.LEFT);
        goalCountPaint.setTextSize(8.2f * density);
        goalCountPaint.setFakeBoldText(true);

        ballWhitePaint.setColor(Color.WHITE);
        ballDarkPaint.setColor(Color.parseColor("#1A1A1A"));
        ballDarkPaint.setStyle(Paint.Style.STROKE);
        ballDarkPaint.setStrokeWidth(1.6f * density);

        strokePaint.setColor(Color.parseColor("#FFE066"));
        strokePaint.setStyle(Paint.Style.STROKE);
        strokePaint.setStrokeCap(Paint.Cap.ROUND);
        strokePaint.setStrokeJoin(Paint.Join.ROUND);
        strokePaint.setStrokeWidth(3.2f * density);

        arrowFillPaint.setColor(Color.parseColor("#FFE066"));
        arrowFillPaint.setStyle(Paint.Style.FILL);

        loadFormation(7, "2-3-1");
    }

    public void loadFormation(int playersPerSide, String formationName) {
        tokens.clear();
        avatarBitmaps.clear();
        tokens.addAll(FormationPresets.buildTokens(playersPerSide, formationName));
        ballNx = 0.50f;
        ballNy = 0.50f;
        invalidate();
    }

    public void setCustomTokens(List<PlayerToken> customTokens) {
        tokens.clear();
        avatarBitmaps.clear();
        if (customTokens != null) {
            tokens.addAll(customTokens);
        }
        ballNx = 0.50f;
        ballNy = 0.50f;
        invalidate();
    }

    public void setPlayerAvatar(String avatarKey, @Nullable Bitmap circularBitmap) {
        if (avatarKey == null || avatarKey.isEmpty() || circularBitmap == null) return;
        avatarBitmaps.put(avatarKey, circularBitmap);
        invalidate();
    }

    public void updatePlayerLabel(String avatarKey, String newLabel) {
        if (avatarKey == null || avatarKey.isEmpty() || newLabel == null) return;
        boolean changed = false;
        for (PlayerToken t : tokens) {
            if (avatarKey.equals(t.avatarKey) && !newLabel.equals(t.label)) {
                t.label = newLabel;
                changed = true;
            }
        }
        if (changed) invalidate();
    }

    public void setDrawMode(boolean enabled) {
        this.drawMode = enabled;
        draggingToken = null;
        draggingBall = false;
        activeStroke = null;
    }

    public boolean isDrawMode() {
        return drawMode;
    }

    public void undoLastStroke() {
        if (!drawnStrokes.isEmpty()) {
            drawnStrokes.remove(drawnStrokes.size() - 1);
            invalidate();
        }
    }

    public void clearDrawings() {
        drawnStrokes.clear();
        activeStroke = null;
        invalidate();
    }

    @Override
    protected void onSizeChanged(int w, int h, int oldw, int oldh) {
        super.onSizeChanged(w, h, oldw, oldh);
        float pad = 14f * density;
        pitchRect.set(pad, pad, Math.max(pad + 1, w - pad), Math.max(pad + 1, h - pad));
    }

    @Override
    protected void onDraw(Canvas canvas) {
        super.onDraw(canvas);
        int w = getWidth();
        int h = getHeight();
        if (w <= 0 || h <= 0) return;

        // 1. Alternating mowed turf stripes
        int stripes = 12;
        float stripeH = (float) h / stripes;
        for (int i = 0; i < stripes; i++) {
            canvas.drawRect(0, i * stripeH, w, (i + 1) * stripeH + 1f,
                    (i % 2 == 0) ? turfLightPaint : turfDarkPaint);
        }

        // 2. Pitch markings
        drawPitchLines(canvas);

        // 3. Tactical drawn arrows (in normalized pitch space)
        for (List<PointF> stroke : drawnStrokes) {
            drawTacticalArrow(canvas, stroke);
        }
        if (activeStroke != null) {
            drawTacticalArrow(canvas, activeStroke);
        }

        // 4. Player tokens (circular portrait avatar if loaded, otherwise team-colored circle + number)
        boolean hasMatchLabels = false;
        for (PlayerToken t : tokens) {
            if (t.avatarKey != null && !t.avatarKey.isEmpty()) {
                hasMatchLabels = true;
                break;
            }
        }
        float maxRadius = hasMatchLabels ? 17.5f * density : 15.5f * density;
        float tokenRadius = Math.min(maxRadius,
                Math.max(12f * density, Math.min(pitchRect.width(), pitchRect.height()) * 0.043f));
        numberPaint.setTextSize(tokenRadius * 0.80f);
        Paint.FontMetrics fm = numberPaint.getFontMetrics();
        float textBaselineOffset = -(fm.ascent + fm.descent) / 2f;
        RectF avatarDst = new RectF();

        for (PlayerToken t : tokens) {
            float cx = pitchRect.left + t.nx * pitchRect.width();
            float cy = pitchRect.top + t.ny * pitchRect.height();
            Paint fill = t.isHome
                    ? (t.isGoalkeeper ? gkHomePaint : homePaint)
                    : (t.isGoalkeeper ? gkAwayPaint : awayPaint);

            Bitmap avatar = (t.avatarKey != null && !t.avatarKey.isEmpty())
                    ? avatarBitmaps.get(t.avatarKey)
                    : null;

            if (avatar != null && !avatar.isRecycled()) {
                canvas.drawCircle(cx, cy, tokenRadius, avatarBgPaint);
                float imgR = tokenRadius - 1.2f * density;
                avatarDst.set(cx - imgR, cy - imgR, cx + imgR, cy + imgR);
                canvas.drawBitmap(avatar, null, avatarDst, avatarBitmapPaint);
                avatarRingPaint.setColor(fill.getColor());
                canvas.drawCircle(cx, cy, tokenRadius, avatarRingPaint);
                canvas.drawCircle(cx, cy, tokenRadius + 1.2f * density, tokenBorderPaint);
            } else {
                canvas.drawCircle(cx, cy, tokenRadius, fill);
                canvas.drawCircle(cx, cy, tokenRadius, tokenBorderPaint);
                String numText = t.number > 0 ? String.valueOf(t.number) : "";
                canvas.drawText(numText, cx, cy + textBaselineOffset, numberPaint);
            }

            // Substitution badge to the RIGHT of the avatar (green ↑ for sub-in, red ↓ for sub-out)
            if (t.subbedOut || t.subbedIn) {
                drawSubBadgeRight(canvas, cx, cy, tokenRadius, w, t);
            }

            // Cards & goals badge row BETWEEN the avatar and the name·jersey pill
            boolean hasMidBadges = (t.goals > 0 || t.yellowCards > 0 || t.redCards > 0);
            float midRowBottom = cy + tokenRadius + 2.5f * density;
            if (hasMidBadges) {
                float badgeCenterY = cy + tokenRadius + 5.5f * density;
                drawEventBadgesBetween(canvas, cx, badgeCenterY, t);
                midRowBottom = cy + tokenRadius + 11.5f * density;
            }

            if (t.label != null && !t.label.isEmpty()) {
                float tw = labelPaint.measureText(t.label);
                float padH = 4f * density;
                float halfW = tw / 2f + padH;
                float minCx = 4f * density + halfW;
                float maxCx = w - 4f * density - halfW;
                float labelCx = (minCx <= maxCx) ? clamp(cx, minCx, maxCx) : w / 2f;
                float labelH = 12.5f * density;
                float labelTop = Math.min(midRowBottom, h - labelH - 3f * density);
                RectF bg = new RectF(labelCx - halfW, labelTop, labelCx + halfW, labelTop + labelH);
                canvas.drawRoundRect(bg, 4f * density, 4f * density, labelBgPaint);
                canvas.drawText(t.label, labelCx, labelTop + labelH - 2.6f * density, labelPaint);
            }
        }

        // 5. Soccer ball
        float bx = pitchRect.left + ballNx * pitchRect.width();
        float by = pitchRect.top + ballNy * pitchRect.height();
        float ballRadius = tokenRadius * 0.68f;
        canvas.drawCircle(bx, by, ballRadius, ballWhitePaint);
        canvas.drawCircle(bx, by, ballRadius, ballDarkPaint);
        canvas.drawCircle(bx, by, ballRadius * 0.34f, ballDarkPaint);
    }

    private void drawEventBadgesBetween(Canvas canvas, float cx, float cy, PlayerToken t) {
        float cardW = 5.6f * density;
        float cardH = 7.8f * density;
        float ballR = 4.0f * density;
        float gap = 3.0f * density;

        String goalCountText = t.goals > 1 ? ("×" + t.goals) : "";
        float goalTextW = goalCountText.isEmpty() ? 0f : (goalCountPaint.measureText(goalCountText) + 1.5f * density);
        int yellowDrawCount = Math.min(t.yellowCards, 2);
        int redDrawCount = Math.min(t.redCards, 1);

        float totalW = 0f;
        int groups = 0;
        if (yellowDrawCount > 0) {
            totalW += cardW + (yellowDrawCount > 1 ? 3.0f * density : 0f);
            groups++;
        }
        if (redDrawCount > 0) {
            if (groups > 0) totalW += gap;
            totalW += cardW;
            groups++;
        }
        if (t.goals > 0) {
            if (groups > 0) totalW += gap;
            totalW += ballR * 2f + goalTextW;
        }

        float padH = 3.5f * density;
        float pillH = 10.0f * density;
        RectF pillBg = new RectF(cx - totalW / 2f - padH, cy - pillH / 2f, cx + totalW / 2f + padH, cy + pillH / 2f);
        canvas.drawRoundRect(pillBg, 4f * density, 4f * density, labelBgPaint);

        float x = cx - totalW / 2f;
        boolean drewPrev = false;

        if (yellowDrawCount > 0) {
            for (int i = 0; i < yellowDrawCount; i++) {
                float ox = x + i * 3.0f * density;
                RectF r = new RectF(ox, cy - cardH / 2f, ox + cardW, cy + cardH / 2f);
                canvas.drawRoundRect(r, 1.2f * density, 1.2f * density, yellowCardPaint);
                canvas.drawRoundRect(r, 1.2f * density, 1.2f * density, cardStrokePaint);
            }
            x += cardW + (yellowDrawCount > 1 ? 3.0f * density : 0f);
            drewPrev = true;
        }

        if (redDrawCount > 0) {
            if (drewPrev) x += gap;
            RectF r = new RectF(x, cy - cardH / 2f, x + cardW, cy + cardH / 2f);
            canvas.drawRoundRect(r, 1.2f * density, 1.2f * density, redCardPaint);
            canvas.drawRoundRect(r, 1.2f * density, 1.2f * density, cardStrokePaint);
            x += cardW;
            drewPrev = true;
        }

        if (t.goals > 0) {
            if (drewPrev) x += gap;
            float bcx = x + ballR;
            canvas.drawCircle(bcx, cy, ballR, ballWhitePaint);
            canvas.drawCircle(bcx, cy, ballR, ballDarkPaint);
            canvas.drawCircle(bcx, cy, ballR * 0.36f, ballDarkPaint);
            if (!goalCountText.isEmpty()) {
                Paint.FontMetrics fm = goalCountPaint.getFontMetrics();
                float textY = cy - (fm.ascent + fm.descent) / 2f;
                canvas.drawText(goalCountText, bcx + ballR + 1.5f * density, textY, goalCountPaint);
            }
        }
    }

    private void drawSubBadgeRight(Canvas canvas, float cx, float cy, float tokenRadius, int viewWidth, PlayerToken t) {
        boolean isSubOut = t.subbedOut;
        String minute = isSubOut ? t.subOutMinute : t.subInMinute;
        float arrowW = 6.0f * density;
        float arrowH = 7.5f * density;
        float textW = minute.isEmpty() ? 0f : (subTimePaint.measureText(minute) + 2f * density);
        float padH = 3.0f * density;
        float pillW = padH * 2f + arrowW + textW;
        float pillH = 11.5f * density;

        float left = cx + tokenRadius + 2.0f * density;
        if (left + pillW > viewWidth - 2f * density) {
            left = viewWidth - pillW - 2f * density;
        }
        float badgeCy = cy - tokenRadius * 0.35f;
        RectF bg = new RectF(left, badgeCy - pillH / 2f, left + pillW, badgeCy + pillH / 2f);
        canvas.drawRoundRect(bg, 4f * density, 4f * density, labelBgPaint);

        float arrowCx = left + padH + arrowW / 2f;
        float topY = badgeCy - arrowH / 2f;
        float botY = badgeCy + arrowH / 2f;
        Paint arrowPaint = isSubOut ? subDownPaint : subUpPaint;

        // Draw crisp vector arrow (green ↑ for subbed in, red ↓ for subbed out)
        canvas.drawLine(arrowCx, topY + 1.0f * density, arrowCx, botY - 1.0f * density, arrowPaint);
        Path head = new Path();
        if (isSubOut) {
            head.moveTo(arrowCx, botY);
            head.lineTo(arrowCx - 2.6f * density, botY - 3.0f * density);
            head.lineTo(arrowCx + 2.6f * density, botY - 3.0f * density);
        } else {
            head.moveTo(arrowCx, topY);
            head.lineTo(arrowCx - 2.6f * density, topY + 3.0f * density);
            head.lineTo(arrowCx + 2.6f * density, topY + 3.0f * density);
        }
        head.close();
        canvas.drawPath(head, arrowPaint);

        if (!minute.isEmpty()) {
            Paint.FontMetrics fm = subTimePaint.getFontMetrics();
            float textY = badgeCy - (fm.ascent + fm.descent) / 2f;
            canvas.drawText(minute, left + padH + arrowW + 1.5f * density, textY, subTimePaint);
        }
    }

    private void drawPitchLines(Canvas canvas) {
        float l = pitchRect.left;
        float t = pitchRect.top;
        float r = pitchRect.right;
        float b = pitchRect.bottom;
        float pw = pitchRect.width();
        float ph = pitchRect.height();
        float cx = pitchRect.centerX();
        float cy = pitchRect.centerY();

        // Outer boundary & halfway line
        canvas.drawRect(pitchRect, linePaint);
        canvas.drawLine(l, cy, r, cy, linePaint);

        // Center circle & spot
        float centerRadius = pw * 0.16f;
        canvas.drawCircle(cx, cy, centerRadius, linePaint);
        Paint spotPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
        spotPaint.setColor(Color.WHITE);
        canvas.drawCircle(cx, cy, 3f * density, spotPaint);

        // Top & Bottom penalty boxes
        float boxW = pw * 0.56f;
        float boxH = ph * 0.16f;
        float goalW = pw * 0.28f;
        float goalH = ph * 0.06f;

        canvas.drawRect(cx - boxW / 2f, t, cx + boxW / 2f, t + boxH, linePaint);
        canvas.drawRect(cx - goalW / 2f, t, cx + goalW / 2f, t + goalH, linePaint);
        canvas.drawCircle(cx, t + boxH * 0.68f, 2.5f * density, spotPaint);

        canvas.drawRect(cx - boxW / 2f, b - boxH, cx + boxW / 2f, b, linePaint);
        canvas.drawRect(cx - goalW / 2f, b - goalH, cx + goalW / 2f, b, linePaint);
        canvas.drawCircle(cx, b - boxH * 0.68f, 2.5f * density, spotPaint);

        // Penalty arcs
        float arcR = pw * 0.12f;
        canvas.drawArc(cx - arcR, t + boxH - arcR * 0.45f, cx + arcR, t + boxH + arcR * 0.85f,
                20f, 140f, false, linePaint);
        canvas.drawArc(cx - arcR, b - boxH - arcR * 0.85f, cx + arcR, b - boxH + arcR * 0.45f,
                200f, 140f, false, linePaint);
    }

    private void drawTacticalArrow(Canvas canvas, List<PointF> pts) {
        if (pts == null || pts.size() < 2) return;
        Path path = new Path();
        PointF first = pts.get(0);
        path.moveTo(pitchRect.left + first.x * pitchRect.width(),
                pitchRect.top + first.y * pitchRect.height());
        for (int i = 1; i < pts.size(); i++) {
            PointF p = pts.get(i);
            path.lineTo(pitchRect.left + p.x * pitchRect.width(),
                    pitchRect.top + p.y * pitchRect.height());
        }
        canvas.drawPath(path, strokePaint);

        // Arrowhead at end
        PointF end = pts.get(pts.size() - 1);
        PointF prev = pts.get(Math.max(0, pts.size() - 4));
        float x2 = pitchRect.left + end.x * pitchRect.width();
        float y2 = pitchRect.top + end.y * pitchRect.height();
        float x1 = pitchRect.left + prev.x * pitchRect.width();
        float y1 = pitchRect.top + prev.y * pitchRect.height();
        double angle = Math.atan2(y2 - y1, x2 - x1);
        float headLen = 11f * density;
        Path head = new Path();
        head.moveTo(x2, y2);
        head.lineTo((float) (x2 - headLen * Math.cos(angle - Math.PI / 6)),
                (float) (y2 - headLen * Math.sin(angle - Math.PI / 6)));
        head.lineTo((float) (x2 - headLen * Math.cos(angle + Math.PI / 6)),
                (float) (y2 - headLen * Math.sin(angle + Math.PI / 6)));
        head.close();
        canvas.drawPath(head, arrowFillPaint);
    }

    @Override
    public boolean onTouchEvent(MotionEvent event) {
        if (pitchRect.width() <= 1 || pitchRect.height() <= 1) return false;
        float x = event.getX();
        float y = event.getY();
        float nx = clamp((x - pitchRect.left) / pitchRect.width(), 0.03f, 0.97f);
        float ny = clamp((y - pitchRect.top) / pitchRect.height(), 0.03f, 0.97f);

        if (drawMode) {
            switch (event.getActionMasked()) {
                case MotionEvent.ACTION_DOWN:
                    activeStroke = new ArrayList<>();
                    activeStroke.add(new PointF(nx, ny));
                    getParent().requestDisallowInterceptTouchEvent(true);
                    invalidate();
                    return true;
                case MotionEvent.ACTION_MOVE:
                    if (activeStroke != null) {
                        activeStroke.add(new PointF(nx, ny));
                        invalidate();
                    }
                    return true;
                case MotionEvent.ACTION_UP:
                case MotionEvent.ACTION_CANCEL:
                    if (activeStroke != null && activeStroke.size() >= 2) {
                        drawnStrokes.add(activeStroke);
                    }
                    activeStroke = null;
                    invalidate();
                    return true;
            }
            return false;
        }

        // Drag mode for ball and player tokens
        float hitRadius = Math.max(24f * density, Math.min(pitchRect.width(), pitchRect.height()) * 0.075f);
        switch (event.getActionMasked()) {
            case MotionEvent.ACTION_DOWN:
                // Check ball first
                float bx = pitchRect.left + ballNx * pitchRect.width();
                float by = pitchRect.top + ballNy * pitchRect.height();
                if (Math.hypot(x - bx, y - by) <= hitRadius) {
                    draggingBall = true;
                    getParent().requestDisallowInterceptTouchEvent(true);
                    return true;
                }
                // Check nearest token
                PlayerToken nearest = null;
                double bestDist = hitRadius;
                for (PlayerToken t : tokens) {
                    float tx = pitchRect.left + t.nx * pitchRect.width();
                    float ty = pitchRect.top + t.ny * pitchRect.height();
                    double d = Math.hypot(x - tx, y - ty);
                    if (d < bestDist) {
                        bestDist = d;
                        nearest = t;
                    }
                }
                if (nearest != null) {
                    draggingToken = nearest;
                    getParent().requestDisallowInterceptTouchEvent(true);
                    return true;
                }
                return false;
            case MotionEvent.ACTION_MOVE:
                if (draggingBall) {
                    ballNx = nx;
                    ballNy = ny;
                    invalidate();
                    return true;
                }
                if (draggingToken != null) {
                    draggingToken.nx = nx;
                    draggingToken.ny = ny;
                    invalidate();
                    return true;
                }
                return false;
            case MotionEvent.ACTION_UP:
            case MotionEvent.ACTION_CANCEL:
                draggingBall = false;
                draggingToken = null;
                return true;
        }
        return super.onTouchEvent(event);
    }

    private static float clamp(float val, float min, float max) {
        return Math.max(min, Math.min(max, val));
    }
}
