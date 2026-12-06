// Package controlador traduce HTTP de ms-historial a llamadas de fachada.
package controlador

import (
	"net/http"
	"sd-balanceo/ms-historial/dto"
	"sd-balanceo/ms-historial/fachada"
	"sd-balanceo/ms-historial/web"
	"strconv"
)

type Controlador struct{ F *fachada.Fachada }

func (c *Controlador) Registrar(m *http.ServeMux) {
	m.HandleFunc("GET /historial/sala/{sala}", c.listar)
}
func (c *Controlador) listar(w http.ResponseWriter, r *http.Request) {
	limite := 50
	offset := 0
	var err error
	if x := r.URL.Query().Get("limite"); x != "" {
		limite, err = strconv.Atoi(x)
	}
	if err == nil {
		if x := r.URL.Query().Get("offset"); x != "" {
			offset, err = strconv.Atoi(x)
		}
	}
	if err != nil {
		web.Error(w, 400, "limite y offset deben ser enteros")
		return
	}
	items, total, err := c.F.Consultar(r.Context(), r.PathValue("sala"), limite, offset, r.URL.Query().Get("despuesDe"))
	if err != nil {
		web.Error(w, 400, err.Error())
		return
	}
	web.JSON(w, 200, dto.PaginaMensajes{Mensajes: items, Total: total, Limite: limite, Offset: offset})
}
