package co.edu.unicauca.servidorchat.capaConfiguracionWebSocket;

import org.springframework.context.annotation.Configuration;
import org.springframework.messaging.simp.config.MessageBrokerRegistry;
import org.springframework.web.socket.config.annotation.*;

@Configuration
@EnableWebSocketMessageBroker
public class WebSocketConfig implements WebSocketMessageBrokerConfigurer {

  @Override
  public void configureMessageBroker(MessageBrokerRegistry config) {
    config.enableSimpleBroker("/canal").setHeartbeatValue(new long[]{10000, 10000});
    config.setApplicationDestinationPrefixes("/app");
    // Entrega a cada cliente en el mismo orden en que se publico
    config.setPreservePublishOrder(true);
  }

  @Override
  public void registerStompEndpoints(StompEndpointRegistry registry) {
      // Los mensajes de un mismo cliente se procesan en el orden en que llegaron
      // (sin esto, el pool de hilos puede invertirlos al publicar en Redis/RabbitMQ)
      registry.setPreserveReceiveOrder(true);
      registry.addEndpoint("/ws").setAllowedOriginPatterns("*");
  }
}
