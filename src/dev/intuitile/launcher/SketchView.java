package dev.intuitile.launcher;

import android.content.Context;
import android.graphics.Canvas;
import android.graphics.Paint;
import android.graphics.Path;
import android.view.MotionEvent;
import android.view.View;

/** Shows a Drawing and, when a tool is set, adds to it. */
final class SketchView extends View {
    private final Paint paint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Theme theme;
    Drawing drawing = new Drawing();
    /** Null: only shows. */
    String tool;
    int colour;
    float width = 0.006f;
    Runnable changed;
    /** Ignores touches, so that swipes over the sketch change page. */
    boolean locked;

    /** The icon-font symbol of a drawing tool, in the order of Drawing.TOOLS. */
    static String icon(String tool) {
        int[] glyphs = {984043, 984414, 984931, 983132, 983550};
        return Format.glyph(glyphs[java.util.Arrays.asList(Drawing.TOOLS).indexOf(tool)]);
    }
    private Drawing.Stroke current;
    /** Once a real stylus was seen, fingers and the palm no longer draw. */
    private boolean stylus;

    SketchView(Context c, Theme theme) {
        super(c);
        this.theme = theme;
        colour = theme.fg;
        paint.setStrokeCap(Paint.Cap.ROUND);
        paint.setStrokeJoin(Paint.Join.ROUND);
        paint.setStyle(Paint.Style.STROKE);
    }

    @Override protected void onDraw(Canvas canvas) {
        // a preview shrinks so that the whole height of the sketch fits
        float lowest = 0;
        if (tool == null) {
            for (Drawing.Stroke stroke : drawing.strokes) {
                for (float[] point : stroke.points) lowest = Math.max(lowest, point[1] + 0.04f);
            }
        }
        paint(canvas, lowest > 0 ? (int) Math.min(getWidth(), getHeight() / lowest) : getWidth());
    }

    /** Draws everything for a page "size" pixels wide. */
    void paint(Canvas canvas, int size) {
        for (Drawing.Stroke s : drawing.strokes) draw(canvas, s, size);
        if (current != null) draw(canvas, current, size);
    }

    private void draw(Canvas canvas, Drawing.Stroke s, int size) {
        if (s.points.isEmpty()) return;
        boolean erase = s.tool.equals(Drawing.ERASE);
        paint.setColor(erase ? theme.bg : s.colour);
        paint.setStrokeWidth(Math.max(1, s.width * size * (erase ? 6 : 1)));
        float[] a = s.points.get(0), b = s.points.get(s.points.size() - 1);
        float ax = a[0] * size, ay = a[1] * size, bx = b[0] * size, by = b[1] * size;
        if (s.tool.equals(Drawing.BOX)) {
            canvas.drawRect(Math.min(ax, bx), Math.min(ay, by), Math.max(ax, bx), Math.max(ay, by), paint);
        } else if (s.shape()) {
            canvas.drawLine(ax, ay, bx, by, paint);
            if (s.tool.equals(Drawing.ARROW)) {
                double angle = Math.atan2(by - ay, bx - ax);
                float head = size * 0.035f;
                for (double side : new double[] {2.6, -2.6}) {
                    canvas.drawLine(bx, by, bx + (float) Math.cos(angle + side) * head,
                            by + (float) Math.sin(angle + side) * head, paint);
                }
            }
        } else if (s.points.size() == 1) {
            canvas.drawPoint(ax, ay, paint);
        } else {
            Path path = new Path();
            path.moveTo(ax, ay);
            for (float[] p : s.points) path.lineTo(p[0] * size, p[1] * size);
            canvas.drawPath(path, paint);
        }
    }

    @Override public boolean onTouchEvent(MotionEvent e) {
        if (tool == null || locked) return super.onTouchEvent(e);
        boolean pen = e.getToolType(0) == MotionEvent.TOOL_TYPE_STYLUS;
        stylus |= pen;
        if (stylus && !pen) return true;
        // the pen wins over page swipes and scrolling
        getParent().requestDisallowInterceptTouchEvent(true);
        float size = Math.max(1, getWidth());
        int action = e.getActionMasked();
        if (action == MotionEvent.ACTION_DOWN) {
            current = new Drawing.Stroke(tool, colour, width);
        }
        if (current == null) return true;
        for (int i = 0; i < e.getHistorySize(); i++) {
            current.add(e.getHistoricalX(i) / size, e.getHistoricalY(i) / size);
        }
        current.add(e.getX() / size, e.getY() / size);
        if (action == MotionEvent.ACTION_UP) {
            drawing.add(current);
            current = null;
            if (changed != null) changed.run();
        } else if (action == MotionEvent.ACTION_CANCEL) {
            current = null;
        }
        invalidate();
        return true;
    }
}
