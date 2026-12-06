// Package modelo define entidades y errores del dominio de salas.
package modelo

import "errors"

type Sala struct {
	ID          string `json:"id"`
	Nombre      string `json:"nombre"`
	Descripcion string `json:"descripcion"`
}

var ErrNoEncontrada = errors.New("sala no encontrada")
var ErrUsuarioNoExiste = errors.New("usuario no existe")
