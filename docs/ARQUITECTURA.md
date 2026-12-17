# Arquitectura

Rendi sigue el patrón **MVVM** (Model–View–ViewModel) con **flujo de datos unidireccional**, la arquitectura recomendada por Google para aplicaciones Android modernas.

```
┌──────────────┐   eventos    ┌──────────────┐   llamadas   ┌──────────────┐   SQL    ┌──────────┐
│   Pantalla   │ ───────────▶ │  ViewModel   │ ───────────▶ │  Repositorio │ ───────▶ │   Room   │
│  (Compose)   │ ◀─────────── │  (StateFlow) │ ◀─────────── │    (Flow)    │ ◀─────── │ (SQLite) │
└──────────────┘    estado    └──────────────┘    datos     └──────────────┘          └──────────┘
```

## Capas

### 1. Datos (`data`)
- **`data/local`**: base de datos Room (`FinanzasDatabase`), entidades (`CategoryEntity`, `TransactionEntity`, `BudgetEntity`, `SpendingPlanEntity`) y DAOs. Las consultas devuelven `Flow`, así la interfaz se actualiza sola cuando cambian los datos.
- **`data/preferences`**: `UserPreferencesRepository` guarda el nombre y el tema (claro, oscuro o automático) en `SharedPreferences` y los expone como `StateFlow`.
- **`data/repository`**: repositorios que convierten entidades en modelos de dominio y ofrecen operaciones de alto nivel (por ejemplo, *copiar presupuestos del mes anterior*).

### 2. Dominio (`domain`)
Lógica de negocio **pura** en Kotlin, sin dependencias de Android, por lo que se prueba con pruebas unitarias rápidas:
- `BudgetCalculator`: cruza presupuestos con gastos y calcula avance, estado y resumen mensual.
- `PlanCalculator`: avance del plan "que rinda la plata": días restantes, cuánto puedes gastar hoy, fecha en que se acabaría la plata al ritmo actual y estado.
- `RecapCalculator`: arma el informe del recap (totales, categoría estrella, comparación con el periodo anterior, gastos hormiga) y elige hasta tres consejos con reglas simples.
- `PaymentScheduleCalculator`: ordena los pagos agendados, proyecta las repeticiones de los próximos 30 días y reparte la plata disponible entre ellos para decir cuáles se cubren y cuánto falta.
- `ReminderComposer`: decide qué avisos enviar cada día y con qué texto.
- `StatisticsCalculator`: totales, tasa de ahorro, distribución por categoría, historial de 6 meses, promedio diario y mayor gasto.

### 3. Presentación (`ui`)
- Cada pantalla tiene un **ViewModel** que expone un único `StateFlow<UiState>` y funciones para los eventos del usuario.
- Las pantallas son funciones `@Composable` sin estado de negocio: solo dibujan el estado y envían eventos.
- Los ViewModels llevan `@HiltViewModel` y las pantallas los obtienen con `hiltViewModel()`.
- El tema anima los colores (`animateColorAsState`) al cambiar entre claro y oscuro, y `components/Animations.kt` reúne las animaciones reutilizables (entrada escalonada, botones con rebote y montos que cuentan).
- `components/Charts.kt` contiene los gráficos (anillo de progreso, dona y barras agrupadas) dibujados con `Canvas`, sin librerías externas.

### Notificaciones (`notifications`)
- `ReminderScheduler` programa con **WorkManager** un trabajo periódico diario a las 8 a. m. (`enqueueUniquePeriodicWork` con `KEEP`), que sobrevive a reinicios del celular.
- `ReminderWorker` lee pagos, saldo y plan, arma los avisos con `ReminderComposer` y los publica con `RendiNotifications`.
- En Android 13+ se pide el permiso `POST_NOTIFICATIONS` una sola vez tras la bienvenida; se puede activar o apagar en Ajustes.
- Las notificaciones abren la app con enlaces internos (`rendi://pagos`, `rendi://inicio`) que maneja Navigation Compose.

### Tema
- Paleta de marca: índigo (principal) y esmeralda (acento positivo) sobre neutros pizarra, definida en `ui/theme/Color.kt`.
- `ui/theme/SystemBars.kt` ajusta los íconos de la barra de estado al modo de la app (no al del sistema).

### Inyección de dependencias
Se usa **Hilt** (Dagger 2.61). Repositorios y loaders tienen `@Inject` en su constructor y son `@Singleton`; `di/AppModule` provee lo que Hilt no puede construir solo (Room y sus DAO, DataStore, el scope de la app, `UndoManager` y `AppLock`). El worker de recordatorios y el widget, que los crea el sistema, piden sus dependencias con `di/AppEntryPoint`.

## Decisiones técnicas

| Decisión | Motivo |
|----------|--------|
| Montos en **centavos (`Long`)** | Evita errores de redondeo de `Double` en operaciones de dinero. |
| Fechas como **epoch day** | Filtrar por mes es una simple comparación de enteros indexada. |
| Presupuesto **único por categoría y mes** | Índice único `(category_id, year_month)`; editar reemplaza el valor. |
| Gráficos con **Canvas** | Control total del diseño, animaciones propias y cero dependencias extra. |
| `minSdk 26` | Permite usar `java.time` sin *desugaring* y cubre la gran mayoría de dispositivos activos. |
