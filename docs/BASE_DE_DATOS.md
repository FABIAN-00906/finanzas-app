# Base de datos

La aplicación usa **Room** sobre SQLite. El archivo se llama `finanzas.db` y el esquema se exporta en `app/schemas/` para versionar migraciones futuras.

## Diagrama

```
┌──────────────────────┐        ┌───────────────────────────┐
│      categories      │        │       transactions        │
├──────────────────────┤        ├───────────────────────────┤
│ id          INTEGER PK│◀──┐   │ id            INTEGER PK  │
│ name        TEXT      │   ├───│ category_id   INTEGER FK  │
│ icon_key    TEXT      │   │   │ amount_cents  INTEGER     │
│ color       INTEGER   │   │   │ type          TEXT        │
│ type        TEXT      │   │   │ note          TEXT        │
└──────────────────────┘   │   │ epoch_day     INTEGER     │
                           │   │ created_at    INTEGER     │
                           │   └───────────────────────────┘
                           │   ┌───────────────────────────┐
                           │   │          budgets          │
                           │   ├───────────────────────────┤
                           │   │ id            INTEGER PK  │
                           └───│ category_id   INTEGER FK  │
                               │ year_month    INTEGER     │
                               │ limit_cents   INTEGER     │
                               └───────────────────────────┘

┌───────────────────────────┐
│      spending_plans       │
├───────────────────────────┤
│ id              INTEGER PK│
│ name            TEXT      │
│ amount_cents    INTEGER   │
│ start_epoch_day INTEGER   │
│ end_epoch_day   INTEGER   │
│ created_at      INTEGER   │
└───────────────────────────┘

┌───────────────────────────┐
│    scheduled_payments     │
├───────────────────────────┤
│ id              INTEGER PK│
│ name            TEXT      │
│ amount_cents    INTEGER   │
│ category_id     INTEGER FK│──▶ categories
│ due_epoch_day   INTEGER   │
│ recurrence      TEXT      │
│ anchor_day      INTEGER   │
│ paid            INTEGER   │
│ created_at      INTEGER   │
└───────────────────────────┘
```

## Tablas

### `categories`
Agrupa los movimientos. `type` es `INCOME` o `EXPENSE`. Se crean 18 categorías predeterminadas la primera vez que se abre la app (`DefaultCategories`).

### `transactions`
| Columna | Descripción |
|---------|-------------|
| `amount_cents` | Monto positivo en centavos (`$ 25.000` = `2500000`). |
| `type` | `INCOME` (ingreso) o `EXPENSE` (gasto). |
| `epoch_day` | Fecha como días desde 1970-01-01 (`LocalDate.toEpochDay()`). Indexada. |
| `created_at` | Marca de tiempo para ordenar movimientos del mismo día. |

Llave foránea a `categories` con `ON DELETE RESTRICT`: no se puede borrar una categoría con movimientos.

### `budgets`
Límite de gasto mensual por categoría. `year_month` usa el formato `yyyyMM` (por ejemplo `202612`). El índice único `(category_id, year_month)` garantiza un solo presupuesto por categoría y mes. Al borrar una categoría se borran sus presupuestos (`ON DELETE CASCADE`).

### `spending_plans`
Planes "que rinda la plata": un monto que debe alcanzar entre `start_epoch_day` y `end_epoch_day` (ambos incluidos). El plan activo es el que contiene el día de hoy. Lo gastado se calcula sumando los gastos de ese rango, así que no se duplica información.

### `scheduled_payments`
Agenda de pagos. `recurrence` es `NONE`, `WEEKLY` o `MONTHLY`; `due_epoch_day` es la próxima fecha pendiente. Al marcar un pago recurrente como pagado avanza a su siguiente fecha; `anchor_day` guarda el día del mes elegido para que un pago del 31 vuelva al 31 después de un mes corto. Los pagos de una vez quedan con `paid = 1`. Al borrar una categoría se borran sus pagos (`ON DELETE CASCADE`).

## Consultas principales (`TransactionDao`)
- `observeBetween(inicio, fin)`: movimientos de un rango con los datos de su categoría (JOIN).
- `observeRecent(limite)`: últimos movimientos registrados.
- `observeTotalsByCategory(tipo, inicio, fin)`: suma por categoría, base de presupuestos y del inicio.
- `observeSum(tipo, inicio, fin)`: total de un tipo en un rango, base del plan.
- `observeBalance()`: plata disponible (todos los ingresos menos todos los gastos), base de la agenda de pagos.

## Migraciones

| Versión | Cambio |
|---------|--------|
| 1 | Esquema inicial: categorías, movimientos y presupuestos. |
| 2 | Nueva tabla `spending_plans` (`MIGRATION_1_2`), sin tocar los datos existentes. |
| 3 | Nueva tabla `scheduled_payments` con sus índices (`MIGRATION_2_3`). |

Al cambiar el esquema:
1. Incrementa `version` en `FinanzasDatabase`.
2. Agrega una `Migration` (o `@AutoMigration`) y compila para generar el nuevo JSON en `app/schemas/`.
3. Haz commit del JSON junto con el cambio.
