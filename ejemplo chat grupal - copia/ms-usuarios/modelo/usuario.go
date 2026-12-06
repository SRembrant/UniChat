// Package modelo contiene entidades y errores propios del dominio de usuarios.
package modelo

import "errors"

// Usuario representa una identidad pública registrada para participar en salas.
type Usuario struct {
	Nombre string `json:"nombre"`
	Creado string `json:"creado,omitempty"`
}

// ErrDuplicado permite mapear la restricción única de PostgreSQL a HTTP 409.
var ErrDuplicado = errors.New("el nombre de usuario ya existe")
