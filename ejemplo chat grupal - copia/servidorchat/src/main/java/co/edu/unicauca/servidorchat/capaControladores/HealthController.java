package co.edu.unicauca.servidorchat.capaControladores;
import java.util.Map;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RestController;
/** Endpoint consultado por Consul y Docker para retirar instancias no sanas del balanceo. */
@RestController public class HealthController {
  @Value("${chat.instancia}") private String instancia;
  @GetMapping("/health") public Map<String,String> health(){return Map.of("estado","ok","instancia",instancia);}
}
