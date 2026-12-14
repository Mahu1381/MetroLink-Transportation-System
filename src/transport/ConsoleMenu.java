package transport;
import java.time.LocalDate;
import java.util.Scanner;

/** Menu-driven terminal interface for testing or headless operation. */
public final class ConsoleMenu {
    private final Scanner in=new Scanner(System.in);
    private final MenuController c;
    public ConsoleMenu(PassManager m){c=new MenuController(m);}
    public static void main(String[] args){try{new ConsoleMenu(TransportSystem.open()).run();}catch(Exception e){System.err.println("Startup failed: "+e.getMessage());}}
    private String ask(String prompt){System.out.print(prompt+": ");return in.nextLine().strip();}
    private int id(String label){return Validation.id(ask(label));}
    private String[] fields(){String[] labels=MenuController.passengerFields(),v=new String[labels.length];for(int i=0;i<v.length;i++)v[i]=ask(labels[i]);return v;}
    private void table(MenuController.Table t){System.out.println(String.join(" | ",t.columns()));for(String[] r:t.rows())System.out.println(String.join(" | ",r));if(t.rows().isEmpty())System.out.println("No records.");}
    public void run(){while(true){
        System.out.println("\n=== MetroLink | Public Transportation System ===\n1 Dashboard  2 Register passenger  3 Update passenger  4 List/search passengers\n5 Apply for pass  6 Renew pass  7 Check validity  8 All passes\n9 Passenger passes  10 Expired passes  11 All history  12 Passenger history  13 Fares  0 Exit");
        if(!in.hasNextLine())return;
        try{switch(ask("Choice")){
            case "0" -> {return;}
            case "1" -> System.out.println(c.dashboard());
            case "2" -> System.out.println(c.register(fields()));
            case "3" -> {int i=id("Passenger ID");c.manager().findPassenger(i);System.out.println(c.update(i,fields()));}
            case "4" -> table(c.passengers(c.manager().searchPassengers(ask("Search (blank for all)"))));
            case "5" -> {int i=id("Passenger ID");String type=ask("Type (1 monthly, 2 student)");if(!type.equals("1")&&!type.equals("2"))throw new IllegalArgumentException("Invalid type.");String start=ask("Start date YYYY-MM-DD (blank for today)");System.out.println(c.apply(i,type.equals("1")?PassType.MONTHLY:PassType.STUDENT,start.isEmpty()?c.manager().today():LocalDate.parse(start)));}
            case "6" -> System.out.println(c.renew(id("Pass ID")));
            case "7" -> System.out.println(c.validity(id("Pass ID")));
            case "8" -> table(c.passes(c.manager().getPasses()));
            case "9" -> table(c.passes(c.manager().passesFor(id("Passenger ID"))));
            case "10" -> table(c.passes(c.manager().passesWithStatus(PassStatus.EXPIRED)));
            case "11" -> table(c.history(c.manager().getHistory()));
            case "12" -> table(c.history(c.manager().historyFor(id("Passenger ID"))));
            case "13" -> table(c.fares());
            default -> System.out.println("Choose a valid menu number.");
        }}catch(RuntimeException e){System.out.println("Error: "+e.getMessage());if(!in.hasNextLine())return;}
    }}
}
