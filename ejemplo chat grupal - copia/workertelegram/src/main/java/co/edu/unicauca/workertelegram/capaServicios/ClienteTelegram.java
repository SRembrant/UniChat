package co.edu.unicauca.workertelegram.capaServicios;

import java.io.IOException;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.time.Duration;
import java.util.Map;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;

/**
 * Llama a la Bot API de Telegram (sendMessage) y clasifica la respuesta:
 *  - 200 ok:true              -> devuelve el message_id
 *  - 429, 5xx, timeout, red   -> ErrorTemporal   (vale la pena reintentar)
 *  - otros 4xx (400, 403...)  -> ErrorPermanente (reintentar no lo arregla)
 */
@Service
public class ClienteTelegram {

  /** Telegram admite hasta 4096 caracteres por mensaje. */
  private static final int LONGITUD_MAXIMA = 4096;

  private final HttpClient http = HttpClient.newBuilder().connectTimeout(Duration.ofSeconds(5)).build();
  private final ObjectMapper objectMapper;
  private final String urlSendMessage;
  private final String chatId;

  public ClienteTelegram(ObjectMapper objectMapper,
                         @Value("${telegram.api-url}") String apiUrl,
                         @Value("${telegram.token}") String token,
                         @Value("${telegram.chat-id}") String chatId) {
    if (token.isBlank() || chatId.isBlank()) {
      throw new IllegalStateException("Faltan TELEGRAM_TOKEN o TELEGRAM_CHAT_ID (revisa el archivo .env)");
    }
    this.objectMapper = objectMapper;
    this.urlSendMessage = apiUrl + "/bot" + token + "/sendMessage";
    this.chatId = chatId;
  }

  public long enviar(String texto) throws ErrorTemporal, ErrorPermanente {
    if (texto.length() > LONGITUD_MAXIMA) texto = texto.substring(0, LONGITUD_MAXIMA - 1) + "…";
    String cuerpo;
    try {
      // Sin parse_mode: el texto se envia literal (un "<" o "*" no rompe el envio)
      cuerpo = objectMapper.writeValueAsString(Map.of("chat_id", chatId, "text", texto));
    } catch (IOException e) {
      throw new ErrorPermanente("No se pudo armar el JSON: " + e.getMessage());
    }

    HttpRequest peticion = HttpRequest.newBuilder(URI.create(urlSendMessage))
        .timeout(Duration.ofSeconds(10))
        .header("Content-Type", "application/json")
        .POST(HttpRequest.BodyPublishers.ofString(cuerpo))
        .build();

    HttpResponse<String> respuesta;
    try {
      respuesta = http.send(peticion, HttpResponse.BodyHandlers.ofString());
    } catch (IOException e) {
      // Sin red, DNS, conexion rechazada, timeout: puede funcionar mas tarde
      throw new ErrorTemporal("Error de red: " + e.getClass().getSimpleName() + " " + e.getMessage(), null);
    } catch (InterruptedException e) {
      Thread.currentThread().interrupt();
      throw new ErrorTemporal("Envio interrumpido", null);
    }

    int estado = respuesta.statusCode();
    JsonNode json = leerJson(respuesta.body());
    String descripcion = json.path("description").asText("HTTP " + estado);

    if (estado == 200 && json.path("ok").asBoolean(false)) {
      return json.path("result").path("message_id").asLong();
    }
    if (estado == 429) {
      long retryAfterSeg = json.path("parameters").path("retry_after").asLong(1);
      throw new ErrorTemporal("429 Too Many Requests: " + descripcion, retryAfterSeg * 1000);
    }
    if (estado >= 500) {
      throw new ErrorTemporal(estado + " " + descripcion, null);
    }
    throw new ErrorPermanente(estado + " " + descripcion);
  }

  private JsonNode leerJson(String cuerpo) {
    try {
      return objectMapper.readTree(cuerpo);
    } catch (IOException e) {
      return objectMapper.createObjectNode();
    }
  }

  /** Fallo que puede resolverse solo; esperaMs = espera sugerida por Telegram (o null). */
  public static class ErrorTemporal extends Exception {
    private final Long esperaMs;
    public ErrorTemporal(String mensaje, Long esperaMs) { super(mensaje); this.esperaMs = esperaMs; }
    public Long getEsperaMs() { return esperaMs; }
  }

  /** Fallo que no se arregla reintentando (chat_id invalido, bot expulsado, token malo...). */
  public static class ErrorPermanente extends Exception {
    public ErrorPermanente(String mensaje) { super(mensaje); }
  }
}
