# Sistema de Gestión Fronteriza (SGF)

Plataforma de microservicios para gestionar procesos fronterizos: usuarios, documentos de identidad, solicitudes de visa, declaraciones de salud, logística, control fronterizo, auditoría y alertas.

```mermaid
flowchart LR
    C[Cliente] --> G[API Gateway<br/>puerto 9090]
    G --> S[Seguridad<br/>auth, audit, alerts]
    G --> N[Negocio<br/>users, identity, visa,<br/>logistics, health, bordercontrol]
    N -->|eventos de Kafka| S
    S --> O[(Oracle)]
    N --> O
```

## Qué demuestra

- **Arquitectura de microservicios:** 11 servicios con descubrimiento mediante Eureka y un API Gateway que centraliza el acceso.
- **Seguridad:** inicio de sesión con JWT, que el gateway valida.
- **Comunicación:** consultas entre servicios con OpenFeign y mensajería asíncrona con Kafka.
- **Persistencia:** Oracle Database, con un usuario por servicio y migraciones con Flyway.
- **Pruebas y trazabilidad:** pruebas unitarias con JUnit 5 y Mockito en los seis servicios de negocio, y registros (logs) de las operaciones.

### Microservicios

| Grupo | Servicio | Qué hace |
|---|---|---|
| Comunicación | `ms-eurekaserver` | Registro y descubrimiento de servicios |
| Comunicación | `ms-gateway` | Punto único de entrada |
| Seguridad | `ms-auth` | Inicio de sesión y tokens |
| Seguridad | `ms-audit` | Registro de los eventos de control fronterizo |
| Seguridad | `ms-alerts` | Alertas a partir de los eventos de control fronterizo |
| Negocio | `ms-users` | Usuarios |
| Negocio | `ms-identity` | Documentos de identidad; consulta a `ms-users` |
| Negocio | `ms-visa` | Solicitudes de visa; consulta los documentos de identidad |
| Negocio | `ms-logistics` | Puestos fronterizos |
| Negocio | `ms-health` | Declaraciones de salud |
| Negocio | `ms-bordercontrol` | Control de cruces; consulta salud y visas, y publica eventos en Kafka |

## Tecnologías

| Tecnología | Uso en el proyecto |
|---|---|
| Java 21, Spring Boot y Maven | Base de los microservicios |
| Spring Cloud Gateway, Eureka y OpenFeign | Entrada, descubrimiento y comunicación entre servicios |
| Oracle Database | Persistencia |
| Apache Kafka | Eventos entre servicios |
| Swagger / OpenAPI | Documentación de la API |
| Docker Compose | Levanta todo el sistema en local |

El equipo usó GitHub para el control de versiones, Trello para planificar las tareas y Postman para probar los endpoints.

## Cómo ejecutarlo

Requisitos: Docker Desktop, Java 21, Maven y Git.

```bash
git clone https://github.com/miguelpastenm-web/acad-gestion-fronteriza.git
cd acad-gestion-fronteriza
cp .env.example .env
```

Completa los tres valores de `.env`. El archivo trae el comando para generar cada uno, y sin ellos Docker Compose se detiene con un aviso. Después levanta el sistema:

```bash
docker compose up --build -d
```

Para verificar los contenedores:

```bash
docker ps
```

Para detener los servicios:

```bash
docker compose down
```

| Acceso | Puerto local |
|---|---|
| API Gateway | 9090 |
| Oracle | 1555 |

Las claves viven solo en `.env`, que no se sube al repositorio. Oracle crea sus usuarios una sola vez, con el `DB_PASS` de ese momento: si vienes de una versión anterior o cambias esa clave, hay que crear la base de nuevo con `docker compose down -v`, que **borra los datos locales**.

Para ejecutar un servicio fuera de Docker, define antes en la terminal `DB_PASS`, si usa la base de datos, y `JWT_SECRET`, si es `ms-auth` o `ms-gateway`. El código ya no trae valores por defecto.

Las claves escritas en las versiones 1.0.0 y 1.0.1 eran de desarrollo local y no deben reutilizarse. Las cuentas para iniciar sesión que crea `ms-auth` son ficticias y están en [`DataInitializer.java`](Seguridad/ms-auth/src/main/java/com/duoc/sgf/ms_auth/config/DataInitializer.java).

## Documentación

La API se explora con Swagger desde el gateway, con el sistema en marcha: `http://localhost:9090/swagger-ui.html`. El menú desplegable permite elegir el microservicio. Los servicios de negocio y seguridad están en la red interna de Docker, así que no se puede entrar a ellos por su propio puerto.

Rutas principales:

```text
/api/v1/auth/**
/api/v1/users/**
/api/v1/identity/**
/api/v1/visas/**
/api/v1/logistics/**
/api/v1/health/**
/api/v1/border-control/**
/api/v1/audit/**
/api/v1/alerts/**
```

## Equipo

Proyecto académico, Ingeniería en Informática, Duoc UC.

Hecho en equipo por **Sebastián Monsalve y Miguel Pasten** (2026).

- **Sebastián Monsalve:** servicios de usuarios, identidad, visas, salud y control fronterizo; clientes Feign, pruebas unitarias de los servicios de negocio, registros (logs), mejoras en los Dockerfiles y documentación.
- **Miguel Pasten:** estructura inicial de los microservicios, gateway, autenticación con JWT, auditoría, alertas y logística; Docker y Docker Compose, mappers y Swagger centralizado.

Los commits de ambos se conservan en el historial.

## Versiones

| Versión | Qué es |
|---|---|
| [v1.0.0](https://github.com/miguelpastenm-web/acad-gestion-fronteriza/releases/tag/v1.0.0) | Proyecto académico en equipo |
| [v1.0.1](https://github.com/miguelpastenm-web/acad-gestion-fronteriza/releases/tag/v1.0.1) | README ordenado, con equipo, versiones y rutas corregidas |
| [v1.1.0](https://github.com/miguelpastenm-web/acad-gestion-fronteriza/releases/tag/v1.1.0) | Contraseñas y clave JWT fuera del código, en un archivo `.env` |
| [v1.1.1](https://github.com/miguelpastenm-web/acad-gestion-fronteriza/releases/tag/v1.1.1) | El inicio de sesión responde 401 si el usuario o la contraseña son incorrectos |

## Próximo paso

Usar en Oracle cuentas con permisos mínimos: hoy cada servicio entra con permisos de administrador (DBA). Está planificado, todavía no implementado.

## Licencia

[MIT](LICENSE)
