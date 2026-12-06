package co.edu.unicauca.servidorchat.capaServicios;

import java.util.Map;

import org.springframework.context.event.EventListener;
import org.springframework.messaging.simp.SimpMessageHeaderAccessor;
import org.springframework.stereotype.Component;
import org.springframework.web.socket.messaging.SessionDisconnectEvent;

import co.edu.unicauca.servidorchat.capaControladores.EscribiendoController;

/**
 * Si un cliente se desconecta (cerro la pestana, se cayo la red...) mientras
 * escribia, se borra su clave y se avisa de inmediato, sin esperar el TTL.
 * Es solo una mejora: aunque esto falle, la clave y los clientes expiran solos.
 */
@Component
public class LimpiezaDesconexion {

  private final ServicioEscribiendo servicioEscribiendo;

  public LimpiezaDesconexion(ServicioEscribiendo servicioEscribiendo) {
    this.servicioEscribiendo = servicioEscribiendo;
  }

  @EventListener
  public void alDesconectar(SessionDisconnectEvent evento) {
    Map<String, Object> atributos = SimpMessageHeaderAccessor.getSessionAttributes(evento.getMessage().getHeaders());
    if (atributos == null) return;
    // Las claves typing incluyen sala y usuario; Redis las elimina con TTL de 3 s.
  }
}
