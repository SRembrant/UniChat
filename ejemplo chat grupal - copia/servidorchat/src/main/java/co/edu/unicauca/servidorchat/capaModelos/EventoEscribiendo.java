package co.edu.unicauca.servidorchat.capaModelos;

/**
 * Evento "escribiendo...".
 *  - nickname:    quien escribe.
 *  - escribiendo: true = sigue escribiendo, false = dejo de escribir.
 *  - ttlMs:       milisegundos que el receptor debe mostrar el indicador si no
 *                 llega un evento nuevo. Lo fija el servidor (el cliente no lo envia).
 */
public record EventoEscribiendo(String salaId, String nickname, boolean escribiendo, Long ttlMs) {
}
