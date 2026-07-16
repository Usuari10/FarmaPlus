# FarmaPlus - PDF, boleta, factura y UBL académico

## Datos configurados

- Nombre comercial: Farma Plus
- Razón social: Farma Plus S.A.C.
- RUC académico: 13579246810
- Dirección: Av. Intiwatana - El Tambo, Huancayo, Junín
- Teléfono: 903326806
- Correo: 71102530e@gmail.com
- Serie de boleta: B001
- Serie de factura: F001
- IGV académico: 10 %
- Moneda: Soles (PEN)

## Funcionalidades implementadas

1. Reporte diario de ventas en PDF A4 con logo, datos de empresa, indicadores y tabla.
2. Boleta y factura en PDF A4.
3. Boleta y factura en ticket PDF de 80 mm.
4. Código QR en los comprobantes.
5. Importe total convertido a letras.
6. Correlativos B001 y F001 usando la tabla `boleta_factura`.
7. Reimpresión desde el módulo Reportes.
8. Generación de XML UBL 2.1 y ZIP en modo Beta académico.
9. Logo institucional en `src/main/resources/images`.

## Uso en Punto de Venta

1. Agregar productos al carrito.
2. Buscar cliente por DNI cuando corresponda.
3. Elegir Boleta o Factura.
4. Para factura, ingresar RUC de 11 dígitos y razón social.
5. Elegir método de pago.
6. Elegir A4, Ticket 80 mm o Ambos.
7. Elegir modo Interno o Beta SUNAT académico.
8. Presionar Cobrar.

Los documentos automáticos se guardan en:

`C:\Users\<USUARIO>\FarmaPlus\Comprobantes\AAAA-MM-DD`

## Importante sobre SUNAT

El modo Beta implementado genera XML UBL 2.1 y un ZIP académico. No firma digitalmente, no usa Clave SOL, no obtiene CDR y no envía documentos reales a SUNAT. Los PDF y XML muestran una leyenda de documento académico.

Para una integración tributaria real se necesitan certificado digital, credenciales autorizadas, firma XMLDSig, envío SOAP y procesamiento de CDR.

## Dependencias nuevas

- Apache PDFBox 3.0.8
- ZXing Core 3.5.4

Después de abrir el proyecto en IntelliJ:

1. Maven -> Reload Project.
2. Build -> Rebuild Project.
3. Ejecutar `app.App` con JDK 17.
