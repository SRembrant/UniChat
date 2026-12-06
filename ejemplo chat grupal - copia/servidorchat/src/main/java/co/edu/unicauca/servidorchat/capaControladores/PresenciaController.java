package co.edu.unicauca.servidorchat.capaControladores;
import java.util.List;
import org.springframework.messaging.handler.annotation.MessageMapping;
import org.springframework.messaging.handler.annotation.Payload;
import org.springframework.messaging.simp.annotation.SubscribeMapping;
import org.springframework.stereotype.Controller;
import co.edu.unicauca.servidorchat.capaModelos.EventoPresencia;
import co.edu.unicauca.servidorchat.capaServicios.ServicioPresencia;
/** Recibe heartbeat periódico y devuelve snapshot al suscriptor STOMP nuevo. */
@Controller public class PresenciaController {
  private final ServicioPresencia presencia;
  public PresenciaController(ServicioPresencia presencia){this.presencia=presencia;}
  @MessageMapping("/presencia") public void heartbeat(@Payload EventoPresencia e){if(e!=null)presencia.heartbeat(e.usuario());}
  @SubscribeMapping("/presencia") public List<EventoPresencia> snapshot(){return presencia.snapshot();}
}
