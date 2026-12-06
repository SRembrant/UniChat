# Backend de chat distribuido

## Arranque local

Desde esta carpeta, ejecuta `docker compose up --build`. HAProxy expone el backend en `http://localhost:8080`, Consul en `http://localhost:8500` y el visor estático de referencia en `http://localhost:8088`. Los servicios de base de datos, Redis, RabbitMQ, gateways y chat no publican puertos al host.

El archivo `.env` puede definir `RABBITMQ_USER` y `RABBITMQ_PASS`; por defecto se usan `chat` / `chat123` para permitir conexiones entre contenedores. PostgreSQL crea `usuarios`, `salas` e `historial` al inicializar el volumen.

## API pública

| Operación | Ruta pública | Cuerpo / parámetros |
|---|---|---|
| Registrar usuario | `POST /api/usuarios` | `{"nombre":"ana"}`; `409` si ya existe |
| Consultar usuario | `GET /api/usuarios/{nombre}` | — |
| Listar usuarios | `GET /api/usuarios` | — |
| Crear sala | `POST /api/salas` | `{"nombre":"Grupo 7","descripcion":"Repaso"}` |
| Listar salas | `GET /api/salas` | — |
| Unirse a sala | `POST /api/salas/{id}/miembros` | `{"usuario":"ana"}` |
| Historial | `GET /api/historial/sala/{id}?limite=50&offset=0` | `despuesDe` acepta fecha RFC3339 o `eventId` |
| WebSocket STOMP | `/ws` | Nativo, sin SockJS; heartbeat de 10 s |

El gateway quita `/api` al reenviar las API REST y conserva `/ws` para el handshake. Para enviar STOMP usa `/app/sala/{id}/mensaje` con `{"usuario":"ana","texto":"hola"}` y suscríbete a `/canal/sala/{id}/mensajes`.

## Eventos e historial

El chat crea un `eventId` por mensaje y distribuye el mismo JSON por Redis y RabbitMQ. Redis enruta el evento a las instancias WebSocket, que lo entregan en el canal de la sala. `q.historial` usa ACK manual después de `INSERT ... ON CONFLICT DO NOTHING`; los errores permanentes van a `q.historial.dlq`. `q.notificaciones` y `q.notificaciones.dlq` quedan declaradas para un consumidor futuro.

Para presencia, envía un heartbeat STOMP a `/app/presencia` con `{"usuario":"ana"}` cada 10 s y suscríbete a `/app/presencia` para recibir el snapshot y a `/canal/presencia` para cambios. Para escritura usa `/app/sala/{id}/escribiendo` con `{"nickname":"ana","escribiendo":true}`; el estado efímero usa claves `typing:{sala}:{usuario}` con TTL de 3 s.

Las instancias Go registran `/health` en Consul y retiran el registro en apagado ordenado. Cada chat Java registra el hostname del contenedor y expone `/health`. Los clientes WebSocket deben reconectarse y solicitar el historial usando su último `eventId` cuando pierdan una conexión.
