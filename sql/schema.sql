-- =============================================================================
-- Premier League - Base de datos completa
-- Motor: MySQL 8.x
-- Uso: ejecutar en MySQL Workbench o línea de comandos
-- =============================================================================

SET NAMES utf8mb4;
SET FOREIGN_KEY_CHECKS = 0;

-- Crear esquema si no existe
CREATE DATABASE IF NOT EXISTS premier_league_db
  DEFAULT CHARACTER SET utf8mb4
  COLLATE utf8mb4_unicode_ci;

USE premier_league_db;

-- -----------------------------------------------------------------------------
-- 1. EQUIPOS (tabla existente, integrada al modelo)
-- -----------------------------------------------------------------------------
DROP TABLE IF EXISTS partidos;
DROP TABLE IF EXISTS jornadas;
DROP TABLE IF EXISTS temporadas;
DROP TABLE IF EXISTS equipos;

CREATE TABLE equipos (
  id_equipo    INT          NOT NULL AUTO_INCREMENT,
  nombre       VARCHAR(120) NOT NULL,
  ciudad       VARCHAR(80)  NOT NULL,
  estadio      VARCHAR(120) NOT NULL,
  anio_fundacion SMALLINT   NOT NULL,
  activo       TINYINT(1)   NOT NULL DEFAULT 1,
  PRIMARY KEY (id_equipo),
  UNIQUE KEY uk_equipos_nombre (nombre),
  UNIQUE KEY uk_equipos_estadio (estadio),
  KEY idx_equipos_activo (activo)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

-- -----------------------------------------------------------------------------
-- 2. TEMPORADAS (ediciones de la liga)
-- -----------------------------------------------------------------------------
CREATE TABLE temporadas (
  id_temporada INT          NOT NULL AUTO_INCREMENT,
  nombre       VARCHAR(40)  NOT NULL COMMENT 'Ej: 2024-2025',
  anio_inicio  SMALLINT     NOT NULL,
  anio_fin     SMALLINT     NOT NULL,
  fecha_inicio DATE         NULL,
  fecha_fin    DATE         NULL,
  activa       TINYINT(1)   NOT NULL DEFAULT 1,
  PRIMARY KEY (id_temporada),
  UNIQUE KEY uk_temporadas_nombre (nombre),
  KEY idx_temporadas_activa (activa)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

-- -----------------------------------------------------------------------------
-- 3. JORNADAS (fechas del calendario por temporada)
-- -----------------------------------------------------------------------------
CREATE TABLE jornadas (
  id_jornada   INT      NOT NULL AUTO_INCREMENT,
  id_temporada INT      NOT NULL,
  numero       TINYINT  NOT NULL COMMENT '1 a 38',
  fecha        DATE     NULL,
  PRIMARY KEY (id_jornada),
  UNIQUE KEY uk_jornadas_temporada_numero (id_temporada, numero),
  CONSTRAINT fk_jornadas_temporada
    FOREIGN KEY (id_temporada) REFERENCES temporadas (id_temporada)
    ON DELETE CASCADE
    ON UPDATE CASCADE,
  KEY idx_jornadas_temporada (id_temporada)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

-- -----------------------------------------------------------------------------
-- 4. PARTIDOS (con resultado: goles y estado)
-- Un partido pertenece a una jornada y a una temporada (vía jornada).
-- Local y visitante son FK a equipos.
-- -----------------------------------------------------------------------------
CREATE TABLE partidos (
  id_partido     INT     NOT NULL AUTO_INCREMENT,
  id_jornada     INT     NOT NULL,
  id_equipo_casa INT     NOT NULL,
  id_equipo_visita INT   NOT NULL,
  goles_casa     SMALLINT NULL COMMENT 'NULL = no jugado; >= 0 = resultado',
  goles_visita   SMALLINT NULL,
  estado         ENUM('PENDIENTE','JUGADO','APLAZADO') NOT NULL DEFAULT 'PENDIENTE',
  fecha_hora     DATETIME NULL,
  PRIMARY KEY (id_partido),
  UNIQUE KEY uk_partidos_jornada_local_visita (id_jornada, id_equipo_casa, id_equipo_visita),
  CONSTRAINT fk_partidos_jornada
    FOREIGN KEY (id_jornada) REFERENCES jornadas (id_jornada)
    ON DELETE CASCADE
    ON UPDATE CASCADE,
  CONSTRAINT fk_partidos_equipo_casa
    FOREIGN KEY (id_equipo_casa) REFERENCES equipos (id_equipo)
    ON DELETE RESTRICT
    ON UPDATE CASCADE,
  CONSTRAINT fk_partidos_equipo_visita
    FOREIGN KEY (id_equipo_visita) REFERENCES equipos (id_equipo)
    ON DELETE RESTRICT
    ON UPDATE CASCADE,
  CONSTRAINT chk_partidos_equipos_distintos
    CHECK (id_equipo_casa <> id_equipo_visita),
  CONSTRAINT chk_partidos_goles_no_negativos
    CHECK ((goles_casa IS NULL AND goles_visita IS NULL) OR
           (goles_casa IS NOT NULL AND goles_visita IS NOT NULL AND goles_casa >= 0 AND goles_visita >= 0)),
  KEY idx_partidos_jornada (id_jornada),
  KEY idx_partidos_estado (estado)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

SET FOREIGN_KEY_CHECKS = 1;

-- -----------------------------------------------------------------------------
-- Datos iniciales opcionales: una temporada activa
-- -----------------------------------------------------------------------------
INSERT INTO temporadas (nombre, anio_inicio, anio_fin, activa) VALUES
  ('2024-2025', 2024, 2025, 1);
