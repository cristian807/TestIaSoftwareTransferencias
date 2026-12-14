# El incidente del 30 de noviembre, explicado

## Qué pasó

Durante la nómina de quincena, el servicio se volvió muy lento (40 minutos) y se crearon transferencias duplicadas.

## Causa raíz

**1. Una consulta que lee todo el historial de la cuenta.** Para validar el límite diario, cada solicitud sumaba las transferencias del día con esta consulta:

```sql
... WHERE cuenta_origen=$1 AND estado IN (...) AND fecha_creacion::date = $2
```

Por el `::date`, la base de datos no podía usar un índice por fecha y leía las 1,9 millones de filas de la cuenta de la empresa para quedarse con unas 3.200. Tardaba entre 5 y 7 segundos. Con la nómina enviando muchas a la vez, la CPU de la base llegó al 100 % y las conexiones se agotaron.

No fue un problema de cantidad: 3.200 transferencias en una hora son menos de una por segundo. Fue lo caro que era cada una.

**2. Las claves de idempotencia no eran atómicas.** La app y el portal cortan a los 10 s y reintentan con la misma clave. El sistema viejo "buscaba la clave y, si no estaba, creaba la transferencia", sin una restricción en la base. El reintento llegó mientras la primera solicitud seguía en curso, no la encontró y creó otra. Así nacieron los duplicados (`k-9f31` y `k-a402`).

**3. Un círculo vicioso:** lentitud → timeouts → reintentos → más carga.

## Qué se descartó

| Idea | Por qué no |
|---|---|
| RedPagos estaba lento | Su p95 fue 2,5 s contra 2,4 s de un día normal. Al pausar el lote, el servicio volvió a 420 ms con RedPagos igual. |
| El pool de conexiones era pequeño | Se subió de 20 a 60 y empeoró (p95 de 9,4 s a 11,7 s). Más conexiones = más consultas pesadas a la vez. |
| Memoria o garbage collector | Una sola pausa de 182 ms. |
| La base estaba lenta en general | La misma consulta tardó 11 ms en una cuenta pequeña. Solo la cuenta con mucho historial sufría. |

## Cómo lo evita esta solución

| Problema | Solución | Dónde |
|---|---|---|
| Consulta que recorre el historial | El acumulado del día y del mes se guarda en la propia cuenta: se lee por clave primaria, cuesta lo mismo con 1 o con 2 millones de transferencias. | `Account.java`, `schema.sql` |
| Dos solicitudes pisando el mismo saldo | La cuenta se bloquea mientras se reserva el dinero. | `CreateTransferUseCase.java` |
| Duplicados | La base de datos rechaza una clave repetida (`UNIQUE`). Si llega un reintento, se devuelve la transferencia original. | `schema.sql`, `CreateTransferUseCase.java` |
| Pagos dobles en RedPagos | Cada transferencia tiene una referencia fija, reutilizada en cada reintento. | `Transfer.java` |
| Conexiones ocupadas esperando a RedPagos | RedPagos se llama fuera de la transacción, con un límite de 2,5 s. Si no responde, queda `EN_PROCESO` y se resuelve después. | `SettleTransferUseCase.java` |

