package transport;

import java.time.LocalDate;
import java.util.*;

/** Shared presentation operations; every UI invokes exactly the same business rules. */
public final class MenuController {
    public enum Page { DASHBOARD, PASSENGERS, PASSES, EXPIRED, HISTORY, FARES }
    public record Table(String[] columns,List<String[]> rows) {}
    private final PassManager manager;
    public MenuController(PassManager manager){this.manager=manager;}
    public PassManager manager(){return manager;}
    public static String money(java.math.BigDecimal fare){return fare.toPlainString()+" CU";}
    public static String[] passengerFields(){return new String[]{"Full name","Email address","Phone number","Institution (optional)","Student ID (optional)"};}
    public static String[] passengerValues(Passenger p){return new String[]{p.getName(),p.getEmail(),p.getPhone(),p.getInstitution(),p.getStudentId()};}
    public String register(String[] v){Passenger p=manager.registerPassenger(v[0],v[1],v[2],v[3],v[4]);return "Passenger registered successfully. ID: P-"+p.getId();}
    public String update(int id,String[] v){manager.updatePassenger(id,v[0],v[1],v[2],v[3],v[4]);return "Passenger P-"+id+" updated.";}
    public String apply(int id,PassType type,LocalDate start){return receipt(manager.applyForPass(id,type,start),"Application approved");}
    public String renew(int id){return receipt(manager.renewPass(id),"Renewal completed");}
    private String receipt(TransportPass p,String title){return title+"\nPass: T-"+p.getId()+" | "+p.getType()+"\nPassenger: "+p.getPassenger().getName()+"\nValid: "+p.getStartDate()+" through "+p.getEndDate()+" (inclusive)\nFare charged: "+money(p.getFare());}
    public String validity(int id){TransportPass p=manager.findPass(id);LocalDate d=manager.today();return "Pass T-"+id+" — "+p.getStatus(d)+"\nPassenger: "+p.getPassenger().getName()+" (P-"+p.getPassenger().getId()+")\nType: "+p.getType()+"\nValid from: "+p.getStartDate()+"\nValid through: "+p.getEndDate()+"\nRemaining validity days: "+p.getRemainingDays(d)+"\nChecked on: "+d;}
    public String dashboard(){return "Registered passengers: "+manager.getPassengers().size()+"\nActive passes: "+manager.passesWithStatus(PassStatus.ACTIVE).size()+"\nUpcoming passes: "+manager.passesWithStatus(PassStatus.UPCOMING).size()+"\nExpired passes: "+manager.passesWithStatus(PassStatus.EXPIRED).size()+"\nApplications / renewals: "+manager.getHistory().size()+"\nRecorded fares: "+money(manager.totalFares());}
    public Table passengers(List<Passenger> list){return new Table(new String[]{"ID","Name","Email","Phone","Student","Institution"},list.stream().map(p->new String[]{""+p.getId(),p.getName(),p.getEmail(),p.getPhone(),p.isStudent()?"Yes":"No",p.getInstitution()}).toList());}
    public Table passes(List<TransportPass> list){LocalDate d=manager.today();return new Table(new String[]{"Pass ID","Passenger ID","Passenger","Type","Starts","Expires","Status","Days left"},list.stream().map(p->new String[]{""+p.getId(),""+p.getPassenger().getId(),p.getPassenger().getName(),p.getType().toString(),p.getStartDate().toString(),p.getEndDate().toString(),p.getStatus(d).name(),""+p.getRemainingDays(d)}).toList());}
    public Table history(List<PassTransaction> list){return new Table(new String[]{"Ref","Action","Pass ID","Passenger ID","Type","Recorded","Period start","Period end","Fare (CU)"},list.stream().map(h->new String[]{""+h.getId(),h.getAction().name(),""+h.getPassId(),""+h.getPassengerId(),h.getType().toString(),h.getDate().toString(),h.getPeriodStart().toString(),h.getPeriodEnd().toString(),h.getFare().toPlainString()}).toList());}
    public Table fares(){return new Table(new String[]{"Pass type","Duration","Fare (CU)","Eligibility"},List.of(new String[]{"Monthly pass",MonthlyPass.DAYS+" days",MonthlyPass.FARE.toPlainString(),"Any registered passenger"},new String[]{"Student pass",StudentPass.DAYS+" days",StudentPass.FARE.toPlainString(),"Institution and student ID required"}));}
}
