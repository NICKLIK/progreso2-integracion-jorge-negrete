# Progreso 2 - Integración de Sistemas

## 1. Nombre del estudiante

Jorge Negrete

## 2. Descripción breve de la solución

Este proyecto implementa una solución mínima de integración para la organización Salud360. La aplicación permite registrar solicitudes de citas médicas mediante una API REST, validar los datos recibidos, orquestar el flujo de integración con Apache Camel, enviar mensajes a RabbitMQ y generar un archivo CSV para un sistema legado de auditoría.

La solución integra los siguientes sistemas:

* Sistema de Agenda Médica.
* Sistema de Facturación.
* Sistema de Notificaciones.
* Sistema de Analítica.
* Sistema Legado de Auditoría.

Cuando una cita médica válida es registrada, el sistema realiza tres acciones principales:

1. Envía un comando de facturación a una cola RabbitMQ.
2. Publica un evento de cita confirmada para notificaciones y analítica.
3. Registra la cita en un archivo CSV para auditoría.

Si la solicitud contiene datos inválidos, no se procesa como cita válida y se registra el motivo del rechazo en un archivo de errores.

## 3. Tecnologías utilizadas

* Java 17.
* Spring Boot.
* Apache Camel.
* RabbitMQ.
* Docker Compose.
* Maven.
* PowerShell / Postman para pruebas.
* GitHub.

## 4. Instrucciones para levantar RabbitMQ

Desde la raíz del proyecto ejecutar:

```bash
docker compose up -d
```

Luego ingresar a la consola de administración de RabbitMQ:

```text
http://localhost:15672
```

Credenciales:

```text
Usuario: guest
Contraseña: guest
```

Para verificar que RabbitMQ está funcionando, ejecutar:

```bash
docker ps
```

Debe aparecer un contenedor llamado:

```text
rabbitmq-progreso2
```

## 5. Instrucciones para ejecutar la aplicación

Desde la raíz del proyecto ejecutar:

```bash
mvn spring-boot:run
```

La aplicación se ejecuta en:

```text
http://localhost:8082
```

Se utiliza el puerto `8082` porque el puerto `8080` puede estar ocupado por otro proceso local.

## 6. Endpoint disponible

```text
POST /api/citas
```

URL completa:

```text
http://localhost:8082/api/citas
```

Este endpoint permite registrar una solicitud de cita médica. Si los datos son válidos, inicia el flujo de integración. Si los datos son inválidos, responde con error controlado y registra el rechazo.

## 7. Ejemplo de request válido

```json
{
  "idCita": "CITA-1001",
  "paciente": "Ana Torres",
  "correo": "ana.torres@email.com",
  "especialidad": "Cardiologia",
  "fechaCita": "2026-06-15",
  "sede": "Centro Norte",
  "valor": 45.50
}
```

Respuesta esperada:

```json
{
  "estado": "ACEPTADA",
  "mensaje": "Cita registrada e integración iniciada correctamente",
  "idCita": "CITA-1001"
}
```

## 8. Ejemplo de request inválido

```json
{
  "idCita": "",
  "paciente": "",
  "correo": "ana.torres@email.com",
  "especialidad": "Cardiologia",
  "fechaCita": "",
  "sede": "Centro Norte",
  "valor": 0
}
```

Respuesta esperada:

```json
{
  "estado": "RECHAZADA",
  "mensaje": "La solicitud de cita contiene datos inválidos",
  "errores": [
    "idCita es obligatorio",
    "paciente es obligatorio",
    "fechaCita es obligatoria",
    "valor debe ser mayor a 0"
  ]
}
```

## 9. Explicación breve de patrones y manejo de errores

### Point-to-Point

El patrón Point-to-Point se aplica en la integración con el sistema de facturación.

Cuando se registra una cita válida, la solución envía un comando de facturación a la cola:

```text
billing.queue
```

El mensaje enviado contiene los datos necesarios para generar la orden de cobro:

```json
{
  "idCita": "CITA-1001",
  "paciente": "Ana Torres",
  "especialidad": "Cardiologia",
  "valor": 45.50,
  "tipoMensaje": "COMANDO_FACTURAR_CITA"
}
```

Este patrón es adecuado porque la solicitud de facturación debe ser procesada una sola vez por un único consumidor. Si varios consumidores procesaran el mismo comando, podrían generarse cobros duplicados.

### Publish/Subscribe

El patrón Publish/Subscribe se aplica en la distribución del evento de cita confirmada.

La solución publica el evento en el exchange:

```text
appointments.events
```

Este evento se distribuye a las siguientes colas:

```text
notifications.queue
analytics.queue
```

El evento contiene información de la cita confirmada:

```json
{
  "idCita": "CITA-1001",
  "paciente": "Ana Torres",
  "correo": "ana.torres@email.com",
  "especialidad": "Cardiologia",
  "fechaCita": "2026-06-15",
  "sede": "Centro Norte",
  "tipoEvento": "CITA_CONFIRMADA"
}
```

Este patrón es adecuado porque varios sistemas deben enterarse del mismo hecho. El sistema de notificaciones debe enviar mensajes al paciente y el sistema de analítica debe alimentar indicadores operativos.

### Transferencia de archivos

La transferencia de archivos se aplica en la integración con el sistema legado de auditoría.

Este sistema no cuenta con API ni conexión directa a RabbitMQ, por lo que la solución genera el archivo:

```text
data/outbox/auditoria-citas.csv
```

Cada cita válida procesada agrega una línea al archivo CSV con el siguiente formato:

```csv
idCita,paciente,correo,especialidad,fechaCita,sede,valor
CITA-1001,Ana Torres,ana.torres@email.com,Cardiologia,2026-06-15,Centro Norte,45.50
```

Este mecanismo permite integrar un sistema legado sin modificarlo directamente.

### Manejo de errores

Las solicitudes inválidas no son procesadas como citas válidas.

Cuando una solicitud llega con campos obligatorios vacíos o con un valor no permitido, la API responde con error controlado y registra la causa del rechazo en:

```text
data/errors/citas-rechazadas.log
```

Cada registro incluye:

* Fecha y hora del error.
* idCita, si existe.
* Motivo del rechazo.
* Payload recibido.

También se contempla el registro de errores técnicos durante el procesamiento de las rutas de integración.

## 10. Evidencia esperada para verificar el funcionamiento

Para comprobar el funcionamiento de la solución se deben capturar evidencias de:

1. Aplicación Spring Boot ejecutándose correctamente.
2. Request válido enviado al endpoint `POST /api/citas`.
3. Respuesta exitosa de la API.
4. Mensaje generado en la cola `billing.queue`.
5. Evento distribuido a `notifications.queue`.
6. Evento distribuido a `analytics.queue`.
7. Archivo CSV generado en `data/outbox/auditoria-citas.csv`.
8. Registro de error en `data/errors/citas-rechazadas.log` ante una solicitud inválida.

Las capturas se almacenan en la carpeta:

```text
docs/capturas/
```

## Flujo general de la solución

```text
Cliente / PowerShell / Postman
        |
        v
API REST POST /api/citas
        |
        v
Validación de datos
        |
        |--- Si es inválido ---> data/errors/citas-rechazadas.log
        |
        v
Apache Camel
        |
        |--- Point-to-Point ---> billing.queue
        |
        |--- Publish/Subscribe ---> appointments.events
        |                              |--- notifications.queue
        |                              |--- analytics.queue
        |
        |--- CSV ---> data/outbox/auditoria-citas.csv
```

## Comando de prueba válido con PowerShell

```powershell
$json = @'
{
  "idCita": "CITA-1001",
  "paciente": "Ana Torres",
  "correo": "ana.torres@email.com",
  "especialidad": "Cardiologia",
  "fechaCita": "2026-06-15",
  "sede": "Centro Norte",
  "valor": 45.50
}
'@

Invoke-WebRequest `
  -Uri "http://localhost:8082/api/citas" `
  -Method POST `
  -ContentType "application/json" `
  -Body $json
```

## Comando de prueba inválido con PowerShell

```powershell
$jsonInvalido = @'
{
  "idCita": "",
  "paciente": "",
  "correo": "ana.torres@email.com",
  "especialidad": "Cardiologia",
  "fechaCita": "",
  "sede": "Centro Norte",
  "valor": 0
}
'@

Invoke-WebRequest `
  -Uri "http://localhost:8082/api/citas" `
  -Method POST `
  -ContentType "application/json" `
  -Body $jsonInvalido
```

## Estructura del proyecto

```text
progreso2-integracion-jorge-negrete/
│
├── README.md
├── docker-compose.yml
├── pom.xml
│
├── src/
│   └── main/
│       ├── java/
│       │   └── edu/udla/integracion/progreso2/
│       │       ├── Progreso2Application.java
│       │       ├── config/
│       │       │   └── RabbitMQConfig.java
│       │       ├── controller/
│       │       │   └── CitaController.java
│       │       ├── model/
│       │       │   └── CitaRequest.java
│       │       ├── routes/
│       │       │   └── CitaIntegrationRoute.java
│       │       └── service/
│       │           └── CitaValidationService.java
│       │
│       └── resources/
│           └── application.properties
│
├── data/
│   ├── outbox/
│   │   └── auditoria-citas.csv
│   └── errors/
│       └── citas-rechazadas.log
│
└── docs/
    └── capturas/
```
