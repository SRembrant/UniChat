package co.edu.unicauca.servidorchat.capaControladores;

import java.time.Instant;
import java.util.UUID;
import org.springframework.messaging.handler.annotation.MessageMapping;
import org.springframework.messaging.simp.SimpMessageHeaderAccessor;
import org.springframework.stereotype.Controller;
import co.edu.unicauca.servidorchat.capaModelos.MensajeChat;
import co.edu.unicauca.servidorchat.capaServicios.PublicadorRabbit;
import co.edu.unicauca.servidorchat.capaServicios.PublicadorRedis;

/** Recibe STOMP de cada cliente; crea un evento y lo comparte en Redis y RabbitMQ. */
@Controller
public class ChatController {
  private final PublicadorRedis redis;
  private final PublicadorRabbit rabbit;
  public ChatController(PublicadorRedis redis, PublicadorRabbit rabbit) { this.redis=redis; this.rabbit=rabbit; }

  /** El destino STOMP /app/sala/{id}/mensaje determina la sala del evento. */
  @MessageMapping("/sala/{salaId}/mensaje")
  public void enviar(MensajeEntrada entrada, SimpMessageHeaderAccessor accessor) {
    String ruta=accessor.getDestination();
    String sala=ruta==null?"":ruta.replaceFirst("^/app/sala/","").replaceFirst("/mensaje$","");
    if(sala.isBlank()||entrada.usuario()==null||entrada.texto()==null||entrada.texto().isBlank()) return;
    MensajeChat evento=new MensajeChat(UUID.randomUUID().toString(),sala,entrada.usuario(),entrada.texto(),System.getenv().getOrDefault("INSTANCIA","local"),Instant.now());
    redis.publicar(evento);
    rabbit.encolar(evento); // Falla con log explícito; el mismo eventId se conserva en ambos transportes.
  }
  public record MensajeEntrada(String usuario,String texto) {}
}
