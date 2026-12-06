package co.edu.unicauca.workertelegram.capaConfiguracion;

import org.springframework.amqp.core.AcknowledgeMode;
import org.springframework.amqp.core.Binding;
import org.springframework.amqp.core.BindingBuilder;
import org.springframework.amqp.core.FanoutExchange;
import org.springframework.amqp.core.Queue;
import org.springframework.amqp.core.QueueBuilder;
import org.springframework.amqp.rabbit.config.SimpleRabbitListenerContainerFactory;
import org.springframework.amqp.rabbit.connection.ConnectionFactory;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

/**
 * Misma topologia que declara el servidor de chat (debe coincidir exactamente).
 *
 *   exchange fanout "chat.mensajes" --> cola durable "chat.telegram" --> este worker
 *                                         | rechazo sin reencolar
 *                                         v
 *                                      cola "chat.telegram.fallidos"
 */
@Configuration
public class RabbitConfig {

  public static final String EXCHANGE_MENSAJES = "chat.mensajes";
  public static final String COLA_TELEGRAM = "chat.telegram";
  public static final String COLA_FALLIDOS = "chat.telegram.fallidos";

  @Bean
  public FanoutExchange exchangeMensajes() {
    return new FanoutExchange(EXCHANGE_MENSAJES, true, false);
  }

  @Bean
  public Queue colaTelegram() {
    return QueueBuilder.durable(COLA_TELEGRAM)
        .deadLetterExchange("")
        .deadLetterRoutingKey(COLA_FALLIDOS)
        .build();
  }

  @Bean
  public Queue colaFallidos() {
    return QueueBuilder.durable(COLA_FALLIDOS).build();
  }

  @Bean
  public Binding enlaceTelegram(Queue colaTelegram, FanoutExchange exchangeMensajes) {
    return BindingBuilder.bind(colaTelegram).to(exchangeMensajes);
  }

  /**
   * Un mensaje a la vez (prefetch 1, un consumidor): se respeta el orden del chat
   * y el limite de envios de Telegram. ACK automatico al terminar sin excepcion.
   */
  @Bean
  public SimpleRabbitListenerContainerFactory rabbitListenerContainerFactory(ConnectionFactory connectionFactory) {
    SimpleRabbitListenerContainerFactory factory = new SimpleRabbitListenerContainerFactory();
    factory.setConnectionFactory(connectionFactory);
    factory.setAcknowledgeMode(AcknowledgeMode.AUTO);
    factory.setPrefetchCount(1);
    factory.setConcurrentConsumers(1);
    factory.setMaxConcurrentConsumers(1);
    return factory;
  }
}
