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
│ type        TEXT      │   │   │ account_id    INTEGER FK  │──▶ accounts
│ hidden      INTEGER   │   │   │ note          TEXT        │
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

┌───────────────────────────┐        ┌───────────────────────────┐
│         accounts          │        │         transfers         │
├───────────────────────────┤        ├───────────────────────────┤
│ id              INTEGER PK│◀───────│ from_account_id INTEGER FK│
│ name            TEXT      │◀───────│ to_account_id   INTEGER FK│
│ icon_key        TEXT      │        │ amount_cents    INTEGER   │
│ color           INTEGER   │        │ epoch_day       INTEGER   │
│ initial_balance_cents INT │        │ note            TEXT      │
│ archived        INTEGER   │        │ created_at      INTEGER   │
│ created_at      INTEGER   │        └───────────────────────────┘
└───────────────────────────┘

┌───────────────────────────┐
│  recurring_transactions   │
├───────────────────────────┤
│ id              INTEGER PK│
│ name            TEXT      │
│ amount_cents    INTEGER   │
│ type            TEXT      │
│ category_id     INTEGER FK│──▶ categories
│ account_id      INTEGER FK│──▶ accounts
│ recurrence      TEXT      │
│ anchor_day      INTEGER   │
│ next_epoch_day  INTEGER   │
│ active          INTEGER   │
│ created_at      INTEGER   │
└───────────────────────────┘

┌───────────────────────────┐        ┌───────────────────────────┐
│       savings_goals       │        │    goal_contributions     │
├───────────────────────────┤        ├───────────────────────────┤
│ id              INTEGER PK│◀───────│ goal_id         INTEGER FK│
│ name            TEXT      │        │ amount_cents    INTEGER   │
│ icon_key        TEXT      │        │ epoch_day       INTEGER   │
│ color           INTEGER   │        │ note            TEXT      │
│ target_cents    INTEGER   │        │ created_at      INTEGER   │
│ deadline_epoch_day INTEGER│        └───────────────────────────┘
│ created_at      INTEGER   │
└───────────────────────────┘

┌───────────────────────────┐   ┌──────────────────────┐   ┌───────────────────────────────┐
│       work_profile        │   │      work_days       │   │         work_payments         │
├───────────────────────────┤   ├──────────────────────┤   ├───────────────────────────────┤
│ id               INTEGER PK│  │ epoch_day INTEGER PK │   │ week_start_epoch_day INTEGER PK│
│ daily_rate_cents INTEGER  │   │ worked    INTEGER    │   │ transaction_id INTEGER FK UNQ │──▶ transactions
│ usual_days       INTEGER  │   └──────────────────────┘   └───────────────────────────────┘
│ category_id      INTEGER FK│──▶ categories (SET NULL)
│ account_id       INTEGER FK│──▶ accounts (SET NULL)
│ pay_day          INTEGER   │   work_days: + amount_cents, note
│ auto_plan        INTEGER   │   work_payments: + plan_id FK ──▶ spending_plans (SET NULL)
│ reminders        INTEGER   │
│ start_epoch_day  INTEGER   │
└───────────────────────────┘

┌───────────────────────────┐        ┌───────────────────────────┐
│           debts           │        │       debt_payments       │
├───────────────────────────┤        ├───────────────────────────┤
│ id              INTEGER PK│◀───────│ debt_id         INTEGER FK│ (CASCADE)
│ person          TEXT      │        │ id              INTEGER PK│
│ direction       TEXT      │        │ amount_cents    INTEGER   │
│ amount_cents    INTEGER   │        │ epoch_day       INTEGER   │
│ epoch_day       INTEGER   │        │ note            TEXT      │
│ due_epoch_day   INTEGER   │        │ created_at      INTEGER   │
│ note            TEXT      │        └───────────────────────────┘
│ created_at      INTEGER   │
└───────────────────────────┘
```

## Tablas

### `categories`
Agrupa los movimientos. `type` es `INCOME` o `EXPENSE`. Se crean 18 categorías predeterminadas la primera vez que se abre la app (`DefaultCategories`) y el usuario puede crear las suyas. Una categoría con movimientos no se borra: se oculta con `hidden = 1` y deja de aparecer al registrar.

### `transactions`
| Columna | Descripción |
|---------|-------------|
| `amount_cents` | Monto positivo en centavos (`$ 25.000` = `2500000`). |
| `type` | `INCOME` (ingreso) o `EXPENSE` (gasto). |
| `epoch_day` | Fecha como días desde 1970-01-01 (`LocalDate.toEpochDay()`). Indexada. |
| `created_at` | Marca de tiempo para ordenar movimientos del mismo día. |

Llaves foráneas a `categories` y `accounts` con `ON DELETE RESTRICT`: no se puede borrar una categoría o una cuenta con movimientos.

### `budgets`
Límite de gasto mensual por categoría. `year_month` usa el formato `yyyyMM` (por ejemplo `202612`). El índice único `(category_id, year_month)` garantiza un solo presupuesto por categoría y mes. Al borrar una categoría se borran sus presupuestos (`ON DELETE CASCADE`).

### `spending_plans`
Planes "que rinda la plata": un monto que debe alcanzar entre `start_epoch_day` y `end_epoch_day` (ambos incluidos). El plan activo es el que contiene el día de hoy. Lo gastado se calcula sumando los gastos de ese rango, así que no se duplica información.

### `scheduled_payments`
Agenda de pagos. `recurrence` es `NONE`, `WEEKLY` o `MONTHLY`; `due_epoch_day` es la próxima fecha pendiente. Al marcar un pago recurrente como pagado avanza a su siguiente fecha; `anchor_day` guarda el día del mes elegido para que un pago del 31 vuelva al 31 después de un mes corto. Los pagos de una vez quedan con `paid = 1`. Al borrar una categoría se borran sus pagos (`ON DELETE CASCADE`).

### `accounts` y `transfers`
Cuentas o bolsillos (efectivo, banco, Nequi...). El saldo de una cuenta es `initial_balance_cents` más sus ingresos, menos sus gastos, más lo que recibe y menos lo que envía por transferencias. La cuenta **Principal** (`id = 1`) se crea sola y recibe los movimientos de versiones anteriores. Las cuentas que ya tienen movimientos se archivan (`archived = 1`) en vez de borrarse.

### `recurring_transactions`
Ingresos y gastos fijos. `next_epoch_day` es la próxima fecha a registrar; al abrir la app o en el trabajo diario se registran todas las fechas vencidas (máximo 24 de una vez) y se avanza con la misma regla de `anchor_day` de la agenda de pagos.

### `savings_goals` y `goal_contributions`
Metas de ahorro con valor objetivo y fecha límite opcional. Lo ahorrado es la suma de `goal_contributions` (los retiros se guardan como montos negativos), así no se duplica información. Al borrar una meta se borra su historial (`ON DELETE CASCADE`).

### `work_profile`, `work_days` y `work_payments` ("Mi trabajo")
- `work_profile` tiene una sola fila (`id = 1`) con la tarifa por día y los días que se trabajan normalmente como máscara de bits (bit 0 = lunes … bit 6 = domingo; lunes a viernes = 31). `category_id` y `account_id` dicen cómo se registra el pago; si se borran quedan en `NULL` y se usa "Salario" y la cuenta principal.
- `work_days` guarda solo los días que el usuario marcó (`worked = 1` trabajó, `0` no). Los demás se calculan: los días normales cuentan, los festivos de Colombia (`ColombianHolidays`) no, y el sábado se cuenta solo si se marca.
- `work_payments` liga el lunes de una semana con el ingreso que registró su pago. El monto vive en `transactions`, así no se duplica; si se borra el ingreso se borra el pago (`ON DELETE CASCADE`) y "Deshacer" lo devuelve.
- Desde la versión 9: `work_days.amount_cents` y `note` guardan un valor distinto a la tarifa (medio día, horas extra, bono); `work_profile.pay_day` es el día de pago (1 = lunes … 7 = domingo), `auto_plan` crea el plan "Plata de la semana" al registrar el pago (`work_payments.plan_id`, `SET NULL` si se borra el plan), `reminders` activa los avisos y `start_epoch_day` es desde cuándo se lleva la cuenta.
- Desde la versión 11: `work_profile.savings_goal_id` y `savings_percent` (0 a 50) apartan una parte de cada pago para una meta; el abono queda en `goal_contributions` y `work_payments.contribution_id` lo liga al pago, así al borrar el pago se borra el abono y "Deshacer" devuelve los dos. Si la meta ya no existe no se aparta nada.

### `debts` y `debt_payments` (deudas)
- `debts` guarda con quién es la deuda (`person`), si me deben o debo (`direction`: `OWED_TO_ME` / `I_OWE`), el valor, la fecha y la fecha límite opcional (`due_epoch_day`).
- `debt_payments` son los abonos; se borran con su deuda (`ON DELETE CASCADE`). Lo que falta se calcula restando los abonos, así nunca se desincroniza. Saldar es abonar lo que falta.

## Copia de seguridad
`BackupRepository` exporta todas las tablas a un JSON con `schemaVersion`. Al restaurar valida el archivo y las referencias entre tablas, y reemplaza todo dentro de una transacción: si algo falla, los datos anteriores quedan intactos. Un respaldo de una versión más nueva de la app se rechaza.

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
| 4 | Columna `hidden` en `categories` para ocultar categorías (`MIGRATION_3_4`). |
| 5 | Tablas `accounts` y `transfers`; `transactions` gana `account_id` y los movimientos existentes pasan a la cuenta Principal (`MIGRATION_4_5`). |
| 6 | Nueva tabla `recurring_transactions` (`MIGRATION_5_6`). |
| 7 | Tablas `savings_goals` y `goal_contributions` (`MIGRATION_6_7`). |
| 8 | Tablas `work_profile`, `work_days` y `work_payments` para "Mi trabajo" (`MIGRATION_7_8`). |
| 9 | `work_profile` gana `pay_day`, `auto_plan`, `reminders` y `start_epoch_day` (quien ya lo usaba arranca el lunes de esa semana); `work_days` gana `amount_cents` y `note`; `work_payments` se recrea con `plan_id` (`MIGRATION_8_9`). |
| 10 | Tablas `debts` y `debt_payments` para lo que me deben y lo que debo (`MIGRATION_9_10`). |
| 11 | Ahorro automático al cobrar: `work_profile` gana `savings_goal_id` y `savings_percent`, y `work_payments` gana `contribution_id` (`MIGRATION_10_11`). |

Cada migración tiene su prueba en `app/src/androidTest/.../MigrationTest.kt`, que corre en el emulador del CI desde la versión 1 hasta la actual.

Al cambiar el esquema:
1. Incrementa `version` en `FinanzasDatabase`.
2. Agrega una `Migration` (o `@AutoMigration`) y compila para generar el nuevo JSON en `app/schemas/`.
3. Haz commit del JSON junto con el cambio.
