// Package fachada valida consultas y coordina persistencia/lectura del historial.
package fachada

import (
	"context"
	"errors"
	"sd-balanceo/ms-historial/modelo"
	"sd-balanceo/ms-historial/repositorio"
	"time"
)

// Fachada depende de un contrato para permitir pruebas con repositorio falso.
type Fachada struct{ Repo repositorio.Repositorio }

var ErrValidacion = errors.New("parámetros inválidos")

// Persistir valida el evento entrante antes de almacenarlo idempotentemente.
func (f *Fachada) Persistir(ctx context.Context, m modelo.Mensaje) error {
	if m.EventID == "" || m.SalaID == "" || m.Usuario == "" || m.Texto == "" || m.Fecha.IsZero() {
		return ErrValidacion
	}
	return f.Repo.Guardar(ctx, m)
}

// Consultar devuelve como máximo 50 registros en orden cronológico ascendente.
func (f *Fachada) Consultar(ctx context.Context, sala string, limite, offset int, cursor string) ([]modelo.Mensaje, int, error) {
	if sala == "" || limite < 1 || offset < 0 {
		return nil, 0, ErrValidacion
	}
	if limite > 50 {
		limite = 50
	}
	if cursor != "" {
		if _, err := time.Parse(time.RFC3339Nano, cursor); err != nil && len(cursor) < 20 {
			return nil, 0, ErrValidacion
		}
	}
	items, total, err := f.Repo.Listar(ctx, sala, limite, offset, cursor)
	for i, j := 0, len(items)-1; i < j; i, j = i+1, j-1 {
		items[i], items[j] = items[j], items[i]
	}
	return items, total, err
}
