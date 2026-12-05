# Pruebas de la integración COP ↔ BTP (entrevistas de trabajo)

## Automáticas

`.\gradlew.bat test` en `COP-Backend` (Windows) o `./gradlew test`. BTP se simula con `MockEngine`,
así que no hace falta red ni las claves reales.

| Prueba (`ApplicationTest.kt`) | Qué comprueba |
|---|---|
| `recepcionSinClaveOConClaveIncorrectaResponde401` | Sin clave, clave incorrecta o la clave de retorno → 401 |
| `recepcionSinClaveConfiguradaResponde503` | Sin `BTP_CLAVE_INTEGRACION` → 503 |
| `putCreaYUnSegundoPutActualizaSinDuplicar` | PUT 204; el segundo actualiza; correo sin distinguir mayúsculas |
| `seGuardaAunqueTodaviaNoExistaLaCuentaYSeSeparanProximasYAnteriores` | Se guarda sin cuenta; próximas / anteriores |
| `deleteBorraYRepetidoSigueRespondiendo204` | DELETE 204, también repetido |
| `jsonIncompletoOFechaMalFormadaResponde400` | JSON incompleto, fecha, hora o estado inválidos → 400 |
| `enlaceQueNoEsWebSeGuardaVacio` | Un enlace `javascript:` no se guarda |
| `cadaUsuarioSoloVeLasDeSuCorreoYElCentroRecibe403` | Cada quien ve lo suyo; admin, personal y especialista → 403 |
| `confirmarMandaABtpLaClaveDeRetornoYElCorreoYGuardaConfirmada` | COP manda `X-Clave-Retorno` y el correo de la sesión; 200 → Confirmada |
| `siBtpRespondeQueNoExisteSeBorraLaCopia` | 404 de BTP → se borra en COP |
| `siBtpRespondeConflictoSeGuardaElEstadoQueManda` | 409 de BTP → se guarda su estado |
| `siBtpNoRespondeNoSeCambiaNada` | Sin respuesta → 502 y el estado no cambia |
| `confirmarUnaEntrevistaDeOtroCorreoDa404SinLlamarABtp` | Otro correo → 404 sin llamar a BTP |

## Manuales (con BTP y COP desplegados)

Antes: las claves iguales en las dos plataformas y abrir las dos URLs en el navegador para despertarlas.

| # | Pasos | Resultado esperado |
|---|---|---|
| 1 | En BTP, el candidato activa "Mostrar mis entrevistas en la app COP del Centro". La empresa le agenda una entrevista presencial | En COP (paciente con el mismo correo) → *Entrevistas de trabajo* aparece en Próximas, estado *Programada* |
| 2 | En la tarjeta, tocar *Cómo llegar* | Abre Google Maps con el lugar |
| 3 | Tocar *Confirmar asistencia* | Aparece "Puede tardar hasta un minuto…"; después la etiqueta dice *Confirmada*, igual que en BTP |
| 4 | En BTP la empresa cambia la hora | Al tocar *Actualizar* en COP se ve la nueva hora |
| 5 | En BTP el candidato pide otro horario (*Ir a BTP*) | En COP: *Cambio solicitado* y vuelve a aparecer *Confirmar asistencia* |
| 6 | Entrevista *En línea* con enlace | Botón *Unirse a la reunión* abre el enlace |
| 7 | Entrevista *Telefónica* | Texto "La empresa te llamará", sin botones de mapa ni enlace |
| 8 | La empresa cancela en BTP | En COP: *Cancelada*, sin botón de confirmar |
| 9 | El candidato desactiva el permiso en BTP | La entrevista desaparece de COP |
| 10 | Entrar como administrador, personal o especialista | No hay entrevistas en agendas, reportes, exportaciones ni bitácora |
| 11 | Quitar `BTP_CLAVE_RETORNO` en Render y confirmar | Aviso de error; el resto de la app sigue funcionando |
| 12 | Inicio de sesión → tarjeta *Bolsa de Trabajo (BTP)* | Abre la web de BTP |
