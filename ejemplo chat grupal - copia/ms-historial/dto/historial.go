// Package dto define la respuesta paginada publicada por la API del historial.
package dto

import "sd-balanceo/ms-historial/modelo"

type PaginaMensajes struct {
	Mensajes []modelo.Mensaje `json:"mensajes"`
	Total    int              `json:"total"`
	Limite   int              `json:"limite"`
	Offset   int              `json:"offset"`
}
