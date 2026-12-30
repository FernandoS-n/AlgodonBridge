# Algodón Bridge 0.4 – prueba Android

Acceso experimental a la aplicación oficial de ChatGPT desde una acción del usuario. La versión 0.2 elimina el servicio y permiso de accesibilidad de 0.1. No solicita micrófono, acceso a notificaciones, Bluetooth, contactos, SMS ni Internet; no aloja una conexión con Dots ni captura audio o contenido de pantalla. El único dato persistente es un enlace opcional a chatgpt.com que el usuario introduce; permanece local.

## Pruebas en Android
1. Instala ChatGPT oficial e inicia sesión. Instala el APK de Bridge generado por Actions.
2. Abre Bridge y toca Abrir Algodón / ChatGPT.
3. Opcional: pega el enlace HTTPS de tu Dot o chat y guárdalo. Si ChatGPT no admite esa ruta, se abre el enlace oficial en el navegador. No hay integración garantizada con Dots.
4. Empareja tus lentes. Si pueden invocar el asistente digital del teléfono, selecciona Bridge en Abrir ajustes de apps predeterminadas o Solicitar selector de asistente Android y solicita el asistente desde los lentes. Esto intenta abrir ChatGPT; no inicia la llamada por sí solo y no intercepta reproducción/pausa.
5. Como alternativa, añade el mosaico Abrir Algodón en ajustes rápidos.
6. Con el teléfono bloqueado, Android conserva su bloqueo. El mosaico solicita desbloqueo cuando procede; el asistente no intenta evitarlo. Para probar continuidad del audio, inicia manualmente una conversación de voz en ChatGPT, conecta los lentes y bloquea el teléfono.

Sin API pública de Dots ni garantía de que el enlace abra la llamada. ChatGPT controla el audio. No desactives Play Protect ni la protección del dispositivo; si Android rechaza la instalación, no fuerces la instalación y reporta el mensaje exacto. Si el APK está firmado con una clave de depuración distinta de una versión previa, Android puede rechazar la actualización; no es una firma de distribución. Pruebas reales en lentes / teléfono y revisión de Play Protect pendientes.

### Corrección 0.3
Dos rutas separadas: ajustes públicos de Android y selector de rol. Muestra si Bridge está elegido, y si Android cerró el selector sin conceder acceso. HyperOS puede no listar asistentes de terceros. No se modifica el bloqueo ni los permisos.

### Prueba 0.4 con lentes Bluetooth
Además del gesto del asistente (ACTION_ASSIST), Android HFP puede enviar ACTION_VOICE_COMMAND. Bridge declara ambas entradas públicas; no toma control de la conexión Bluetooth ni captura audio. Tras instalar, selecciona Bridge de nuevo como asistente si el sistema lo solicita. Prueba las tres pulsaciones con el teléfono desbloqueado; si hay elección de aplicación selecciona Bridge. Consulta Última activación en la app: refleja solamente el tipo de evento y hora local. Si sigue apareciendo Ajustes y no hay un evento nuevo, el sistema o los lentes no entregaron la orden a Bridge. No se garantiza que HyperOS dirija ambas entradas a una misma app.
