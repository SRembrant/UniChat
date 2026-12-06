// Package controlador expone REST y traduce errores de dominio a estados HTTP.
package controlador

import (
	"errors"
	"log"
	"net/http"
	"sd-balanceo/ms-salas/dto"
	"sd-balanceo/ms-salas/fachada"
	"sd-balanceo/ms-salas/modelo"
	"sd-balanceo/ms-salas/web"
)

type Controlador struct{ F *fachada.Fachada }

func (c *Controlador) Registrar(m *http.ServeMux) {
	m.HandleFunc("GET /salas", c.listar)
	m.HandleFunc("POST /salas", c.crear)
	m.HandleFunc("POST /salas/{id}/miembros", c.unir)
}
func (c *Controlador) listar(w http.ResponseWriter, r *http.Request) {
	x, e := c.F.Listar(r.Context())
	if e != nil {
		c.fallar(w, e)
		return
	}
	web.JSON(w, 200, x)
}
func (c *Controlador) crear(w http.ResponseWriter, r *http.Request) {
	var d dto.CrearSala
	if e := web.LeerJSON(r, &d); e != nil {
		web.Error(w, 400, e.Error())
		return
	}
	s, e := c.F.Crear(r.Context(), d)
	if e != nil {
		c.fallar(w, e)
		return
	}
	web.JSON(w, 201, s)
}
func (c *Controlador) unir(w http.ResponseWriter, r *http.Request) {
	var d dto.UnirUsuario
	if e := web.LeerJSON(r, &d); e != nil {
		web.Error(w, 400, e.Error())
		return
	}
	e := c.F.Unir(r.Context(), r.PathValue("id"), d.Usuario)
	if e != nil {
		c.fallar(w, e)
		return
	}
	web.JSON(w, 200, map[string]string{"salaId": r.PathValue("id"), "usuario": d.Usuario, "estado": "unido"})
}
func (c *Controlador) fallar(w http.ResponseWriter, e error) {
	switch {
	case errors.Is(e, fachada.ErrValidacion):
		web.Error(w, 400, e.Error())
	case errors.Is(e, modelo.ErrNoEncontrada):
		web.Error(w, 404, e.Error())
	case errors.Is(e, modelo.ErrUsuarioNoExiste):
		web.Error(w, 422, e.Error())
	default:
		log.Printf("error salas: %v", e)
		web.Error(w, 500, "error interno")
	}
}
