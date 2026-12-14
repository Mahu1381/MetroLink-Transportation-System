package transport;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.Objects;

/** Abstract base: subclasses supply duration, fare and eligibility policies. */
public abstract class TransportPass {
    private final int id;
    private final Passenger passenger;
    private final LocalDate startDate, endDate;

    protected TransportPass(int id, Passenger passenger, LocalDate startDate, LocalDate endDate) {
        if (id <= 0) throw new IllegalArgumentException("Invalid pass ID.");
        this.id = id;
        this.passenger = Objects.requireNonNull(passenger);
        this.startDate = Objects.requireNonNull(startDate);
        this.endDate = Objects.requireNonNull(endDate);
        if (endDate.isBefore(startDate)) throw new IllegalArgumentException("Invalid validity period.");
    }
    public final int getId() { return id; }
    public final Passenger getPassenger() { return passenger; }
    public final LocalDate getStartDate() { return startDate; }
    public final LocalDate getEndDate() { return endDate; }
    public abstract PassType getType();
    public abstract int getDurationDays();
    public abstract BigDecimal getFare();
    public abstract boolean isEligible(Passenger passenger);
    public abstract String getEligibilityDescription();
    protected abstract TransportPass copy(Passenger passenger, LocalDate start, LocalDate end);

    public final PassStatus getStatus(LocalDate date) {
        if (date.isBefore(startDate)) return PassStatus.UPCOMING;
        if (date.isAfter(endDate)) return PassStatus.EXPIRED;
        return PassStatus.ACTIVE;
    }
    public final boolean overlaps(LocalDate start, LocalDate end) {
        return !end.isBefore(startDate) && !start.isAfter(endDate);
    }
    public final long getRemainingDays(LocalDate today) {
        return Math.max(0, java.time.temporal.ChronoUnit.DAYS.between(
                today.isBefore(startDate) ? startDate : today, endDate) + 1);
    }
    final TransportPass withPassenger(Passenger p) { return copy(p, startDate, endDate); }
    final TransportPass renew(LocalDate today) {
        if (!isEligible(passenger)) throw new IllegalArgumentException(getEligibilityDescription());
        if (getStatus(today) == PassStatus.UPCOMING)
            throw new IllegalArgumentException("An upcoming pass cannot be renewed before it starts.");
        LocalDate start = endDate.isBefore(today) ? today : startDate;
        LocalDate newEnd = endDate.isBefore(today) ? today.plusDays(getDurationDays() - 1L)
                : endDate.plusDays(getDurationDays());
        return copy(passenger, start, newEnd);
    }
    @Override public String toString() { return "T-" + id + " | " + getType(); }
}
