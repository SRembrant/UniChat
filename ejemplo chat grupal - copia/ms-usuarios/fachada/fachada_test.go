package fachada

import (
	"context"
	"sd-balanceo/ms-usuarios/dto"
	"sd-balanceo/ms-usuarios/modelo"
	"testing"
)

// repoFalso permite verificar reglas sin abrir PostgreSQL.
type repoFalso struct {
	ultimo modelo.Usuario
	err    error
}

func (r *repoFalso) Crear(_ context.Context, u modelo.Usuario) (modelo.Usuario, error) {
	r.ultimo = u
	return u, r.err
}
func (r *repoFalso) Obtener(context.Context, string) (modelo.Usuario, error) { return r.ultimo, r.err }
func (r *repoFalso) Listar(context.Context) ([]modelo.Usuario, error) {
	return []modelo.Usuario{r.ultimo}, r.err
}
func TestCrearNormalizaNombre(t *testing.T) {
	r := &repoFalso{}
	f := &Fachada{Repo: r}
	u, e := f.Crear(context.Background(), dto.CrearUsuario{Nombre: "  ana  "})
	if e != nil || u.Nombre != "ana" || r.ultimo.Nombre != "ana" {
		t.Fatalf("resultado inesperado: %#v, %v", u, e)
	}
}
func TestCrearRechazaNombreCorto(t *testing.T) {
	f := &Fachada{Repo: &repoFalso{}}
	if _, e := f.Crear(context.Background(), dto.CrearUsuario{Nombre: " "}); e != ErrValidacion {
		t.Fatalf("se esperaba ErrValidacion, llegó %v", e)
	}
}
