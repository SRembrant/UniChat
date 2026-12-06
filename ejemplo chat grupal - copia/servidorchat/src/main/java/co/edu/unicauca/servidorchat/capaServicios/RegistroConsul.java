package co.edu.unicauca.servidorchat.capaServicios;

import java.net.InetAddress;
import java.util.Map;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.web.client.RestTemplateBuilder;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.stereotype.Component;
import org.springframework.web.client.RestTemplate;
import jakarta.annotation.PostConstruct;
import jakarta.annotation.PreDestroy;

/** Registra y retira esta instancia Java en Consul usando su API HTTP. */
@Component
public class RegistroConsul {
  private final RestTemplate http;
  private final String consul, id;
  @Value("${server.port:5000}") private int puerto;
  public RegistroConsul(RestTemplateBuilder builder,@Value("${consul.addr}")String consul,@Value("${chat.instancia}")String id){this.http=builder.build();this.consul=consul;this.id=id;}
  @PostConstruct public void registrar(){String host;try{host=InetAddress.getLocalHost().getHostName();}catch(Exception e){host=id;}Map<String,Object> check=Map.of("HTTP","http://"+host+":"+puerto+"/health","Interval","5s","Timeout","2s","DeregisterCriticalServiceAfter","1m");Map<String,Object> body=Map.of("ID",id,"Name","servidor-chat","Address",host,"Port",puerto,"Check",check);http.put(consul+"/v1/agent/service/register",body);}
  @PreDestroy public void retirar(){try{http.put(consul+"/v1/agent/service/deregister/"+id,"");}catch(Exception ignored){}}
}

/** Crea el cliente HTTP empleado para hablar con la API de Consul. */
@Configuration class RegistroConsulHttpConfig { @Bean RestTemplate consulRestTemplate(RestTemplateBuilder builder){return builder.build();} }
