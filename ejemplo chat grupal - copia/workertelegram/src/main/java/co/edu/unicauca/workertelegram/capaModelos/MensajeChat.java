package co.edu.unicauca.workertelegram.capaModelos;

import java.time.Instant;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;

/** Mensaje tal como lo encola el servidor de chat. */
@JsonIgnoreProperties(ignoreUnknown = true)
public record MensajeChat(String id, String texto, String instancia, Instant fecha) {
}
