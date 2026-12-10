# operacionesrest-cabecera-detalle

Backend Spring Boot de **TechNova Store** (tienda de tecnología).

> **¿Vienes de la versión anterior?** Lee primero [CAMBIOS.md](CAMBIOS.md): explica todos los
> cambios y los pasos para ponerlo en marcha (incluida la migración en Neon).

## Modelo Lógico
![Modelo Lógico](modelo_logico/ucos-modelo_logico.svg)

## Diagrama de Flujo
![Diagrama de Flujo](modelo_logico/ucos-diagrama_de_flujo.svg)

## Configuración

Las credenciales ya no están en `application.properties`.

1. Copia `.env.example` como `.env` en la raíz del proyecto.
2. Completa `DB_URL`, `DB_USERNAME` y `DB_PASSWORD`.
3. Ejecuta `./gradlew bootRun` (o `gradlew.bat bootRun` en Windows).

`.env` está en `.gitignore`: nunca se sube a GitHub.

Los tests usan el perfil `test` (`src/test/resources/application-test.properties`), con una
base H2 en memoria. Así nunca escriben en la base de datos real.

## Base de datos

Para empezar de cero, ejecuta `database/reset/borrar-toda-la-base.sql` en Neon y arranca con
`DATOS_PRUEBA=true`: Hibernate crea las tablas y se cargan datos de prueba. Detalles en [CAMBIOS.md](CAMBIOS.md).

## Estados estándar

| Entidad | Estados | Transiciones |
|---|---|---|
| Carrito | `ACTIVO`, `PROCESADO` | ACTIVO → PROCESADO al generar el pedido |
| Pedido | `PENDIENTE`, `COMPLETADO`, `CANCELADO` | PENDIENTE → COMPLETADO al finalizar la compra, o CANCELADO (cliente/empleado) |
| Venta | `EN_PAGO`, `PAGADA` | Nace al finalizar la compra (con la 1.ª cuota pagada) → PAGADA al pagar la última cuota (al contado nace PAGADA) |
| Cuota | `PENDIENTE`, `PAGADA` | PENDIENTE → PAGADA al registrar su pago |

## Roles

- **CLIENTE**: arma su carrito, genera y cancela sus pedidos, finaliza la compra y paga sus cuotas, sin esperar a nadie.
- **EMPLEADO**: además, mantiene los catálogos (productos y categorías), registra compras a proveedores y ve todos los pedidos y ventas.

## Procesos de negocio

1. **Generar pedido** (`POST /api/pedidos/mi-carrito`): convierte el carrito en un pedido y **reserva el stock**
   con bloqueo de fila. Si dos clientes piden la última unidad al mismo tiempo, solo uno lo consigue.
2. **Finalizar compra** (`POST /api/ventas/finalizar-compra`, cliente): con `{pedidoId, cantCuotas, metodo}`
   crea la venta, el plan de pago y paga la 1.ª cuota en una sola transacción. Cancelar (`PUT /api/pedidos/{id}/cancelar`) devuelve el stock reservado.
3. **Pagar cuotas restantes** (`POST /api/pagos`): 1 cuota = contado, 2 a 12 = cuotas mensuales.
   Las cuotas se pagan en orden y por el monto exacto.

## Catálogos (CRUD)

- Productos: `/api/productos`
- Categorías: `/api/categorias`

Todos los errores se devuelven como JSON: `{"error": "mensaje"}`.
