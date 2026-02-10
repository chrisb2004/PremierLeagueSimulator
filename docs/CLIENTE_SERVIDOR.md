# Premier League - Cliente-Servidor

## Ejecución

### 1. Iniciar el servidor (en una terminal)

```bash
mvn exec:java -Dexec.mainClass="org.example.premierleague.server.PremierLeagueServer"
```

O desde IDE: ejecutar la clase `org.example.premierleague.server.PremierLeagueServer`.

El servidor escucha en el puerto **5050** por defecto.

### 2. Iniciar la aplicación cliente (JavaFX)

```bash
mvn javafx:run
```

O desde IDE: ejecutar `org.example.premierleague.HelloApplication`.

### 3. Configuración

- **Servidor**: puerto en `PremierLeagueServer.java` (por defecto 5050).
- **Cliente**: `src/main/resources/client.properties`:
  - `server.host=127.0.0.1`
  - `server.port=5050`

Para conexión remota, cambia `server.host` a la IP del servidor.

## Estructura

- **server/**: Servidor TCP multihilo con `ExecutorService`.
- **client/**: Clientes socket (`EquipoServiceClientSocket`, `TemporadaServiceClient`, `JornadaServiceClient`).
- **Protocolo**: texto con `|` como separador. Respuestas: `OK|...` o `ERR|...`.

## Requisitos previos

1. MySQL en ejecución.
2. Base de datos creada (`sql/schema.sql`, `sql/init_jornadas.sql`, `sql/seed_equipos.sql`).
3. `db.properties` configurado con usuario y contraseña de MySQL.
