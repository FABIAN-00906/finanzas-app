# Registro de cambios

Formato basado en [Keep a Changelog](https://keepachangelog.com/es-ES/1.1.0/) y [Versionado Semántico](https://semver.org/lang/es/).

## [1.6.0] - 2026-12-18

### Añadido
- **Animaciones y transiciones**: las pestañas se deslizan hacia el lado que tocas, las pantallas de detalle entran desde la derecha con profundidad, los botones se hunden y vibran al tocarlos y el ícono de la pestaña salta al elegirla.
- **Índigo con acentos vivos**: cada sección tiene su color (índigo, cielo, violeta, esmeralda y ámbar), las tarjetas principales llevan un degradado que gira con una luz que orbita y un brillo que las cruza, y los botones destacados un halo.
- **Ahorro automático al cobrar**: en Mi trabajo eliges una meta y un porcentaje (5 % a 50 %); al registrar el pago esa parte va sola a la meta y el plan de la semana se arma con el resto.
- **Cobrar por WhatsApp**: desde una deuda que te deben, o desde el aviso cuando vence, se abre WhatsApp con un mensaje amable listo para enviar.
- **Aviso de presupuesto al 80 %** y cuando te pasas, una sola vez por categoría y mes.
- **Resumen del domingo** a las 7 p. m.: lo que entró y salió en la semana, la categoría donde más gastaste, lo de Mi trabajo y la comparación con la semana anterior.
- **¿Me alcanza?**: escribe cuánto cuesta algo y Rendi te dice si alcanza con tus cuentas, los pagos que vienen y tu plan.
- **Registrar hablando**: toca el micrófono en el gasto rápido y di "gasté 12 mil en almuerzo" o "me pagaron 400 mil".
- **Gastos a medias**: al crear un gasto marca "Lo dividí con alguien" y lo que ponen los demás queda en Deudas.
- **Racha sin gastos hormiga**: los días seguidos sin gastos de menos de $20.000, con tu mejor racha.

### Cambiado
- Base de datos versión 11 (`work_profile.savings_goal_id` y `savings_percent`, `work_payments.contribution_id`) con migración que conserva tus datos.

## [1.5.0] - 2026-12-18

### Añadido
- **Días distintos** en Mi trabajo: mantén presionado un día para marcar medio día, día y medio, doble o un valor propio con nota (horas extra, bono).
- **Avisos de Mi trabajo** a las 6 p. m.: "¿Trabajaste hoy?" el sábado y "¿Ya te pagaron?" el día de pago, con botones que responden sin abrir la app. Día de pago configurable.
- **Plan de la semana automático**: al registrar el pago se crea el plan "Plata de la semana" para que rinda hasta el próximo pago (se puede apagar).
- **Plata que me deben y que debo**: deudas con fecha límite, abonos, saldar con un toque, historial y Deshacer.
- **Resumen del año** de Mi trabajo: lo que te hiciste mes a mes en una gráfica, el mejor mes, el promedio y lo que te pagaron.
- **Widget de Mi trabajo**: lo de la semana y "¿Trabajaste hoy?" con botones en la pantalla de inicio.
- **Copia automática en Google**: cada noche Rendi guarda tus datos y Android los sube con la copia de seguridad del celular. Se puede copiar ya o volver a esa copia desde Copia de seguridad.

### Cambiado
- Mi trabajo lleva la cuenta desde la semana en que se configura: los meses de antes no se cuentan como trabajados.
- Base de datos versión 10 (valor y nota por día, día de pago, plan ligado al pago, inicio de la cuenta, `debts` y `debt_payments`) con migraciones que conservan tus datos.

## [1.4.0] - 2026-12-18

### Añadido
- **Mi trabajo**: tarifa por día y días que trabajas normalmente. Rendi calcula cuánto llevas y cuánto te vas a hacer en la semana, y cuánto vas a ganar en el mes, semana por semana.
- **Festivos de Colombia** calculados para cualquier año (Ley Emiliani y Semana Santa): no se cuentan como días de trabajo y se muestran los próximos.
- El sábado no se cuenta hasta que digas si trabajaste o vas a trabajar; cualquier día se puede marcar tocándolo.
- Botón **"Me pagaron esta semana"**: registra el pago como ingreso (con Deshacer) y marca la semana como pagada.
- Gastos de la semana y del mes al lado de lo que ganas: lo que ya gastaste, los pagos y gastos fijos que vienen y lo que te quedaría.
- Tarjeta de "Mi trabajo" en el inicio y acceso desde Ajustes.

### Cambiado
- Base de datos versión 8 (tablas `work_profile`, `work_days` y `work_payments`) con migración que conserva tus datos; la copia de seguridad las incluye.

## [1.3.0] - 2026-12-17

### Añadido
- **Cuentas y transferencias**: efectivo, banco, Nequi o bolsillos propios, cada uno con su saldo.
- **Movimientos fijos**: sueldo, arriendo y suscripciones que se registran solos cada semana o cada mes.
- **Metas de ahorro** con abonos, retiros, historial, progreso y cuánto ahorrar al mes para llegar a tiempo.
- **Categorías propias** con ícono y color; las que tienen movimientos se ocultan en vez de borrarse.
- **Copia de seguridad**: guardar y restaurar todo en un archivo, y exportar los movimientos a Excel (CSV).
- **Deshacer** al borrar un movimiento, marcar un pago como pagado o usar el gasto rápido.
- **Widget** de pantalla de inicio con lo que puedes gastar hoy y un botón de gasto rápido.
- **Bloqueo con huella**, rostro o PIN al abrir la app (opcional).
- Teclado numérico propio en el gasto rápido, con puntos de miles mientras escribes.
- Gráficas que se pueden tocar y calendario con lo que gastaste cada día del mes.

### Cambiado
- Base de datos versión 7 (categorías ocultas, cuentas, transferencias, movimientos fijos y metas) con migraciones que conservan tus datos.
- Las preferencias pasan a DataStore; se copian solas desde la versión anterior.
- Inyección de dependencias con Hilt y Baseline Profile para que la app abra y se mueva más fluida.
- Pruebas en emulador en cada cambio: migraciones de la base de datos, repositorios y recorridos de la interfaz.
- Estilo de código revisado con ktlint y acciones de GitHub actualizadas.

### Corregido
- Una cuenta Principal archivada ya no se reactiva al registrar un movimiento.

## [1.2.0] - 2026-12-17

### Añadido
- **Agenda de pagos**: agenda pagos de una vez, semanales o mensuales y mira si tu plata disponible alcanza para cubrirlos y cuánto te falta.
- Pestaña **Pagos** y tarjeta de próximos pagos en el inicio.
- Al marcar un pago como pagado se puede registrar como gasto automáticamente.
- **Notificaciones**: aviso diario a las 8 a. m. de pagos vencidos, de hoy y de mañana, y alerta si el plan va rápido o se acabó. Se pueden apagar en Ajustes.

### Cambiado
- Nueva paleta índigo y esmeralda en toda la app, el logo y el ícono: menos colores y un look más profesional.
- La barra de estado (hora, batería) se adapta al modo claro u oscuro elegido en la app, así siempre se lee.
- Base de datos versión 3 (tabla `scheduled_payments`) con migración que conserva tus datos.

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
