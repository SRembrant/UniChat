package co.edu.unicauca.servidorchat.capaConfiguracionRedis;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.data.redis.connection.RedisConnectionFactory;
import org.springframework.data.redis.listener.ChannelTopic;
import org.springframework.data.redis.listener.RedisMessageListenerContainer;

import co.edu.unicauca.servidorchat.capaServicios.SuscriptorEscribiendoRedis;
import co.edu.unicauca.servidorchat.capaServicios.SuscriptorRedis;
import co.edu.unicauca.servidorchat.capaServicios.SuscriptorPresenciaRedis;

@Configuration
public class RedisConfig {

  @Bean
  public ChannelTopic canalChat(@Value("${chat.redis.canal}") String nombreCanal) {
    return new ChannelTopic(nombreCanal);
  }

  @Bean
  public ChannelTopic canalEscribiendo(@Value("${chat.redis.canal-escribiendo}") String nombreCanal) {
    return new ChannelTopic(nombreCanal);
  }
  @Bean public ChannelTopic canalPresencia(@Value("${chat.redis.canal-presencia}")String nombre){return new ChannelTopic(nombre);}

  /**
   * Contenedor que mantiene la suscripcion de ESTA instancia al canal de Redis.
   * Cada instancia del servidor tiene su propio contenedor, por lo que todas
   * reciben cada mensaje publicado.
   */
  @Bean
  public RedisMessageListenerContainer contenedorSuscripciones(RedisConnectionFactory connectionFactory,
                                                               ChannelTopic canalChat,
                                                               SuscriptorEscribiendoRedis suscriptorEscribiendo,
                                                               ChannelTopic canalEscribiendo,
                                                               SuscriptorPresenciaRedis suscriptorPresencia,
                                                               ChannelTopic canalPresencia) {
    RedisMessageListenerContainer contenedor = new RedisMessageListenerContainer();
    contenedor.setConnectionFactory(connectionFactory);
    contenedor.addMessageListener(suscriptorEscribiendo, canalEscribiendo);
    contenedor.addMessageListener(suscriptorPresencia, canalPresencia);
    return contenedor;
  }
}
