package co.edu.unicauca.servidorchat.capaServicios;

import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.data.redis.listener.ChannelTopic;
import org.springframework.stereotype.Service;
import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;
import co.edu.unicauca.servidorchat.capaModelos.MensajeChat;

/**
 * Publica en Redis los mensajes que llegan por WebSocket a esta instancia.
 */
@Service
public class PublicadorRedis {

  private final StringRedisTemplate redisTemplate;
  private final ChannelTopic canalChat;
  private final ObjectMapper mapper;

  public PublicadorRedis(StringRedisTemplate redisTemplate, ChannelTopic canalChat, ObjectMapper mapper) {
    this.redisTemplate = redisTemplate;
    this.canalChat = canalChat;
    this.mapper = mapper;
  }

  public void publicar(MensajeChat mensaje) {
    try { redisTemplate.convertAndSend("chat:sala:"+mensaje.salaId(), mapper.writeValueAsString(mensaje)); }
    catch (JsonProcessingException e) { throw new IllegalStateException("no se pudo serializar evento", e); }
  }
}
