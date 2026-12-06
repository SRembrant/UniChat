// Package repositorio es la capa SQL de salas y membresías.
package repositorio

import (
	"context"
	"errors"
	"github.com/jackc/pgx/v5"
	"github.com/jackc/pgx/v5/pgxpool"
	"sd-balanceo/ms-salas/modelo"
)

type Repositorio interface {
	Crear(context.Context, modelo.Sala) (modelo.Sala, error)
	Listar(context.Context) ([]modelo.Sala, error)
	Unir(context.Context, string, string) error
}
type Postgres struct{ Pool *pgxpool.Pool }

func (p *Postgres) Crear(ctx context.Context, s modelo.Sala) (modelo.Sala, error) {
	e := p.Pool.QueryRow(ctx, "INSERT INTO salas(id,nombre,descripcion) VALUES($1,$2,$3) RETURNING id", s.ID, s.Nombre, s.Descripcion).Scan(&s.ID)
	return s, e
}
func (p *Postgres) Listar(ctx context.Context) ([]modelo.Sala, error) {
	rows, e := p.Pool.Query(ctx, "SELECT id,nombre,descripcion FROM salas ORDER BY nombre")
	if e != nil {
		return nil, e
	}
	defer rows.Close()
	out := []modelo.Sala{}
	for rows.Next() {
		var s modelo.Sala
		if e = rows.Scan(&s.ID, &s.Nombre, &s.Descripcion); e != nil {
			return nil, e
		}
		out = append(out, s)
	}
	return out, rows.Err()
}
func (p *Postgres) Unir(ctx context.Context, sala, usuario string) error {
	tag, e := p.Pool.Exec(ctx, "INSERT INTO miembros(sala_id,usuario) SELECT id,$2 FROM salas WHERE id=$1 ON CONFLICT DO NOTHING", sala, usuario)
	if e != nil {
		return e
	}
	if tag.RowsAffected() == 0 {
		var existe bool
		e = p.Pool.QueryRow(ctx, "SELECT EXISTS(SELECT 1 FROM salas WHERE id=$1)", sala).Scan(&existe)
		if e != nil {
			return e
		}
		if !existe {
			return modelo.ErrNoEncontrada
		}
		var miembro bool
		e = p.Pool.QueryRow(ctx, "SELECT EXISTS(SELECT 1 FROM miembros WHERE sala_id=$1 AND usuario=$2)", sala, usuario).Scan(&miembro)
		if e == nil && miembro {
			return nil
		}
		if errors.Is(e, pgx.ErrNoRows) {
			return modelo.ErrNoEncontrada
		}
	}
	return e
}
