// Package repositorio es el único componente de ms-historial que ejecuta SQL.
package repositorio

import (
	"context"
	"github.com/jackc/pgx/v5/pgxpool"
	"sd-balanceo/ms-historial/modelo"
	"strconv"
)

// Repositorio permite persistir eventos y consultarlos en orden cronológico.
type Repositorio interface {
	Guardar(context.Context, modelo.Mensaje) error
	Listar(context.Context, string, int, int, string) ([]modelo.Mensaje, int, error)
}

// Postgres usa event_id como clave única para hacer seguros los reintentos AMQP.
type Postgres struct{ Pool *pgxpool.Pool }

// Guardar ignora una repetición de eventId; así un ACK perdido no duplica mensajes.
func (p *Postgres) Guardar(ctx context.Context, m modelo.Mensaje) error {
	_, err := p.Pool.Exec(ctx, `INSERT INTO mensajes(event_id,sala_id,usuario,texto,instancia,fecha)
	VALUES($1,$2,$3,$4,$5,$6) ON CONFLICT(event_id) DO NOTHING`, m.EventID, m.SalaID, m.Usuario, m.Texto, m.Instancia, m.Fecha)
	return err
}

// Listar pagina desde el cursor exclusivo despuesDe (fecha RFC3339 o eventId).
func (p *Postgres) Listar(ctx context.Context, sala string, limite, offset int, cursor string) ([]modelo.Mensaje, int, error) {
	var total int
	if err := p.Pool.QueryRow(ctx, "SELECT count(*) FROM mensajes WHERE sala_id=$1", sala).Scan(&total); err != nil {
		return nil, 0, err
	}
	query := `SELECT event_id,sala_id,usuario,texto,instancia,fecha FROM mensajes WHERE sala_id=$1`
	args := []any{sala}
	if cursor != "" {
		query += ` AND fecha > CASE WHEN $2 ~ '^[0-9]{4}-[0-9]{2}-[0-9]{2}T' THEN $2::timestamptz ELSE (SELECT fecha FROM mensajes WHERE event_id=$2) END`
		args = append(args, cursor)
	}
	args = append(args, limite, offset)
	query += ` ORDER BY fecha DESC,event_id DESC LIMIT $` + strconv.Itoa(len(args)-1) + ` OFFSET $` + strconv.Itoa(len(args))
	rows, err := p.Pool.Query(ctx, query, args...)
	if err != nil {
		return nil, 0, err
	}
	defer rows.Close()
	var out []modelo.Mensaje
	for rows.Next() {
		var m modelo.Mensaje
		if err = rows.Scan(&m.EventID, &m.SalaID, &m.Usuario, &m.Texto, &m.Instancia, &m.Fecha); err != nil {
			return nil, 0, err
		}
		out = append(out, m)
	}
	return out, total, rows.Err()
}

// Migrar instala tabla e índice compartidos, serializando el DDL entre réplicas.
func Migrar(ctx context.Context, p *pgxpool.Pool) error {
	tx, err := p.Begin(ctx)
	if err != nil {
		return err
	}
	defer tx.Rollback(ctx)
	if _, err = tx.Exec(ctx, `SELECT pg_advisory_xact_lock(3003)`); err != nil {
		return err
	}
	if _, err = tx.Exec(ctx, `CREATE TABLE IF NOT EXISTS mensajes(event_id TEXT PRIMARY KEY,sala_id TEXT NOT NULL,usuario TEXT NOT NULL,texto TEXT NOT NULL,instancia TEXT NOT NULL,fecha TIMESTAMPTZ NOT NULL)`); err != nil {
		return err
	}
	if _, err = tx.Exec(ctx, `CREATE INDEX IF NOT EXISTS mensajes_sala_fecha_idx ON mensajes(sala_id,fecha DESC,event_id DESC)`); err != nil {
		return err
	}
	return tx.Commit(ctx)
}
