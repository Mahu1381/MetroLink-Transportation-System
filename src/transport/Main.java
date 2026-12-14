package transport;

import javafx.application.Application;
import javafx.scene.Scene;
import javafx.stage.Stage;

/** JavaFX application entry point. */
public final class Main extends Application {
    public static void launchApp(String[] args){Application.launch(Main.class,args);}
    public static void main(String[] args){launchApp(args);}
    @Override public void start(Stage stage){
        try{TransportView view=new TransportView(TransportSystem.open());Scene scene=new Scene(view.build(),1150,700);var css=Main.class.getResource("theme.css");if(css!=null)scene.getStylesheets().add(css.toExternalForm());stage.setTitle("MetroLink | Public Transportation System");stage.setMinWidth(850);stage.setMinHeight(520);stage.setScene(scene);stage.show();}
        catch(Exception e){javafx.scene.control.Alert alert=new javafx.scene.control.Alert(javafx.scene.control.Alert.AlertType.ERROR,"Could not open local records: "+e.getMessage());alert.showAndWait();javafx.application.Platform.exit();}
    }
}
