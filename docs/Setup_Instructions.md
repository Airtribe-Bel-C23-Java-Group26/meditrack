# MediTrack Setup Instructions

## 1. Install the JDK

Install JDK 17 or newer. Set `JAVA_HOME` to the JDK installation directory and add `%JAVA_HOME%\bin` (Windows) or `$JAVA_HOME/bin` (macOS/Linux) to `PATH`.

Verify the installation:

```bash
java -version
javac -version
```

The version output should show 17 or later. Capture a screenshot of both commands for the assignment submission.

## 2. Install Maven

Install Apache Maven 3.9 or newer and add its `bin` directory to `PATH`.

Verify:

```bash
mvn -version
```

Capture a screenshot showing Maven and Java versions.

## 3. Open the project

1. Extract the project archive.
2. Open the `meditrack` folder in the IDE.
3. Import it as a Maven project using `pom.xml`.
4. Set the project SDK/language level to Java 17 or newer.
5. Allow Maven to resolve the JUnit test dependency.

## 4. Build and test

From the project root:

```bash
mvn clean test
mvn package
```

Capture a screenshot showing a successful build/test result.

## 5. Run the application

Start with an empty in-memory session:

```bash
java -jar target/meditrack-1.0-SNAPSHOT.jar
```

Restore the last saved CSV snapshot:

```bash
java -jar target/meditrack-1.0-SNAPSHOT.jar --loadData
```

The application writes `doctors.csv`, `patients.csv` and `appointments.csv` under the project `data/` folder when exiting with menu option `0`.

## 6. Run the manual integration test runner

```bash
java -cp target/classes com.airtribe.meditrack.test.TestRunner
```

The manual test runner uses synthetic records. It does not require a live database or external API.

## 7. Suggested screenshots to attach

Add your own screenshots to the submission; screenshots cannot be captured from your local IDE by this document:

- `docs/screenshots/java-version.png` — `java -version` and `javac -version`.
- `docs/screenshots/maven-version.png` — `mvn -version`.
- `docs/screenshots/ide-project.png` — imported Maven project and Java package tree.
- `docs/screenshots/build-success.png` — successful Maven test/package run.
- `docs/screenshots/meditrack-menu.png` — application menu and a successful Patient/Doctor/Appointment flow.
- `docs/screenshots/manual-test-runner.png` — TestRunner pass summary.

## Troubleshooting

- **`java` or `javac` not found:** check `JAVA_HOME` and `PATH`, then reopen the terminal/IDE.
- **`mvn` not found:** install Maven and add its `bin` directory to `PATH`.
- **Wrong Java source level:** ensure Maven uses JDK 17+; `pom.xml` sets `maven.compiler.release` to `17`.
- **Appointment cannot be booked:** verify patient/doctor IDs exist, the selected date/time is in the future, and the doctor has not marked an explicit slot list that excludes the selected time.
- **Appointment bill rejected:** confirm the appointment before generating its bill.


## Optional: choose a different CSV data directory

The lazy `AppConfig` singleton reads the `meditrack.dataDir` system property on first use. For example:

```bash
java -Dmeditrack.dataDir=./sample-data -jar target/meditrack-1.0-SNAPSHOT.jar --loadData
```
