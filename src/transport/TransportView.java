package transport;

import javafx.beans.property.ReadOnlyStringWrapper;
import javafx.collections.FXCollections;
import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.scene.Node;
import javafx.scene.control.*;
import javafx.scene.layout.*;
import java.util.EnumMap;
import java.util.Map;

/** JavaFX menu-driven graphical interface built in Java, without FXML. */
public final class TransportView {
    private final MenuController c;
    private final BorderPane root = new BorderPane();
    private final VBox body = new VBox(16);
    private final Label heading = new Label();
    private final Label subheading = new Label();
    private final Label status = new Label();
    private final Label dateBadge = new Label();
    private final Map<MenuController.Page, Button> navButtons = new EnumMap<>(MenuController.Page.class);
    private MenuController.Page current = MenuController.Page.DASHBOARD;
    private TableView<String[]> table;
    private VBox nav;

    public TransportView(PassManager m) {
        c = new MenuController(m);
    }

    public BorderPane build() {
        root.getStyleClass().add("app-shell");
        root.setLeft(createSidebar());
        root.setCenter(createMainArea());
        show(current);
        return root;
    }

    private Node createSidebar() {
        nav = new VBox(10);
        nav.getStyleClass().add("nav");
        nav.setPrefWidth(250);
        nav.setPadding(new Insets(28, 18, 24, 18));

        Label brand = new Label("MetroLink");
        brand.getStyleClass().add("brand");
        Label sub = new Label("SMART TRANSIT PASS DESK");
        sub.getStyleClass().add("nav-sub");

        VBox brandBox = new VBox(6, brand, sub);
        brandBox.getStyleClass().add("brand-box");

        Label section = new Label("NAVIGATION");
        section.getStyleClass().add("nav-section");

        nav.getChildren().addAll(brandBox, section);

        for (MenuController.Page p : MenuController.Page.values()) {
            Button b = button(title(p), () -> show(p));
            b.getStyleClass().addAll("nav-button", "secondary-button");
            b.setMaxWidth(Double.MAX_VALUE);
            navButtons.put(p, b);
            nav.getChildren().add(b);
        }

        Region spacer = new Region();
        VBox.setVgrow(spacer, Priority.ALWAYS);

        VBox helperCard = new VBox(8);
        helperCard.getStyleClass().add("helper-card");
        Label helperTitle = new Label("Operator Notes");
        helperTitle.getStyleClass().add("helper-title");
        Label helperText = new Label("Apply, renew and validate passes from one dashboard. Every approved change is saved automatically to local records.");
        helperText.setWrapText(true);
        helperText.getStyleClass().add("helper-text");
        helperCard.getChildren().addAll(helperTitle, helperText);

        Button exitButton = button("Exit application", () -> javafx.application.Platform.exit());
        exitButton.getStyleClass().addAll("nav-button", "danger-button");
        exitButton.setMaxWidth(Double.MAX_VALUE);

        nav.getChildren().addAll(spacer, helperCard, exitButton);
        return nav;
    }

    private Node createMainArea() {
        VBox main = new VBox(18);
        main.setPadding(new Insets(26));

        VBox headerCard = new VBox(8);
        headerCard.getStyleClass().add("header-card");

        HBox headerTop = new HBox();
        headerTop.setAlignment(Pos.CENTER_LEFT);

        VBox titleBox = new VBox(6, heading, subheading);
        HBox.setHgrow(titleBox, Priority.ALWAYS);

        heading.getStyleClass().add("heading");
        subheading.getStyleClass().add("subheading");
        dateBadge.getStyleClass().add("date-badge");

        headerTop.getChildren().addAll(titleBox, dateBadge);
        headerCard.getChildren().add(headerTop);

        VBox contentRegion = new VBox(16, headerCard, body, status);
        VBox.setVgrow(body, Priority.ALWAYS);
        status.getStyleClass().add("status-bar");

        main.getChildren().add(contentRegion);
        VBox.setVgrow(contentRegion, Priority.ALWAYS);
        return main;
    }

    private static String title(MenuController.Page p) {
        return switch (p) {
            case DASHBOARD -> "Dashboard";
            case PASSENGERS -> "Passengers";
            case PASSES -> "Transport passes";
            case EXPIRED -> "Expired passes";
            case HISTORY -> "Transaction history";
            case FARES -> "Fare & eligibility";
        };
    }

    private Button button(String text, Runnable r) {
        Button b = new Button(text);
        b.setOnAction(e -> {
            try {
                r.run();
            } catch (RuntimeException ex) {
                alert(Alert.AlertType.ERROR, "Unable to complete operation", ex.getMessage());
            }
        });
        return b;
    }

    private void markActivePage(MenuController.Page page) {
        navButtons.forEach((p, b) -> {
            b.getStyleClass().remove("active-nav");
            if (p == page) b.getStyleClass().add("active-nav");
        });
    }

    private FlowPane toolPane() {
        FlowPane tools = new FlowPane(10, 10);
        tools.setAlignment(Pos.CENTER_LEFT);
        tools.getStyleClass().add("toolbar-card");
        return tools;
    }

    private VBox card(Node... nodes) {
        VBox box = new VBox(14, nodes);
        box.getStyleClass().add("content-card");
        return box;
    }

    private void show(MenuController.Page p) {
        current = p;
        markActivePage(p);
        heading.setText(title(p));
        subheading.setText(switch (p) {
            case DASHBOARD -> "Overview of passengers, active passes and quick actions.";
            case PASSENGERS -> "Register, update and search transportation passengers.";
            case PASSES -> "Apply, renew and inspect all transport passes.";
            case EXPIRED -> "Review expired passes and renew them when needed.";
            case HISTORY -> "Track pass applications and renewals over time.";
            case FARES -> "Compare pass durations, eligibility rules and fares.";
        });
        dateBadge.setText("Today • " + c.manager().today());
        body.getChildren().clear();
        table = null;

        FlowPane tools = toolPane();
        body.getChildren().add(tools);

        switch (p) {
            case DASHBOARD -> {
                tools.getChildren().addAll(
                        actionButton("Register passenger", this::register, true),
                        actionButton("Apply for pass", this::apply, true),
                        actionButton("Renew pass", this::renew, false),
                        actionButton("Check validity", this::validity, false)
                );

                Label welcome = new Label("MetroLink gives your team a single, clean workspace to manage transit eligibility, pass issuance, renewals and validity checks.");
                welcome.setWrapText(true);
                welcome.getStyleClass().add("intro");

                GridPane cards = metricGrid();
                int i = 0;
                for (String s : c.dashboard().split("\n")) {
                    String[] pair = s.split(": ", 2);
                    Label label = new Label(pair[0]);
                    label.getStyleClass().add("metric-label");
                    Label value = new Label(pair[1]);
                    value.getStyleClass().add("metric");
                    VBox metricCard = new VBox(8, label, value);
                    metricCard.getStyleClass().add("metric-card");
                    metricCard.setMaxWidth(Double.MAX_VALUE);
                    cards.add(metricCard, i % 3, i / 3);
                    i++;
                }

                VBox policy = card(
                        sectionTitle("Pass Policy"),
                        wrapLabel("• Only one active pass is allowed for a passenger at a time.\n" +
                                "• Early renewal preserves the current validity and extends it forward.\n" +
                                "• Student passes require both institution and student ID.\n" +
                                "• The system automatically identifies expired passes and saves the history.")
                );
                policy.getStyleClass().add("policy-card");

                body.getChildren().addAll(card(welcome), cards, policy);
            }
            case PASSENGERS -> {
                TextField q = new TextField();
                q.setPromptText("Search by name, ID, email or phone");
                q.getStyleClass().add("search-field");
                Runnable search = () -> setTable(c.passengers(c.manager().searchPassengers(q.getText())));
                q.setOnAction(e -> search.run());
                tools.getChildren().addAll(
                        actionButton("Register", this::register, true),
                        actionButton("Edit selected / ID", this::edit, false),
                        actionButton("Passenger passes", this::passengerPasses, false),
                        actionButton("Passenger history", this::passengerHistory, false),
                        q,
                        actionButton("Search", search, true)
                );
                setTable(c.passengers(c.manager().getPassengers()));
            }
            case PASSES -> {
                tools.getChildren().addAll(
                        actionButton("Apply", this::apply, true),
                        actionButton("Renew", this::renew, false),
                        actionButton("Check validity", this::validity, false),
                        actionButton("All", () -> setTable(c.passes(c.manager().getPasses())), false)
                );
                for (PassStatus s : PassStatus.values()) {
                    tools.getChildren().add(filterChip(s.name(), () -> setTable(c.passes(c.manager().passesWithStatus(s)))));
                }
                setTable(c.passes(c.manager().getPasses()));
            }
            case EXPIRED -> {
                tools.getChildren().addAll(
                        actionButton("Renew selected / ID", this::renew, true),
                        actionButton("Check validity", this::validity, false),
                        actionButton("Refresh", () -> show(p), false)
                );
                setTable(c.passes(c.manager().passesWithStatus(PassStatus.EXPIRED)));
            }
            case HISTORY -> {
                tools.getChildren().addAll(
                        actionButton("All history", () -> setTable(c.history(c.manager().getHistory())), true),
                        actionButton("Filter by passenger ID", this::passengerHistory, false)
                );
                setTable(c.history(c.manager().getHistory()));
            }
            case FARES -> setTable(c.fares());
        }
        updateStatus("Local records • automatically saved");
    }

    private GridPane metricGrid() {
        GridPane cards = new GridPane();
        cards.setHgap(14);
        cards.setVgap(14);
        for (int i = 0; i < 3; i++) {
            ColumnConstraints cc = new ColumnConstraints();
            cc.setPercentWidth(100.0 / 3);
            cc.setHgrow(Priority.ALWAYS);
            cards.getColumnConstraints().add(cc);
        }
        return cards;
    }

    private Label sectionTitle(String text) {
        Label label = new Label(text);
        label.getStyleClass().add("section-title");
        return label;
    }

    private Label wrapLabel(String text) {
        Label label = new Label(text);
        label.setWrapText(true);
        label.getStyleClass().add("body-copy");
        return label;
    }

    private Button actionButton(String text, Runnable action, boolean primary) {
        Button b = button(text, action);
        b.getStyleClass().addAll("action-button", primary ? "primary-button" : "secondary-button");
        return b;
    }

    private Button filterChip(String text, Runnable action) {
        Button b = button(text, action);
        b.getStyleClass().addAll("action-button", "chip-button");
        return b;
    }

    private void setTable(MenuController.Table t) {
        if (table != null) body.getChildren().removeIf(node -> node.getStyleClass().contains("table-card"));

        table = new TableView<>();
        table.setPlaceholder(new Label("No records found."));
        for (int i = 0; i < t.columns().length; i++) {
            final int index = i;
            TableColumn<String[], String> col = new TableColumn<>(t.columns()[i]);
            col.setCellValueFactory(row -> new ReadOnlyStringWrapper(row.getValue()[index]));
            col.setPrefWidth(t.columns()[i].equals("Eligibility") ? 360 : 135);
            table.getColumns().add(col);
        }
        table.setItems(FXCollections.observableArrayList(t.rows()));
        table.setColumnResizePolicy(TableView.CONSTRAINED_RESIZE_POLICY);

        VBox tableCard = new VBox(12);
        tableCard.getStyleClass().add("table-card");
        tableCard.getChildren().addAll(sectionTitle("Results"), table);
        VBox.setVgrow(table, Priority.ALWAYS);
        VBox.setVgrow(tableCard, Priority.ALWAYS);
        body.getChildren().add(tableCard);
        updateStatus(t.rows().size() + " record(s)");
    }

    private void updateStatus(String message) {
        status.setText(message + "  •  " + c.manager().today());
    }

    private void alert(Alert.AlertType type, String title, String message) {
        Alert a = new Alert(type);
        a.setTitle("MetroLink");
        a.setHeaderText(title);
        a.setContentText(message);
        a.showAndWait();
    }

    private void result(String message) {
        alert(Alert.AlertType.INFORMATION, "Operation successful", message);
        show(current);
    }

    private Integer askId(String label, boolean selected) {
        if (selected && table != null && table.getSelectionModel().getSelectedItem() != null)
            return Validation.id(table.getSelectionModel().getSelectedItem()[0]);
        TextInputDialog d = new TextInputDialog();
        d.setTitle("MetroLink");
        d.setHeaderText(label + " (numeric part only)");
        return d.showAndWait().map(Validation::id).orElse(null);
    }

    private Dialog<ButtonType> dialog(String title, Node content) {
        Dialog<ButtonType> d = new Dialog<>();
        d.setTitle("MetroLink");
        d.setHeaderText(title);
        d.getDialogPane().setContent(content);
        d.getDialogPane().getButtonTypes().addAll(ButtonType.OK, ButtonType.CANCEL);
        return d;
    }

    private GridPane formGrid() {
        GridPane g = new GridPane();
        g.setHgap(12);
        g.setVgap(12);
        g.setPadding(new Insets(10));
        return g;
    }

    private String[] form(String title, String[] values) {
        String[] names = MenuController.passengerFields();
        GridPane g = formGrid();
        TextField[] fields = new TextField[names.length];
        for (int i = 0; i < names.length; i++) {
            fields[i] = new TextField(values == null ? "" : values[i]);
            fields[i].setPrefColumnCount(24);
            g.addRow(i, new Label(names[i]), fields[i]);
        }
        if (dialog(title, g).showAndWait().orElse(ButtonType.CANCEL) != ButtonType.OK) return null;
        String[] v = new String[fields.length];
        for (int i = 0; i < v.length; i++) v[i] = fields[i].getText();
        return v;
    }

    private void register() {
        String[] v = form("Register passenger", null);
        if (v != null) result(c.register(v));
    }

    private void edit() {
        Integer id = askId("Passenger ID", current == MenuController.Page.PASSENGERS);
        if (id == null) return;
        String[] v = form("Edit passenger P-" + id, MenuController.passengerValues(c.manager().findPassenger(id)));
        if (v != null) result(c.update(id, v));
    }

    private void apply() {
        if (c.manager().getPassengers().isEmpty()) throw new IllegalArgumentException("Register a passenger first.");
        GridPane g = formGrid();
        ComboBox<Passenger> people = new ComboBox<>(FXCollections.observableArrayList(c.manager().getPassengers()));
        people.getSelectionModel().selectFirst();
        ComboBox<PassType> types = new ComboBox<>(FXCollections.observableArrayList(PassType.values()));
        types.getSelectionModel().selectFirst();
        DatePicker date = new DatePicker(c.manager().today());
        date.setEditable(false);
        g.addRow(0, new Label("Passenger"), people);
        g.addRow(1, new Label("Pass type"), types);
        g.addRow(2, new Label("Start date"), date);
        g.add(new Label("Monthly: 30 days / 50 CU • Student: 90 days / 75 CU"), 0, 3, 2, 1);
        if (dialog("Apply for a transport pass", g).showAndWait().orElse(ButtonType.CANCEL) == ButtonType.OK)
            result(c.apply(people.getValue().getId(), types.getValue(), date.getValue()));
    }

    private boolean selectedPass() {
        return current == MenuController.Page.PASSES || current == MenuController.Page.EXPIRED;
    }

    private void renew() {
        Integer id = askId("Pass ID", selectedPass());
        if (id == null) return;
        TransportPass p = c.manager().findPass(id);
        Alert a = new Alert(Alert.AlertType.CONFIRMATION,
                c.validity(id) + "\nRenew for " + p.getDurationDays() + " days at " + MenuController.money(p.getFare()) + "?",
                ButtonType.OK, ButtonType.CANCEL);
        a.setHeaderText("Confirm renewal");
        if (a.showAndWait().orElse(ButtonType.CANCEL) == ButtonType.OK) result(c.renew(id));
    }

    private void validity() {
        Integer id = askId("Pass ID", selectedPass());
        if (id != null) alert(Alert.AlertType.INFORMATION, "Pass validity", c.validity(id));
    }

    private void passengerPasses() {
        Integer id = askId("Passenger ID", current == MenuController.Page.PASSENGERS);
        if (id != null) {
            show(MenuController.Page.PASSES);
            setTable(c.passes(c.manager().passesFor(id)));
        }
    }

    private void passengerHistory() {
        Integer id = askId("Passenger ID", current == MenuController.Page.PASSENGERS);
        if (id != null) {
            show(MenuController.Page.HISTORY);
            setTable(c.history(c.manager().historyFor(id)));
        }
    }
}
