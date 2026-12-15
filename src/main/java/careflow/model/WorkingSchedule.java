package careflow.model;

import java.io.Serializable;
import java.time.DayOfWeek;
import java.time.Duration;
import java.time.LocalDate;
import java.time.LocalTime;
import java.util.ArrayList;
import java.util.Collections;
import java.util.EnumSet;
import java.util.List;
import java.util.Set;

public class WorkingSchedule implements Serializable {
    private final Set<DayOfWeek> workingDays;
    private final LocalTime startTime;
    private final LocalTime endTime;
    private final int slotMinutes;

    // The service must call validate(...) before creating a WorkingSchedule
    public WorkingSchedule(Set<DayOfWeek> workingDays, LocalTime startTime,
                           LocalTime endTime, int slotMinutes) {
        EnumSet<DayOfWeek> copy = EnumSet.noneOf(DayOfWeek.class);
        copy.addAll(workingDays);
        this.workingDays = copy;
        this.startTime = startTime;
        this.endTime = endTime;
        this.slotMinutes = slotMinutes;
    }

    public Set<DayOfWeek> getWorkingDays() {
        return Collections.unmodifiableSet(workingDays);
    }
    public LocalTime getStartTime() {
        return startTime;
    }
    public LocalTime getEndTime() {
        return endTime;
    }
    public int getSlotMinutes() {
        return slotMinutes;
    }

    // ---------- validation ----------
    //returns every problem found. if list is empty then valid
    public static List<String> validate(Set<DayOfWeek> workingDays, LocalTime startTime,
                                        LocalTime endTime, int slotMinutes) {
        List<String> errors = new ArrayList<>();

        if (workingDays == null || workingDays.isEmpty()) {
            errors.add("At least one working day is required.");
        }
        if (startTime == null) {
            errors.add("Start time is required.");
        }
        if (endTime == null) {
            errors.add("End time is required.");
        }
        if (slotMinutes <= 0) {
            errors.add("Appointment duration must be greater than 0 minutes.");
        }

        // These checks only make sense if the values above exist
        if (startTime != null && endTime != null) {
            if (!startTime.isBefore(endTime)) {
                errors.add("Start time must be before end time.");
            } else if (slotMinutes > 0
                    && Duration.between(startTime, endTime).toMinutes() < slotMinutes) {
                errors.add("The working hours must fit at least one appointment.");
            }
        }
        return errors;
    }

    //scheduling logic
    public boolean isWorkingTime(LocalDate date, LocalTime time) {
        if (!workingDays.contains(date.getDayOfWeek())) {
            return false;
        }
        long offset = Duration.between(startTime, time).getSeconds();
        long slotSeconds = slotMinutes * 60L;
        long totalSeconds = Duration.between(startTime, endTime).getSeconds();

        return offset >= 0
                && offset + slotSeconds <= totalSeconds
                && offset % slotSeconds == 0;
    }
    //slot start times on that date
    public List<LocalTime> generateSlots(LocalDate date) {
        List<LocalTime> slots = new ArrayList<>();
        if (!workingDays.contains(date.getDayOfWeek())) {
            return slots;
        }
        int totalMinutes = (int) Duration.between(startTime, endTime).toMinutes();
        for (int m = 0; m + slotMinutes <= totalMinutes; m += slotMinutes) {
            slots.add(startTime.plusMinutes(m));
        }
        return slots;
    }
}
