# medical-register-management

Sistema de gestión clínica de escritorio para el consultorio de LALCEC (Olavarría).
Java 8 + Swing + MySQL 5.7 (JDBC, Connector/J 5.1.49), arquitectura cliente-servidor de 2 capas en LAN, patrón MVC + DAO.

## Estructura
- `sql/schema.sql` – DDL de MySQL 5.7 y especialidades iniciales.
- `sql/vaciar_base_de_datos.sql` – borra TODOS los datos de todas las tablas y reinicia los contadores (solo desarrollo).
- `sql/datos_equipo_medico.sql` – carga el equipo médico de LALCEC (según la imagen oficial) y pacientes ficticios de prueba.
- `com.lalcec.model` – POJOs (`Persona`, `Paciente`, `Consulta`, `ConsultaGinecologia`, ...).
- `com.lalcec.dao` – `ConexionDB` (pool de conexiones HikariCP), `Transaccion` (commit/rollback), `PacienteDAO`, `ConsultaDAO` (transacción con clave primaria compartida), `MaestrosDAO`.
- `com.lalcec.controller.Async` – ejecuta las consultas a la BD en `SwingWorker` y muestra los errores de forma comprensible.
- `com.lalcec.util` – `MensajesError` (traduce errores técnicos), `Registro` (archivo de log), `Rutas` (carpeta de datos), `Version`.
- `com.lalcec.config` – `ConfiguracionConexion` (lee/escribe `db.properties`) y `VerificadorConexion` (prueba la conexión).
- `com.lalcec.view` – ventanas Swing: búsqueda, alta/edición de pacientes, historia clínica, nueva consulta y configuración (servidor/cliente).
- `instalador/` – script de Inno Setup y guía; `.github/workflows/instalador.yml` genera el instalador en GitHub.

## Puesta en marcha
1. En el servidor: ejecutar `sql/schema.sql` (y, para pruebas, `sql/datos_equipo_medico.sql`) y crear un usuario de BD para la app.
   Los DNI del equipo médico son provisorios (`PEND-<matrícula>`): reemplazarlos por los reales (ver el encabezado del script).
2. **Con instalador (recomendado para las PC de LALCEC):** descargar `LALCEC-Setup` desde la pestaña *Actions* de
   GitHub e instalarlo. Al abrirlo por primera vez pregunta si la PC es **servidor** o **cliente** y guarda la
   conexión en `%APPDATA%\LALCEC\db.properties`. Ver [instalador/LEEME.md](instalador/LEEME.md).
3. **Desde el código (desarrollo):** si hay un `db.properties` en la carpeta desde donde se ejecuta, se usa ese
   (igual que antes). Si no, se abre la misma pantalla de configuración y el archivo se guarda en
   `%APPDATA%\LALCEC` (Windows) o `~/.lalcec` (Linux). También se pueden definir `DB_URL`, `DB_USER`, `DB_PASSWORD`.
   Claves de `db.properties`: `db.url`, `db.user`, `db.password` (la pantalla agrega `app.modo`, `db.host`,
   `db.puerto`, `db.base`). Compilar y ejecutar:

```bash
mvn package
java -jar target/myapp.jar
```

## Novedades de la v1.1 (estabilización)
- **Pool de conexiones** (HikariCP 4.0.3, la última versión para Java 8): cada operación usa su propia conexión y la
  devuelve al terminar. Reemplaza a la conexión única compartida entre hilos de la v1.0.
- **Reconexión automática:** si el servidor se reinicia o se corta la red, el programa vuelve a conectarse solo
  cuando el servidor está disponible. Al buscar o listar sin conexión aparece un aviso con el botón **Reintentar**.
- **Mensajes claros:** DNI repetido, servidor apagado, usuario/clave incorrectos, base inexistente, falta de permisos,
  dato demasiado largo o borrado bloqueado por datos asociados. El detalle técnico va al log, no a la pantalla.
- **Archivo de log:** carpeta `logs/` junto a `db.properties` (`lalcec-0.log` es el más nuevo; 5 archivos de 1 MB
  como máximo). Registra el inicio (versión, Java, 32/64 bits, sistema operativo) y los errores. No guarda contraseñas.
- **Timeouts de red:** `connectTimeout=5000`, `socketTimeout=30000` y `tcpKeepAlive=true`. Sin servidor, una operación
  avisa en ~1 s (servidor apagado) o como máximo ~8 s (red cortada).
- **Hora del servidor:** la fecha y hora de cada consulta la pone MySQL con `NOW()`, no el reloj de la PC cliente.
  Por eso **la PC servidor debe tener bien la fecha, la hora y la zona horaria (Argentina)**.

## Pendiente (según el documento del proyecto)
Gestión de turnos (Fase 2), carga de médicos/obras sociales desde la UI, y edición de `antecedentes_ginecologicos`.
