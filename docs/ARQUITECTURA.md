# Arquitectura

Finanzas sigue el patrón **MVVM** (Model–View–ViewModel) con **flujo de datos unidireccional**, la arquitectura recomendada por Google para aplicaciones Android modernas.

```
┌──────────────┐   eventos    ┌──────────────┐   llamadas   ┌──────────────┐   SQL    ┌──────────┐
│   Pantalla   │ ───────────▶ │  ViewModel   │ ───────────▶ │  Repositorio │ ───────▶ │   Room   │
│  (Compose)   │ ◀─────────── │  (StateFlow) │ ◀─────────── │    (Flow)    │ ◀─────── │ (SQLite) │
└──────────────┘    estado    └──────────────┘    datos     └──────────────┘          └──────────┘
```

## Capas

### 1. Datos (`data`)
- **`data/local`**: base de datos Room (`FinanzasDatabase`), entidades (`CategoryEntity`, `TransactionEntity`, `BudgetEntity`) y DAOs. Las consultas devuelven `Flow`, así la interfaz se actualiza sola cuando cambian los datos.
- **`data/repository`**: repositorios que convierten entidades en modelos de dominio y ofrecen operaciones de alto nivel (por ejemplo, *copiar presupuestos del mes anterior*).

### 2. Dominio (`domain`)
Lógica de negocio **pura** en Kotlin, sin dependencias de Android, por lo que se prueba con pruebas unitarias rápidas:
- `BudgetCalculator`: cruza presupuestos con gastos y calcula avance, estado y resumen mensual.
- `StatisticsCalculator`: totales, tasa de ahorro, distribución por categoría, historial de 6 meses, promedio diario y mayor gasto.

### 3. Presentación (`ui`)
- Cada pantalla tiene un **ViewModel** que expone un único `StateFlow<UiState>` y funciones para los eventos del usuario.
- Las pantallas son funciones `@Composable` sin estado de negocio: solo dibujan el estado y envían eventos.
- `AppViewModelProvider` crea los ViewModels inyectando los repositorios.
- `components/Charts.kt` contiene los gráficos (anillo de progreso, dona y barras agrupadas) dibujados con `Canvas`, sin librerías externas.

### Inyección de dependencias
Se usa un contenedor manual (`di/AppContainer`) creado en `FinanzasApp`. Para el tamaño actual del proyecto evita la complejidad de Hilt y mantiene una única instancia de la base de datos. Migrar a Hilt más adelante solo requiere cambiar `AppViewModelProvider`.

## Decisiones técnicas

| Decisión | Motivo |
|----------|--------|
| Montos en **centavos (`Long`)** | Evita errores de redondeo de `Double` en operaciones de dinero. |
| Fechas como **epoch day** | Filtrar por mes es una simple comparación de enteros indexada. |
| Presupuesto **único por categoría y mes** | Índice único `(category_id, year_month)`; editar reemplaza el valor. |
| Gráficos con **Canvas** | Control total del diseño, animaciones propias y cero dependencias extra. |
| `minSdk 26` | Permite usar `java.time` sin *desugaring* y cubre la gran mayoría de dispositivos activos. |
