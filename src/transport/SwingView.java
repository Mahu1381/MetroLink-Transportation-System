package transport;

import java.awt.*;
import java.time.LocalDate;
import javax.swing.*;
import javax.swing.border.EmptyBorder;
import javax.swing.table.DefaultTableModel;

/** Fully functional JDK-only GUI. Same controller and data as the JavaFX UI. */
public final class SwingView {
    private static final Color NAV=new Color(16,42,58), ACCENT=new Color(0,112,108), BG=new Color(240,245,247), INK=new Color(20,43,55);
    private final MenuController c;
    private final JFrame frame=new JFrame("MetroLink | Public Transportation System");
    private final JPanel content=new JPanel(new BorderLayout(12,12));
    private final JLabel heading=new JLabel();
    private final JLabel status=new JLabel("Ready");
    private MenuController.Page current=MenuController.Page.DASHBOARD;
    private JTable table;
    private SwingView(PassManager manager){c=new MenuController(manager);build();}
    public static void launch(){SwingUtilities.invokeLater(()->{try{UIManager.setLookAndFeel(UIManager.getSystemLookAndFeelClassName());new SwingView(TransportSystem.open());}catch(Exception e){JOptionPane.showMessageDialog(null,e.getMessage(),"Startup failed",JOptionPane.ERROR_MESSAGE);}});}
    private void build(){
        frame.setDefaultCloseOperation(JFrame.EXIT_ON_CLOSE);frame.setSize(1150,700);frame.setMinimumSize(new Dimension(850,520));frame.setLocationRelativeTo(null);
        JPanel root=new JPanel(new BorderLayout());root.setBackground(BG);
        JPanel nav=new JPanel();nav.setLayout(new BoxLayout(nav,BoxLayout.Y_AXIS));nav.setBackground(NAV);nav.setBorder(new EmptyBorder(25,15,20,15));nav.setPreferredSize(new Dimension(215,0));
        JLabel brand=new JLabel("MetroLink");brand.setFont(new Font("SansSerif",Font.BOLD,27));brand.setForeground(Color.WHITE);brand.setAlignmentX(Component.LEFT_ALIGNMENT);nav.add(brand);
        JLabel sub=new JLabel("TRANSIT PASS DESK");sub.setForeground(new Color(164,205,211));sub.setAlignmentX(Component.LEFT_ALIGNMENT);nav.add(sub);nav.add(Box.createVerticalStrut(30));
        for(MenuController.Page p:MenuController.Page.values()){JButton b=new JButton(title(p));b.setAlignmentX(Component.LEFT_ALIGNMENT);b.setMaximumSize(new Dimension(185,42));b.setHorizontalAlignment(SwingConstants.LEFT);b.addActionListener(e->show(p));nav.add(b);nav.add(Box.createVerticalStrut(7));}
        nav.add(Box.createVerticalGlue());JButton exit=new JButton("Exit application");exit.setAlignmentX(Component.LEFT_ALIGNMENT);exit.addActionListener(e->frame.dispose());nav.add(exit);
        JPanel main=new JPanel(new BorderLayout(12,12));main.setBorder(new EmptyBorder(24,24,16,24));main.setBackground(BG);
        heading.setFont(new Font("SansSerif",Font.BOLD,28));heading.setForeground(INK);main.add(heading,BorderLayout.NORTH);content.setOpaque(false);main.add(content,BorderLayout.CENTER);
        status.setForeground(INK);main.add(status,BorderLayout.SOUTH);root.add(nav,BorderLayout.WEST);root.add(main,BorderLayout.CENTER);frame.setContentPane(root);show(current);frame.setVisible(true);
    }
    private static String title(MenuController.Page p){return switch(p){case DASHBOARD->"Dashboard";case PASSENGERS->"Passengers";case PASSES->"Transport passes";case EXPIRED->"Expired passes";case HISTORY->"Transaction history";case FARES->"Fare & eligibility";};}
    private JButton action(String label,Runnable r){JButton b=new JButton(label);b.addActionListener(e->{try{r.run();}catch(RuntimeException ex){JOptionPane.showMessageDialog(frame,ex.getMessage(),"Unable to complete operation",JOptionPane.ERROR_MESSAGE);}});return b;}
    private void show(MenuController.Page p){
        current=p;heading.setText(title(p));content.removeAll();table=null;
        JPanel tools=new JPanel(new FlowLayout(FlowLayout.LEFT,7,4));tools.setOpaque(false);content.add(tools,BorderLayout.NORTH);
        switch(p){
            case DASHBOARD -> {tools.add(action("Register passenger",this::register));tools.add(action("Apply for pass",this::apply));tools.add(action("Renew pass",this::renew));tools.add(action("Check validity",this::validity));
                JPanel dashboard=new JPanel(new BorderLayout(15,15));dashboard.setOpaque(false);JLabel welcome=new JLabel("Manage passengers, passes and validity in one place.");welcome.setFont(new Font("SansSerif",Font.PLAIN,17));dashboard.add(welcome,BorderLayout.NORTH);
                JPanel cards=new JPanel(new GridLayout(2,3,12,12));cards.setOpaque(false);for(String s:c.dashboard().split("\n")){String[] pair=s.split(": ",2);JPanel card=new JPanel(new BorderLayout(0,8));card.setBackground(Color.WHITE);card.setBorder(new EmptyBorder(20,18,20,18));JLabel value=new JLabel(pair[1]);value.setFont(new Font("SansSerif",Font.BOLD,30));value.setForeground(ACCENT);card.add(value,BorderLayout.CENTER);card.add(new JLabel(pair[0]),BorderLayout.NORTH);cards.add(card);}dashboard.add(cards,BorderLayout.CENTER);JTextArea note=new JTextArea("PASS POLICY\nOne pass per passenger on any date. Early renewal adds a full period after expiry; expired renewal starts today.\nStudent passes require an institution and student ID. All successful changes are saved automatically.");note.setEditable(false);note.setLineWrap(true);note.setWrapStyleWord(true);note.setBorder(new EmptyBorder(15,15,15,15));dashboard.add(note,BorderLayout.SOUTH);content.add(dashboard,BorderLayout.CENTER);}
            case PASSENGERS -> {tools.add(action("Register",this::register));tools.add(action("Edit selected / ID",this::edit));tools.add(action("View passenger passes",this::passengerPasses));tools.add(action("Passenger history",this::passengerHistory));JTextField q=new JTextField(14);tools.add(q);tools.add(action("Search",()->setTable(c.passengers(c.manager().searchPassengers(q.getText())))));q.addActionListener(e->setTable(c.passengers(c.manager().searchPassengers(q.getText()))));setTable(c.passengers(c.manager().getPassengers()));}
            case PASSES -> {tools.add(action("Apply",this::apply));tools.add(action("Renew",this::renew));tools.add(action("Check validity",this::validity));tools.add(action("All",()->setTable(c.passes(c.manager().getPasses()))));for(PassStatus s:PassStatus.values())tools.add(action(s.name(),()->setTable(c.passes(c.manager().passesWithStatus(s)))));setTable(c.passes(c.manager().getPasses()));}
            case EXPIRED -> {tools.add(action("Renew selected / ID",this::renew));tools.add(action("Check validity",this::validity));tools.add(action("Refresh",()->show(p)));setTable(c.passes(c.manager().passesWithStatus(PassStatus.EXPIRED)));}
            case HISTORY -> {tools.add(action("All history",()->setTable(c.history(c.manager().getHistory()))));tools.add(action("Filter by passenger ID",this::passengerHistory));setTable(c.history(c.manager().getHistory()));}
            case FARES -> setTable(c.fares());
        }
        status.setText("Date: "+c.manager().today()+"  |  Local records • automatically saved");content.revalidate();content.repaint();
    }
    private void setTable(MenuController.Table t){Component old=((BorderLayout)content.getLayout()).getLayoutComponent(BorderLayout.CENTER);if(old!=null)content.remove(old);table=new JTable(new DefaultTableModel(t.rows().toArray(String[][]::new),t.columns()){@Override public boolean isCellEditable(int r,int col){return false;}});table.setAutoCreateRowSorter(true);table.setRowHeight(28);table.setFillsViewportHeight(true);table.setSelectionMode(ListSelectionModel.SINGLE_SELECTION);table.getTableHeader().setReorderingAllowed(false);content.add(new JScrollPane(table),BorderLayout.CENTER);content.revalidate();content.repaint();status.setText(t.rows().size()+" record(s)  |  "+c.manager().today());}
    private Integer askId(String label,boolean selected){if(selected&&table!=null&&table.getSelectedRow()>=0)return Validation.id(table.getValueAt(table.getSelectedRow(),0).toString());String s=JOptionPane.showInputDialog(frame,label+" (numeric part only)");return s==null?null:Validation.id(s);}
    private String[] form(String title,String[] values){String[] names=MenuController.passengerFields();JPanel panel=new JPanel(new GridLayout(0,2,8,8));JTextField[] fields=new JTextField[names.length];for(int i=0;i<names.length;i++){panel.add(new JLabel(names[i]));fields[i]=new JTextField(values==null?"":values[i],24);panel.add(fields[i]);}if(JOptionPane.showConfirmDialog(frame,panel,title,JOptionPane.OK_CANCEL_OPTION)!=JOptionPane.OK_OPTION)return null;String[] v=new String[fields.length];for(int i=0;i<v.length;i++)v[i]=fields[i].getText();return v;}
    private void result(String msg){JOptionPane.showMessageDialog(frame,msg,"MetroLink",JOptionPane.INFORMATION_MESSAGE);show(current);}
    private void register(){String[] v=form("Register passenger",null);if(v!=null)result(c.register(v));}
    private void edit(){Integer id=askId("Passenger ID",current==MenuController.Page.PASSENGERS);if(id==null)return;String[] v=form("Edit P-"+id,MenuController.passengerValues(c.manager().findPassenger(id)));if(v!=null)result(c.update(id,v));}
    private void apply(){if(c.manager().getPassengers().isEmpty())throw new IllegalArgumentException("Register a passenger first.");JComboBox<Passenger> people=new JComboBox<>(c.manager().getPassengers().toArray(Passenger[]::new));JComboBox<PassType> types=new JComboBox<>(PassType.values());JTextField start=new JTextField(c.manager().today().toString(),12);JPanel p=new JPanel(new GridLayout(0,2,8,8));p.add(new JLabel("Passenger"));p.add(people);p.add(new JLabel("Pass type"));p.add(types);p.add(new JLabel("Start date (YYYY-MM-DD)"));p.add(start);p.add(new JLabel("Monthly: 30 days / 50 CU"));p.add(new JLabel("Student: 90 days / 75 CU"));if(JOptionPane.showConfirmDialog(frame,p,"Apply for pass",JOptionPane.OK_CANCEL_OPTION)==JOptionPane.OK_OPTION)result(c.apply(((Passenger)people.getSelectedItem()).getId(),(PassType)types.getSelectedItem(),LocalDate.parse(start.getText().strip())));}
    private boolean selectedPass(){return current==MenuController.Page.PASSES||current==MenuController.Page.EXPIRED;}
    private void renew(){Integer id=askId("Pass ID",selectedPass());if(id==null)return;TransportPass p=c.manager().findPass(id);if(JOptionPane.showConfirmDialog(frame,c.validity(id)+"\nRenew for "+p.getDurationDays()+" days at "+MenuController.money(p.getFare())+"?","Confirm renewal",JOptionPane.YES_NO_OPTION)==JOptionPane.YES_OPTION)result(c.renew(id));}
    private void validity(){Integer id=askId("Pass ID",selectedPass());if(id!=null)JOptionPane.showMessageDialog(frame,c.validity(id),"Pass validity",JOptionPane.INFORMATION_MESSAGE);}
    private void passengerPasses(){Integer id=askId("Passenger ID",current==MenuController.Page.PASSENGERS);if(id!=null){show(MenuController.Page.PASSES);setTable(c.passes(c.manager().passesFor(id)));}}
    private void passengerHistory(){Integer id=askId("Passenger ID",current==MenuController.Page.PASSENGERS);if(id!=null){show(MenuController.Page.HISTORY);setTable(c.history(c.manager().historyFor(id)));}}
}
