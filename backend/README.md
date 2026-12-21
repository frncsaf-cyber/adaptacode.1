# AdaptaCode Backend (Spring Boot + MySQL 8)

API REST de AdaptaCode con Spring Boot 3, Spring Security (JWT), Flyway, MySQL 8 y Tutor Híbrido.

## Requisitos
- **MySQL Server 8.0+** (ya detectado en tu equipo: `MySQL Server 8.4`)
- **Java JDK 21** y **Maven 3.9+** *(o Docker)*

## Ejecución local con MySQL

1. Asegúrate de que el servicio **MySQL 8** esté iniciado y crea un archivo `.env` o define las variables de entorno basadas en `.env.example`:
   ```powershell
   $env:DB_USERNAME="root"
   $env:DB_PASSWORD="tu_password_mysql"
   ```
2. Al arrancar la aplicación, **Flyway** creará automáticamente la base de datos `adaptacode` y las tablas (`V1__schema.sql`), y el inicializador sembrará los usuarios demo, el curso inicial y los 18 ejercicios:
   ```powershell
   mvn spring-boot:run
   ```
3. Documentación interactiva Swagger UI disponible en:
   `http://localhost:8080/swagger-ui.html`

> Si prefieres cargar la base de datos manualmente desde **MySQL Workbench 8.0 CE**, puedes ejecutar primero `docs/schema.sql` y luego `docs/seed.sql`.
