// Package fachada contiene las reglas de registro y consulta de ms-usuarios.
package fachada

import (
	"context"
	"errors"
	"sd-balanceo/ms-usuarios/dto"
	"sd-balanceo/ms-usuarios/modelo"
	"sd-balanceo/ms-usuarios/repositorio"
	"strings"
)

// Fachada depende de un repositorio inyectable y no conoce HTTP ni SQL.
type Fachada struct{ Repo repositorio.Repositorio }

var ErrValidacion = errors.New("el nombre debe tener entre 2 y 50 caracteres")

func (f *Fachada) Crear(ctx context.Context, d dto.CrearUsuario) (modelo.Usuario, error) {
	n := strings.TrimSpace(d.Nombre)
	if len([]rune(n)) < 2 || len([]rune(n)) > 50 {
		return modelo.Usuario{}, ErrValidacion
	}
	return f.Repo.Crear(ctx, modelo.Usuario{Nombre: n})
}
func (f *Fachada) Obtener(ctx context.Context, n string) (modelo.Usuario, error) {
	return f.Repo.Obtener(ctx, n)
}
func (f *Fachada) Listar(ctx context.Context) ([]modelo.Usuario, error) { return f.Repo.Listar(ctx) }
