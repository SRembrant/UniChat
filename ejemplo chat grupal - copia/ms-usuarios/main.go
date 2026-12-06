// ms-usuarios compone capas, comparte PostgreSQL y se anuncia a Consul para el gateway/ms-salas.
package main

import (
	"context"
	"github.com/jackc/pgx/v5/pgxpool"
	"log"
	"net/http"
	"sd-balanceo/ms-usuarios/basedatos"
	"sd-balanceo/ms-usuarios/consul"
	"sd-balanceo/ms-usuarios/controlador"
	"sd-balanceo/ms-usuarios/fachada"
	"sd-balanceo/ms-usuarios/repositorio"
	"sd-balanceo/ms-usuarios/web"
)

func main() {
	ctx := context.Background()
	pool, e := basedatos.Conectar(ctx, web.Env("DATABASE_URL", "postgres://postgres:postgres@localhost:5432/usuarios?sslmode=disable"), 10)
	if e != nil {
		log.Fatal(e)
	}
	defer pool.Close()
	if e = migrar(ctx, pool); e != nil {
		log.Fatal(e)
	}
	repo := &repositorio.Postgres{Pool: pool}
	f := &fachada.Fachada{Repo: repo}
	inst := web.NuevaInstancia("ms-usuarios")
	mux := http.NewServeMux()
	inst.Registrar(mux)
	(&controlador.Controlador{F: f}).Registrar(mux)
	port := web.EnvInt("PORT", 8081)
	cli := consul.NuevoCliente(web.Env("CONSUL_ADDR", "http://localhost:8500"))
	if e = cli.RegistrarConReintentos(ctx, consul.Registro{ID: inst.ID, Nombre: "ms-usuarios", Direccion: web.IPLocal(), Puerto: port, RutaSalud: "/health"}); e != nil {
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
	if _, e = tx.Exec(ctx, "SELECT pg_advisory_xact_lock(1101)"); e != nil {
		return e
	}
	if _, e = tx.Exec(ctx, `CREATE TABLE IF NOT EXISTS usuarios(nombre TEXT PRIMARY KEY,creado TIMESTAMPTZ NOT NULL DEFAULT now())`); e != nil {
		return e
	}
	return tx.Commit(ctx)
}
