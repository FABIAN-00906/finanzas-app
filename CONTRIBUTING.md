# Guía de contribución

## Ramas

| Rama | Uso |
|------|-----|
| `main` | Código estable y publicado. Solo recibe *merges* desde `develop` en cada versión. |
| `develop` | Rama de integración. Cada cambio genera un APK de vista previa. |
| `feature/<nombre>` | Nuevas funcionalidades. |
| `fix/<nombre>` | Corrección de errores. |
| `docs/<nombre>` | Documentación. |

## Flujo

1. Crea tu rama desde `develop`: `git checkout -b feature/mi-cambio develop`.
2. Haz commits pequeños siguiendo *Conventional Commits*.
3. Verifica localmente: `./gradlew ktlintCheck testDebugUnitTest lintDebug assembleDebug`.
4. Abre un *pull request* hacia `develop` y completa la plantilla.
5. El PR se integra cuando el flujo **Android CI** está en verde.

## Mensajes de commit

```
<tipo>(<alcance opcional>): <descripción en minúscula>
```

Tipos: `feat`, `fix`, `docs`, `style`, `refactor`, `test`, `build`, `ci`, `chore`.

Ejemplos:
- `feat(presupuestos): copiar presupuestos del mes anterior`
- `fix(movimientos): corregir total diario con ingresos`

## Estilo de código

- Kotlin oficial (`kotlin.code.style=official`) y reglas de `.editorconfig`.
- **ktlint 1.8.0** revisa el estilo en cada CI: `./gradlew ktlintCheck`, y `./gradlew ktlintFormat` lo corrige solo.
- No se usa Detekt: su versión estable (1.23.8) no soporta Kotlin 2.5 y la 2.0 sigue en alfa. Android Lint y ktlint cubren el análisis mientras tanto.
- Lógica de negocio en `domain`, sin dependencias de Android y con pruebas unitarias.
- Las pantallas reciben el estado desde su ViewModel y no acceden directamente a la base de datos.
- Textos visibles en español.
