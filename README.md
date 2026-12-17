# SyncPass - Backend

Backend del proyecto SyncPass, una app para registrar asistencia a talleres comunitarios con código QR y validación GPS, que funciona sin internet y sincroniza después.

Son 4 microservicios en Spring Boot 3 (Java 17) que comparten una base de datos PostgreSQL en Neon (esquema syncpass).

## Microservicios

| Servicio | Puerto | Qué hace |
| --- | --- | --- |
| ms-usuarios | 8081 | Registro, login con JWT y gestión de alumnos |
| ms-actividades | 8082 | Proyectos, actividades, voluntarios, inscripciones y catálogo para sincronizar |
| ms-asistencias | 8083 | Emisión de QR, registro de asistencias por lote y validación GPS |
| ms-encuestas | 8084 | Encuestas de satisfacción por lote y promedios |

Cada servicio tiene la misma estructura: controller, dto, service, repository y config.

## Cómo ejecutarlo

Requisitos: JDK 17 o superior, Maven (o IntelliJ IDEA) e internet para conectarse a Neon.

**Con IntelliJ:** abrir la carpeta del proyecto y ejecutar la clase cl.syncpass.Application de cada uno de los 4 servicios.

**Con PowerShell:**

powershell -ExecutionPolicy Bypass -File .\iniciar.ps1

Para comprobar que están arriba: http://localhost:8082/api/actividades debe responder 401 (pide token).

La conexión a la base y el secreto JWT están en src/main/resources/application.yml de cada servicio. El JWT_SECRET tiene que ser el mismo en los cuatro.

## Roles

- **DOCENTE:** crea proyectos, actividades y alumnos, asigna voluntarios y cambia el estado de las actividades.
- **ALUMNO:** voluntario que pasa lista en las actividades que tiene asignadas.
- **ASISTENTE:** participante que se registra, se inscribe, genera su QR y responde la encuesta.

## Endpoints principales

| Servicio | Método y ruta | Uso |
| --- | --- | --- |
| usuarios | POST /api/auth/registro | Crear cuenta de asistente |
| usuarios | POST /api/auth/login | Iniciar sesión (devuelve el token) |
| usuarios | GET/POST /api/usuarios/alumnos | Listar y crear alumnos (docente) |
| actividades | POST /api/proyectos, POST /api/actividades | Crear proyecto y actividad |
| actividades | PUT /api/actividades/{id}/estado | Cambiar estado (cancelar = borrado lógico) |
| actividades | POST /api/actividades/{id}/voluntarios | Asignar alumno a una actividad |
| actividades | POST /api/actividades/{id}/inscripciones | Inscribirse |
| actividades | GET /api/catalogo/sync?desde= | Descargar catálogo para trabajar offline |
| asistencias | POST /api/qr | Generar el QR de una inscripción |
| asistencias | GET /api/qr/cache/{actividadId} | Hashes de QR para validar sin internet |
| asistencias | POST /api/asistencias/sync | Subir asistencias por lote |
| encuestas | POST /api/encuestas/sync | Subir encuestas por lote |
| encuestas | GET /api/encuestas/resumen?actividadId= | Promedios de una actividad |

Las rutas /sync reciben {"registros": [...]} con hasta 100 elementos. Cada registro trae su propio UUID, así que si se reenvía no se duplica (responde YA_REGISTRADA).

En pruebas.http hay ejemplos de todas las peticiones.

## Usuarios de prueba

Contraseña para los tres: SyncPassDemo2026!

- docente@syncpass.example
- alumno@syncpass.example
- asistente@syncpass.example
