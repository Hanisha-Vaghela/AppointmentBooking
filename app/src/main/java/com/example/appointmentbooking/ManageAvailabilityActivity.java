package com.example.appointmentbooking;

import android.app.DatePickerDialog;
import android.app.TimePickerDialog;
import android.os.Bundle;
import android.view.Gravity;
import android.view.View;
import android.graphics.Color;
import android.graphics.drawable.GradientDrawable;
import android.widget.Button;
import android.widget.CheckBox;
import android.widget.LinearLayout;
import android.widget.ProgressBar;
import android.widget.TextView;
import android.widget.Toast;

import androidx.appcompat.app.AppCompatActivity;

import com.google.android.material.button.MaterialButton;
import com.google.firebase.auth.FirebaseAuth;

import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Calendar;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;

/** Provider screen for weekly working hours, breaks, and blocked dates. */
public class ManageAvailabilityActivity extends AppCompatActivity {

    private static final String[] DAYS = {
            "MONDAY", "TUESDAY", "WEDNESDAY", "THURSDAY",
            "FRIDAY", "SATURDAY", "SUNDAY"
    };

    private LinearLayout weeklyContainer, blockedContainer;
    private ProgressBar progressBar;
    private MaterialButton btnSave, btnAddBlockedDate;
    private final Map<String, DayViews> dayViews = new HashMap<>();
    private AvailabilityRepository repository;
    private String uid;

//    private static class DayViews {
//        CheckBox enabled;
//        Button start, end, breakStart, breakEnd;
//    }
private static class DayViews {
    CheckBox enabled;
    CheckBox breakEnabled;

    Button start;
    Button end;
    Button breakStart;
    Button breakEnd;
}

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_manage_availability);

        if (FirebaseAuth.getInstance().getCurrentUser() == null) {
            finish();
            return;
        }
        uid = FirebaseAuth.getInstance().getCurrentUser().getUid();
        repository = new AvailabilityRepository();

        TextView tvBack = findViewById(R.id.tvBack);
        weeklyContainer = findViewById(R.id.weeklyContainer);
        blockedContainer = findViewById(R.id.blockedContainer);
        progressBar = findViewById(R.id.progressBar);
        btnSave = findViewById(R.id.btnSaveAvailability);
        btnAddBlockedDate = findViewById(R.id.btnAddBlockedDate);

        tvBack.setOnClickListener(v -> finish());
        buildDayRows();
        btnSave.setOnClickListener(v -> saveAvailability());
        btnAddBlockedDate.setOnClickListener(v -> showDatePicker());

        loadData();
    }

    private void buildDayRows() {
        for (String day : DAYS) {
            LinearLayout card = new LinearLayout(this);
            card.setOrientation(LinearLayout.VERTICAL);
            card.setPadding(dp(14), dp(10), dp(14), dp(10));
            GradientDrawable cardBackground = new GradientDrawable();
            cardBackground.setColor(Color.WHITE);
            cardBackground.setCornerRadius(dp(14));
            cardBackground.setStroke(dp(1), Color.LTGRAY);
            card.setBackground(cardBackground);
            LinearLayout.LayoutParams cardParams = new LinearLayout.LayoutParams(
                    LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT);
            cardParams.bottomMargin = dp(10);
            weeklyContainer.addView(card, cardParams);

            DayViews views = new DayViews();
            views.enabled = new CheckBox(this);
            views.enabled.setText(day.substring(0, 1) + day.substring(1).toLowerCase(Locale.ROOT));
            views.enabled.setTextSize(16);
            views.enabled.setChecked(!day.equals("SUNDAY"));
            card.addView(views.enabled);

            LinearLayout hours = new LinearLayout(this);
            hours.setOrientation(LinearLayout.HORIZONTAL);
            hours.setGravity(Gravity.CENTER_VERTICAL);
            views.start = timeButton("09:00");
            views.end = timeButton("17:00");
            hours.addView(label("Open"));
            hours.addView(views.start, weightedParams());
            hours.addView(label("Close"));
            hours.addView(views.end, weightedParams());
            card.addView(hours);

            LinearLayout breaks = new LinearLayout(this);
            breaks.setOrientation(LinearLayout.HORIZONTAL);
            breaks.setGravity(Gravity.CENTER_VERTICAL);
            views.breakEnabled = new CheckBox(this);
            views.breakEnabled.setText("Break");
            views.breakEnabled.setTextSize(12);
            views.breakStart = timeButton("13:00");
            views.breakEnd = timeButton("14:00");
            breaks.addView(views.breakEnabled);
            breaks.addView(views.breakStart, weightedParams());
            breaks.addView(label("To"));
            breaks.addView(views.breakEnd, weightedParams());
            card.addView(breaks);

            views.start.setOnClickListener(v -> chooseTime(views.start));
            views.end.setOnClickListener(v -> chooseTime(views.end));
            views.breakStart.setOnClickListener(v -> chooseTime(views.breakStart));
            views.breakEnd.setOnClickListener(v -> chooseTime(views.breakEnd));
            dayViews.put(day, views);
        }
    }

    private TextView label(String value) {
        TextView text = new TextView(this);
        text.setText(value);
        text.setTextSize(12);
        text.setPadding(dp(3), 0, dp(3), 0);
        return text;
    }

    private Button timeButton(String value) {
        Button button = new Button(this);
        button.setText(value);
        button.setTextSize(12);
        return button;
    }

    private LinearLayout.LayoutParams weightedParams() {
        return new LinearLayout.LayoutParams(0, dp(44), 1);
    }

    private void chooseTime(Button target) {
        String[] parts = target.getText().toString().split(":");
        int hour = Integer.parseInt(parts[0]);
        int minute = Integer.parseInt(parts[1]);
        new TimePickerDialog(this, (picker, h, m) ->
                target.setText(String.format(Locale.getDefault(), "%02d:%02d", h, m)),
                hour, minute, true).show();
    }

    private void loadData() {
        setLoading(true);
        repository.loadWeeklyRules(uid, new AvailabilityRepository.RulesCallback() {
            @Override public void onSuccess(List<AvailabilityRule> rules) {
                for (AvailabilityRule rule : rules) {
                    DayViews views = dayViews.get(rule.getDayOfWeek());
                    if (views == null) continue;
                    views.enabled.setChecked(rule.isEnabled());
                    views.start.setText(rule.getStartTime());
                    views.end.setText(rule.getEndTime());
                    boolean hasBreak = !rule.getBreakStart().isEmpty() && !rule.getBreakEnd().isEmpty();
                    views.breakEnabled.setChecked(hasBreak);
                    views.breakStart.setText(hasBreak ? rule.getBreakStart() : "13:00");
                    views.breakEnd.setText(hasBreak ? rule.getBreakEnd() : "14:00");
                }
                loadBlockedDates();
            }
            @Override public void onError(Exception error) {
                setLoading(false);
                toast("Could not load availability: " + error.getMessage());
            }
        });
    }

    private void loadBlockedDates() {
        repository.loadBlockedDates(uid, new AvailabilityRepository.ResultCallbackWithDates() {
            @Override public void onSuccess(List<String> dates) {
                setLoading(false);
                renderBlockedDates(dates);
            }
            @Override public void onError(Exception error) {
                setLoading(false);
                toast("Could not load blocked dates: " + error.getMessage());
            }
        });
    }

    private void renderBlockedDates(List<String> dates) {
        blockedContainer.removeAllViews();
        if (dates.isEmpty()) {
            TextView empty = new TextView(this);
            empty.setText("No blocked dates added.");
            blockedContainer.addView(empty);
            return;
        }
        for (String date : dates) {
            LinearLayout row = new LinearLayout(this);
            row.setGravity(Gravity.CENTER_VERTICAL);
            TextView value = new TextView(this);
            value.setText(date);
            value.setTextSize(15);
            row.addView(value, new LinearLayout.LayoutParams(0,
                    LinearLayout.LayoutParams.WRAP_CONTENT, 1));
            Button remove = new Button(this);
            remove.setText("Remove");
            remove.setOnClickListener(v -> {
                setLoading(true);
                repository.removeBlockedDate(uid, date, new AvailabilityRepository.ResultCallback() {
                    @Override public void onSuccess() { loadBlockedDates(); }
                    @Override public void onError(Exception error) {
                        setLoading(false);
                        toast("Could not remove date: " + error.getMessage());
                    }
                });
            });
            row.addView(remove);
            blockedContainer.addView(row);
        }
    }

    private void showDatePicker() {
        Calendar now = Calendar.getInstance();
        new DatePickerDialog(this, (picker, year, month, day) -> {
            Calendar selected = Calendar.getInstance();
            selected.set(year, month, day, 0, 0, 0);
            selected.set(Calendar.MILLISECOND, 0);
            Calendar today = Calendar.getInstance();
            today.set(Calendar.HOUR_OF_DAY, 0);
            today.set(Calendar.MINUTE, 0);
            today.set(Calendar.SECOND, 0);
            today.set(Calendar.MILLISECOND, 0);
            if (selected.before(today)) {
                toast("A past date cannot be blocked.");
                return;
            }
            String date = new SimpleDateFormat("yyyy-MM-dd", Locale.US).format(selected.getTime());
            setLoading(true);
            repository.addBlockedDate(uid, date, new AvailabilityRepository.ResultCallback() {
                @Override public void onSuccess() { loadBlockedDates(); }
                @Override public void onError(Exception error) {
                    setLoading(false);
                    toast("Could not block date: " + error.getMessage());
                }
            });
        }, now.get(Calendar.YEAR), now.get(Calendar.MONTH), now.get(Calendar.DAY_OF_MONTH)).show();
    }

    private void saveAvailability() {
        List<AvailabilityRule> rules = new ArrayList<>();
        for (String day : DAYS) {
            DayViews v = dayViews.get(day);
            String start = v.start.getText().toString();
            String end = v.end.getText().toString();
            String breakStart = v.breakEnabled.isChecked() ? v.breakStart.getText().toString() : "";
            String breakEnd = v.breakEnabled.isChecked() ? v.breakEnd.getText().toString() : "";

            if (v.enabled.isChecked()) {
                if (toMinutes(start) >= toMinutes(end)) {
                    toast(day + ": closing time must be after opening time.");
                    return;
                }
                if (v.breakEnabled.isChecked() && (toMinutes(breakStart) >= toMinutes(breakEnd)
                        || toMinutes(breakStart) < toMinutes(start)
                        || toMinutes(breakEnd) > toMinutes(end))) {
                    toast(day + ": break must be inside working hours.");
                    return;
                }
            }
            rules.add(new AvailabilityRule(day, v.enabled.isChecked(),
                    start, end, breakStart, breakEnd));
        }

        setLoading(true);
        repository.saveWeeklyRules(uid, rules, new AvailabilityRepository.ResultCallback() {
            @Override public void onSuccess() {
                setLoading(false);
                toast("Weekly availability saved.");
            }
            @Override public void onError(Exception error) {
                setLoading(false);
                toast("Save failed: " + error.getMessage());
            }
        });
    }

    private int toMinutes(String time) {
        String[] parts = time.split(":");
        return Integer.parseInt(parts[0]) * 60 + Integer.parseInt(parts[1]);
    }

    private int dp(int value) {
        return (int) (value * getResources().getDisplayMetrics().density + 0.5f);
    }

    private void setLoading(boolean loading) {
        progressBar.setVisibility(loading ? View.VISIBLE : View.GONE);
        btnSave.setEnabled(!loading);
        btnAddBlockedDate.setEnabled(!loading);
    }

    private void toast(String message) {
        Toast.makeText(this, message, Toast.LENGTH_LONG).show();
    }
}
