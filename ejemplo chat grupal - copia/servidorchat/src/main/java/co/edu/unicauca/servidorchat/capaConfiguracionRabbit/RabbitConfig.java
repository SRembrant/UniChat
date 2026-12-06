package co.edu.unicauca.servidorchat.capaConfiguracionRabbit;

import org.springframework.amqp.core.*;
import org.springframework.amqp.support.converter.Jackson2JsonMessageConverter;
import org.springframework.amqp.support.converter.MessageConverter;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import com.fasterxml.jackson.databind.ObjectMapper;

/** Topología compartida: todos los productores/consumidores declaran nombres idempotentes. */
@Configuration
public class RabbitConfig {
  public static final String EXCHANGE_MENSAJES="chat.events";
  @Bean public FanoutExchange eventos(){return new FanoutExchange(EXCHANGE_MENSAJES,true,false);}
  @Bean public FanoutExchange eventosDLQ(){return new FanoutExchange("chat.events.dlq",true,false);}
  @Bean public Queue historial(){return QueueBuilder.durable("q.historial").deadLetterExchange("chat.events.dlq").build();}
  @Bean public Queue notificaciones(){return QueueBuilder.durable("q.notificaciones").deadLetterExchange("chat.events.dlq").build();}
  @Bean public Queue historialDLQ(){return QueueBuilder.durable("q.historial.dlq").build();}
  @Bean public Queue notificacionesDLQ(){return QueueBuilder.durable("q.notificaciones.dlq").build();}
  @Bean public Binding enlazarHistorial(Queue historial,FanoutExchange eventos){return BindingBuilder.bind(historial).to(eventos);}
  @Bean public Binding enlazarNotificaciones(Queue notificaciones,FanoutExchange eventos){return BindingBuilder.bind(notificaciones).to(eventos);}
  @Bean public Binding enlazarHistorialDLQ(Queue historialDLQ,FanoutExchange eventosDLQ){return BindingBuilder.bind(historialDLQ).to(eventosDLQ);}
  @Bean public Binding enlazarNotificacionesDLQ(Queue notificacionesDLQ,FanoutExchange eventosDLQ){return BindingBuilder.bind(notificacionesDLQ).to(eventosDLQ);}
  @Bean public MessageConverter convertidorJson(ObjectMapper mapper){return new Jackson2JsonMessageConverter(mapper);}
}
