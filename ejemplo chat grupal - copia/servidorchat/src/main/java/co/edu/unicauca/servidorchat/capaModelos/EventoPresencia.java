package co.edu.unicauca.servidorchat.capaModelos;
/** Snapshot y cambios del estado online publicados entre instancias mediante Redis. */
public record EventoPresencia(String usuario,boolean enLinea,long ttlMs) {}
