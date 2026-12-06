package co.edu.unicauca.servidorchat.capaServicios;

import java.time.Duration;
import java.util.ArrayList;
import java.util.List;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.TimeUnit;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.data.redis.core.Cursor;
import org.springframework.data.redis.core.ScanOptions;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.messaging.simp.SimpMessagingTemplate;
import org.springframework.stereotype.Service;
import org.springframework.scheduling.annotation.Scheduled;
import com.fasterxml.jackson.databind.ObjectMapper;
import co.edu.unicauca.servidorchat.capaModelos.EventoPresencia;

/** Mantiene presencia con TTL y emite eventos a los clientes conectados localmente. */
@Service public class ServicioPresencia {
  private final StringRedisTemplate redis; private final ObjectMapper json; private final SimpMessagingTemplate ws; private final String canal; private final Duration ttl;
  private final Set<String> conocidos=ConcurrentHashMap.newKeySet();
  public ServicioPresencia(StringRedisTemplate redis,ObjectMapper json,SimpMessagingTemplate ws,@Value("${chat.redis.canal-presencia}")String canal,@Value("${chat.presencia.ttl-segundos}")long segundos){this.redis=redis;this.json=json;this.ws=ws;this.canal=canal;this.ttl=Duration.ofSeconds(segundos);}
  public void heartbeat(String usuario){if(usuario==null||usuario.isBlank()||usuario.length()>50)return;redis.opsForValue().set("presence:"+usuario,"1",ttl);publicar(new EventoPresencia(usuario,true,ttl.toMillis()));}
  public List<EventoPresencia> snapshot(){List<EventoPresencia> out=new ArrayList<>();ScanOptions opt=ScanOptions.scanOptions().match("presence:*").count(100).build();try(Cursor<String> c=redis.scan(opt)){while(c.hasNext()){String key=c.next();Long ms=redis.getExpire(key,TimeUnit.MILLISECONDS);if(ms!=null&&ms>0)out.add(new EventoPresencia(key.substring("presence:".length()),true,ms));}}return out;}
  private void publicar(EventoPresencia e){try{redis.convertAndSend(canal,json.writeValueAsString(e));}catch(Exception ex){throw new IllegalStateException("no se pudo publicar presencia",ex);}}
  public void recibir(byte[] cuerpo){try{String body=new String(cuerpo,java.nio.charset.StandardCharsets.UTF_8);EventoPresencia e=json.readValue(body,EventoPresencia.class);if(e.enLinea())conocidos.add(e.usuario());ws.convertAndSend("/canal/presencia",body);}catch(Exception ex){org.slf4j.LoggerFactory.getLogger(getClass()).error("No se pudo entregar presencia",ex);}}
  /** Detecta expiraciones Redis y entrega el evento offline a los clientes STOMP locales. */
  @Scheduled(fixedDelay=1000)
  public void emitirExpirados(){Set<String> activos=new java.util.HashSet<>();for(EventoPresencia e:snapshot())activos.add(e.usuario());for(String usuario:conocidos)if(!activos.contains(usuario)&&conocidos.remove(usuario))ws.convertAndSend("/canal/presencia",new EventoPresencia(usuario,false,0));}
}
