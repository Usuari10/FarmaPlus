# FarmaPlus - primeros pasos

1. Abra en IntelliJ la carpeta que contiene `pom.xml`.
2. Configure **JDK 17** como Project SDK y JRE de ejecución.
3. En Maven, pulse **Reload Project** para descargar PDFBox y ZXing.
4. Ejecute `Build > Rebuild Project`.
5. Inicie el sistema desde `app.App`.

## Comprobantes

En Punto de Venta puede elegir Boleta o Factura, método de pago, formato A4/Ticket/Ambos y modo Interno/Beta académico. Los archivos automáticos se guardan en:

`C:\Users\<USUARIO>\FarmaPlus\Comprobantes\AAAA-MM-DD`

## OWASP ZAP

Ejecute `securitytest.ZapTestServer` e importe en ZAP:

`http://127.0.0.1:9090/openapi.yaml`

Use una base de datos de prueba. El escaneo activo debe realizarse únicamente sobre sistemas propios y autorizados.

## SUNAT

El modo Beta es académico: genera XML UBL 2.1 y ZIP, pero no firma, no envía y no obtiene CDR.
