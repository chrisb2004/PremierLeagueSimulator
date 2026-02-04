# MySQL Workbench – Configuración de conexión y esquema

## 1. Conexión a MySQL

### Crear una nueva conexión

1. Abre **MySQL Workbench**.
2. En la pantalla principal, en **MySQL Connections**, haz clic en el **+** junto a "MySQL Connections" (o **Database → Manage Connections**).
3. En **Setup New Connection** rellena:

| Campo | Valor recomendado | Notas |
|-------|-------------------|--------|
| **Connection Name** | `Premier League Local` | Nombre que verás en Workbench |
| **Connection Method** | **Standard (TCP/IP)** | Conexión estándar por red |
| **Hostname** | `127.0.0.1` o `localhost` | Servidor en tu máquina |
| **Port** | `3306` | Puerto por defecto de MySQL |
| **Username** | `root` (o el usuario que uses) | Debe coincidir con `db.user` de `db.properties` |
| **Password** | (tu contraseña) | Marca "Store in Keychain" / "Store in Vault" si quieres guardarla |

4. Opcional: pestaña **Advanced**:
   - **Default Schema**: `premier_league_db`  
   Así, al abrir la conexión, el esquema por defecto será `premier_league_db`.

5. **Test Connection**: clic en **Test Connection** y confirma que aparece "Successfully made the MySQL connection to...".

6. **OK** para guardar la conexión.

### Default schema (esquema por defecto)

- En la ventana de la conexión recién creada, en la barra superior hay un desplegable de esquemas.
- Selecciona **premier_league_db** como esquema por defecto para que las consultas se ejecuten en esa base.
- Si configuraste **Default Schema** en **Advanced** al crear la conexión, ya se abrirá con `premier_league_db`.

---

## 2. Crear la base de datos y tablas

Ejecuta los scripts en este orden (cada uno con **Execute** / rayo):

| Orden | Script | Qué hace |
|-------|--------|----------|
| 1 | `sql/schema.sql` | Crea la base `premier_league_db`, tablas **equipos**, **temporadas**, **jornadas**, **partidos** y una temporada inicial. |
| 2 | `sql/init_jornadas.sql` | Crea las 38 jornadas de la temporada 2024-2025. |
| 3 | `sql/seed_equipos.sql` | (Opcional) Inserta los 20 equipos de ejemplo para poder generar el calendario. |

1. Con la conexión abierta, **File → Open SQL Script** (o **Ctrl+Shift+O**).
2. Abre `sql/schema.sql` y ejecútalo.
3. Abre `sql/init_jornadas.sql` y ejecútalo.
4. Si quieres datos de prueba, abre `sql/seed_equipos.sql` y ejecútalo.

---

## 3. Resumen de tablas y relaciones

| Tabla | Descripción | PK | FK / Notas |
|-------|-------------|----|------------|
| **equipos** | Equipos de la liga | `id_equipo` | — |
| **temporadas** | Ediciones de la liga (ej. 2024-2025) | `id_temporada` | — |
| **jornadas** | Fechas del calendario (1–38 por temporada) | `id_jornada` | `id_temporada` → temporadas |
| **partidos** | Partidos con local/visitante y resultado | `id_partido` | `id_jornada` → jornadas, `id_equipo_casa` → equipos, `id_equipo_visita` → equipos |

### Atributos por tabla

- **equipos**: `id_equipo`, `nombre`, `ciudad`, `estadio`, `anio_fundacion`, `activo`
- **temporadas**: `id_temporada`, `nombre`, `anio_inicio`, `anio_fin`, `fecha_inicio`, `fecha_fin`, `activa`
- **jornadas**: `id_jornada`, `id_temporada`, `numero`, `fecha`
- **partidos**: `id_partido`, `id_jornada`, `id_equipo_casa`, `id_equipo_visita`, `goles_casa`, `goles_visita`, `estado`, `fecha_hora`

---

## 4. Coincidencia con la aplicación

En `src/main/resources/db.properties` usa la misma base y usuario que en Workbench:

```properties
db.url=jdbc:mysql://localhost:3306/premier_league_db?useSSL=false&allowPublicKeyRetrieval=true&serverTimezone=UTC
db.user=root
db.password=tu_password
```

- **Connection method** en la app: JDBC sobre TCP/IP (`localhost:3306`).
- **Default schema**: `premier_league_db` (en la URL como `premier_league_db`).

Si MySQL no está en marcha, inícialo (por ejemplo desde servicios o con `mysql.server start` según tu instalación).
