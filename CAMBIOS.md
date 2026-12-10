# Cambios del backend y cómo ponerlo en marcha

Este documento explica **qué se cambió, por qué y qué tienes que hacer** para que la nueva versión
funcione. Léelo en orden: primero la puesta en marcha (sección 1) y luego, con calma,
la explicación de cada cambio (sección 2).

---

## Resumen en 1 minuto

Antes, el backend tenía estos problemas:

| Problema | Ejemplo | Ahora |
|---|---|---|
| **Sobreventa** con usuarios simultáneos | Dos clientes compraban la última unidad y el stock quedaba en -1 | Solo uno la consigue; el otro recibe "Stock insuficiente" |
| **El cliente dependía de un empleado** | Tenía que esperar que alguien "confirmara" su pedido para poder pagar | Flujo **lineal**: el cliente compra y paga solo, sin esperar a nadie |
| **El precio lo mandaba el frontend** | Alguien podía poner `precioUnitario: 1` y comprar barato | El precio siempre sale del catálogo |
| **Cualquiera veía datos de otros** | Un cliente veía el pedido de otro cambiando el ID en la URL | Cada cliente solo ve lo suyo; el EMPLEADO ve todo |
| **Estados desordenados** | `PGOCNTDO`, `PAGANDO`, `CONFIRMADA`, `"ACTIVO"` como texto suelto | Estados claros por entidad (ver sección 2.2) |
| **Plan de pago y pagos incompletos** | Se podía pagar una cuota dos veces o con cualquier monto | Cuotas en orden, monto exacto, una sola vez |
| **Categoría sin CRUD completo** | Faltaba editar y eliminar | CRUD completo con validaciones |
| **Contraseña de Neon en GitHub** | Estaba en `application.properties` | Ahora está en un archivo `.env` que no se sube |
| **Los tests escribían en Neon** | Cada test ensuciaba la base real | Los tests usan una base en memoria (H2) |

Resultado: **69 tests pasan**, incluidos 3 de concurrencia (usuarios al mismo tiempo).

---

## 1. Qué tienes que hacer para que funcione

Como cambiaron los estados y la forma en que nace una venta, la base se **reinicia desde cero** y se
cargan datos de prueba nuevos y coherentes. Son 5 pasos.

### Paso 1 — Haz una copia de seguridad en Neon (2 minutos)

1. Entra a <https://console.neon.tech> y abre tu proyecto.
2. En el menú de la izquierda entra a **Branches**.
3. Pulsa **Create branch** (o "New branch"), ponle de nombre `respaldo-antes-de-reiniciar` y créala
   a partir de la rama principal (`main` / `production`).

Una *branch* de Neon es una copia completa de la base en ese momento. La puedes borrar cuando todo
funcione.

> Los nombres de los botones de Neon pueden variar un poco según la versión de su web.

### Paso 2 — Cambia la contraseña de la base de datos (importante)

La contraseña anterior estuvo publicada en GitHub (en `application.properties`), así que
cualquiera que haya visto el repositorio puede entrar a tu base. Hay que cambiarla.

1. En Neon, dentro de tu proyecto, busca **Roles** (en la pestaña "Roles & Databases" de la rama
   principal, o en **Settings → Roles**).
2. En el rol `neondb_owner` elige **Reset password**.
3. Copia la contraseña nueva (Neon solo la muestra una vez).
4. Abre el archivo **`.env`** en la raíz del proyecto y reemplaza el valor de `DB_PASSWORD`.

> El historial de Git todavía tiene la contraseña antigua. Por eso no basta con borrarla del
> archivo: **hay que cambiarla en Neon**. Una vez cambiada, la antigua ya no sirve.

### Paso 3 — Borra la base en Neon

1. En Neon, abre el **SQL Editor** y verifica arriba que estás en la rama principal (no en la de
   respaldo) y en la base `neondb`.
2. Copia todo el contenido de
   [`database/reset/borrar-toda-la-base.sql`](database/reset/borrar-toda-la-base.sql), pégalo y pulsa **Run**.

Esto elimina **todas** las tablas y datos. Solo se puede recuperar desde la branch de respaldo.

### Paso 4 — Revisa el archivo `.env`

En la raíz del proyecto ya existe un `.env` con tus datos de conexión. Debe verse así
(con tus valores reales):

```properties
DB_URL=jdbc:postgresql://TU_HOST.neon.tech/neondb?sslmode=require
DB_USERNAME=neondb_owner
DB_PASSWORD=la_contraseña_nueva
SHOW_SQL=true
FRONTEND_ORIGIN=http://localhost:4200
# true = carga datos de prueba si la base está vacía
DATOS_PRUEBA=true
```

- **No subas este archivo a GitHub.** Ya está en `.gitignore`, así que `git add .` lo ignora.
- Si un compañero clona el repo, debe copiar `.env.example` como `.env` y llenar sus datos.
- Si usas Codespaces para el frontend, agrega su URL en `FRONTEND_ORIGIN` separada por coma.

> **¿De dónde saco el host si lo pierdo?** En Neon, pulsa **Connect** en el panel del proyecto.
> Te muestra algo como `postgresql://usuario:clave@HOST/neondb?sslmode=require`. Para `DB_URL`
> usa `jdbc:postgresql://HOST/neondb?sslmode=require` (sin usuario ni clave; esos van aparte).

### Paso 5 — Ejecuta los tests y el backend

Desde la terminal de VS Code, en la carpeta del proyecto:

```powershell
.\gradlew.bat test
```

Debe terminar con `BUILD SUCCESSFUL`. Los tests **no tocan Neon**: usan una base en memoria.

```powershell
.\gradlew.bat bootRun
```

Al arrancar pasan dos cosas, sin que hagas nada más:
1. Hibernate crea todas las tablas otra vez, ya con los estados nuevos.
2. `config/DatosDePrueba.java` carga los datos de prueba. En la consola verás
   `Datos de prueba cargados: ...`.

Los datos **solo se cargan si la base está vacía**. Si reinicias el backend, no se duplican.
Para volver a empezar, repite el paso 3.

El backend queda en `http://localhost:8080`. Para probarlo a mano, instala la extensión
**REST Client** de VS Code y abre [`http.http`](http.http): tiene todas las peticiones en orden
(CSRF → login → carrito → pedido → finalizar compra → pagar cuotas).

### Qué datos se cargan

**Usuarios** (la contraseña de todos es `Clave123!`):

| Correo | Rol | Situación |
|---|---|---|
| `admin@gmail.com` | EMPLEADO | Administra catálogos y compras; ve todos los pedidos y ventas |
| `davis@gmail.com` | CLIENTE | Tiene un pedido **PENDIENTE** (monitor + teclado): en la demo puede finalizar la compra o cancelarlo |
| `iben@gmail.com` | CLIENTE | Compró la laptop en **3 cuotas** y pagó la primera al finalizar (venta `EN_PAGO`, quedan 2 cuotas) |

**Catálogo:**
- 5 categorías: Laptops, Monitores, Periféricos, Almacenamiento y Audio.
- 10 productos con precios reales, con dos casos especiales para la demo:
  - **Webcam C920 HD Pro** está **agotada** (stock 0).
  - **Laptop TUF Gaming F15** tenía **1 sola unidad** y la compró Iben, así que también queda en 0.
    Para la demo de concurrencia, el empleado puede ponerle stock 1 (editar producto) y dos
    clientes intentan comprarla a la vez: solo uno lo consigue.

**Abastecimiento:** 2 proveedores y 1 compra registrada (teclados y mouse).

> Cuando termines la presentación puedes poner `DATOS_PRUEBA=false` en el `.env`. Igual no haría
> nada mientras la base tenga datos.

### Si algo falla

| Error | Causa probable | Solución |
|---|---|---|
| `Could not resolve placeholder 'DB_URL'` | No existe `.env` o lo ejecutas desde otra carpeta | El `.env` debe estar en la raíz del proyecto y debes ejecutar `gradlew` desde ahí |
| `password authentication failed` | Contraseña incorrecta en `.env` | Revisa el paso 2 |
| `violates check constraint "..._estado_check"` | La base tiene las tablas viejas | Haz el paso 3 (borrar la base) y vuelve a arrancar |
| No aparece `Datos de prueba cargados` | La base no estaba vacía o `DATOS_PRUEBA=false` | Revisa los pasos 3 y 4 |
| El frontend recibe error de CORS | Falta su URL en `FRONTEND_ORIGIN` | Agrégala en `.env` y reinicia el backend |
| `403` en una petición | El usuario no tiene el rol o no es dueño del dato | Es el comportamiento esperado (ver sección 2.7) |

---

## 2. Explicación de los cambios

El proyecto mantiene la misma estructura: **cada entidad tiene su carpeta** con su Entity,
Controller, Service, Repository, Mapper y sus Request/Response. Solo se agregaron archivos
dentro de esas carpetas, más una carpeta `auth/` con una clase de apoyo.

### 2.1 Concurrencia: el cambio más importante

**El problema.** Tu profesor va a probar que dos usuarios hagan lo mismo al mismo tiempo. Antes, el
código usaba un `ReentrantLock` de Java. Ese candado se soltaba **antes** de que la base guardara los
cambios. Además, solo funciona dentro de un servidor. Resultado: dos clientes podían comprar la
última unidad, o un pedido se podía pagar dos veces.

**La solución.** Ahora el candado lo pone **la base de datos** con `SELECT ... FOR UPDATE`
(bloqueo de fila). Funciona así:

1. El cliente A pide la última unidad. La base bloquea la fila de ese producto.
2. El cliente B pide la misma unidad al mismo tiempo. La base lo hace **esperar**.
3. A termina: el stock queda en 0 y se libera el bloqueo.
4. B continúa, lee stock = 0 y recibe **"Stock insuficiente"** (error 422).

Este bloqueo se usa en:

| Operación | Qué se bloquea | Qué evita |
|---|---|---|
| Generar pedido | El carrito y cada producto | Sobreventa y pedidos duplicados por doble clic |
| Finalizar compra | El pedido | Doble clic en "Pagar": dos ventas o dos cobros por el mismo pedido |
| Cancelar pedido | El pedido | Cancelar y pagar a la vez |
| Pagar cuota | La cuota | Pagar la misma cuota dos veces |

Detalle técnico: los productos se bloquean siempre en orden de ID, para que dos pedidos con los
mismos productos no se queden esperando el uno al otro para siempre (*deadlock*).

**Un error que encontraron los tests.** Hibernate guarda en memoria las entidades que ya leyó. Si el
producto ya estaba en memoria (por haber leído el carrito), el bloqueo devolvía esa copia vieja con
el stock anterior. Por eso el stock ahora se lee **directamente de la base**
(`ProductoRepository.leerStockConBloqueo`) y el carrito se busca primero solo por su ID
(`CarritoRepository.buscarIdsPorClienteYEstado`).

**Cuándo se descuenta el stock.** Se **reserva al generar el pedido**, que es el momento en que los
clientes compiten. Al finalizar la compra ya no se descuenta otra vez, y al cancelar se **devuelve**.

### 2.2 Estados estándar

Antes había estados escritos como texto suelto (`"ACTIVO"`) y nombres raros (`PGOCNTDO`). Ahora cada
entidad tiene su `enum` en su propia carpeta, guardado en la base como texto:

| Entidad | Archivo | Estados | Cuándo cambia |
|---|---|---|---|
| Carrito | `carrito/EstadoCarrito.java` | `ACTIVO` → `PROCESADO` | Pasa a PROCESADO al generar el pedido, y se crea un carrito ACTIVO nuevo y vacío |
| Pedido | `pedido/EstadoPedido.java` | `PENDIENTE` → `COMPLETADO` o `CANCELADO` | COMPLETADO cuando el cliente finaliza la compra; CANCELADO si se anula antes |
| Venta | `venta/EstadoVenta.java` | `EN_PAGO` → `PAGADA` | Nace al finalizar la compra. Al contado nace directamente PAGADA; en cuotas pasa a PAGADA con la última cuota |
| Cuota | `cuota/EstadoCuota.java` | `PENDIENTE` → `PAGADA` | Al registrar su pago |
| Pago (método) | `pago/MetodoPago.java` | `EFECTIVO`, `TARJETA`, `TRANSFERENCIA`, `YAPE`, `PLIN` | — |

Estados que **desaparecieron**: `ENVIADO` y `CONFIRMADO` (pedido); `PGOCNTDO`, `PAGADO_AL_CONTADO`,
`PAGANDO`, `CONFIRMADA`, `COMPLETADA`, `CANCELADA` y `PENDIENTE_PAGO` (venta).

### 2.3 Los 3 procesos de negocio (los que pide el profesor)

El cliente sigue un **flujo lineal**: nunca espera a que un empleado haga algo.

```
 [1] Carrito y pedido        [2] Finalizar compra                  [3] Pagar cuotas restantes
 ────────────────────        ────────────────────                  ──────────────────────────
 Arma su carrito             Elige contado o cuotas (1 a 12)       Paga la cuota 2, 3, ... en orden
      │                      y el método de pago                         │
      ▼                           │                                      ▼
 Genera pedido ─────────────►  Se crea la VENTA + plan + cuotas    Al pagar la última:
 (reserva stock)               y se paga la 1.ª cuota              venta PAGADA
 pedido PENDIENTE              pedido COMPLETADO, venta EN_PAGO
      │                        (al contado: venta PAGADA)
      └─► puede cancelar (devuelve stock)
```

**Proceso 1 — Carrito y pedido** (`carrito/`, `detallecarrito/`, `pedido/`)
- El cliente usa "**mi carrito**": ya no manda su `clienteId` (el backend sabe quién es por la sesión).
- Al agregar un producto se manda solo `productoId` y `cantidad`. **El precio lo pone el backend**
  desde el catálogo.
- Si agrega un producto que ya estaba, se suma a la misma línea en lugar de duplicarla.
- Validaciones: cantidad > 0, que haya stock y que el carrito esté ACTIVO.
- Generar pedido: rechaza un carrito vacío (400), reserva el stock, deja el carrito como PROCESADO
  y crea uno nuevo vacío.
- Cancelar solo se permite si el pedido está `PENDIENTE`, y devuelve el stock.

**Proceso 2 — Finalizar compra** (`venta/VentaService.finalizarCompra`)
- El cliente manda `{pedidoId, cantCuotas, metodo}` a `POST /api/ventas/finalizar-compra`.
- En **una sola transacción** (si algo falla no se guarda nada):
  1. Se crea la venta copiando los productos y precios del pedido.
  2. Se crea el plan de pago: `cantCuotas = 1` es **contado**, de 2 a 12 es **en cuotas** mensuales.
  3. Se paga la **primera cuota** con el método elegido.
  4. El pedido pasa a `COMPLETADO`.
- Solo el dueño del pedido (o un empleado) puede pagarlo, y solo si está `PENDIENTE`.
- Antes de pagar, el frontend puede mostrar cuánto sería cada cuota con
  `GET /api/planes-pago/simulacion?pedidoId=1&cantCuotas=3` (no guarda nada).
- El total se divide en céntimos para no perder dinero por redondeo
  (por ejemplo, S/ 100 en 3 cuotas = 33.34 + 33.33 + 33.33).

**Proceso 3 — Pagar las cuotas restantes** (`pago/`, `cuota/`)
- `POST /api/pagos` con `{cuotaId, monto, metodo}`.
- Reglas:
  - La venta debe estar `EN_PAGO`.
  - Las cuotas se pagan **en orden** ("Primero debes pagar la cuota 2").
  - El monto debe ser **exacto**.
  - Una cuota pagada no se paga otra vez.
  - Al pagar la última cuota, la venta pasa a `PAGADA` automáticamente.

**¿Y el empleado?** Ya no interviene en la compra. Administra catálogos (productos, categorías,
proveedores, compras de abastecimiento), ve todos los pedidos y ventas, y puede cancelar un pedido
pendiente (por ejemplo, uno que el cliente abandonó y tiene stock reservado).

### 2.4 CRUD de catálogos

**Categoría** (`categoria/`) ahora tiene CRUD completo: crear, listar, buscar, consultar, **editar**
y **eliminar**.
- El nombre es obligatorio, de 3 a 60 caracteres, y no puede repetirse (sin importar mayúsculas).
- La descripción tiene un máximo de 255 caracteres.
- No se puede eliminar una categoría que tiene productos (409). Antes se borraban **todos sus
  productos** en cascada.

**Producto** (`producto/`): ahora valida nombre obligatorio, precio > 0 y stock ≥ 0, y el mensaje de
"no se puede eliminar" es más claro.

### 2.5 Borrados en cascada peligrosos (eliminados)

Antes, borrar un cliente borraba sus pedidos y ventas, y borrar un proveedor borraba sus compras.
Eso destruye el historial del negocio. Ahora:
- Un cliente con pedidos o ventas **no se puede eliminar** (409).
- Un proveedor ya no borra sus compras.
- Una categoría con productos no se puede eliminar (409).

### 2.6 Errores con formato uniforme

Todos los errores llegan como JSON con el campo `error`, para que el frontend los muestre igual:

```json
{ "error": "Stock insuficiente para Teclado. Disponible: 0, solicitado: 1." }
```

| Código | Significa | Ejemplo |
|---|---|---|
| 400 | Datos inválidos | Cantidad 0, 13 cuotas, método de pago inexistente, monto incorrecto, carrito vacío |
| 401 | No ha iniciado sesión | Petición sin login |
| 403 | No tiene permiso | Un cliente intenta pagar o ver el pedido de otro |
| 404 | No existe | Pedido con ID inexistente |
| 409 | Conflicto con el estado actual | Pedido ya pagado o cancelado, cuota ya pagada, cuota fuera de orden, categoría en uso |
| 422 | Stock insuficiente | La última unidad ya la compró otro |

Archivos: `excepciones/GlobalExceptionHandler.java` y tres excepciones nuevas
(`AccesoDenegadoException`, `OperacionNoPermitidaException`, `CategoriaEnUsoException`).

### 2.7 Seguridad: roles y "dueño"

Hay dos niveles de control:

**Por rol** (`config/SecurityConfig.java`). Lo que **solo** puede hacer el EMPLEADO:
- Compras, detalle de compras y proveedores.
- Crear, editar y eliminar productos y categorías.
- Listar todos los clientes, eliminarlos y convertirlos en empleados.
- Ver todos los pedidos y ventas (listas completas, por estado, por documento, por producto).
- Registrar un carrito para otro cliente.

Todo lo demás lo puede hacer cualquier usuario con sesión.

**Por dueño** (`auth/UsuarioActual.java`, nueva). Un CLIENTE solo puede ver o modificar **sus
propios** datos: cliente, direcciones, carritos, pedidos, ventas, planes, cuotas y pagos. Si cambia el
ID en la URL para ver los de otro, recibe 403. El EMPLEADO puede ver todo.

### 2.8 Credenciales y configuración

- `application.properties` se movió a `src/main/resources/` (la ubicación estándar de Spring Boot)
  y ya **no tiene la contraseña**: lee los valores de `.env` con `${DB_URL}`, `${DB_PASSWORD}`, etc.
- `.env` tiene tus datos reales y está en `.gitignore`.
- `.env.example` es la plantilla que sí se sube a GitHub.
- `FRONTEND_ORIGIN` acepta varias URLs separadas por coma (`config/CorsConfig.java`), útil para usar
  localhost y Codespaces a la vez.
- `DATOS_PRUEBA=true` activa la carga de datos de prueba (`config/DatosDePrueba.java`).

### 2.9 Tests

- `src/test/resources/application-test.properties`: los tests usan **H2 en memoria**; nunca tocan Neon.
- `DatosPrueba.java`: ayuda a crear clientes, productos y sesiones de prueba.
- Tests nuevos o reescritos:

| Test | Qué prueba |
|---|---|
| `pedido/ProcesoPedidoTest` | Flujo lineal completo por HTTP: carrito → pedido → simulación → finalizar compra → cuotas; contado; cancelación; validaciones; seguridad |
| `venta/VentaConcurrencyTest` | 2 clientes y la última unidad; doble clic en "generar pedido"; doble clic en "pagar" (finalizar compra) |
| `venta/RegistrarVentaTest` | Finalizar compra de un pedido inexistente (404) y sin sesión (401) |
| `planpago/PlanPagoCuotaPagoIntegrationTest` | Simulación sin perder céntimos, límites 1–12, consultas del plan y cuotas, permisos |
| `categoria/TestCategoria` | CRUD completo, validaciones y permisos |
| `carrito/TestCarrito` | "Mi carrito" y consultas protegidas por dueño |
| `detallecarrito/DetalleCarritoServiceTest` | Precio del catálogo, stock, cantidades, carrito procesado |
| `config/DatosDePruebaTest` | Que los datos de prueba se carguen completos sobre una base vacía |

- Se arreglaron tests que antes dependían de que existiera un registro con ID 1 en Neon.

### 2.10 Archivos nuevos y eliminados

**Nuevos** (cada uno en la carpeta de su entidad):
`venta/FinalizarCompraRequest.java`, `venta/CompraFinalizadaResponse.java`,
`planpago/SimulacionPlanResponse.java`, `auth/UsuarioActual.java`, `config/DatosDePrueba.java`.

**Eliminados** (código muerto o reemplazado):
`cuota/CuotaRequest.java`, `detallepedido/DetallePedidoRequest.java`, `pedido/PedidoRequest.java`,
`venta/VentaRequest.java`, `planpago/PlanPagoRequest.java` (el plan ahora se crea al finalizar la compra).

---

## 3. Cambios en la API (importante para el frontend)

### El flujo del cliente, endpoint por endpoint

| Paso | Método y ruta | Body |
|---|---|---|
| 1. Ver mi carrito | `GET /api/carritos/mio` | — |
| 2. Agregar producto | `POST /api/carritos/mio/items` | `{productoId, cantidad}` |
| 3. Generar pedido | `POST /api/pedidos/mi-carrito` | — |
| 4. Ver cuotas antes de pagar | `GET /api/planes-pago/simulacion?pedidoId=&cantCuotas=` | — |
| 5. Finalizar compra | `POST /api/ventas/finalizar-compra` | `{pedidoId, cantCuotas, metodo}` |
| 6. Pagar siguiente cuota | `POST /api/pagos` | `{cuotaId, monto, metodo}` |
| 7. Ver mis compras | `GET /api/ventas/mias` y `GET /api/planes-pago/venta/{ventaId}` | — |

Respuesta de **finalizar compra** (`201`):

```json
{
  "venta":      { "id": 1, "total": 300.0, "estado": "EN_PAGO", "pedidoId": 1, "...": "..." },
  "planPago":   { "id": 1, "tipoPago": "CUOTAS", "cantCuotas": 3,
                  "cuotas": [ { "id": 1, "numeroCuota": 1, "monto": 100.0, "estado": "PAGADA" },
                              { "id": 2, "numeroCuota": 2, "monto": 100.0, "estado": "PENDIENTE" },
                              { "id": 3, "numeroCuota": 3, "monto": 100.0, "estado": "PENDIENTE" } ] },
  "primerPago": { "id": 1, "metodo": "YAPE", "monto": 100.0, "estadoVenta": "EN_PAGO", "...": "..." }
}
```

### Endpoints nuevos

| Método | Ruta | Quién | Para qué |
|---|---|---|---|
| GET | `/api/carritos/mio` | Cliente | Ver mi carrito (con total) |
| POST | `/api/carritos/mio/items` | Cliente | Agregar producto `{productoId, cantidad}` |
| PUT | `/api/carritos/mio/items/{detalleId}` | Cliente | Cambiar cantidad `{cantidad}` |
| DELETE | `/api/carritos/mio/items/{detalleId}` | Cliente | Quitar producto |
| POST | `/api/pedidos/mi-carrito` | Cliente | Generar pedido desde mi carrito |
| GET | `/api/pedidos/mios` | Cliente | Mis pedidos |
| PUT | `/api/pedidos/{id}/cancelar` | Cliente/Empleado | Cancelar pedido pendiente |
| GET | `/api/planes-pago/simulacion` | Cliente/Empleado | Ver las cuotas antes de pagar |
| POST | `/api/ventas/finalizar-compra` | Cliente | Crear venta + plan + pagar la 1.ª cuota |
| GET | `/api/ventas/mias` | Cliente | Mis ventas |
| GET | `/api/planes-pago/venta/{ventaId}` | Cliente/Empleado | Plan y cuotas de una venta |
| PUT | `/api/categorias/{id}` | Empleado | Editar categoría |
| DELETE | `/api/categorias/{id}` | Empleado | Eliminar categoría |

### Endpoints que cambiaron

| Ruta | Antes | Ahora |
|---|---|---|
| `POST /api/carritos` | Recibía `estado` y `precioUnitario` | Solo `clienteId` y `detalles: [{productoId, cantidad}]`; solo empleado |
| `POST /api/detalle-carrito` | Recibía `precioUnitario` | Solo `{carritoId, productoId, cantidad}` |
| `POST /api/pagos` | Cualquier monto y texto libre en `metodo` | Monto exacto, en orden, y `metodo` de la lista de la sección 2.2 |
| Respuestas de carrito | Sin detalles | Incluyen `detalles` y `total` |
| Respuestas de plan | Básicas | Incluyen `tipoPago`, `totalVenta`, `estadoVenta` y `cuotas` |
| Respuestas de pago | Básicas | Incluyen `estadoCuota` y `estadoVenta` |

### Endpoints eliminados

| Ruta | Motivo |
|---|---|
| `POST /api/ventas/confirmar-pedido/{id}` | El empleado ya no confirma: el cliente finaliza la compra él mismo |
| `POST /api/planes-pago` | El plan se crea al finalizar la compra |
| `POST /api/cuotas` | Las cuotas las genera el plan de pago |
| `POST /api/detalles/agregar/{id}` | Los detalles del pedido se crean desde el carrito |

---

## 4. Lo que no se verificó

- **No se ejecutó contra Neon.** Todo se probó con la base H2 de los tests (incluida la carga de
  datos de prueba sobre una base vacía). La primera vez que lo ejecutes, prueba el flujo con `http.http`.
- El script `borrar-toda-la-base.sql` no se ejecutó en Neon. Por eso es importante el respaldo del paso 1.
- Un pedido que el cliente abandona sigue reservando stock hasta que alguien lo cancela; no hay
  vencimiento automático (se dejó fuera para mantenerlo simple).
- El frontend Angular **todavía usa la API anterior** y hay que adaptarlo a la sección 3.
