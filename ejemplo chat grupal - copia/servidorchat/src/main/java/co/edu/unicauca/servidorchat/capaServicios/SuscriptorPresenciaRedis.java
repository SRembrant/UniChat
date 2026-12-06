package co.edu.unicauca.servidorchat.capaServicios;
import org.springframework.data.redis.connection.Message;
import org.springframework.data.redis.connection.MessageListener;
import org.springframework.stereotype.Service;
/** Reenvía a STOMP los cambios de presencia publicados por cualquier chat-server. */
@Service public class SuscriptorPresenciaRedis implements MessageListener {
  private final ServicioPresencia servicio;
  public SuscriptorPresenciaRedis(ServicioPresencia servicio){this.servicio=servicio;}
  @Override public void onMessage(Message message,byte[] pattern){servicio.recibir(message.getBody());}
}
