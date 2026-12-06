# Binario Go único configurable para ejecutar cualquiera de los cuatro servicios.
FROM golang:1.23-alpine AS build
WORKDIR /src
COPY go.mod go.sum ./
RUN go mod download
COPY . .
RUN mkdir -p /out && CGO_ENABLED=0 go build -o /out/gateway ./gateway && CGO_ENABLED=0 go build -o /out/ms-usuarios ./ms-usuarios && CGO_ENABLED=0 go build -o /out/ms-salas ./ms-salas && CGO_ENABLED=0 go build -o /out/ms-historial ./ms-historial
FROM alpine:3.21
COPY --from=build /out/ /usr/local/bin/
ENTRYPOINT ["/bin/sh", "-c", "exec /usr/local/bin/$1", "--"]
