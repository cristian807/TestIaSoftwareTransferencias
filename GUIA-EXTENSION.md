# Guía: cómo agregar `POST /transferencias/{id}/anulacion`

El endpoint **no está implementado**. Esta guía dice cómo hacerlo sin romper saldo, límite diario ni idempotencia.

## Antes de escribir código: qué significa anular

RedPagos no tiene operación de reverso. Entonces:

- `EN_PROCESO`: se puede anular solo si RedPagos responde `NO_EXISTE` o `RECHAZADO` al consultar la referencia.
- `APROBADA` o `RECHAZADA`: no se puede anular (responder 422).

## Reglas que no se pueden romper

1. **Devolver el dinero con `Account.release(...)`**, nunca con sumas propias. Ya sabe descontar el límite diario y el tope exento.
2. **Nunca calcular el acumulado con `SUM` sobre transferencias.** Eso causó el incidente.
3. **Modificar la cuenta solo después de bloquearla** (`findByNumberForUpdate`) y dentro de `transactions.inTransaction(...)`.
4. **Bloquear primero la transferencia y después la cuenta.** Si se hace al revés puede haber bloqueos cruzados.
5. **Dentro de la transacción, volver a revisar que siga `EN_PROCESO`.** Otro proceso pudo resolverla en ese momento.
6. **No llamar a RedPagos dentro de una transacción.** Consultar antes, aplicar después.
7. **Exigir `Idempotency-Key`.** Repetir la anulación no debe devolver el dinero dos veces; la misma clave con otro cuerpo responde 409.
8. **No mostrar datos completos.** Usar `TransferResponse.from(...)`.


