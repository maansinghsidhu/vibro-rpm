# Política de Privacidad — VibroRpm

**Fecha de vigencia:** 28 de diciembre de 2026
**Desarrollador:** Northfield Software LTD (Maani Singh), 89 Queens Head Road, Birmingham, Reino Unido
**Contacto de Soporte y Privacidad:** maanindersinghsidhu@gmail.com
**URL Web Oficial:** https://maaninsinghsidhu.github.io/northfield-software-ltd/privacy-policy.html#vibro-rpm

## 1. Arquitectura 100% Offline y Sin Rastreo
VibroRpm está diseñado para realizar análisis FFT de vibración, cálculos de fallas cinemáticas de rodamientos, evaluación de velocidad RMS ISO 10816 y almacenamiento local de instantáneas **100% offline en su dispositivo**. VibroRpm no contiene **SDKs publicitarios** ni **rastreadores de análisis de comportamiento de terceros**.

## 2. Permisos de Sensores y Micrófono
- **Acelerómetro (`SensorManager`)**: Procesado exclusivamente en la memoria de su dispositivo para calcular espectros FFT de velocidad RMS. Las formas de onda de series temporales en bruto no se cargan.
- **Micrófono (`android.permission.RECORD_AUDIO`)**: Estrictamente opcional. Solo se accede cuando usted cambia explícitamente del Simulador de Banco a la Fusión Dual en Vivo y otorga el permiso. Los fotogramas de audio se transforman en memoria a espectros de frecuencia y se descartan inmediatamente.

## 3. Funciones Pro Opcionales (Google Play Billing, Firebase AI Logic y Cloud Sync)
- **Google Play Billing**: Las suscripciones y los entitlements de compra única son procesados directamente por Google Play. Northfield Software LTD no recopila ni almacena detalles de tarjetas de pago.
- **Escáner de Placa de Motor IA (Pro)**: Cuando selecciona voluntariamente la foto de la placa de un motor y pulsa Escanear Placa, esa imagen y el resumen de picos espectrales actuales se envían mediante TLS cifrado a Google Firebase AI Logic (`gemini-2.5-flash`) exclusivamente para devolver metadatos estructurados de motores/rodamientos y notas de triaje.
- **Inicio de Sesión Opcional con Google y Sincronización Cloud (Pro)**: Estrictamente opcional desde la pestaña IA y Sync. Los perfiles de máquinas, instantáneas FFT guardadas y rodamientos personalizados de los usuarios autenticados se almacenan en una base de datos Cloud Firestore aislada por inquilino (`vibro-rpm` bajo `fleet-04-maani`) accesible únicamente para su cuenta autenticada (`request.auth.uid`).

## 4. Exportación y Eliminación de Datos
Puede exportar su JSON de flota, CSV o informes de inspección PDF en cualquier momento o eliminar inspecciones y máquinas individuales dentro de la aplicación. Para solicitar la eliminación de registros de cuenta sincronizados en la nube, contacte a `maanindersinghsidhu@gmail.com`.
