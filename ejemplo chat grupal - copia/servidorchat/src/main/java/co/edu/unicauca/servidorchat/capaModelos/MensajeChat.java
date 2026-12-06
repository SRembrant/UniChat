package co.edu.unicauca.servidorchat.capaModelos;

import java.time.Instant;

/**
 * Mensaje que se encola en RabbitMQ para el worker de Telegram.
 *  - id:        identificador unico (sirve para detectar duplicados).
 *  - texto:     contenido tal como se ve en el chat ("ana: hola").
 *  - instancia: contenedor que recibio el mensaje.
 *  - fecha:     momento en que se recibio.
 */
public record MensajeChat(String eventId, String salaId, String usuario, String texto, String instancia, Instant fecha) {
}
