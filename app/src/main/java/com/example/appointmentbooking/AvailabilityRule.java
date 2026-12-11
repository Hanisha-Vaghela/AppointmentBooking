package com.example.appointmentbooking;

/** One provider's weekly working-hours rule. Times use 24-hour HH:mm format. */
public class AvailabilityRule {
    private final String dayOfWeek;
    private final boolean enabled;
    private final String startTime;
    private final String endTime;
    private final String breakStart;
    private final String breakEnd;

    public AvailabilityRule(String dayOfWeek, boolean enabled, String startTime,
                            String endTime, String breakStart, String breakEnd) {
        this.dayOfWeek = dayOfWeek;
        this.enabled = enabled;
        this.startTime = startTime;
        this.endTime = endTime;
        this.breakStart = breakStart;
        this.breakEnd = breakEnd;
    }

    public String getDayOfWeek() { return dayOfWeek; }
    public boolean isEnabled() { return enabled; }
    public String getStartTime() { return startTime; }
    public String getEndTime() { return endTime; }
    public String getBreakStart() { return breakStart; }
    public String getBreakEnd() { return breakEnd; }
}
