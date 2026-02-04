# How to run Premier League

JavaFX is not part of the JDK, so the app must be run in a way that includes the JavaFX dependencies.

## Option 1: IntelliJ – use the Maven run configuration

1. In the top-right **Run** dropdown, select **"Premier League (JavaFX)"**.
2. Click the green **Run** button.

If you don’t see that configuration:

1. **Run → Edit Configurations…**
2. Click **+** → **Maven**.
3. **Name:** `Premier League (JavaFX)`
4. **Run:** `javafx:run`
5. **Working directory:** project root (e.g. `PremierLeagueFinal`).
6. Click **OK**, then run with the green button.

## Option 2: Terminal

From the project folder (where `pom.xml` is):

```bash
mvn javafx:run
```

---

**Do not** use a normal “Application” run config that points to `HelloApplication` and uses the project JDK only. That does not put the JavaFX (or MySQL) JARs on the classpath and you will get “JavaFX runtime components are missing”.
