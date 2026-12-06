package co.edu.unicauca.servidorchat.capaServicios;

import java.time.Instant;
import java.util.UUID;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.amqp.AmqpException;
import org.springframework.amqp.rabbit.core.RabbitTemplate;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;

import co.edu.unicauca.servidorchat.capaConfiguracionRabbit.RabbitConfig;
import co.edu.unicauca.servidorchat.capaModelos.MensajeChat;

/**
 * Encola en RabbitMQ cada mensaje del chat para que el worker lo despache a Telegram.
 * Se llama desde el controlador, es decir, SOLO en la instancia que recibio el
 * mensaje: asi cada mensaje se encola una sola vez aunque haya varias instancias.
 */
@Service
public class PublicadorRabbit {

  private static final Logger log = LoggerFactory.getLogger(PublicadorRabbit.class);

  private final RabbitTemplate rabbitTemplate;

  public PublicadorRabbit(RabbitTemplate rabbitTemplate, @Value("${chat.instancia}") String instancia) {
    this.rabbitTemplate = rabbitTemplate;
  }

  public void encolar(MensajeChat mensaje) {
    try {
      // Fanout: la routing key se ignora. Los mensajes son persistentes por defecto.
      rabbitTemplate.convertAndSend(RabbitConfig.EXCHANGE_MENSAJES, "", mensaje);
      log.info("[RABBIT] Evento {} publicado para historial", mensaje.eventId());
    } catch (AmqpException e) {
      log.error("[RABBIT] No se pudo publicar evento {}: {}", mensaje.eventId(), e.getMessage(), e);
      throw e;
    }
  }
}
