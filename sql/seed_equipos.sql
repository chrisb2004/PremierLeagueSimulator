-- Opcional: insertar los 20 equipos de ejemplo (mismos IDs que el XML original)
-- Ejecutar después de schema.sql. Si la tabla ya tiene datos, puede fallar por UNIQUE.

USE premier_league_db;

INSERT INTO equipos (id_equipo, nombre, ciudad, estadio, anio_fundacion, activo) VALUES
  (653, 'Arsenal', 'London', 'Emirates Stadium', 1886, 1),
  (116, 'Aston Villa', 'Birmingham', 'Villa Park', 1874, 1),
  (845, 'AFC Bournemouth', 'Bournemouth', 'Vitality Stadium', 1899, 1),
  (788, 'Brentford', 'London', 'Gtech Community Stadium', 1901, 1),
  (856, 'Brighton & Hove Albion', 'Falmer', 'American Express Stadium', 1901, 1),
  (743, 'Burnley', 'Burnley', 'Turf Moor', 1882, 1),
  (398, 'Chelsea', 'London', 'Stamford Bridge', 1905, 1),
  (706, 'Crystal Palace', 'London', 'Selhurst Park', 1905, 1),
  (162, 'Everton', 'Liverpool', 'Hill Dickinson Stadium', 1878, 1),
  (919, 'Fulham', 'London', 'Craven Cottage', 1879, 1),
  (857, 'Leeds United', 'Leeds', 'Elland Road', 1919, 1),
  (299, 'Liverpool', 'Liverpool', 'Anfield', 1892, 1),
  (514, 'Manchester City', 'Manchester', 'Etihad Stadium', 1880, 1),
  (641, 'Manchester United', 'Manchester', 'Old Trafford', 1878, 1),
  (917, 'Newcastle United', 'Newcastle upon Tyde', 'St James'' Park', 1892, 1),
  (699, 'Nottingham Forest', 'West Bridgford', 'City Ground', 1865, 1),
  (225, 'Sunderland', 'Sunderland', 'Stadium of Light', 1879, 1),
  (905, 'Tottenham Hotspur', 'London', 'Tottenham Hotspur Stadium', 1882, 1),
  (218, 'West Ham United', 'London', 'London Stadium', 1895, 1),
  (258, 'Wolverhampton Wanderers', 'Wolverhampton', 'Molineux Stadium', 1877, 1)
ON DUPLICATE KEY UPDATE nombre = VALUES(nombre), ciudad = VALUES(ciudad), estadio = VALUES(estadio), anio_fundacion = VALUES(anio_fundacion);
