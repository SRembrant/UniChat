// Package repositorio guarda usuarios en la base PostgreSQL exclusiva del servicio.
package repositorio

import (
	"context"
	"errors"
	"github.com/jackc/pgx/v5"
	"github.com/jackc/pgx/v5/pgconn"
	"github.com/jackc/pgx/v5/pgxpool"
	"sd-balanceo/ms-usuarios/modelo"
)

// Repositorio permite cambiar PostgreSQL por un falso en pruebas de fachada.
type Repositorio interface {
	Crear(context.Context, modelo.Usuario) (modelo.Usuario, error)
	Obtener(context.Context, string) (modelo.Usuario, error)
	Listar(context.Context) ([]modelo.Usuario, error)
}

// Postgres implementa el contrato con pgx.
type Postgres struct{ Pool *pgxpool.Pool }

func (p *Postgres) Crear(ctx context.Context, u modelo.Usuario) (modelo.Usuario, error) {
	e := p.Pool.QueryRow(ctx, "INSERT INTO usuarios(nombre) VALUES($1) RETURNING creado::text", u.Nombre).Scan(&u.Creado)
	var pg *pgconn.PgError
	if errors.As(e, &pg) && pg.Code == "23505" {
		return modelo.Usuario{}, modelo.ErrDuplicado
	}
	return u, e
}
func (p *Postgres) Obtener(ctx context.Context, n string) (modelo.Usuario, error) {
	var u modelo.Usuario
	e := p.Pool.QueryRow(ctx, "SELECT nombre,creado::text FROM usuarios WHERE nombre=$1", n).Scan(&u.Nombre, &u.Creado)
	if errors.Is(e, pgx.ErrNoRows) {
		return u, pgx.ErrNoRows
	}
	return u, e
}
func (p *Postgres) Listar(ctx context.Context) ([]modelo.Usuario, error) {
	rows, e := p.Pool.Query(ctx, "SELECT nombre,creado::text FROM usuarios ORDER BY nombre")
	if e != nil {
		return nil, e
	}
	defer rows.Close()
	out := []modelo.Usuario{}
	for rows.Next() {
		var u modelo.Usuario
		if e = rows.Scan(&u.Nombre, &u.Creado); e != nil {
			return nil, e
		}
		out = append(out, u)
	}
	return out, rows.Err()
}
