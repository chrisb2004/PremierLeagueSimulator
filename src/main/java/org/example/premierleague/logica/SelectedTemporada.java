package org.example.premierleague.logica;

/**
 * Temporada seleccionada por el usuario en la tabla de posiciones.
 * JornadaController usa este valor para cargar jornadas/resultados de esa temporada.
 */
public final class SelectedTemporada {
    private static int idTemporada = 0;

    public static int getId() {
        return idTemporada;
    }

    public static void setId(int id) {
        idTemporada = id;
    }
}
