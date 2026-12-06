package co.edu.unicauca.workertelegram.capaServicios;

import java.io.IOException;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.amqp.AmqpRejectAndDontRequeueException;
import org.springframework.amqp.core.Message;
import org.springframework.amqp.rabbit.annotation.RabbitListener;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;

import com.fasterxml.jackson.databind.ObjectMapper;

import co.edu.unicauca.workertelegram.capaConfiguracion.RabbitConfig;
import co.edu.unicauca.workertelegram.capaModelos.MensajeChat;
import co.edu.unicauca.workertelegram.capaServicios.ClienteTelegram.ErrorPermanente;
import co.edu.unicauca.workertelegram.capaServicios.ClienteTelegram.ErrorTemporal;

/**
 * Consume la cola "chat.telegram" y despacha cada mensaje a Telegram.
 *
 *  - Exito                         -> el metodo termina normal -> ACK (sale de la cola)
 *  - Error temporal                -> espera y reintenta (backoff exponencial o retry_after)
 *  - Error permanente / reintentos
 *    agotados / mensaje ilegible   -> rechazo sin reencolar -> cola "chat.telegram.fallidos"
 *
 * Mientras el worker esta detenido, los mensajes esperan en la cola (es durable).
 */
@Service
public class ConsumidorMensajes {

  private static final Logger log = LoggerFactory.getLogger(ConsumidorMensajes.class);

  private final ClienteTelegram clienteTelegram;
  private final ObjectMapper objectMapper;
  private final int maxIntentos;
  private final long esperaInicialMs;

  public ConsumidorMensajes(ClienteTelegram clienteTelegram, ObjectMapper objectMapper,
                            @Value("${worker.max-intentos}") int maxIntentos,
                            @Value("${worker.espera-inicial-ms}") long esperaInicialMs) {
    this.clienteTelegram = clienteTelegram;
    this.objectMapper = objectMapper;
    this.maxIntentos = maxIntentos;
    this.esperaInicialMs = esperaInicialMs;
  }

  @RabbitListener(queues = RabbitConfig.COLA_TELEGRAM)
  public void recibir(Message mensajeAmqp) throws InterruptedException {
    MensajeChat mensaje;
    try {
      mensaje = objectMapper.readValue(mensajeAmqp.getBody(), MensajeChat.class);
    } catch (IOException e) {
      log.error("[WORKER] Mensaje ilegible, se envia a fallidos: {}", e.getMessage());
      throw new AmqpRejectAndDontRequeueException("Mensaje ilegible", e);
    }

    log.info("[WORKER] Recibido de RabbitMQ {} (de {}): \"{}\"", mensaje.id(), mensaje.instancia(), mensaje.texto());
    String texto = "💬 " + mensaje.texto() + "\n(vía " + mensaje.instancia() + ")";

    for (int intento = 1; intento <= maxIntentos; intento++) {
      try {
        long messageId = clienteTelegram.enviar(texto);
        log.info("[WORKER] Entregado a Telegram {} -> message_id {} (intento {})", mensaje.id(), messageId, intento);
        return; // ACK
      } catch (ErrorPermanente e) {
        log.error("[WORKER] Error permanente con {}: {} -> a fallidos", mensaje.id(), e.getMessage());
        throw new AmqpRejectAndDontRequeueException(e.getMessage());
      } catch (ErrorTemporal e) {
        if (intento == maxIntentos) {
          log.error("[WORKER] {} intentos agotados para {}: {} -> a fallidos", maxIntentos, mensaje.id(), e.getMessage());
          throw new AmqpRejectAndDontRequeueException(e.getMessage());
        }
        long espera = e.getEsperaMs() != null ? e.getEsperaMs() : esperaInicialMs * (1L << (intento - 1));
        log.warn("[WORKER] Error temporal con {} (intento {}/{}): {} -> reintento en {} ms",
            mensaje.id(), intento, maxIntentos, e.getMessage(), espera);
        Thread.sleep(espera);
      }
    }
  }
}
