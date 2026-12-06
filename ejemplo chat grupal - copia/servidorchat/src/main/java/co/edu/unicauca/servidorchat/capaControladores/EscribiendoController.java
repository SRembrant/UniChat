package co.edu.unicauca.servidorchat.capaControladores;

import java.util.List;
import java.util.Map;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.messaging.handler.annotation.MessageMapping;
import org.springframework.messaging.handler.annotation.Payload;
import org.springframework.messaging.handler.annotation.DestinationVariable;
import org.springframework.messaging.simp.SimpMessageHeaderAccessor;
import org.springframework.messaging.simp.annotation.SubscribeMapping;
import org.springframework.stereotype.Controller;

import co.edu.unicauca.servidorchat.capaModelos.EventoEscribiendo;
import co.edu.unicauca.servidorchat.capaServicios.ServicioEscribiendo;

@Controller
public class EscribiendoController {

  /** Atributo de la sesion WebSocket donde se recuerda el nickname (para limpiar al desconectar). */
  public static final String ATRIBUTO_NICKNAME = "nickname";

  private static final Logger log = LoggerFactory.getLogger(EscribiendoController.class);

  private final ServicioEscribiendo servicioEscribiendo;

  public EscribiendoController(ServicioEscribiendo servicioEscribiendo) {
    this.servicioEscribiendo = servicioEscribiendo;
  }

  /** El cliente avisa (como maximo cada 2-3 s) que escribe, o que dejo de escribir. */
  @MessageMapping("/sala/{salaId}/escribiendo")
  public void escribiendo(@DestinationVariable String salaId,@Payload EventoEscribiendo evento, SimpMessageHeaderAccessor accessor) {
    String nickname = ServicioEscribiendo.normalizarNickname(evento.nickname());
    if (nickname == null) {
      log.warn("[ESCRIBIENDO] Nickname invalido ignorado (sesion {}): \"{}\"",
          accessor.getSessionId(), evento.nickname());
      return;
    }

    Map<String, Object> atributos = accessor.getSessionAttributes();
    if (atributos != null) atributos.put(ATRIBUTO_NICKNAME, nickname);

    if (evento.escribiendo()) {
      log.info("[ESCRIBIENDO] {} esta escribiendo... (sesion {})", nickname, accessor.getSessionId());
      servicioEscribiendo.marcarEscribiendo(salaId,nickname);
    } else {
      log.info("[ESCRIBIENDO] {} dejo de escribir (sesion {})", nickname, accessor.getSessionId());
      servicioEscribiendo.detenerEscribiendo(salaId,nickname);
    }
  }

  /**
   * Al suscribirse a /app/escribiendo el cliente recibe una sola vez quien esta
   * escribiendo en este momento (leido de las claves con TTL en Redis).
   */
  @SubscribeMapping("/escribiendo")
  public List<EventoEscribiendo> escribiendoAhora() {
    List<EventoEscribiendo> activos = servicioEscribiendo.listarActivos();
    log.info("[ESCRIBIENDO] Cliente nuevo consulta quien escribe ahora: {}",
        activos.isEmpty() ? "nadie" : activos.stream().map(EventoEscribiendo::nickname).toList());
    return activos;
  }
}
