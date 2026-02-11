package org.example.premierleague.logica;

public final class SelectedTemporada {
    private static int idTemporada = 0;

    public static int getId() {
        return idTemporada;
    }

    public static void setId(int id) {
        idTemporada = id;
    }
}
