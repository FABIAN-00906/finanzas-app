# Llave de firma de vista previa

`preview.jks` firma los APK de **vista previa** y los de `release` cuando no existe `keystore.properties`.
Al usar siempre la misma llave, cada nueva versión se instala **encima** de la anterior sin perder los datos.

| Dato | Valor |
|------|-------|
| Alias | `finanzas-preview` |
| Contraseña | `finanzas-preview` |

> ⚠️ Esta llave es solo para pruebas. Para publicar en Google Play crea una llave privada, guárdala fuera del
> repositorio y configura `keystore.properties` (ver `docs/DESPLIEGUE.md`).
