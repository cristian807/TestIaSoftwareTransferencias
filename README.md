# Servicio de transferencias interbancarias — Banco Cordillera

Recibe una transferencia, la valida, retiene el dinero, la envía a RedPagos y deja el resultado registrado, sin perder ni duplicar dinero.


## Ejecutar

1. Tener PostgreSQL corriendo con una DB llamada `transferencias`. .
2. Definir la llave de RedPagos REDPAGOS_API_KEY


Al arrancar se crean las tablas y las cuentas. Si RedPagos no responde, la transferencia queda `EN_PROCESO` (202) y un proceso automático la resuelve después.

## Probar

```powershell
.\gradlew.bat test
```


## Endpoints

| Ruta | Para qué | Respuestas |
|---|---|---|
| `POST /transferencias` (con `Idempotency-Key`) | Crear una transferencia | 201 final · 202 en proceso · 400 · 409 · 422 |
| `GET /transferencias/{id}` | Ver su estado | 200 · 404 |
| `GET /cuentas/{numero}/movimientos?desde=&hasta=` | Movimientos, el más reciente primero | 200 · 400 · 404 |

```powershell
curl.exe -i -X POST http://localhost:8080/transferencias -H "Content-Type: application/json" -H "Idempotency-Key: k-001" `
  -d '{\"cuentaOrigen\":\"0011-2203-4471\",\"bancoDestino\":\"0051\",\"cuentaDestino\":\"4455-1290-7781\",\"documentoBeneficiario\":\"CC 1098776120\",\"monto\":2000000}'
```

La respuesta solo muestra los últimos 4 caracteres de la cuenta destino y del documento.

