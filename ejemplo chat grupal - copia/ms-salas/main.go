// ms-salas compone capas y registra su API; sus llamadas a ms-usuarios pasan por Consul.
package main

import (
	"context"
	"github.com/jackc/pgx/v5/pgxpool"
	"log"
	"net/http"
	"sd-balanceo/ms-salas/basedatos"
	"sd-balanceo/ms-salas/cliente"
	"sd-balanceo/ms-salas/consul"
	"sd-balanceo/ms-salas/controlador"
	"sd-balanceo/ms-salas/fachada"
	"sd-balanceo/ms-salas/repositorio"
	"sd-balanceo/ms-salas/web"
)

func main() {
	ctx := context.Background()
	pool, e := basedatos.Conectar(ctx, web.Env("DATABASE_URL", "postgres://postgres:postgres@localhost:5432/salas?sslmode=disable"), 10)
	if e != nil {
		log.Fatal(e)
	}
	defer pool.Close()
	if e = migrar(ctx, pool); e != nil {
		log.Fatal(e)
	}
	repo := &repositorio.Postgres{Pool: pool}
	users := cliente.NuevoUsuarios(web.Env("CONSUL_ADDR", "http://localhost:8500"))
	f := &fachada.Fachada{Repo: repo, Usuarios: users}
	inst := web.NuevaInstancia("ms-salas")
	mux := http.NewServeMux()
	inst.Registrar(mux)
	(&controlador.Controlador{F: f}).Registrar(mux)
	port := web.EnvInt("PORT", 8082)
	cli := consul.NuevoCliente(web.Env("CONSUL_ADDR", "http://localhost:8500"))
	if e = cli.RegistrarConReintentos(ctx, consul.Registro{ID: inst.ID, Nombre: "ms-salas", Direccion: web.IPLocal(), Puerto: port, RutaSalud: "/health"}); e != nil {
		log.Fatal(e)
	}
	web.Ejecutar(web.NuevoServidor(port, inst.Middleware(mux)), func(c context.Context) { _ = cli.DarDeBaja(c, inst.ID) })
}
func migrar(ctx context.Context, p *pgxpool.Pool) error {
	tx, e := p.Begin(ctx)
	if e != nil {
		return e
	}
	defer tx.Rollback(ctx)
	if _, e = tx.Exec(ctx, "SELECT pg_advisory_xact_lock(2202)"); e != nil {
		return e
	}
	if _, e = tx.Exec(ctx, `CREATE TABLE IF NOT EXISTS salas(id TEXT PRIMARY KEY,nombre TEXT NOT NULL UNIQUE,descripcion TEXT NOT NULL DEFAULT '')`); e != nil {
		return e
	}
	if _, e = tx.Exec(ctx, `CREATE TABLE IF NOT EXISTS miembros(sala_id TEXT NOT NULL REFERENCES salas(id) ON DELETE CASCADE,usuario TEXT NOT NULL,unido TIMESTAMPTZ NOT NULL DEFAULT now(),PRIMARY KEY(sala_id,usuario))`); e != nil {
		return e
	}
	return tx.Commit(ctx)
}
