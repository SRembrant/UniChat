package co.edu.unicauca.servidorchat.capaServicios;

import java.time.Duration;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.TimeUnit;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.data.redis.core.Cursor;
import org.springframework.data.redis.core.ScanOptions;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.stereotype.Service;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;

import co.edu.unicauca.servidorchat.capaModelos.EventoEscribiendo;

/**
 * Maneja el estado efimero "escribiendo...":
 *  - Una clave por usuario (escribiendo:{nickname}) con TTL real en Redis.
 *    Si nadie la renueva, Redis la borra sola: el estado nunca queda pegado.
 *  - Un aviso por Redis Pub/Sub para que TODAS las instancias informen a sus clientes.
 */
@Service
public class ServicioEscribiendo {

  public static final int LONGITUD_MAX_NICKNAME = 20;

  private final StringRedisTemplate redisTemplate;
  private final ObjectMapper objectMapper;
  private final String canal;
  private final String prefijoClave;
  private final Duration ttl;

  public ServicioEscribiendo(StringRedisTemplate redisTemplate,
                             ObjectMapper objectMapper,
                             @Value("${chat.redis.canal-escribiendo}") String canal,
                             @Value("${chat.escribiendo.prefijo-clave}") String prefijoClave,
                             @Value("${chat.escribiendo.ttl-segundos}") long ttlSegundos) {
    this.redisTemplate = redisTemplate;
    this.objectMapper = objectMapper;
    this.canal = canal;
    this.prefijoClave = prefijoClave;
    this.ttl = Duration.ofSeconds(ttlSegundos);
  }

  /** Normaliza el nickname; devuelve null si no es valido. */
  public static String normalizarNickname(String nickname) {
    if (nickname == null) return null;
    String limpio = nickname.trim();
    if (limpio.isEmpty() || limpio.length() > LONGITUD_MAX_NICKNAME) return null;
    return limpio;
  }

  /** El usuario sigue escribiendo: crea/renueva su clave (SET ... EX ttl) y avisa. */
  public void marcarEscribiendo(String salaId, String nickname) {
	redisTemplate.opsForValue().set(clave(salaId,nickname), "1", ttl);
	publicar(new EventoEscribiendo(salaId,nickname, true, ttl.toMillis()));
  }

  /** El usuario dejo de escribir: borra su clave y avisa (solo si estaba escribiendo). */
  public void detenerEscribiendo(String salaId, String nickname) {
	Boolean borrada = redisTemplate.delete(clave(salaId,nickname));
    if (Boolean.TRUE.equals(borrada)) {
	  publicar(new EventoEscribiendo(salaId,nickname, false, 0L));
    }
  }

  /**
   * Quien esta escribiendo AHORA segun las claves vivas en Redis, con el tiempo
   * que le queda a cada una. Sirve para que un cliente recien conectado vea el
   * estado actual. Usa SCAN (no KEYS) para no bloquear Redis.
   */
  public List<EventoEscribiendo> listarActivos() {
    List<EventoEscribiendo> activos = new ArrayList<>();
    ScanOptions opciones = ScanOptions.scanOptions().match(prefijoClave + "*").count(100).build();
    try (Cursor<String> cursor = redisTemplate.scan(opciones)) {
      while (cursor.hasNext()) {
        String clave = cursor.next();
        Long ttlRestanteMs = redisTemplate.getExpire(clave, TimeUnit.MILLISECONDS);
        if (ttlRestanteMs != null && ttlRestanteMs > 0) {
		  String[] partes=clave.substring(prefijoClave.length()).split(":",2);
		  if(partes.length==2) activos.add(new EventoEscribiendo(partes[0],partes[1], true, ttlRestanteMs));
        }
      }
    }
    return activos;
  }

	private String clave(String salaId,String nickname) {
		return prefijoClave + salaId + ":" + nickname;
  }

  private void publicar(EventoEscribiendo evento) {
    try {
      redisTemplate.convertAndSend(canal, objectMapper.writeValueAsString(evento));
    } catch (JsonProcessingException e) {
      throw new IllegalStateException("No se pudo serializar el evento", e);
    }
  }
}
