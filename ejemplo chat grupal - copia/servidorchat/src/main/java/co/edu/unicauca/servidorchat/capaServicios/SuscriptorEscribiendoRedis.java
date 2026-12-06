package co.edu.unicauca.servidorchat.capaServicios;

import java.nio.charset.StandardCharsets;

import org.springframework.data.redis.connection.Message;
import org.springframework.data.redis.connection.MessageListener;
import org.springframework.messaging.simp.SimpMessagingTemplate;
import org.springframework.stereotype.Service;

/**
 * Recibe de Redis los eventos "escribiendo..." (de cualquier instancia) y los
 * reenvia tal cual (JSON) a los clientes WebSocket conectados a ESTA instancia.
 */
@Service
public class SuscriptorEscribiendoRedis implements MessageListener {

  public static final String DESTINO_WEBSOCKET = "/canal/escribiendo";

  private final SimpMessagingTemplate messagingTemplate;

  public SuscriptorEscribiendoRedis(SimpMessagingTemplate messagingTemplate) {
    this.messagingTemplate = messagingTemplate;
  }

  @Override
  public void onMessage(Message message, byte[] pattern) {
    String json = new String(message.getBody(), StandardCharsets.UTF_8);
    messagingTemplate.convertAndSend(DESTINO_WEBSOCKET, json);
  }
}
