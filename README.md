# MetroLink — Public Transportation System

A Java 21 desktop application for managing passengers, transport passes, validity and transaction histories. Designed as a university OOP project using JavaFX (programmatic UI and CSS), Java Collections, Java file handling and the Java Time API. Includes a compiled, dependency-free Swing desktop alternative and a console menu. All three use the same business logic and data.

## Start immediately (Windows)
1. Extract the entire ZIP to a writable folder.
2. Install JDK 21 or later if necessary; verify `java -version` in Command Prompt.
3. Double-click `run.bat`, or open Command Prompt in the extracted project and run `java -jar MetroLink.jar --swing`.

The included JAR is the compiled Swing/console version; no JavaFX installation is necessary for this version. On Linux/macOS, run `bash run.sh` or the same JAR command. No database, internet access, Maven or Gradle is needed. Start with an empty database; register your first passenger using the dashboard. For a console menu: `java -jar MetroLink.jar --console`.

## Run the JavaFX version (same approach as the reference hotel project)
Install a platform-compatible JavaFX 21 SDK and JDK 21. `JAVAFX_HOME` must point to the extracted SDK directory containing `lib`, not to `lib` itself.

Windows Command Prompt example (replace the SDK path):
```
set "JAVAFX_HOME=C:\javafx-sdk-21.0.12"
run.bat
```
Linux/macOS example:
```
export JAVAFX_HOME=/path/to/javafx-sdk-21
bash run.sh
```
The script rebuilds all Java sources and launches the JavaFX interface. JavaFX libraries are not bundled, as they are platform-specific. The JavaFX source was prepared for JavaFX 21, but could not be compiled or executed in the development environment because the SDK was unavailable. The JDK-only Swing and console builds were compiled and tested.

## Import into Eclipse
1. File > Import > General > Existing Projects into Workspace. Select this extracted project directory.
2. Set the installed JRE to JDK 21 (Window > Preferences > Java > Installed JREs).
3. Window > Preferences > Java > Build Path > User Libraries: create a library named `JavaFX`, then Add External JARs from the SDK's `lib` directory (javafx.base.jar, javafx.graphics.jar, javafx.controls.jar).
4. Run > Run Configurations > Java Application: choose project PublicTransportationSystem and main class `transport.TransportSystem`.
5. In Arguments > VM arguments, enter `--module-path "C:\path\to\javafx-sdk-21\lib" --add-modules javafx.controls` (replace path). Set the working directory to the project folder if necessary. Run.
6. To run without JavaFX in Eclipse, remove the JavaFX user library entry and exclude `Main.java` and `TransportView.java` from the source build path; run `transport.TransportSystem` with program argument `--swing` (or use the included JAR).

## Functional features
- Dashboard with passenger count, active/upcoming/expired passes, applications/renewals and total recorded fares.
- Register and update passenger details; search by name, ID, email or phone. Student details are optional but must be complete if supplied.
- Apply for a MonthlyPass or StudentPass with a selected validity start date.
- Renew passes without losing remaining paid days; reject prohibited overlaps and ineligible student renewals.
- Check pass validity on the current date; view remaining validity days, passenger-specific passes and expired passes.
- View application/renewal history for all passengers or one passenger.
- Save all successful changes immediately and reload on startup. Invalid input and save errors are displayed rather than silently ignored.

## Demonstration policy (configurable in source)
| Type | Duration | Fare | Eligibility |
|---|---|---|---|
| Monthly pass | 30 days | 50 CU | Any registered passenger |
| Student pass | 90 days | 75 CU | Institution and student ID required |

CU means generic currency units; no real currency or local fare schedule was specified. The values are illustrative, not official transport fares. Student evidence is checked by the desk operator; this application does not verify it with an institution. A pass is valid for both its start and end dates. Future starts are allowed up to 90 days ahead. Only one pass may cover a given date per passenger, even across different types. Adjacent non-overlapping passes are allowed. Early renewal extends after the existing expiration date; renewal of an expired pass starts today. An upcoming pass cannot be renewed until it begins. A student who becomes ineligible keeps already-purchased validity but cannot renew as a student. Payments are recorded fares, not actual electronic payments. Applications are automatically approved when validation succeeds. This is a single-operator, local desktop system; there is no authentication, remote server or multi-user concurrency support. Run one instance per data folder.

## OOP architecture
```
                    TransportPass (abstract)
                       /                \
                MonthlyPass          StudentPass
                       \                /
                        Passenger (association)

TransportSystem -> Main / SwingView / ConsoleMenu
                          -> MenuController -> PassManager
                                              -> FileManager
                                              -> Passenger
                                              -> TransportPass
                                              -> PassTransaction
```
- Encapsulation: private final fields, controlled constructors, getters, immutable snapshots, unmodifiable collection views.
- Inheritance: MonthlyPass and StudentPass extend TransportPass.
- Abstraction: TransportPass defines the shared validity model and abstract type-specific rules.
- Polymorphism: PassManager uses TransportPass references; fare, duration, eligibility and copy/renew behavior dispatch to the concrete subclass.
- Object relationships: each pass references one Passenger; a passenger may have multiple non-overlapping passes; each transaction references a passenger and pass ID.
- Collections: LinkedHashMap for ID-indexed records and stable display order; HashMap for email and passenger-pass indexes; ArrayList for ordered histories and index lists. List.copyOf protects internal records.
- Date handling: LocalDate and Clock, with dynamically calculated status rather than a stored flag that could become stale.
- File handling: BufferedReader/BufferedWriter, UTF-8, try-with-resources, temporary-file replacement and exceptions.
- GUI: JavaFX Stage, Scene, BorderPane, VBox, GridPane, TableView, DatePicker, ComboBox, Dialog, event lambdas, CSS. Swing fallback uses corresponding JDK widgets.

## File storage
The first successful modification creates `transport_data/transport.txt` relative to the working directory. `-Dtransport.data.dir=/some/path` before `-jar` overrides the location. The versioned text file stores passenger (`P`), pass (`T`) and history (`H`) records in a single snapshot so a successful application or renewal cannot persist without its history. Text profile fields are Base64-encoded to avoid delimiter corruption (this is not encryption). IDs and references are restored on reload. Malformed data is reported and retained. Copy the data folder to back up records; never edit live data manually. No sample personal records are preloaded.

## Test and demonstrate
Run `bash test.sh` or `test.bat` to compile and execute 38 deterministic core checks. The tests use temporary files and fixed dates and never alter real data. `TEST_RESULTS.txt` contains the actual executed results.

Suggested demonstration: register a regular passenger; apply for a monthly pass; try applying for an overlapping pass (rejected); renew the monthly pass and inspect the dates and history. Register a student with institution and ID; apply for a student pass. Close and reopen the app to show persistence. The automated tests cover expired passes using a controlled date, so no system clock changes are needed.

## Project files
- `src/transport/` — all Java source classes and JavaFX CSS
- `bin/` — compiled JDK-only classes (JavaFX classes require SDK build)
- `MetroLink.jar` — ready-to-run Swing and console application
- `.project`, `.classpath`, `.settings/` — Eclipse project configuration
- `tests/transport/PassManagerTest.java` — standalone tests
- `build.*`, `run.*`, `test.*` — Windows and Unix scripts
- `TEST_RESULTS.txt` — verified test results
