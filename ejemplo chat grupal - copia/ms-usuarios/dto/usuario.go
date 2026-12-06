// Package dto define las entradas de escritura que acepta ms-usuarios.
package dto

// CrearUsuario es el contrato JSON para registrar una identidad.
type CrearUsuario struct {
	Nombre string `json:"nombre"`
}
