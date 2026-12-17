<div align="center">

# 💰 Finanzas

**Aplicación Android para controlar tus gastos e ingresos, planear presupuestos mensuales y entender tus finanzas con estadísticas claras.**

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
| 🏠 **Inicio** | Ver el balance del mes, ingresos y gastos, tus mayores gastos, el estado de tus presupuestos y los últimos movimientos. Registrar un ingreso o un gasto con un toque. |
| 🧾 **Movimientos** | Consultar los movimientos del mes agrupados por día, buscar por nota o categoría y filtrar por ingresos o gastos. Crear, editar y eliminar movimientos. |
| 👛 **Presupuestos** | Definir un límite mensual por categoría, ver cuánto llevas gastado, recibir alertas visuales (En orden / Cuidado / Excedido) y copiar los presupuestos del mes anterior. |
| 📊 **Estadísticas** | Ahorro y tasa de ahorro, promedio diario de gasto, mayor gasto, distribución por categoría (gráfico de dona) y evolución de ingresos y gastos de los últimos 6 meses. |

Además:

- 🌙 Modo claro y oscuro automático.
- 🇨🇴 Montos en pesos colombianos y textos en español.
- 🔒 Todos los datos se guardan **en el dispositivo** (sin cuentas ni servidores).
- 🏷️ 18 categorías predeterminadas de ingresos y gastos.

## 📲 Instalar en el celular

1. Abre la sección [**Releases**](../../releases) del repositorio desde el navegador del celular (con tu sesión de GitHub iniciada).
2. Descarga `Finanzas-vista-previa.apk` (última versión de desarrollo) o el APK de la última versión estable.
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
- **Build:** Gradle 9 con catálogo de versiones, AGP 9, KSP
- **Calidad:** pruebas unitarias JUnit, Android Lint y GitHub Actions

## 🧱 Arquitectura

```
app/src/main/java/com/fabianmarin/finanzas
├── data
│   ├── local          # Room: base de datos, entidades y DAOs
│   └── repository     # Repositorios que exponen Flows al resto de la app
├── di                 # Contenedor de dependencias
├── domain
│   ├── model          # Modelos de negocio
│   ├── budget         # Cálculo del avance de presupuestos
│   └── statistics     # Cálculo de estadísticas
├── ui
│   ├── components     # Componentes reutilizables y gráficos
│   ├── home | transactions | editor | budgets | statistics
│   ├── navigation     # Rutas y grafo de navegación
│   └── theme          # Colores, tipografía y formas
└── util               # Formato de moneda y fechas
```

La explicación completa está en [`docs/ARQUITECTURA.md`](docs/ARQUITECTURA.md) y el modelo de datos en [`docs/BASE_DE_DATOS.md`](docs/BASE_DE_DATOS.md).

## 🚀 Ejecutar el proyecto

**Requisitos:** Android Studio (última versión estable) y JDK 17 o superior.

```bash
git clone https://github.com/FABIAN-00906/finanzas-app.git
cd finanzas-app
./gradlew assembleDebug        # Compilar APK de depuración
./gradlew testDebugUnitTest    # Pruebas unitarias
./gradlew lintDebug            # Análisis estático
```

También puedes abrir la carpeta en Android Studio y ejecutar la configuración `app`.

## 🔄 Flujo de trabajo

- `main`: versiones estables (cada versión lleva su etiqueta `vX.Y.Z`).
- `develop`: integración continua; cada cambio publica un APK de vista previa.
- `feature/*`, `fix/*`, `docs/*`: ramas de trabajo que se integran a `develop` mediante *pull request*.

Los commits siguen [Conventional Commits](https://www.conventionalcommits.org/es/). Consulta [`CONTRIBUTING.md`](CONTRIBUTING.md).

## 🗺️ Próximas mejoras

- [ ] Administración de categorías personalizadas
- [ ] Exportar movimientos a CSV / Excel
- [ ] Movimientos recurrentes (arriendo, suscripciones)
- [ ] Recordatorios y notificaciones al acercarse al límite del presupuesto
- [ ] Respaldo en la nube y varias monedas

## 👤 Autor

**Fabián Marín** · [@FABIAN-00906](https://github.com/FABIAN-00906)

## 📄 Licencia

Distribuido bajo la licencia MIT. Consulta [`LICENSE`](LICENSE).
