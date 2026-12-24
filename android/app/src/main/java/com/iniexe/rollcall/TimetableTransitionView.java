package com.iniexe.rollcall;

import android.content.Context;
import android.graphics.Typeface;
import android.view.Gravity;
import android.view.View;
import android.widget.LinearLayout;
import android.widget.TextView;
import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Calendar;
import java.util.Collections;
import java.util.Comparator;
import java.util.Date;
import java.util.List;
import java.util.Locale;

final class TimetableTransitionView extends SignalPanel {
    static final class Event {
        final String id, title, detail, time;
        final long start, end;
        final boolean allDay, cancelled, od;
        Event(String id, String title, String detail, String time, long start, long end,
              boolean allDay, boolean cancelled, boolean od) {
            this.id=id; this.title=title; this.detail=detail; this.time=time; this.start=start; this.end=end;
            this.allDay=allDay; this.cancelled=cancelled; this.od=od;
        }
    }

    private List<Event> events = Collections.emptyList();
    private final LinearLayout content, weekStrip;
    private final TextView dayButton, weekButton, title, previous, next;
    private long selected = dayStart(System.currentTimeMillis());
    private boolean week = false, available, stale;

    TimetableTransitionView(Context context, AppPalette palette, Typeface font) {
        super(context, palette, font);
        setPadding(dp(9), dp(8), dp(9), dp(8));
        setBackground(surface(palette.surface));
        LinearLayout modes = new LinearLayout(context);
        modes.setPadding(dp(3), dp(3), dp(3), dp(3));
        modes.setBackground(surface(palette.raisedSurface));
        dayButton = mode("Day", () -> switchMode(false));
        weekButton = mode("Week", () -> switchMode(true));
        modes.addView(dayButton, new LayoutParams(0, dp(40), 1));
        modes.addView(weekButton, new LayoutParams(0, dp(40), 1));
        addView(modes, topMargin(-1, -2, 0));

        LinearLayout dates = new LinearLayout(context);
        dates.setGravity(Gravity.CENTER_VERTICAL);
        previous = action("‹", () -> move(-1));
        previous.setGravity(Gravity.CENTER);
        next = action("›", () -> move(1));
        next.setGravity(Gravity.CENTER);
        title = copy("", 15, palette.ink);
        title.setGravity(Gravity.CENTER);
        title.setTypeface(font, Typeface.BOLD);
        dates.addView(previous, new LayoutParams(dp(48), dp(48)));
        dates.addView(title, new LayoutParams(0, dp(48), 1));
        dates.addView(next, new LayoutParams(dp(48), dp(48)));
        addSpace(dates, 2);

        TextView today = action("Today", () -> {
            selected = dayStart(System.currentTimeMillis());
            render(true);
        });
        today.setGravity(Gravity.CENTER);
        addView(today, topMargin(-1, dp(48), 4));

        weekStrip = new LinearLayout(context);
        weekStrip.setGravity(Gravity.CENTER_VERTICAL);
        addSpace(weekStrip, 0);
        content = new LinearLayout(context);
        content.setOrientation(VERTICAL);
        addSpace(content, 12);
    }

    void update(List<Event> events, boolean available, boolean stale) {
        this.events = Collections.unmodifiableList(new ArrayList<>(events));
        this.available=available; this.stale=stale;
        render(false);
    }

    static long dayStart(long time) {
        Calendar c=Calendar.getInstance(); c.setTimeInMillis(time);
        c.set(Calendar.HOUR_OF_DAY,0); c.set(Calendar.MINUTE,0); c.set(Calendar.SECOND,0); c.set(Calendar.MILLISECOND,0);
        return c.getTimeInMillis();
    }

    static boolean active(Event event, long now) {
        return !event.cancelled && !event.allDay && event.start>0 && event.end>event.start
                && event.start<=now && now<event.end;
    }

    private TextView mode(String text, Runnable click) {
        TextView button = copy(text, 13, palette.muted);
        button.setGravity(Gravity.CENTER);
        button.setMinHeight(dp(40));
        button.setFocusable(true);
        button.setOnClickListener(v -> { SignalDrawing.tick(v); click.run(); });
        return button;
    }

    void showDay(long time) {
        selected = dayStart(time);
        week = false;
        render(false);
    }

    private void move(int amount) {
        Calendar c=Calendar.getInstance(); c.setTimeInMillis(selected);
        c.add(Calendar.DATE, amount * (week ? 7 : 1)); selected=dayStart(c.getTimeInMillis()); render(true);
    }

    private void switchMode(boolean value) {
        if (week != value) { week=value; render(true); }
    }

    private Calendar weekStart() {
        Calendar c=Calendar.getInstance(); c.setTimeInMillis(selected);
        c.set(Calendar.HOUR_OF_DAY,0); c.set(Calendar.MINUTE,0); c.set(Calendar.SECOND,0); c.set(Calendar.MILLISECOND,0);
        c.add(Calendar.DATE, -((c.get(Calendar.DAY_OF_WEEK)+5)%7));
        return c;
    }

    private void render(boolean animate) {
        content.animate().cancel(); content.setAlpha(1f); content.setTranslationY(0f); content.removeAllViews();
        dayButton.setTextColor(week ? palette.muted : palette.ink);
        weekButton.setTextColor(week ? palette.ink : palette.muted);
        dayButton.setBackground(surface(week ? palette.raisedSurface : palette.surface));
        weekButton.setBackground(surface(week ? palette.surface : palette.raisedSurface));
        dayButton.setContentDescription("Day view" + (!week ? ", selected" : ""));
        weekButton.setContentDescription("Week view" + (week ? ", selected" : ""));
        previous.setContentDescription("Previous " + (week ? "week" : "day"));
        next.setContentDescription("Next " + (week ? "week" : "day"));

        Calendar start=weekStart();
        Calendar end=(Calendar)start.clone(); end.add(Calendar.DATE, 6);
        SimpleDateFormat month= new SimpleDateFormat("MMM", Locale.getDefault());
        String range=month.format(start.getTime()).equals(month.format(end.getTime()))
                ? new SimpleDateFormat("d", Locale.getDefault()).format(start.getTime()) + "–"
                    + new SimpleDateFormat("d MMM yyyy", Locale.getDefault()).format(end.getTime())
                : new SimpleDateFormat("d MMM", Locale.getDefault()).format(start.getTime()) + " – "
                    + new SimpleDateFormat("d MMM yyyy", Locale.getDefault()).format(end.getTime());
        int selectedDayCount = countEventsOnDay(selected);
        title.setText(week ? range : new SimpleDateFormat("EEE, d MMM yyyy", Locale.getDefault()).format(new Date(selected))
                + " · " + selectedDayCount + (selectedDayCount == 1 ? " class" : " classes"));
        title.setContentDescription(week ? "Week of " + range : title.getText());
        renderWeekStrip(start);

        ArrayList<Event> sorted=new ArrayList<>(events);
        sorted.sort(Comparator.comparingLong(event -> event.start));
        long from=week ? start.getTimeInMillis() : selected;
        Calendar until=Calendar.getInstance(); until.setTimeInMillis(from); until.add(Calendar.DATE, 1);
        if (week) until.add(Calendar.DATE, 6);
        ArrayList<Event> visible=new ArrayList<>();
        boolean weekHasEvents=false;
        long weekEnd=endOfWeek(start);
        for (Event event : sorted) {
            if (event.start>=start.getTimeInMillis() && event.start<weekEnd) weekHasEvents=true;
            if (event.start>=from && event.start<until.getTimeInMillis()) visible.add(event);
        }
        if (visible.isEmpty()) {
            if (available && !stale && (weekHasEvents || !sorted.isEmpty())) {
                String message=weekHasEvents ? "Nothing scheduled for this day." : "No classes scheduled this week.";
                content.addView(copy(message,12,palette.muted),topMargin(-1,-2,8));
                content.setVisibility(VISIBLE);
            } else {
                content.setVisibility(GONE);
            }
        } else {
            content.setVisibility(VISIBLE);
            Calendar sectionDay=null;
            for (Event event : visible) {
                Calendar eventDay=Calendar.getInstance(); eventDay.setTimeInMillis(dayStart(event.start));
                long key=eventDay.getTimeInMillis();
                if (week && (sectionDay==null || sectionDay.getTimeInMillis()!=key)) {
                    sectionDay=(Calendar)eventDay.clone();
                    int dayCount = countEventsOnDay(key);
                    TextView dayHeader=copy(new SimpleDateFormat("EEEE · d MMM", Locale.getDefault()).format(eventDay.getTime())
                                    + " · " + dayCount + (dayCount == 1 ? " class" : " classes"),
                            12, palette.ink);
                    dayHeader.setTypeface(font, Typeface.BOLD);
                    content.addView(dayHeader, topMargin(-1, dp(24), visible.indexOf(event)==0 ? 6 : 14));
                }
                content.addView(eventCard(event), topMargin(-1, -2, 8));
            }
        }
        if (animate && isShown() && NativeMotion.enabled(getContext())) {
            content.setAlpha(.35f); content.setTranslationY(dp(5));
            content.animate().alpha(1f).translationY(0).setDuration(SignalDrawing.FOLD).start();
        }
    }

    private void renderWeekStrip(Calendar start) {
        weekStrip.removeAllViews();
        long today=dayStart(System.currentTimeMillis());
        for (int i=0; i<7; i++) {
            Calendar date=(Calendar)start.clone(); date.add(Calendar.DATE, i);
            long day=dayStart(date.getTimeInMillis());
            boolean selectedDay=week ? day==selected : day==selected;
            Calendar nextDay=(Calendar)date.clone(); nextDay.add(Calendar.DATE,1);
            boolean hasEvents=false;
            for (Event event:events) if(event.start>=day && event.start<nextDay.getTimeInMillis()) { hasEvents=true; break; }
            LinearLayout cell=new LinearLayout(getContext());
            cell.setOrientation(VERTICAL); cell.setGravity(Gravity.CENTER);
            cell.setPadding(dp(1), dp(3), dp(1), dp(2));
            cell.setBackground(selectedDay ? surface(palette.soft) : null);
            TextView weekday=copy(new SimpleDateFormat("EE", Locale.getDefault()).format(date.getTime()).toUpperCase(Locale.ROOT),
                    9, selectedDay ? palette.ink : palette.muted);
            weekday.setGravity(Gravity.CENTER);
            TextView number=copy(String.valueOf(date.get(Calendar.DAY_OF_MONTH)), 14, selectedDay ? palette.buttonText : palette.ink);
            number.setGravity(Gravity.CENTER);
            number.setTypeface(font, selectedDay || day==today ? Typeface.BOLD : Typeface.NORMAL);
            if (selectedDay) number.setBackground(surface(palette.button));
            TextView dot=copy(hasEvents ? "•" : " ", 10, palette.green);
            dot.setGravity(Gravity.CENTER);
            cell.addView(weekday, new LayoutParams(-1, dp(14)));
            cell.addView(number, new LayoutParams(dp(28), dp(28)));
            cell.addView(dot, new LayoutParams(-1, dp(8)));
            cell.setContentDescription(new SimpleDateFormat("EEEE, d MMMM", Locale.getDefault()).format(date.getTime())
                    + (hasEvents ? ", classes scheduled" : "") + (selectedDay ? ", selected" : ""));
            cell.setOnClickListener(v -> { selected=day; render(true); });
            cell.setFocusable(true);
            LinearLayout.LayoutParams params=new LinearLayout.LayoutParams(0, -2, 1);
            if(i>0) params.leftMargin=dp(2);
            weekStrip.addView(cell,params);
        }
    }

    private long endOfWeek(Calendar start) {
        Calendar next=(Calendar)start.clone(); next.add(Calendar.DATE,7); return next.getTimeInMillis();
    }

    private int countEventsOnDay(long day) {
        Calendar next = Calendar.getInstance();
        next.setTimeInMillis(day);
        next.add(Calendar.DATE, 1);
        int count = 0;
        for (Event event : events) {
            if (!event.cancelled && event.start >= day && event.start < next.getTimeInMillis()) count++;
        }
        return count;
    }

    private View eventCard(Event event) {
        LinearLayout card=new LinearLayout(getContext());
        card.setGravity(Gravity.CENTER_VERTICAL);
        card.setPadding(dp(12), dp(11), dp(12), dp(11));
        card.setBackground(surface(event.cancelled ? palette.raisedSurface : palette.surface));
        TextView time=copy(event.allDay ? "ALL\nDAY" : event.start>0
                ? new SimpleDateFormat("h:mm\na", Locale.getDefault()).format(new Date(event.start))
                : event.time.isEmpty() ? "TIME\nTBA" : event.time, 11, palette.green);
        time.setGravity(Gravity.CENTER);
        time.setTypeface(font, Typeface.BOLD);
        time.setMinWidth(dp(58));
        time.setMaxWidth(dp(66));
        card.addView(time, new LayoutParams(dp(64), -2));
        View divider=new View(getContext());
        divider.setBackgroundColor(event.cancelled ? palette.red : event.od ? palette.amber : palette.green);
        LinearLayout.LayoutParams dividerParams=new LinearLayout.LayoutParams(dp(2), dp(42));
        dividerParams.leftMargin=dp(8); dividerParams.rightMargin=dp(10);
        card.addView(divider,dividerParams);
        LinearLayout text=new LinearLayout(getContext()); text.setOrientation(VERTICAL);
        TextView name=copy(event.title, 14, palette.ink);
        name.setTypeface(font, Typeface.BOLD); name.setMaxLines(2);
        text.addView(name);
        String detail=event.detail;
        if(event.cancelled) detail=detail.isEmpty()?"Cancelled": "Cancelled · "+detail;
        else if(event.od) detail=detail.isEmpty()?"Approved OD": "Approved OD · "+detail;
        else if(!event.time.isEmpty() && event.start>0) detail=event.time+(detail.isEmpty()?"":" · "+detail);
        if(stale) detail+=(detail.isEmpty()?"":" · ")+"Saved schedule · timing unconfirmed";
        if(!detail.isEmpty()) {
            TextView subtitle=copy(detail, 11, palette.muted);
            subtitle.setMaxLines(2);
            LinearLayout.LayoutParams sub=new LayoutParams(-1,-2); sub.topMargin=dp(4); text.addView(subtitle,sub);
        }
        card.addView(text,new LayoutParams(0,-2,1));
        card.setTag(event.id);
        card.setContentDescription((event.cancelled?"Cancelled class, ":"")+event.title+", "
                +(event.allDay?"all day":event.time.isEmpty()?"time unavailable":event.time)
                +(event.detail.isEmpty()?"":", "+event.detail)+(event.od?", approved OD":"")
                +(stale?", saved schedule, timing unconfirmed":""));
        return card;
    }

    private LayoutParams topMargin(int width, int height, int margin) {
        LayoutParams params=new LayoutParams(width,height); params.topMargin=dp(margin); return params;
    }

    private void stop() {
        if(content!=null) { content.animate().cancel(); content.setAlpha(1f); content.setTranslationY(0f); }
    }
    @Override protected void onDetachedFromWindow() { stop(); super.onDetachedFromWindow(); }
    @Override protected void onVisibilityChanged(View changed,int visibility) { super.onVisibilityChanged(changed,visibility); if(!isShown()) stop(); }
    @Override protected void onWindowVisibilityChanged(int visibility) { super.onWindowVisibilityChanged(visibility); if(visibility!=VISIBLE) stop(); }
}
