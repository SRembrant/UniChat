// Package dto define payloads REST aceptados por ms-salas.
package dto

type CrearSala struct {
	Nombre      string `json:"nombre"`
	Descripcion string `json:"descripcion"`
}
type UnirUsuario struct {
	Usuario string `json:"usuario"`
}
