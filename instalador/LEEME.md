# Instalador de LALCEC para Windows

Objetivo: instalar LALCEC en la PC de Secretaría (servidor) y en la notebook del Consultorio (cliente)
**sin VS Code, sin git y sin instalar Java aparte**.

## Qué contiene el instalador (`LALCEC-Setup-<versión>.exe`)

| Archivo | Para qué |
|---|---|
| `LALCEC.exe` | El programa. Es el mismo `myapp.jar` envuelto con **Launch4j** para que se abra con doble clic. |
| `jre\` | **Java 8 de 32 bits** (Eclipse Temurin). Va dentro de la carpeta del programa: no hace falta instalar Java y no interfiere con otro Java que tenga la PC. Funciona en Windows 7 de 32 bits y en Windows 8.1 de 64 bits. |
| `sql\` | Los scripts de la base (`schema.sql`, etc.), para la PC servidor. |

Se instala en `C:\Program Files\LALCEC` (en Windows de 64 bits: `C:\Program Files (x86)\LALCEC`) y crea en el
menú Inicio: **LALCEC**, **Configurar conexión (servidor o cliente)**, **Carpeta de configuración y logs**,
**Scripts SQL de la base** y **Desinstalar**.

**No contiene contraseñas.** La conexión se configura en cada PC la primera vez que se abre el programa.

## Primer arranque: ¿servidor o cliente?

Si no existe `db.properties`, el programa muestra la pantalla **Configuración inicial**:

- **SERVIDOR** (PC de Secretaría, tiene MySQL 5.7): se conecta a `localhost`. La pantalla muestra la **IP de esta
  PC**, que es la que hay que escribir en el cliente.
- **CLIENTE** (notebook del Consultorio): se escribe la **IP del servidor**.

En los dos casos se completan usuario y contraseña de MySQL. **Probar conexión** revisa, en este orden:
1. que el puerto responda (si no: MySQL apagado, IP equivocada, firewall o red);
2. que usuario y contraseña sean correctos y que la base tenga las tablas (si no: hay que correr `schema.sql`).

Al guardar se crea `db.properties` en **`%APPDATA%\LALCEC`** (por ejemplo
`C:\Users\Secretaria\AppData\Roaming\LALCEC`), junto con la carpeta `logs`. Se usa esa carpeta porque Windows no
deja escribir en "Program Files" a un usuario común. Para cambiar la configuración más adelante: menú
**Configuración → Conexión con el servidor…** dentro del programa, o el acceso directo
**Configurar conexión** del menú Inicio.

> La contraseña queda en texto plano en ese `db.properties` (igual que en la v1.1), pero **solo en esa PC**,
> dentro de la carpeta del usuario de Windows. Usar un usuario de MySQL propio de cada PC, con permisos
> solo sobre `lalcec_db` (ver CONTEXTO, sección "un usuario por nodo").

## Opción del instalador para la PC servidor: Firewall

La casilla *"Solo PC SERVIDOR: permitir conexiones a MySQL (puerto 3306) desde la red local"* (desmarcada por
defecto) agrega una regla al Firewall de Windows que acepta el puerto 3306 **solo desde la subred local**.
Al desinstalar se borra la regla. En la notebook (cliente) dejarla desmarcada.

## Cómo conseguir el instalador (sin VS Code ni git)

Lo arma GitHub automáticamente con el workflow `.github/workflows/instalador.yml`:

1. Entrar a GitHub → repositorio → pestaña **Actions** → **Instalador Windows**.
2. Abrir la última ejecución en verde (se dispara sola al subir cambios a `main` o a una rama `claude/instalador-*`;
   también se puede lanzar con **Run workflow**).
3. Abajo, en **Artifacts**, descargar **LALCEC-Setup** (es un .zip con el `.exe` adentro; se guarda 30 días).
4. Copiarlo a la PC (pendrive o carpeta compartida) y ejecutarlo.

## Generarlo a mano en una PC con Windows (opcional)

Requiere JDK 8+ y Maven, e [Inno Setup](https://jrsoftware.org/isinfo.php).

```bat
mvn -P instalador package
rem Descomprimir un JRE 8 x86 de Temurin en instalador\dist\jre
copy target\LALCEC.exe instalador\dist\
mkdir instalador\dist\sql & copy sql\*.sql instalador\dist\sql\
"C:\Program Files (x86)\Inno Setup 6\ISCC.exe" instalador\lalcec.iss
rem Resultado: instalador\salida\LALCEC-Setup-1.1.exe
```

## Lo que el instalador NO hace (todavía)

- **No instala MySQL 5.7** en la PC servidor ni carga `schema.sql`: eso sigue siendo manual (una sola vez).
- No crea el usuario de MySQL (`CREATE USER ... GRANT ...`).
- No actualiza solo: para una versión nueva se descarga el nuevo instalador y se ejecuta encima
  (conserva `db.properties` y los logs).
