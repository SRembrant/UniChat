// Package fachada coordina reglas de salas y verificación remota de identidad.
package fachada

import (
	"context"
	"errors"
	"fmt"
	"sd-balanceo/ms-salas/dto"
	"sd-balanceo/ms-salas/modelo"
	"sd-balanceo/ms-salas/repositorio"
	"strings"
	"time"
)

type ValidadorUsuarios interface {
	Existe(context.Context, string) (bool, error)
}
type Fachada struct {
	Repo     repositorio.Repositorio
	Usuarios ValidadorUsuarios
}

var ErrValidacion = errors.New("datos de sala o usuario inválidos")

func (f *Fachada) Crear(ctx context.Context, d dto.CrearSala) (modelo.Sala, error) {
	d.Nombre = strings.TrimSpace(d.Nombre)
	d.Descripcion = strings.TrimSpace(d.Descripcion)
	if len([]rune(d.Nombre)) < 2 || len([]rune(d.Nombre)) > 100 {
		return modelo.Sala{}, ErrValidacion
	}
	return f.Repo.Crear(ctx, modelo.Sala{ID: fmt.Sprintf("%x", time.Now().UnixNano()), Nombre: d.Nombre, Descripcion: d.Descripcion})
}
func (f *Fachada) Listar(ctx context.Context) ([]modelo.Sala, error) { return f.Repo.Listar(ctx) }
func (f *Fachada) Unir(ctx context.Context, sala, usuario string) error {
	usuario = strings.TrimSpace(usuario)
	if sala == "" || usuario == "" {
		return ErrValidacion
	}
	ok, e := f.Usuarios.Existe(ctx, usuario)
	if e != nil {
		return e
	}
	if !ok {
		return modelo.ErrUsuarioNoExiste
	}
	return f.Repo.Unir(ctx, sala, usuario)
}
