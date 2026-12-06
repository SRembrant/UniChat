package co.edu.unicauca.servidorchat.capaServicios;

import java.util.HashMap;
import java.util.HashSet;
import java.util.Map;
import java.util.Set;
import org.springframework.context.event.EventListener;
import org.springframework.data.redis.listener.ChannelTopic;
import org.springframework.data.redis.listener.RedisMessageListenerContainer;
import org.springframework.messaging.simp.SimpMessageHeaderAccessor;
import org.springframework.stereotype.Component;
import org.springframework.web.socket.messaging.SessionDisconnectEvent;
import org.springframework.web.socket.messaging.SessionSubscribeEvent;
import org.springframework.web.socket.messaging.SessionUnsubscribeEvent;

/** Suscribe esta instancia a chat:sala:{id} solo mientras tenga abonados STOMP locales. */
@Component public class SuscripcionesSala {
  private final RedisMessageListenerContainer listeners;
  private final SuscriptorRedis consumidor;
  private final Map<String,String> destinos=new HashMap<>();
  private final Map<String,Set<String>> porSala=new HashMap<>();
  public SuscripcionesSala(RedisMessageListenerContainer listeners,SuscriptorRedis consumidor){this.listeners=listeners;this.consumidor=consumidor;}
  @EventListener public synchronized void alSuscribir(SessionSubscribeEvent e){SimpMessageHeaderAccessor h=SimpMessageHeaderAccessor.wrap(e.getMessage());String destino=h.getDestination(),sid=h.getSessionId(),sub=h.getSubscriptionId();if(destino==null||sid==null||sub==null||!destino.matches("/canal/sala/[^/]+/mensajes"))return;String sala=destino.split("/")[3],clave=sid+":"+sub;destinos.put(clave,sala);Set<String> abonados=porSala.computeIfAbsent(sala,k->{listeners.addMessageListener(consumidor,new ChannelTopic("chat:sala:"+k));return new HashSet<>();});abonados.add(clave);}
  @EventListener public synchronized void alDesuscribir(SessionUnsubscribeEvent e){SimpMessageHeaderAccessor h=SimpMessageHeaderAccessor.wrap(e.getMessage());if(h.getSessionId()!=null&&h.getSubscriptionId()!=null)retirar(h.getSessionId()+":"+h.getSubscriptionId());}
  @EventListener public synchronized void alDesconectar(SessionDisconnectEvent e){String prefijo=e.getSessionId()+":";for(String clave:new HashSet<>(destinos.keySet()))if(clave.startsWith(prefijo))retirar(clave);}
  private void retirar(String clave){String sala=destinos.remove(clave);if(sala==null)return;Set<String> abonados=porSala.get(sala);abonados.remove(clave);if(abonados.isEmpty()){porSala.remove(sala);listeners.removeMessageListener(consumidor,new ChannelTopic("chat:sala:"+sala));}}
}
