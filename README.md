# Premier League

A desktop application for managing a Premier League-style football simulation: teams, seasons, match schedules, and standings.

## Features

- **Team management (CRUD)**: Add, edit, and remove teams (name, city, stadium, founding year). Max 20 teams.
- **Seasons**: Multiple seasons (e.g. 24/25, 25/26). Create new seasons when one ends.
- **Match calendar**: 38 matchdays per season (round-robin, home and away). View and simulate matches.
- **Match simulation**: Simulate match results with random goals; results are persisted.
- **Standings table**: View points, goals, and rankings per season; switch between seasons.

## Tech Stack

| Layer | Technology |
|-------|------------|
| **Language** | Java 23 |
| **UI** | JavaFX 21 (controls, FXML) |
| **Database** | MySQL 8.x |
| **Build** | Maven |
| **Architecture** | Client–server over TCP sockets |

The app runs as a JavaFX client that talks to a TCP server. The server connects to MySQL and handles all data access. Both client and server can run on the same machine or on different machines.

## Project Structure

```
src/main/java/org/example/premierleague/
├── controllers/     # JavaFX controllers (Equipo, Jornada, TablaPosiciones)
├── client/          # Socket clients (Equipo, Temporada, Jornada services)
├── server/          # TCP server and ClientHandler
├── datos/           # Data access (Equipo, Temporada, Jornada)
├── logica/          # Business logic
├── dto/             # Data transfer objects
└── HelloApplication.java

src/main/resources/
├── org/example/premierleague/   # FXML views
├── db.properties                # MySQL connection
└── client.properties            # Server host/port

sql/                             # DB schema and seeds
docs/                            # Setup and architecture docs
```

## Prerequisites

- **JDK 23**
- **MySQL 8.x** running locally or remotely
- **Maven** (or Maven wrapper `mvnw` included)

## Setup

1. Create the database and run the scripts in `sql/`:
   - `schema.sql` – tables
   - `init_jornadas.sql` – initial data
   - `seed_equipos.sql` – sample teams (optional)

2. Configure `src/main/resources/db.properties`:
   ```properties
   db.url=jdbc:mysql://localhost:3306/premier_league_db?useSSL=false&allowPublicKeyRetrieval=true&serverTimezone=UTC
   db.user=your_user
   db.password=your_password
   ```

3. Optionally configure `src/main/resources/client.properties` (defaults: `127.0.0.1:5050`):
   ```properties
   server.host=127.0.0.1
   server.port=5050
   ```

## Running the Application

1. **Start the server** (in one terminal):
   ```bash
   mvn exec:java -Dexec.mainClass="org.example.premierleague.server.PremierLeagueServer"
   ```
   The server listens on port **5050**.

2. **Start the client** (in another terminal):
   ```bash
   mvn javafx:run
   ```

For more details (e.g. IntelliJ setup), see [HOW_TO_RUN.md](HOW_TO_RUN.md).

## Remote Setup

To run the client on another computer:

1. Run the server and MySQL on one machine.
2. On the client machine, set `server.host` in `client.properties` to the server’s IP (e.g. `192.168.1.100`).
3. Ensure port 5050 is reachable (firewall, network).

## License

Educational project.
