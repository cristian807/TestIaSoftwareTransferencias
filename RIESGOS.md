# Riesgos técnicos

| # | Riesgo | Prob. | Impacto | Qué hacer |
|---|---|---|---|---|
| 1 | **Las solicitudes de una misma cuenta se hacen en fila.** La nómina de 3.200 desde una cuenta compite por el mismo bloqueo. Aún no está medido. | Media | Alta | Medir con k6. Si no alcanza, repartir el acumulado en varias filas. |
| 2 | **Transferencias que se quedan `EN_PROCESO`.** Si RedPagos tarda más de 24 h, ya no recuerda la referencia y reenviar podría duplicar el pago. | Media | Alta | Alertar por antigüedad y no reenviar solas pasadas 24 h; revisar con el extracto. |
| 3 | **Sin protección ante una caída de RedPagos.** A 150 req/s y 2,5 s de espera hay unas 375 solicitudes esperando. | Media | Alta | Agregar un circuit breaker (hoy solo hay timeout). |
| 4 | **Una llave de RedPagos mal puesta no se nota.** El error se ve como "en proceso", no como falla. | Baja | Alta | Alertar si sube la cantidad de `EN_PROCESO` o aparecen errores 401/403. |

