package transport;

import java.io.*;
import java.nio.file.*;
import java.time.*;
import java.math.BigDecimal;
import java.util.Comparator;

/** Standalone regression tests, no external libraries required. */
public final class PassManagerTest {
    private static int checks;
    private static void check(boolean condition,String message){if(!condition)throw new AssertionError(message);checks++;System.out.println("PASS: "+message);}
    private static void rejects(Runnable work,String message){try{work.run();throw new AssertionError("Expected rejection: "+message);}catch(IllegalArgumentException e){checks++;System.out.println("PASS: "+message);}}
    private static Clock at(String date){return Clock.fixed(LocalDate.parse(date).atStartOfDay(ZoneOffset.UTC).toInstant(),ZoneOffset.UTC);}
    public static void main(String[] args)throws Exception{
        Path dir=Files.createTempDirectory("metrolink-test-");
        try{
            PassManager m=new PassManager(dir,at("2026-01-01"));
            check(m.getPassengers().isEmpty(),"Fresh system is empty");
            Passenger a=m.registerPassenger("Alex | Ahmed","alex@example.com","+1 555 123 4567","","");
            Passenger b=m.registerPassenger("Sam Student","sam@example.com","5551234568","City University","ST-123");
            check(a.getId()==1001&&b.getId()==1002,"Automatic unique passenger IDs");
            rejects(()->m.registerPassenger("Other","ALEX@example.com","5551234567","",""),"Duplicate email is rejected case-insensitively");
            rejects(()->m.registerPassenger("Bad","bad-email","5551234567","",""),"Invalid email rejected");
            rejects(()->m.registerPassenger("Bad","bad@example.com","12","",""),"Invalid phone rejected");
            rejects(()->m.registerPassenger("Bad","bad@example.com","5551234567","School",""),"Incomplete student profile rejected");
            rejects(()->m.applyForPass(a.getId(),PassType.STUDENT,m.today()),"Non-student cannot buy student pass");
            rejects(()->m.applyForPass(a.getId(),PassType.MONTHLY,m.today().minusDays(1)),"Past application start rejected");
            rejects(()->m.applyForPass(a.getId(),PassType.MONTHLY,m.today().plusDays(91)),"Too-distant application start rejected");
            TransportPass monthly=m.applyForPass(a.getId(),PassType.MONTHLY,m.today());
            TransportPass student=m.applyForPass(b.getId(),PassType.STUDENT,m.today());
            check(monthly instanceof MonthlyPass&&student instanceof StudentPass,"Correct subclasses created polymorphically");
            check(monthly.getEndDate().equals(LocalDate.parse("2026-01-30")),"Monthly validity inclusive 30 days");
            check(student.getEndDate().equals(LocalDate.parse("2026-03-31")),"Student validity inclusive 90 days");
            check(monthly.getStatus(monthly.getEndDate())==PassStatus.ACTIVE&&monthly.getRemainingDays(monthly.getEndDate())==1,"Last valid day counts as active");
            check(monthly.getStatus(monthly.getEndDate().plusDays(1))==PassStatus.EXPIRED&&monthly.getRemainingDays(monthly.getEndDate().plusDays(1))==0,"Expiration starts next day");
            rejects(()->m.applyForPass(a.getId(),PassType.MONTHLY,m.today()),"Duplicate active pass prevented");
            rejects(()->m.applyForPass(b.getId(),PassType.MONTHLY,m.today()),"Overlapping different pass types prevented");
            TransportPass upcoming=m.applyForPass(a.getId(),PassType.MONTHLY,LocalDate.parse("2026-01-31"));
            check(upcoming.getStatus(m.today())==PassStatus.UPCOMING,"Adjacent future pass allowed");
            rejects(()->m.renewPass(upcoming.getId()),"Upcoming pass cannot be renewed yet");
            rejects(()->m.renewPass(monthly.getId()),"Early renewal cannot overlap existing future pass");
            TransportPass renewed=m.renewPass(student.getId());
            check(renewed.getEndDate().equals(LocalDate.parse("2026-06-29"))&&renewed.getStartDate().equals(student.getStartDate()),"Early renewal preserves remaining days and adds 90 days");
            check(m.getHistory().size()==4&&m.totalFares().compareTo(new BigDecimal("250.00"))==0,"Applications and renewal history with correct fares");
            check(m.historyFor(a.getId()).size()==2&&m.passesFor(b.getId()).size()==1,"Passenger-level history and pass index");
            m.updatePassenger(b.getId(),"Sam Updated","sam@example.com","5551234568","","");
            check(m.findPass(student.getId()).getPassenger().getName().equals("Sam Updated"),"Passenger relationship updated across passes");
            rejects(()->m.renewPass(student.getId()),"Student eligibility rechecked at renewal");
            check(m.searchPassengers("alex").size()==1&&m.searchPassengers("P-1001").size()==1,"Passenger search by name and prefixed ID");
            PassManager later=new PassManager(dir,at("2026-04-01"));
            check(later.getPassengers().size()==2&&later.getPasses().size()==3&&later.getHistory().size()==4,"All records restored from disk");
            check(later.findPassenger(a.getId()).getName().equals("Alex | Ahmed"),"Delimited text round-trips safely");
            check(later.passesWithStatus(PassStatus.EXPIRED).size()==2,"Expired filter recomputes using current date");
            TransportPass restarted=later.renewPass(monthly.getId());
            check(restarted.getStartDate().equals(LocalDate.parse("2026-04-01"))&&restarted.getEndDate().equals(LocalDate.parse("2026-04-30")),"Expired renewal starts today, not old expiry");
            check(later.historyFor(a.getId()).size()==3,"Original history preserved after expired renewal");
            Passenger next=later.registerPassenger("New Person","new@example.com","5551234569","","");
            check(next.getId()==1003,"ID sequence resumes after restart");
            check(later.applyForPass(next.getId(),PassType.MONTHLY,later.today()).getId()==5004,"Pass sequence resumes after restart");
            check(later.getHistory().getLast().getId()==6,"History sequence resumes after restart");
            rejects(()->later.findPass(9999),"Unknown pass handled");
            rejects(()->later.findPassenger(9999),"Unknown passenger handled");
            try{later.getPassengers().clear();throw new AssertionError("Mutable collection exposed");}catch(UnsupportedOperationException e){check(true,"Collection access is read-only");}
            Path blocked=dir.resolve("blocked");Files.writeString(blocked,"not a directory");PassManager cannotSave=new PassManager(blocked,at("2026-01-01"));
            try{cannotSave.registerPassenger("Failed","failure@example.com","5551234567","","");throw new AssertionError("Expected write error");}catch(UncheckedIOException e){check(cannotSave.getPassengers().isEmpty(),"Failed write does not change in-memory state");}
            Files.writeString(dir.resolve("transport.txt"),"CORRUPTED");
            try{new PassManager(dir);throw new AssertionError("Expected read error");}catch(IOException e){check(Files.readString(dir.resolve("transport.txt")).equals("CORRUPTED"),"Corrupt data fails safely without overwriting original");}
            System.out.println("\nALL "+checks+" CHECKS PASSED");
        }finally{try(var paths=Files.walk(dir)){for(Path p:paths.sorted(Comparator.reverseOrder()).toList())Files.deleteIfExists(p);}}
    }
}
