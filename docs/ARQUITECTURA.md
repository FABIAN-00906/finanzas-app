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
- **`data/local`**: base de datos Room (`FinanzasDatabase`), entidades (categorías, movimientos, presupuestos, planes, pagos, cuentas, transferencias, movimientos fijos y metas) y DAOs. Las consultas devuelven `Flow`, así la interfaz se actualiza sola cuando cambian los datos.
- **`data/preferences`**: `UserPreferencesRepository` guarda nombre, tema, recordatorios y bloqueo en **DataStore** y los expone como `Flow`/`StateFlow`. La primera vez copia lo que había en `SharedPreferences` (versiones 1.0 a 1.2).
- **`data/backup`**: `BackupRepository` exporta y restaura todo en JSON (kotlinx-serialization) dentro de una transacción, y `TransactionsCsv` arma el CSV para Excel. `AutoBackup` guarda cada noche ese JSON en `filesDir/respaldos/` (escritura atómica); las reglas `backup_rules.xml` y `data_extraction_rules.xml` incluyen esa carpeta, la base de datos y DataStore para que Android los suba a la cuenta de Google.
- **`data/repository`**: repositorios que convierten entidades en modelos de dominio y ofrecen operaciones de alto nivel (por ejemplo, *copiar presupuestos del mes anterior*).

### 2. Dominio (`domain`)
Lógica de negocio **pura** en Kotlin, sin dependencias de Android, por lo que se prueba con pruebas unitarias rápidas:
- `BudgetCalculator`: cruza presupuestos con gastos y calcula avance, estado y resumen mensual.
- `PlanCalculator`: avance del plan "que rinda la plata": días restantes, cuánto puedes gastar hoy, fecha en que se acabaría la plata al ritmo actual y estado.
- `RecapCalculator`: arma el informe del recap (totales, categoría estrella, comparación con el periodo anterior, gastos hormiga) y elige hasta tres consejos con reglas simples.
- `PaymentScheduleCalculator`: ordena los pagos agendados, proyecta las repeticiones de los próximos 30 días y reparte la plata disponible entre ellos para decir cuáles se cubren y cuánto falta.
- `ReminderComposer`: decide qué avisos enviar cada día y con qué texto.
- `StatisticsCalculator`: totales, tasa de ahorro, distribución por categoría, historial de 6 meses, promedio diario y mayor gasto. `SpendingCalendarCalculator` arma el calendario de gastos y `DonutGeometry` traduce un toque en la dona a su categoría.
- `RecurringScheduler`: qué fechas de un movimiento fijo quedan pendientes y cuál es la siguiente.
- `GoalCalculator`: avance de una meta, estado (a tiempo, atrasada, vencida) y cuánto ahorrar al mes.
- `ColombianHolidays`: festivos de Colombia de cualquier año (fijos, los que se corren al lunes por la Ley Emiliani y los que dependen de la Pascua).
- `WorkCalendar`: qué días se trabajan (lo marcado manda, los festivos no cuentan, el sábado solo si se marca), cuánto se lleva ganado y cuánto falta en la semana y en el mes. `UpcomingExpenses` junta los pagos agendados y gastos fijos que caen en el periodo. Cada día puede tener su propio valor (`DayMark`), la cuenta arranca en `WorkSettings.startDate` y `weekPaidOn` dice qué semana se paga un día dado.
- `WorkReminderComposer`: avisos de la tarde ("¿Trabajaste hoy?" y "¿Ya te pagaron?"). `WorkYear`: resumen del año mes a mes, mejor mes y promedio.
- `DebtCalculator`: lo que falta de cada deuda, su estado (al día, vence pronto, vencida, saldada), el orden y el neto entre lo que me deben y lo que debo.
- `BudgetAlerts`: qué presupuestos avisar (80 % y pasado) sin repetir el aviso en el mes. `DebtReminders` arma los avisos de deudas y el mensaje para cobrar por WhatsApp. `WeeklySummaryComposer` arma el resumen del domingo.
- `Affordability`: "¿Me alcanza?", cruza una compra con la plata, los pagos que vienen y el plan. `AntStreakCalculator`: la racha de días sin gastos hormiga. `SplitExpense`: lo que deben los demás en un gasto dividido.
- `VoiceEntryParser`: entiende frases dictadas ("gasté 12 mil en almuerzo") y saca el valor, el tipo, la categoría y la nota.
- `AppLock`: cuándo pedir la huella (al abrir y al volver tras 30 segundos en segundo plano).
- `WidgetSummaryComposer` y `WorkWidgetComposer`: el texto y los botones que muestran los widgets.

### 3. Presentación (`ui`)
- Cada pantalla tiene un **ViewModel** que expone un único `StateFlow<UiState>` y funciones para los eventos del usuario.
- Las pantallas son funciones `@Composable` sin estado de negocio: solo dibujan el estado y envían eventos.
- Los ViewModels llevan `@HiltViewModel` y las pantallas los obtienen con `hiltViewModel()`.
- El tema anima los colores (`animateColorAsState`) al cambiar entre claro y oscuro, y `components/Animations.kt` reúne las animaciones reutilizables (entrada escalonada, botones con rebote y vibración, `pressFeedback` para los botones de Material y montos que cuentan).
- `navigation/Transitions.kt` define las transiciones del `NavHost`: entre pestañas se desliza hacia el lado de la pestaña elegida y las pantallas de detalle entran desde la derecha con la de atrás alejándose. `components/Effects.kt` dibuja el fondo animado de las tarjetas principales (`heroBackground`) y el halo de color (`glow`).
- `components/Charts.kt` contiene los gráficos (anillo de progreso, dona y barras agrupadas) dibujados con `Canvas`, sin librerías externas; la dona y las barras responden al toque.
- `undo/UndoManager` centraliza los avisos de **Deshacer**: la acción vive en el scope de la app, así funciona aunque la pantalla que la creó ya se haya cerrado.
- `lock/LockScreen` tapa la app con el diálogo de huella de `biometric-compose` mientras `AppLock` diga que está bloqueada.

### Widget (`widget`)
- `RendiWidget` usa **Jetpack Glance** con los mismos colores de la app y abre el gasto rápido con el enlace `rendi://gasto-rapido`.
- `WorkWidget` muestra la semana de Mi trabajo; sus botones "Sí trabajé" / "No" corren `MarkTodayAction` (un `ActionCallback`) que guarda el día sin abrir la app.
- `WidgetUpdater` redibuja ambos cada vez que cambian sus datos, y `WorkReminderReceiver` redibuja el de Mi trabajo al responder una notificación.

### Rendimiento
- El módulo `baselineprofile` recorre las pantallas principales y genera el **Baseline Profile** con Macrobenchmark; el workflow `baseline-profile.yml` lo corre en un emulador. `profileinstaller` lo instala aunque el APK no venga de Google Play.

### Notificaciones (`notifications`)
- `ReminderScheduler` programa con **WorkManager** un trabajo periódico diario a las 8 a. m. (`enqueueUniquePeriodicWork` con `KEEP`), que sobrevive a reinicios del celular.
- `ReminderWorker` lee pagos, saldo y plan, arma los avisos con `ReminderComposer` y los publica con `RendiNotifications`.
- `BudgetAlertChecker` revisa los presupuestos cada vez que cambian los gastos del mes (y en el trabajo diario) y avisa una sola vez al 80 % y al pasarse. `WeeklySummaryWorker` manda el resumen del domingo a las 7 p. m.
- `WorkReminderWorker` corre a las 6 p. m. con los avisos de Mi trabajo; sus botones los atiende `WorkReminderReceiver` (`goAsync` en el scope de la app). `AutoBackupWorker` guarda la copia automática a la 1 a. m.
- En Android 13+ se pide el permiso `POST_NOTIFICATIONS` una sola vez tras la bienvenida; se puede activar o apagar en Ajustes.
- Las notificaciones abren la app con enlaces internos (`rendi://pagos`, `rendi://inicio`, `rendi://presupuestos`, `rendi://deudas`) que maneja Navigation Compose.

### Tema
- Paleta de marca: índigo (principal) y esmeralda (acento positivo) sobre neutros pizarra, definida en `ui/theme/Color.kt`. Los acentos vivos (violeta, cielo, esmeralda y ámbar) dan un color a cada sección (`FinanceColors.sections`) y el brillo de las tarjetas (`FinanceColors.glow`).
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
| **Hilt** en lugar del contenedor manual | Con 14 ViewModels y varios repositorios, Hilt valida el grafo al compilar y quita la fábrica de ViewModels escrita a mano. |
| **DataStore** en lugar de `SharedPreferences` | Lecturas asíncronas sin bloquear el hilo principal y escrituras seguras ante cierres. |
| Respaldo con **reemplazo total en una transacción** | Restaurar a medias dejaría saldos incoherentes; si algo falla, no cambia nada. |
| Sin Detekt | Su versión estable (1.23.8) no soporta Kotlin 2.5 y la 2.0 sigue en alfa; ktlint y Android Lint cubren el análisis. |
