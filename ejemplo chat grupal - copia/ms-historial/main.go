// ms-historial expone REST para consulta y consume RabbitMQ para escritura durable.
package main

import (
	"context"
	"log"
	"net/http"
	"sd-balanceo/ms-historial/basedatos"
	"sd-balanceo/ms-historial/colas"
	"sd-balanceo/ms-historial/consul"
	"sd-balanceo/ms-historial/controlador"
	"sd-balanceo/ms-historial/fachada"
	"sd-balanceo/ms-historial/repositorio"
	"sd-balanceo/ms-historial/web"
	"time"
)

func main() {
	ctx := context.Background()
	pool, err := basedatos.Conectar(ctx, web.Env("DATABASE_URL", "postgres://postgres:postgres@localhost:5432/historial?sslmode=disable"), 10)
	if err != nil {
		log.Fatal(err)
	}
	defer pool.Close()
	if err = repositorio.Migrar(ctx, pool); err != nil {
		log.Fatal(err)
	}
	f := &fachada.Fachada{Repo: &repositorio.Postgres{Pool: pool}}
	go func() {
		for ctx.Err() == nil {
			if e := colas.Consumir(ctx, web.Env("AMQP_URL", "amqp://guest:guest@localhost:5672/"), f); e != nil && ctx.Err() == nil {
				log.Printf("consumidor historial desconectado; reintenta en 3s: %v", e)
				time.Sleep(3 * time.Second)
			}
		}
	}()
	inst := web.NuevaInstancia("ms-historial")
	mux := http.NewServeMux()
	inst.Registrar(mux)
	(&controlador.Controlador{F: f}).Registrar(mux)
	cli := consul.NuevoCliente(web.Env("CONSUL_ADDR", "http://localhost:8500"))
	port := web.EnvInt("PORT", 8083)
	if err = cli.RegistrarConReintentos(ctx, consul.Registro{ID: inst.ID, Nombre: "ms-historial", Direccion: web.IPLocal(), Puerto: port, RutaSalud: "/health"}); err != nil {
		log.Fatal(err)
	}
	web.Ejecutar(web.NuevoServidor(port, inst.Middleware(mux)), func(c context.Context) { _ = cli.DarDeBaja(c, inst.ID) })
}
