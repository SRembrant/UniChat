    let clienteChat = null;
    let miNickname = null;

    const NOMBRES_CONTENEDORES = {
      'http://localhost:5000': 'chat-servidor-1',
      'http://localhost:5001': 'chat-servidor-2'
    };

    // ---------- Reglas del indicador "escribiendo..." ----------
    // Emisor: como maximo un aviso cada 2,5 s mientras se sigue escribiendo.
    const INTERVALO_AVISO_MS = 2500;
    // Receptor: si no llega un aviso nuevo, el indicador se oculta solo.
    // Normalmente usa el ttlMs que manda el servidor (= TTL de la clave en Redis).
    const TTL_INDICADOR_POR_DEFECTO_MS = 5000;

    let ultimoAvisoEscribiendo = 0;     // instante del ultimo "typing: true" enviado
    const quienesEscriben = new Map();  // nickname -> id del temporizador que lo oculta

    function setConectado(conectado, urlServidor) {
      const estado = document.getElementById('estado');
      if (conectado) {
        const nombre = NOMBRES_CONTENEDORES[urlServidor] || urlServidor;
        estado.textContent = miNickname + ' conectado a ' + nombre + ' (' + urlServidor + ')';
      } else {
        estado.textContent = 'Desconectado';
        limpiarIndicadores();
      }
      document.getElementById('btnConectar').disabled = conectado;
      document.getElementById('servidor').disabled = conectado;
      document.getElementById('nickname').disabled = conectado;
      document.getElementById('btnDesconectar').disabled = !conectado;
      document.getElementById('message').disabled = !conectado;
      document.getElementById('btnEnviar').disabled = !conectado;
    }

    function conectar() {
      const nickname = document.getElementById('nickname').value.trim();
      if (!nickname) {
        alert('Escribe un nickname antes de conectarte.');
        return;
      }
      const urlServidor = document.getElementById('servidor').value.trim().replace(/\/+$/, '');
      if (!urlServidor) {
        alert('Indica la URL del contenedor, por ejemplo http://localhost:5000');
        return;
      }
      miNickname = nickname;
      document.getElementById('estado').textContent = 'Conectando a ' + urlServidor + '...';
      const socket = new SockJS(urlServidor + '/ws');
      clienteChat = Stomp.over(socket);

      clienteChat.connect({}, (frame) => onConnected(frame, urlServidor), () => {
        // Tambien se llama si la conexion se pierde despues de conectado
        clienteChat = null;
        setConectado(false);
        document.getElementById('estado').textContent = 'Sin conexion con ' + urlServidor;
      });
    }

    function desconectar() {
      if (clienteChat !== null) {
        avisarDejeDeEscribir();
        const cliente = clienteChat;
        clienteChat = null;
        cliente.disconnect(() => {
          console.log("Desconectado");
          setConectado(false);
        });
      }
    }

    function onConnected(frame, urlServidor) {
      console.log("Conectado: " + frame);
      clienteChat.subscribe('/canal1/salaChatPublica', recibirMensaje);
      clienteChat.subscribe('/canal1/escribiendo', (m) => procesarEventoEscribiendo(JSON.parse(m.body)));
      // Respuesta unica del servidor: quien esta escribiendo AHORA (claves vivas en Redis)
      clienteChat.subscribe('/app/escribiendo', (m) => JSON.parse(m.body).forEach(procesarEventoEscribiendo));
      setConectado(true, urlServidor);
    }

    function recibirMensaje(message) {
      const referenciaDivMensajes = document.getElementById('mensajes');
      const nuevoParrafo = document.createElement('p');
      nuevoParrafo.textContent = message.body;
      referenciaDivMensajes.appendChild(nuevoParrafo);
    }

    function enviarMensajeServidor() {
      const input = document.getElementById('message');
      const texto = input.value.trim();
      if (!texto) return;
      if (clienteChat && clienteChat.connected) {
        avisarDejeDeEscribir();
        clienteChat.send("/app/enviarMensaje", {}, miNickname + ': ' + texto);
        input.value = '';
      } else {
        alert("No estás conectado.");
      }
    }

    // ---------- Emisor ----------

    function enviarEventoEscribiendo(escribiendo) {
      if (!clienteChat || !clienteChat.connected) return;
      clienteChat.send('/app/escribiendo', { 'content-type': 'application/json' },
        JSON.stringify({ nickname: miNickname, escribiendo: escribiendo }));
    }

    // Se llama en cada tecla, pero solo envia un aviso cada INTERVALO_AVISO_MS
    function alEscribir() {
      if (document.getElementById('message').value.trim() === '') {
        avisarDejeDeEscribir();   // borro el texto -> parada
        return;
      }
      const ahora = Date.now();
      if (ahora - ultimoAvisoEscribiendo >= INTERVALO_AVISO_MS) {
        ultimoAvisoEscribiendo = ahora;
        enviarEventoEscribiendo(true);
      }
    }

    // Evento de parada: solo se envia si antes se aviso que estaba escribiendo
    function avisarDejeDeEscribir() {
      if (ultimoAvisoEscribiendo === 0) return;
      ultimoAvisoEscribiendo = 0;
      enviarEventoEscribiendo(false);
    }

    // ---------- Receptor ----------

    function procesarEventoEscribiendo(evento) {
      if (!evento || !evento.nickname || evento.nickname === miNickname) return;

      const temporizadorAnterior = quienesEscriben.get(evento.nickname);
      if (temporizadorAnterior) clearTimeout(temporizadorAnterior);

      if (evento.escribiendo) {
        const ttl = evento.ttlMs > 0 ? evento.ttlMs : TTL_INDICADOR_POR_DEFECTO_MS;
        // Si no llega otro aviso antes de que venza el TTL, se oculta solo:
        // asi el indicador nunca se queda pegado aunque se pierda el evento de parada.
        quienesEscriben.set(evento.nickname, setTimeout(() => {
          quienesEscriben.delete(evento.nickname);
          pintarIndicador();
        }, ttl));
      } else {
        quienesEscriben.delete(evento.nickname);
      }
      pintarIndicador();
    }

    function limpiarIndicadores() {
      quienesEscriben.forEach((t) => clearTimeout(t));
      quienesEscriben.clear();
      pintarIndicador();
    }

    function pintarIndicador() {
      const nombres = [...quienesEscriben.keys()];
      let texto = '';
      if (nombres.length === 1) texto = nombres[0] + ' está escribiendo...';
      else if (nombres.length > 1) texto = nombres.join(', ') + ' están escribiendo...';
      document.getElementById('escribiendo').textContent = texto;
    }

    // ---------- Eventos del input ----------
    const inputMensaje = document.getElementById('message');
    inputMensaje.addEventListener('input', alEscribir);
    inputMensaje.addEventListener('blur', avisarDejeDeEscribir);   // salio del input
    inputMensaje.addEventListener('keydown', (e) => { if (e.key === 'Enter') enviarMensajeServidor(); });
    // Mejor esfuerzo al cerrar la pestana; si se pierde, el TTL lo resuelve
    window.addEventListener('beforeunload', avisarDejeDeEscribir);
