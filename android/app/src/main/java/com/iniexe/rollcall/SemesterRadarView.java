package com.iniexe.rollcall;

import android.content.Context;
import android.graphics.Canvas;
import android.graphics.Paint;
import android.graphics.Path;
import android.view.View;

import java.util.List;
import java.util.Locale;

final class SemesterRadarView extends View {
    private final List<InternalMarkSeries.CourseScore> courses;
    private final int accent, grid, textColor;
    private final Paint paint = new Paint(Paint.ANTI_ALIAS_FLAG);

    SemesterRadarView(Context context, List<InternalMarkSeries.CourseScore> courses,
                      int accent, int grid, int textColor) {
        super(context);
        this.courses = courses;
        this.accent = accent;
        this.grid = grid;
        this.textColor = textColor;
        setContentDescription(description());
    }

    private String description() {
        StringBuilder text = new StringBuilder("Internal marks radar. ");
        for (InternalMarkSeries.CourseScore course : courses) {
            if (text.charAt(text.length() - 1) != ' ') text.append("; ");
            text.append(course.course).append(' ').append(String.format(Locale.ROOT, "%.0f%%", course.percent()));
        }
        return text.toString();
    }

    @Override protected void onMeasure(int widthMeasureSpec, int heightMeasureSpec) {
        int width = MeasureSpec.getSize(widthMeasureSpec);
        setMeasuredDimension(width, Math.min(width, (int) dp(300)));
    }

    @Override protected void onDraw(Canvas canvas) {
        super.onDraw(canvas);
        if (courses == null || courses.size() < 3) return;
        float centerX = getWidth() / 2f, centerY = getHeight() / 2f;
        float radius = Math.min(centerX, centerY) - dp(40);
        int count = courses.size();
        paint.setStyle(Paint.Style.STROKE);
        paint.setStrokeWidth(dp(1));
        paint.setColor(grid);
        for (int ring = 1; ring <= 4; ring++) drawPolygon(canvas, centerX, centerY, radius * ring / 4f, count);
        for (int i = 0; i < count; i++) {
            double angle = angle(i, count);
            canvas.drawLine(centerX, centerY, centerX + (float) Math.cos(angle) * radius,
                    centerY + (float) Math.sin(angle) * radius, paint);
        }
        Path area = new Path();
        for (int i = 0; i < count; i++) {
            double angle = angle(i, count);
            float value = (float) Math.max(0, Math.min(1, courses.get(i).percent() / 100d));
            float x = centerX + (float) Math.cos(angle) * radius * value;
            float y = centerY + (float) Math.sin(angle) * radius * value;
            if (i == 0) area.moveTo(x, y); else area.lineTo(x, y);
        }
        area.close();
        paint.setStyle(Paint.Style.FILL);
        paint.setColor((accent & 0x00ffffff) | 0x30000000);
        canvas.drawPath(area, paint);
        paint.setStyle(Paint.Style.STROKE);
        paint.setStrokeWidth(dp(2));
        paint.setColor(accent);
        canvas.drawPath(area, paint);
        paint.setStyle(Paint.Style.FILL);
        paint.setTextSize(sp(10));
        paint.setTypeface(android.graphics.Typeface.create("sans-serif-medium", android.graphics.Typeface.NORMAL));
        paint.setColor(textColor);
        for (int i = 0; i < count; i++) {
            double angle = angle(i, count);
            float value = (float) Math.max(0, Math.min(1, courses.get(i).percent() / 100d));
            float x = centerX + (float) Math.cos(angle) * radius * value;
            float y = centerY + (float) Math.sin(angle) * radius * value;
            canvas.drawCircle(x, y, dp(3), paint);
            String name = courses.get(i).code.isEmpty() ? courses.get(i).course : courses.get(i).code;
            if (name.length() > 9) name = name.substring(0, 8) + "…";
            float labelX = centerX + (float) Math.cos(angle) * (radius + dp(17));
            float labelY = centerY + (float) Math.sin(angle) * (radius + dp(17));
            float width = paint.measureText(name);
            float horizontal = (float) Math.cos(angle);
            canvas.drawText(name, horizontal > .2f ? labelX + dp(5)
                    : horizontal < -.2f ? labelX - width - dp(5) : labelX - width / 2f,
                    labelY + sp(4), paint);
        }
    }

    private void drawPolygon(Canvas canvas, float cx, float cy, float radius, int count) {
        Path path = new Path();
        for (int i = 0; i < count; i++) {
            double angle = angle(i, count);
            float x = cx + (float) Math.cos(angle) * radius;
            float y = cy + (float) Math.sin(angle) * radius;
            if (i == 0) path.moveTo(x, y); else path.lineTo(x, y);
        }
        path.close();
        canvas.drawPath(path, paint);
    }

    private static double angle(int index, int count) { return -Math.PI / 2d + 2d * Math.PI * index / count; }
    private float dp(float value) { return value * getResources().getDisplayMetrics().density; }
    private float sp(float value) { return value * getResources().getDisplayMetrics().scaledDensity; }
}
