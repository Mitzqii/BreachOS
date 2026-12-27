package com.mitzqii.breach;

import android.app.Activity;
import android.app.AlertDialog;
import android.content.Context;
import android.content.res.ColorStateList;
import android.graphics.Bitmap;
import android.graphics.Canvas;
import android.graphics.Paint;
import android.graphics.Path;
import android.graphics.Rect;
import android.graphics.RectF;
import android.util.TypedValue;
import android.view.Gravity;
import android.view.MotionEvent;
import android.view.ScaleGestureDetector;
import android.view.View;
import android.view.ViewGroup;
import android.widget.LinearLayout;
import android.widget.SeekBar;
import android.widget.TextView;

import java.util.Locale;

/** ENQUADRAR: arrastar pra mover, pinça (ou slider) pra zoom, girar 90° e espelhar a foto do quadro. */
final class CropEditor {

    interface Host {
        /** Gira 90° (flip=false) ou espelha (flip=true) a foto de verdade e devolve a nova. */
        Bitmap transform(int slot, boolean flip);
        /** final=true: salvar. final=false: só prévia no quadro. */
        void apply(int slot, float zoom, float px, float py, boolean fin);
    }

    private final Activity act;
    private final Sfx sfx;
    private final PhotoFrame frame;
    private final Host host;
    private final float d;
    private CropView view;
    private SeekBar zoomBar;
    private TextView zoomTxt;

    CropEditor(Activity a, Sfx sfx, PhotoFrame frame, Host host) {
        this.act = a;
        this.sfx = sfx;
        this.frame = frame;
        this.host = host;
        this.d = a.getResources().getDisplayMetrics().density;
    }

    private int dp(float v) { return Math.round(v * d); }

    private TextView btn(String s) {
        TextView t = new TextView(act);
        t.setText(s);
        t.setTypeface(Fx.MONO_B);
        t.setTextSize(TypedValue.COMPLEX_UNIT_SP, 11);
        t.setGravity(Gravity.CENTER);
        t.setPadding(dp(4), dp(10), dp(4), dp(10));
        t.setTextColor(Fx.pressText(Fx.PRI));
        android.graphics.drawable.StateListDrawable s2 = new android.graphics.drawable.StateListDrawable();
        s2.addState(new int[]{android.R.attr.state_pressed}, new ChamferDrawable(Fx.PRI, Fx.PRI, Math.max(1, dp(1)), dp(6)));
        s2.addState(new int[]{}, new ChamferDrawable(Fx.PRI_TINT, Fx.PRI_DIM, Math.max(1, dp(1)), dp(6)));
        t.setBackground(s2);
        return t;
    }

    void show() {
        final Bitmap photo = frame.getPhoto();
        if (photo == null) return;
        final float z0 = frame.getZoom(), px0 = frame.getPanX(), py0 = frame.getPanY();
        float aspect = frame.getWidth() > 0 && frame.getHeight() > 0
                ? (frame.getWidth() - 6 * d) / (frame.getHeight() - 6 * d) : 1.3f;

        LinearLayout v = new LinearLayout(act);
        v.setOrientation(LinearLayout.VERTICAL);
        v.setPadding(dp(18), dp(6), dp(18), dp(6));

        view = new CropView(act, photo, aspect, z0, px0, py0);
        view.listener = fin -> {
            syncZoom();
            host.apply(frame.slot, view.zoom, view.px, view.py, false);
        };
        LinearLayout.LayoutParams vl = new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT,
                ViewGroup.LayoutParams.WRAP_CONTENT);
        vl.gravity = Gravity.CENTER_HORIZONTAL;
        v.addView(view, vl);

        zoomTxt = new TextView(act);
        zoomTxt.setTypeface(Fx.MONO_B);
        zoomTxt.setTextSize(TypedValue.COMPLEX_UNIT_SP, 10);
        zoomTxt.setTextColor(Fx.TEXT_DIM);
        zoomTxt.setPadding(0, dp(12), 0, dp(4));
        v.addView(zoomTxt);
        zoomBar = new SeekBar(act);
        zoomBar.setMax(500);
        zoomBar.setProgressTintList(ColorStateList.valueOf(Fx.PRI));
        zoomBar.setThumbTintList(ColorStateList.valueOf(Fx.PRI));
        zoomBar.setOnSeekBarChangeListener(new SeekBar.OnSeekBarChangeListener() {
            @Override public void onProgressChanged(SeekBar s, int p, boolean user) {
                if (!user) return;
                view.setZoom(1f + p / 100f);
                zoomTxt.setText(String.format(Locale.US, "ZOOM  x%.2f", view.zoom));
            }
            @Override public void onStartTrackingTouch(SeekBar s) {}
            @Override public void onStopTrackingTouch(SeekBar s) {
                host.apply(frame.slot, view.zoom, view.px, view.py, false);
                sfx.play(Sfx.KEY);
            }
        });
        v.addView(zoomBar);
        syncZoom();

        LinearLayout row = new LinearLayout(act);
        TextView rot = btn("↻ GIRAR");
        rot.setOnClickListener(x -> transform(false));
        TextView flip = btn("⇋ ESPELHAR");
        flip.setOnClickListener(x -> transform(true));
        TextView reset = btn("RESET");
        reset.setOnClickListener(x -> {
            sfx.play(Sfx.TAP);
            view.set(1f, 0.5f, 0.5f);
            syncZoom();
            host.apply(frame.slot, 1f, 0.5f, 0.5f, false);
        });
        LinearLayout.LayoutParams bl = new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f);
        bl.rightMargin = dp(5);
        row.addView(rot, bl);
        row.addView(flip, new LinearLayout.LayoutParams(bl));
        row.addView(reset, new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));
        LinearLayout.LayoutParams rl = new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT,
                ViewGroup.LayoutParams.WRAP_CONTENT);
        rl.topMargin = dp(10);
        v.addView(row, rl);

        new AlertDialog.Builder(act, R.style.Theme_Breach_Dialog)
                .setTitle("ENQUADRAR // " + (frame.slot == 0 ? "IMG.FEED 01" : "CAM.FEED 02"))
                .setView(v)
                .setPositiveButton("Aplicar", (dlg, w) -> {
                    sfx.play(Sfx.GRANT);
                    host.apply(frame.slot, view.zoom, view.px, view.py, true);
                })
                .setNegativeButton("Cancelar", (dlg, w) -> host.apply(frame.slot, z0, px0, py0, false))
                .setOnCancelListener(dlg -> host.apply(frame.slot, z0, px0, py0, false))
                .show();
    }

    private void transform(boolean flip) {
        sfx.play(Sfx.TAP);
        Bitmap nb = host.transform(frame.slot, flip);
        if (nb == null) return;
        view.photo = nb;
        view.set(view.zoom, flip ? 1f - view.px : 0.5f, flip ? view.py : 0.5f);
        host.apply(frame.slot, view.zoom, view.px, view.py, false);
    }

    private void syncZoom() {
        zoomBar.setProgress(Math.round((view.zoom - 1f) * 100));
        zoomTxt.setText(String.format(Locale.US, "ZOOM  x%.2f   //   arraste pra mover, pinça pra zoom", view.zoom));
    }

    interface Change { void on(boolean fin); }

    /** Prévia do recorte na mesma proporção do quadro. */
    private final class CropView extends View {
        Bitmap photo;
        float zoom, px, py;
        Change listener;
        private final float aspect;
        private final Rect src = new Rect();
        private final RectF dst = new RectF();
        private final Paint bmp = new Paint(Paint.FILTER_BITMAP_FLAG);
        private final Paint line = Widgets.stroke(1, 0x66FFFFFF);
        private final Paint frameP = Widgets.stroke(2, Fx.PRI);
        private final Path path = new Path();
        private final ScaleGestureDetector scaler;
        private float lx, ly;
        private boolean scaling;

        CropView(Context c, Bitmap photo, float aspect, float z, float px, float py) {
            super(c);
            this.photo = photo;
            this.aspect = aspect;
            this.zoom = z;
            this.px = px;
            this.py = py;
            frameP.setStrokeWidth(2 * d);
            scaler = new ScaleGestureDetector(c, new ScaleGestureDetector.SimpleOnScaleGestureListener() {
                @Override public boolean onScale(ScaleGestureDetector det) {
                    setZoom(zoom * det.getScaleFactor());
                    syncZoom();
                    return true;
                }
            });
        }

        void setZoom(float z) {
            zoom = Math.max(1f, Math.min(6f, z));
            clampAndInvalidate();
        }

        void set(float z, float x, float y) {
            zoom = z;
            px = x;
            py = y;
            clampAndInvalidate();
        }

        private void clampAndInvalidate() {
            if (getWidth() > 0) {
                float[] c = PhotoFrame.crop(photo.getWidth(), photo.getHeight(), getWidth(), getHeight(), zoom, px, py, src);
                px = c[0];
                py = c[1];
            }
            invalidate();
        }

        @Override protected void onMeasure(int ws, int hs) {
            int w = MeasureSpec.getSize(ws);
            int h = Math.round(w / aspect);
            int maxH = Math.round(360 * d);
            if (h > maxH) {
                h = maxH;
                w = Math.round(h * aspect);
            }
            setMeasuredDimension(w, h);
        }

        @Override protected void onDraw(Canvas c) {
            float w = getWidth(), h = getHeight();
            PhotoFrame.crop(photo.getWidth(), photo.getHeight(), w, h, zoom, px, py, src);
            dst.set(0, 0, w, h);
            c.drawBitmap(photo, src, dst, bmp);
            for (int i = 1; i < 3; i++) {
                c.drawLine(w * i / 3f, 0, w * i / 3f, h, line);
                c.drawLine(0, h * i / 3f, w, h * i / 3f, line);
            }
            Widgets.chamfer(path, d, d, w - d, h - d, 12 * d);
            c.drawPath(path, frameP);
        }

        @Override public boolean onTouchEvent(MotionEvent e) {
            getParent().requestDisallowInterceptTouchEvent(true);
            scaler.onTouchEvent(e);
            switch (e.getActionMasked()) {
                case MotionEvent.ACTION_DOWN:
                    lx = e.getX();
                    ly = e.getY();
                    scaling = false;
                    break;
                case MotionEvent.ACTION_POINTER_DOWN:
                    scaling = true;
                    break;
                case MotionEvent.ACTION_MOVE:
                    if (scaling || scaler.isInProgress() || e.getPointerCount() > 1) {
                        lx = e.getX();
                        ly = e.getY();
                        break;
                    }
                    float s = Math.max(getWidth() / (float) photo.getWidth(), getHeight() / (float) photo.getHeight()) * zoom;
                    px -= (e.getX() - lx) / s / photo.getWidth();
                    py -= (e.getY() - ly) / s / photo.getHeight();
                    lx = e.getX();
                    ly = e.getY();
                    clampAndInvalidate();
                    break;
                case MotionEvent.ACTION_UP:
                case MotionEvent.ACTION_CANCEL:
                    if (listener != null) listener.on(true);
                    break;
                default:
                    break;
            }
            return true;
        }
    }
}
