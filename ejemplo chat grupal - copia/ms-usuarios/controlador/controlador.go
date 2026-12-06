// Package controlador traduce HTTP al contrato de la fachada de usuarios.
package controlador

import (
	"errors"
	"github.com/jackc/pgx/v5"
	"log"
	"net/http"
	"sd-balanceo/ms-usuarios/dto"
	"sd-balanceo/ms-usuarios/fachada"
	"sd-balanceo/ms-usuarios/modelo"
	"sd-balanceo/ms-usuarios/web"
)

type Controlador struct{ F *fachada.Fachada }

func (c *Controlador) Registrar(m *http.ServeMux) {
	m.HandleFunc("POST /usuarios", c.crear)
	m.HandleFunc("GET /usuarios", c.listar)
	m.HandleFunc("GET /usuarios/{nombre}", c.obtener)
}
func (c *Controlador) crear(w http.ResponseWriter, r *http.Request) {
	var d dto.CrearUsuario
	if e := web.LeerJSON(r, &d); e != nil {
		web.Error(w, 400, e.Error())
		return
	}
	u, e := c.F.Crear(r.Context(), d)
	if e != nil {
		c.error(w, e)
		return
	}
	web.JSON(w, 201, u)
}
func (c *Controlador) obtener(w http.ResponseWriter, r *http.Request) {
	u, e := c.F.Obtener(r.Context(), r.PathValue("nombre"))
	if e != nil {
		c.error(w, e)
		return
	}
	web.JSON(w, 200, u)
}
func (c *Controlador) listar(w http.ResponseWriter, r *http.Request) {
	us, e := c.F.Listar(r.Context())
	if e != nil {
		c.error(w, e)
		return
	}
	web.JSON(w, 200, us)
}
func (c *Controlador) error(w http.ResponseWriter, e error) {
	switch {
	case errors.Is(e, modelo.ErrDuplicado):
		web.Error(w, 409, e.Error())
	case errors.Is(e, fachada.ErrValidacion):
		web.Error(w, 400, e.Error())
	case errors.Is(e, pgx.ErrNoRows):
		web.Error(w, 404, "usuario no encontrado")
	default:
		log.Printf("error usuarios: %v", e)
		web.Error(w, 500, "error interno")
	}
}
