package co.edu.unicauca.servidorchat.capaServicios;

import java.nio.charset.StandardCharsets;

import org.springframework.data.redis.connection.Message;
import org.springframework.data.redis.connection.MessageListener;
import org.springframework.messaging.simp.SimpMessagingTemplate;
import org.springframework.stereotype.Service;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;

/**
 * Recibe los mensajes publicados en Redis (por cualquier instancia) y los
 * reenvia a los clientes WebSocket conectados a ESTA instancia.
 */
@Service
public class SuscriptorRedis implements MessageListener {

  private final SimpMessagingTemplate messagingTemplate;
  private final ObjectMapper mapper;

  public SuscriptorRedis(SimpMessagingTemplate messagingTemplate, ObjectMapper mapper) {
    this.messagingTemplate = messagingTemplate;
    this.mapper = mapper;
  }

  @Override
  public void onMessage(Message message, byte[] pattern) {
    String mensaje = new String(message.getBody(), StandardCharsets.UTF_8);
    try {
      JsonNode evento=mapper.readTree(mensaje);
      String sala=evento.path("salaId").asText();
      if (!sala.isBlank()) messagingTemplate.convertAndSend("/canal/sala/"+sala+"/mensajes", mensaje);
    } catch (Exception e) { org.slf4j.LoggerFactory.getLogger(getClass()).error("Evento Redis inválido",e); }
  }
}
