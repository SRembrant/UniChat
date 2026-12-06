// Package cliente valida identidades mediante instancias sanas de ms-usuarios registradas en Consul.
package cliente

import (
	"context"
	"encoding/json"
	"fmt"
	"math/rand"
	"net/http"
	"net/url"
	"strings"
	"time"
)

type Usuarios struct {
	Consul string
	HTTP   *http.Client
}

func (u *Usuarios) Existe(ctx context.Context, nombre string) (bool, error) {
	r, e := u.HTTP.Get(strings.TrimRight(u.Consul, "/") + "/v1/health/service/ms-usuarios?passing=true")
	if e != nil {
		return false, e
	}
	defer r.Body.Close()
	var xs []struct {
		Node    struct{ Address string }
		Service struct {
			Address string
			Port    int
		}
	}
	if e = json.NewDecoder(r.Body).Decode(&xs); e != nil {
		return false, e
	}
	if len(xs) == 0 {
		return false, fmt.Errorf("no hay instancias ms-usuarios")
	}
	x := xs[rand.Intn(len(xs))]
	host := x.Service.Address
	if host == "" {
		host = x.Node.Address
	}
	req, e := http.NewRequestWithContext(ctx, http.MethodGet, fmt.Sprintf("http://%s:%d/usuarios/%s", host, x.Service.Port, url.PathEscape(nombre)), nil)
	if e != nil {
		return false, e
	}
	resp, e := u.HTTP.Do(req)
	if e != nil {
		return false, e
	}
	defer resp.Body.Close()
	return resp.StatusCode == http.StatusOK, nil
}
func NuevoUsuarios(consul string) *Usuarios {
	return &Usuarios{Consul: consul, HTTP: &http.Client{Timeout: 2 * time.Second}}
}
