# Installing Backupbeacon

Backupbeacon is a single Java process plus one H2 database file. There is no external service to
configure: no Postgres, no Redis, no mail relay.

## 1. Prerequisites (install these yourself)

| Requirement | Version | Why |
| --- | --- | --- |
| Java JDK | 21 or newer (`java -version`) | Runtime and build. |
| Gradle | 8.7+ **or** nothing at all | `install.sh` prefers a local `gradle` and otherwise uses the committed `./gradlew` wrapper. |

Nothing else is installed system-wide. On Debian/Ubuntu a JDK 21 is available as
`openjdk-21-jdk-headless`.

## 2. Install the project dependencies and build

```bash
sh install.sh
```

That one step:

1. checks the JDK,
2. creates `./data` for the H2 file database,
3. downloads the Gradle/Maven Central dependencies and compiles the runnable fat jar into
   `build/libs/backupbeacon-1.0.0-all.jar`,
4. exits. It never starts the server and never prompts.

`sh install.sh` is safe to re-run.

## 3. Start the app

```bash
sh start.sh              # 0.0.0.0:8080
PORT=9000 sh start.sh    # any port
```

`start.sh` runs the prebuilt jar in the foreground (so systemd/docker keeps it alive) and rebuilds
only if the jar is missing. On the first boot Backupbeacon creates the schema, seeds five demo jobs
with 25 runs, and prints:

```
Startup completed. Server Running: http://0.0.0.0:8080
```

## 4. Sign in

Open <http://localhost:8080> and use the demo credential shown on the card:

| Email | Username | Password |
| --- | --- | --- |
| cenius@cenius.ai | cenius | cenius |

## 5. Set a real password (recommended before exposing the port)

Generate a BCrypt hash and export it before starting the app:

```bash
java -cp "$(find ~/.gradle -name 'jbcrypt-0.4.jar' | head -1)" Hash.java 'my-long-password'
# prints: $2a$12$...
ADMIN_PASSWORD_HASH='$2a$12$...' sh start.sh
```

`Hash.java` is three lines:

```java
import org.mindrot.jbcrypt.BCrypt;
public class Hash {
    public static void main(String[] a) { System.out.println(BCrypt.hashpw(a[0], BCrypt.gensalt(12))); }
}
```

Also change `ADMIN_USERNAME` / `ADMIN_EMAIL` if you want a different sign-in identity.

## 6. Where state lives

| Path | Contents |
| --- | --- |
| `./data/backupbeacon.mv.db` | Jobs, runs, token hashes. Back this file up like any other. |
| `./data/backupbeacon.trace.db` | H2 diagnostics, only present after a failed statement. |

Sessions are held in memory: restarting the app signs everyone out. Deleting the `.mv.db` file gives
you a clean install, and the demo data is seeded again on the next boot.

## 7. Run the tests

```bash
sh ./gradlew test          # or: gradle test
```

The suite uses its own in-memory H2 database (`src/test/resources/application-test.yml`), so it never
touches `./data`.

## Troubleshooting

| Symptom | Cause and fix |
| --- | --- |
| `Port 8080 already in use` | Something else is bound: `PORT=8081 sh start.sh`. |
| `Address already in use` after `install.sh` | The installer never starts the server; look for an earlier `start.sh` or `gradlew run` process. |
| Sign-in always fails | `ADMIN_PASSWORD_HASH` is set but is not a BCrypt hash of the password you are typing. Unset it to fall back to the demo credential. |
| Pages are empty | The seed only runs when the job table is empty. Check `./data` permissions, or delete the `.mv.db` file and restart. |
