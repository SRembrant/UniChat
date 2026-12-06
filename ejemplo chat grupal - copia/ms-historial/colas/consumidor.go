// Package colas consume chat.events, guarda cada evento y confirma solo tras persistirlo.
package colas

import (
	"context"
	"encoding/json"
	amqp "github.com/rabbitmq/amqp091-go"
	"log"
	"sd-balanceo/ms-historial/fachada"
	"sd-balanceo/ms-historial/modelo"
	"time"
)

func Consumir(ctx context.Context, url string, f *fachada.Fachada) error {
	conn, err := amqp.Dial(url)
	if err != nil {
		return err
	}
	defer conn.Close()
	ch, err := conn.Channel()
	if err != nil {
		return err
	}
	defer ch.Close()
	err = ch.ExchangeDeclare("chat.events", "fanout", true, false, false, false, nil)
	if err != nil {
		return err
	}
	q, err := ch.QueueDeclare("q.historial", true, false, false, false, amqp.Table{"x-dead-letter-exchange": "chat.events.dlq"})
	if err != nil {
		return err
	}
	if err = ch.Qos(20, 0, false); err != nil {
		return err
	}
	msgs, err := ch.Consume(q.Name, "ms-historial", false, false, false, false, nil)
	if err != nil {
		return err
	}
	for {
		select {
		case <-ctx.Done():
			return nil
		case d, ok := <-msgs:
			if !ok {
				return nil
			}
			var m modelo.Mensaje
			if err = json.Unmarshal(d.Body, &m); err == nil {
				c, cancel := context.WithTimeout(ctx, 5*time.Second)
				err = f.Persistir(c, m)
				cancel()
			}
			if err == nil {
				err = d.Ack(false)
			} else {
				log.Printf("evento historial rechazado: %v", err)
				_ = d.Nack(false, false)
			}
		}
	}
}
