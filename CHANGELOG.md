# Registro de cambios

Formato basado en [Keep a Changelog](https://keepachangelog.com/es-ES/1.1.0/) y [Versionado Semántico](https://semver.org/lang/es/).

## [1.1.0] - 2026-12-17

### Añadido
- Nueva identidad: la app ahora se llama **Rendi**, con logo e ícono nuevos.
- Bienvenida en el primer inicio que pregunta tu nombre y te saluda en el inicio.
- Selector de mes y año: toca el mes para elegir cualquier mes de cualquier año.
- Cambio animado entre modo claro y oscuro desde el inicio, más opción automática en Ajustes.
- **Gasto rápido**: botón flotante para registrar un gasto o ingreso en segundos.
- **Plan "que rinda la plata"**: define un monto y hasta cuándo debe durar; Rendi te dice cuánto puedes gastar hoy y si vas bien.
- **Recap** diario y mensual en cartitas: un gasto por cartita, tu categoría estrella, comparación con el periodo anterior, informe final y consejos.

### Cambiado
- Interfaz más colorida y redondeada, con animaciones de entrada, montos que cuentan y transiciones entre pantallas.
- Base de datos versión 2 (tabla `spending_plans`) con migración que conserva tus datos.

## [1.0.0] - 2026-12-17

### Añadido
- Inicio con balance del mes, ingresos, gastos, mayores gastos, presupuestos y movimientos recientes.
- Registro, edición y eliminación de ingresos y gastos con categoría, fecha y nota.
- Listado de movimientos por día con búsqueda y filtros.
- Presupuestos mensuales por categoría con alertas visuales y copia del mes anterior.
- Estadísticas: ahorro, tasa de ahorro, promedio diario, mayor gasto, distribución por categoría y evolución de 6 meses.
- Base de datos local con Room y 18 categorías predeterminadas.
- Modo claro y oscuro, ícono adaptativo y pantalla de inicio.
- Integración continua, APK de vista previa automático y publicación de versiones.
