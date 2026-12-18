<div align="center">

<img src="docs/logo.svg" width="96" alt="Logo de Rendi"/>

# Rendi

**Haz que tu plata rinda.** Aplicación Android para controlar tus gastos e ingresos, planear presupuestos mensuales, hacer que un monto te dure lo que necesitas y entender tus finanzas con estadísticas y recaps.

![Android](https://img.shields.io/badge/Android-8.0%2B-3DDC84?logo=android&logoColor=white)
![Kotlin](https://img.shields.io/badge/Kotlin-2.5-7F52FF?logo=kotlin&logoColor=white)
![Jetpack Compose](https://img.shields.io/badge/Jetpack%20Compose-Material%203-4285F4?logo=jetpackcompose&logoColor=white)
![Room](https://img.shields.io/badge/Base%20de%20datos-Room-0F766E)
![Licencia](https://img.shields.io/badge/Licencia-MIT-blue)

</div>

---

## ✨ Funcionalidades

| Sección | Qué puedes hacer |
|---------|------------------|
| 🏠 **Inicio** | Saludo con tu nombre, balance del mes, plan activo, acceso al recap, mayores gastos, presupuestos y últimos movimientos. |
| 👷 **Mi trabajo** | Te pagan por día: pon tu tarifa y Rendi calcula cuánto te haces esta semana y cuánto vas a ganar en el mes, sin contar los festivos de Colombia. El sábado lo marcas cuando trabajes (o el aviso de las 6 p. m. te pregunta), los días distintos (medio día, horas extra, bono) se ajustan con un toque largo, y con "Me pagaron" el pago queda como ingreso, una parte se va sola a tu meta de ahorro y se arma el plan de la semana. Al lado, los gastos de la semana y del mes, y un resumen del año mes a mes. |
| ⚡ **Gasto rápido** | Botón flotante para registrar un gasto o ingreso en segundos: monto, categoría y listo. O tócale el micrófono y dilo: "gasté 12 mil en almuerzo". |
| 🤔 **¿Me alcanza?** | Antes de comprar, escribe cuánto cuesta y Rendi te dice si alcanza con tus cuentas, los pagos que vienen y tu plan. Al lado, tu racha de días sin gastos hormiga 🔥. |
| 🎯 **Plan "que rinda"** | Me dieron $ 1.000.000 y me tienen que durar un mes: Rendi calcula cuánto puedes gastar hoy, cuántos días te quedan y si vas bien, con cuidado o pasado. |
| 📅 **Agenda de pagos** | Agenda el arriendo, servicios o cuotas (una vez, cada semana o cada mes). Rendi compara con tu plata disponible y te dice qué alcanzas a cubrir y cuánto te falta. |
| 🔔 **Recordatorios** | Cada día a las 8 a. m. te avisa los pagos vencidos, de hoy y de mañana, si tu plan va rápido y las deudas que vencen. Te avisa cuando llegas al 80 % de un presupuesto y cada domingo a las 7 p. m. te manda el resumen de la semana. |
| ✨ **Recap** | Repasa los gastos del día o del mes en cartitas que se deslizan, con tu categoría estrella, comparación con el periodo anterior, informe final y consejos. |
| 🧾 **Movimientos** | Consultar los movimientos del mes agrupados por día, buscar por nota o categoría y filtrar por ingresos o gastos. Crear, editar y eliminar movimientos. |
| 👛 **Presupuestos** | Definir un límite mensual por categoría, ver cuánto llevas gastado, recibir alertas visuales (En orden / Cuidado / Excedido) y copiar los presupuestos del mes anterior. |
| 📊 **Estadísticas** | Ahorro y tasa de ahorro, promedio diario, mayor gasto, dona por categoría y barras de 6 meses que se pueden tocar, y un calendario con lo que gastaste cada día. |
| 👛 **Cuentas** | Efectivo, banco, Nequi o los bolsillos que quieras, cada uno con su saldo, y transferencias entre ellos. |
| 🔁 **Movimientos fijos** | Sueldo, arriendo o suscripciones se registran solos cada semana o cada mes. |
| 🤝 **Deudas** | Plata que me deben y que debo: con fecha límite, abonos, saldar con un toque, aviso de las que vencen y cobrar por WhatsApp. Los gastos a medias llegan solos. |
| 🐷 **Metas de ahorro** | Ahorra para un viaje o un celular: abonos, retiros, progreso y cuánto guardar al mes para llegar a tiempo. |
| 🏷️ **Categorías** | Crea tus propias categorías con ícono y color, o esconde las que no uses. |
| 💾 **Respaldo** | Copia automática cada noche que Android sube a tu cuenta de Google; además guarda y restaura todo en un archivo, y exporta tus movimientos a Excel (CSV). |
| 📱 **Widgets** | En la pantalla de inicio del celular: cuánto puedes gastar hoy con un botón de gasto rápido, y lo de la semana en Mi trabajo con "¿Trabajaste hoy?". |

Además:

- 👋 Bienvenida que te pregunta tu nombre la primera vez.
- 📅 Selector de mes y año: toca el mes y elige cualquiera.
- 🎨 Índigo y esmeralda con acentos vivos: un color por sección, degradados que se mueven y brillos.
- 🎬 Transiciones entre pantallas y botones con rebote y vibración.
- 🌙 Modo claro, oscuro o automático, con cambio animado.
- 🇨🇴 Montos en pesos colombianos y textos en español.
- ↩️ **Deshacer** al borrar un movimiento, marcar un pago o usar el gasto rápido.
- 🔢 Teclado numérico propio en el gasto rápido, con puntos de miles.
- 🔐 **Bloqueo con huella**, rostro o PIN (opcional, en Ajustes).
- 🔒 Todos los datos se guardan **en el dispositivo** (sin cuentas ni servidores).
- 🏷️ 18 categorías predeterminadas de ingresos y gastos.

## 📲 Instalar en el celular

1. Abre la sección [**Releases**](../../releases) del repositorio desde el navegador del celular (con tu sesión de GitHub iniciada).
2. Descarga `Rendi-vista-previa.apk` (última versión de desarrollo) o el APK de la última versión estable.
3. Ábrelo y, si Android lo pide, permite **instalar apps de fuentes desconocidas** para el navegador.
4. Las siguientes versiones se instalan encima de la anterior **sin perder los datos**.

Más detalles en [`docs/DESPLIEGUE.md`](docs/DESPLIEGUE.md).

## 🛠️ Tecnologías

- **Lenguaje:** Kotlin 2.5
- **Interfaz:** Jetpack Compose + Material 3, gráficos propios dibujados con `Canvas`
- **Arquitectura:** MVVM con flujo de datos unidireccional (`StateFlow`)
- **Base de datos:** Room (SQLite) con consultas reactivas `Flow`
- **Navegación:** Navigation Compose
- **Asincronía:** Kotlin Coroutines
- **Inyección de dependencias:** Hilt
- **Preferencias:** DataStore
- **Widget:** Jetpack Glance
- **Seguridad:** AndroidX Biometric
- **Tareas en segundo plano:** WorkManager (recordatorios diarios y movimientos fijos)
- **Rendimiento:** Baseline Profiles (Macrobenchmark) y ProfileInstaller
- **Build:** Gradle 9 con catálogo de versiones, AGP 9, KSP
- **Calidad:** pruebas unitarias JUnit, pruebas en emulador (migraciones de Room e interfaz), ktlint, Android Lint y GitHub Actions

## 🧱 Arquitectura

```
app/src/main/java/com/fabianmarin/finanzas
├── data
│   ├── local          # Room: base de datos, entidades y DAOs
│   ├── backup         # Copia de seguridad en JSON y exportación a CSV
│   ├── preferences    # Preferencias del usuario en DataStore
│   └── repository     # Repositorios que exponen Flows al resto de la app
├── di                 # Módulos de Hilt
├── widget             # Widgets de la pantalla de inicio (Glance)
├── notifications      # Canales, permiso y trabajo diario de recordatorios
├── domain
│   ├── model          # Modelos de negocio
│   ├── budget         # Cálculo del avance de presupuestos
│   ├── accounts       # Saldos de cuentas
│   ├── goals          # Progreso de las metas de ahorro
│   ├── debts          # Lo que me deben y lo que debo
│   ├── work           # Festivos de Colombia, días trabajados, avisos y resumen del año
│   ├── payments       # Agenda de pagos y cobertura con la plata disponible
│   ├── recurring      # Movimientos fijos pendientes
│   ├── security       # Cuándo pedir la huella
│   ├── reminders      # Contenido de las notificaciones
│   ├── plan           # Cálculo del plan "que rinda la plata"
│   ├── recap          # Informe y consejos del recap
│   ├── statistics     # Estadísticas y calendario de gastos
│   └── widget         # Lo que muestran los widgets
├── ui
│   ├── components     # Componentes reutilizables y gráficos
│   ├── onboarding | home | transactions | editor | budgets
│   ├── statistics | plan | quickadd | recap | settings | payments
│   ├── accounts | categories | recurring | goals | backup | lock | undo | work | debts
│   ├── navigation     # Rutas y grafo de navegación
│   └── theme          # Colores, tipografía y formas
└── util               # Formato de moneda y fechas

baselineprofile        # Recorrido que genera el Baseline Profile
```

La explicación completa está en [`docs/ARQUITECTURA.md`](docs/ARQUITECTURA.md) y el modelo de datos en [`docs/BASE_DE_DATOS.md`](docs/BASE_DE_DATOS.md).

## 🚀 Ejecutar el proyecto

**Requisitos:** Android Studio (última versión estable) y JDK 17 o superior.

```bash
git clone https://github.com/FABIAN-00906/finanzas-app.git
cd finanzas-app
./gradlew assembleDebug        # Compilar APK de depuración
./gradlew testDebugUnitTest    # Pruebas unitarias
./gradlew connectedDebugAndroidTest  # Pruebas en emulador o celular conectado
./gradlew ktlintCheck          # Estilo de código
./gradlew lintDebug            # Análisis estático
```

También puedes abrir la carpeta en Android Studio y ejecutar la configuración `app`.

## 🔄 Flujo de trabajo

- `main`: versiones estables (cada versión lleva su etiqueta `vX.Y.Z`).
- `develop`: integración continua; cada cambio publica un APK de vista previa.
- `feature/*`, `fix/*`, `docs/*`: ramas de trabajo que se integran a `develop` mediante *pull request*.

Los commits siguen [Conventional Commits](https://www.conventionalcommits.org/es/). Consulta [`CONTRIBUTING.md`](CONTRIBUTING.md).

## 🗺️ Próximas mejoras

- [x] Administración de categorías personalizadas
- [x] Exportar movimientos a CSV / Excel
- [x] Movimientos recurrentes (arriendo, suscripciones)
- [x] Notificaciones al acercarse al límite del presupuesto
- [x] Respaldo automático en la nube (copia de seguridad de Google)
- [ ] Varias monedas

## 👤 Autor

**Fabián Marín** · [@FABIAN-00906](https://github.com/FABIAN-00906)

## 📄 Licencia

Distribuido bajo la licencia MIT. Consulta [`LICENSE`](LICENSE).
