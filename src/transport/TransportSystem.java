package transport;

import java.nio.file.Path;
import java.io.IOException;

/** Entry point for the JavaFX desktop app, with a JDK-only fallback. */
public final class TransportSystem {
    private TransportSystem() {}
    public static Path dataDirectory(){return Path.of(System.getProperty("transport.data.dir","transport_data"));}
    public static void main(String[] args){
        if(args.length>0 && args[0].equals("--console")){ConsoleMenu.main(new String[0]);return;}
        if(args.length>0 && args[0].equals("--swing")){SwingView.launch();return;}
        try {
            Class<?> main=Class.forName("transport.Main");
            Class.forName("javafx.application.Application");
            main.getMethod("launchApp",String[].class).invoke(null,(Object)args);
        } catch (ClassNotFoundException | NoClassDefFoundError e) {
            System.err.println("JavaFX not available; opening the JDK-only desktop interface.");
            SwingView.launch();
        } catch (ReflectiveOperationException e) {
            System.err.println("JavaFX launch failed: "+e.getCause());
            SwingView.launch();
        }
    }
    static PassManager open() throws IOException {return new PassManager(dataDirectory());}
}
