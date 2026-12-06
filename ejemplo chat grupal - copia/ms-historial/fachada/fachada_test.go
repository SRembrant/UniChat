package fachada

import (
	"context"
	"sd-balanceo/ms-historial/modelo"
	"testing"
	"time"
)

// falsoHistorial aísla la fachada de PostgreSQL al comprobar paginación/reglas.
type falsoHistorial struct {
	guardado modelo.Mensaje
	items    []modelo.Mensaje
}

func (f *falsoHistorial) Guardar(_ context.Context, m modelo.Mensaje) error {
	f.guardado = m
	return nil
}
func (f *falsoHistorial) Listar(context.Context, string, int, int, string) ([]modelo.Mensaje, int, error) {
	return f.items, len(f.items), nil
}
func TestPersistirEvento(t *testing.T) {
	repo := &falsoHistorial{}
	fac := &Fachada{Repo: repo}
	m := modelo.Mensaje{EventID: "e-1", SalaID: "s-1", Usuario: "ana", Texto: "hola", Fecha: time.Now()}
	if err := fac.Persistir(context.Background(), m); err != nil || repo.guardado.EventID != "e-1" {
		t.Fatalf("evento no persistido: %v", err)
	}
}
func TestConsultarLimitaPaginaYOrden(t *testing.T) {
	repo := &falsoHistorial{items: []modelo.Mensaje{{EventID: "nuevo"}, {EventID: "viejo"}}}
	fac := &Fachada{Repo: repo}
	items, _, err := fac.Consultar(context.Background(), "s-1", 100, 0, "")
	if err != nil || len(items) != 2 || items[0].EventID != "viejo" {
		t.Fatalf("página inválida: %#v, %v", items, err)
	}
}
