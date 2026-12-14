# Registro de decisiones — DS-BE-20261214-vwqx
Inicio: <completar> · Fin de la Parte 1: <completar> · Fin: <completar>

## Supuestos
| # | Supuesto | Por qué lo asumí | Qué cambiaría si es falso |
|---|---|---|---|
| 1 | El GMF de una cuenta exenta se cobra solo sobre lo que supera el tope mensual, y el monto transferido cuenta para ese tope. | El glosario dice "sobre lo que lo supere, sí paga". | Cambia `GmfCalculator`. |
| 2 | Misma `Idempotency-Key` con otro cuerpo responde 409 (caso S12). | El contrato solo define 400 y 422; 409 distingue un reintento válido de un mal uso. | Devolver la transferencia original. |
| 3 | Cuenta origen inexistente o banco destino 0011: 400. | El POST no tiene 404. | Usar 404. |
| 4 | Timeout, corte, 4xx o 5xx distinto de 503 desde RedPagos = resultado desconocido (queda `EN_PROCESO`). | Solo el 503 garantiza que no se aplicó. | Si un 4xx es definitivo, pasaría a `RECHAZADA`. |
| 5 | El "día" y el "mes" se cuentan en hora Colombia. | El banco opera en Colombia, los servidores en UTC. | Cambiar `bank.timezone`. |

## Decisiones

### D-01 WebFlux + R2DBC + PostgreSQL
- **Tema:** stack
- **Contexto:** el banco exige WebFlux y reactivo de extremo a extremo.
- **Alternativas consideradas:** JPA con MVC (prohibido, bloquea hilos); WebFlux con JPA (mezcla modelos).
- **Decisión:** WebFlux con R2DBC.
- **Por qué:** no retiene hilos esperando a la base de datos ni a RedPagos.
- **Consecuencias y trade-offs:** más SQL a mano, sin migraciones automáticas.
- **Dónde se ve:** `build.gradle`, `infrastructure/persistence`.

### D-02 Arquitectura hexagonal de cuatro capas
- **Tema:** arquitectura
- **Contexto:** el equipo debe poder extender y probar el servicio sin infraestructura.
- **Alternativas consideradas:** capas clásicas controller-service-repository (la lógica queda atada a Spring y a la BD).
- **Decisión:** `domain`, `application`, `infrastructure`, `presentation`; los casos de uso se ensamblan en `ApplicationConfig`.
- **Por qué:** los casos de uso se prueban con fakes en memoria y se puede cambiar la BD o RedPagos sin tocar reglas.
- **Consecuencias y trade-offs:** más archivos y mapeos entre capas.
- **Dónde se ve:** todo `src/main/java`.

### D-03 El acumulado vive en la cuenta, con bloqueo de fila
- **Tema:** rendimiento / datos
- **Contexto:** el incidente se debió a un `SUM` sobre 1,9 millones de filas en cada solicitud; además varias solicitudes de una cuenta llegan a la vez.
- **Alternativas consideradas:** mantener el `SUM` con un índice nuevo (sigue creciendo y no evita pisar el saldo); bloqueo optimista (reintentos bajo contención); acumulado en la cuenta con `SELECT ... FOR UPDATE`.
- **Decisión:** la última.
- **Por qué:** leer el acumulado cuesta lo mismo siempre y el bloqueo evita que dos solicitudes usen el mismo saldo.
- **Consecuencias y trade-offs:** las solicitudes de una misma cuenta se hacen una tras otra (riesgo 1, aún sin medir).
- **Dónde se ve:** `Account.reserve`, `CreateTransferUseCase`.

### D-04 Idempotencia con `UNIQUE` y huella del cuerpo
- **Tema:** patrón
- **Contexto:** los clientes reintentan a los 10 s; el "buscar y luego crear" causó duplicados.
- **Alternativas consideradas:** solo buscar antes de crear (condición de carrera); caché en memoria (se pierde al reiniciar).
- **Decisión:** restricción `UNIQUE` en la base, más una huella del cuerpo para detectar la misma clave con datos distintos.
- **Por qué:** la base de datos es la única garantía válida con varias instancias.
- **Consecuencias y trade-offs:** las claves no caducan.
- **Dónde se ve:** `schema.sql`, `CreateTransferUseCase`.
