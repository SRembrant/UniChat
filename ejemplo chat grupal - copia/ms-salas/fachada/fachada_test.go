package fachada

import (
	"context"
	"sd-balanceo/ms-salas/dto"
	"sd-balanceo/ms-salas/modelo"
	"testing"
)

type repoFalso struct {
	uniones int
	sala    modelo.Sala
}

func (r *repoFalso) Crear(_ context.Context, s modelo.Sala) (modelo.Sala, error) {
	r.sala = s
	return s, nil
}
func (r *repoFalso) Listar(context.Context) ([]modelo.Sala, error) { return []modelo.Sala{r.sala}, nil }
func (r *repoFalso) Unir(context.Context, string, string) error    { r.uniones++; return nil }

type usuariosFalso bool

func (u usuariosFalso) Existe(context.Context, string) (bool, error) { return bool(u), nil }
func TestCrearSalaNormalizaNombre(t *testing.T) {
	r := &repoFalso{}
	f := &Fachada{Repo: r}
	s, e := f.Crear(context.Background(), dto.CrearSala{Nombre: "  Grupo 7  "})
	if e != nil || s.Nombre != "Grupo 7" || r.sala.Nombre != s.Nombre {
		t.Fatalf("sala inválida: %#v, %v", s, e)
	}
}
func TestUnirRechazaUsuarioInexistente(t *testing.T) {
	r := &repoFalso{}
	f := &Fachada{Repo: r, Usuarios: usuariosFalso(false)}
	e := f.Unir(context.Background(), "s-1", "ana")
	if e != modelo.ErrUsuarioNoExiste || r.uniones != 0 {
		t.Fatalf("se esperaba negar la unión; err=%v, llamadas=%d", e, r.uniones)
	}
}
