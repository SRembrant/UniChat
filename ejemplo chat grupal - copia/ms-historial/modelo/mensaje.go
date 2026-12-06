// Package modelo define el evento de chat persistido por ms-historial.
package modelo

import "time"

// Mensaje conserva el mismo eventId generado por servidorchat y publicado por RabbitMQ.
type Mensaje struct {
	EventID   string    `json:"eventId"`
	SalaID    string    `json:"salaId"`
	Usuario   string    `json:"usuario"`
	Texto     string    `json:"texto"`
	Instancia string    `json:"instancia"`
	Fecha     time.Time `json:"fecha"`
}
