package transport;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.Objects;

/** Immutable audit record for an approved application or renewal. */
public final class PassTransaction {
    public enum Action { APPLICATION, RENEWAL }
    private final int id, passId, passengerId;
    private final Action action;
    private final PassType type;
    private final LocalDate date, periodStart, periodEnd;
    private final BigDecimal fare;
    public PassTransaction(int id, int passId, int passengerId, Action action, PassType type,
                           LocalDate date, LocalDate periodStart, LocalDate periodEnd, BigDecimal fare) {
        if (id <= 0 || passId <= 0 || passengerId <= 0) throw new IllegalArgumentException("Invalid transaction ID.");
        this.id=id; this.passId=passId; this.passengerId=passengerId;
        this.action=Objects.requireNonNull(action); this.type=Objects.requireNonNull(type);
        this.date=Objects.requireNonNull(date); this.periodStart=Objects.requireNonNull(periodStart);
        this.periodEnd=Objects.requireNonNull(periodEnd); this.fare=Objects.requireNonNull(fare);
        if (periodEnd.isBefore(periodStart) || fare.signum() < 0) throw new IllegalArgumentException("Invalid transaction.");
    }
    public int getId(){return id;} public int getPassId(){return passId;} public int getPassengerId(){return passengerId;}
    public Action getAction(){return action;} public PassType getType(){return type;}
    public LocalDate getDate(){return date;} public LocalDate getPeriodStart(){return periodStart;}
    public LocalDate getPeriodEnd(){return periodEnd;} public BigDecimal getFare(){return fare;}
}
