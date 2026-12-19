# ESPPJ — Sistema de reportes

Aplicación de escritorio desarrollada en **Java y JavaFX**, con almacenamiento local en **SQLite**. Permite administrar personal, proveedores, inventarios y patrimonio; registrar órdenes de compra, órdenes de servicio y PECOSA; controlar Caja Chica y Encargos Internos; y generar reportes PDF y Excel.

## 1. Funcionalidades

| Módulo | Funciones principales |
| --- | --- |
| Acceso | Inicio de sesión y cambio de credenciales. |
| Dashboard | Consulta de documentos del periodo, alertas de inventario, exportaciones y copias de seguridad. |
| Personal | Registro, búsqueda y edición de personas, documentos, cargos y oficinas. |
| Proveedores | Administración de documentos de identificación, razón social y datos de contacto. |
| Inventario de artículos | Administración de artículos, unidades de medida, precios y existencias. |
| Banda Sinfónica | Registro de cantidades, instrumentos y observaciones. |
| Patrimonio | Bienes por oficina, importación desde Excel, traslados y fichas de asignación. |
| Órdenes de compra | Registro de compras, detalle de artículos, comprobantes, importes y actualización de stock. |
| Órdenes de servicio | Registro de prestaciones, comprobantes, presupuestos e importes. |
| PECOSA | Destinatarios, cantidades solicitadas y despachadas, valorización y salida de artículos. |
| Caja Chica | Periodos, gastos, declaraciones juradas, reposiciones, cierre y reportes. |
| Encargos Internos | Fondos por responsable y actividad, gastos, declaraciones juradas y rendiciones. |
| Periodos y reportes | Organización documental por periodo y generación de PDF y Excel. |

## 2. Versiones y dependencias

Las versiones siguientes corresponden a **la configuración de esta entrega**. Las bibliotecas y los complementos se declaran en [pom.xml](pom.xml); las versiones del wrapper se configuran en [maven-wrapper.properties](.mvn/wrapper/maven-wrapper.properties).

### Aplicación y herramientas

| Componente | Versión o configuración |
| --- | --- |
| Aplicación | `1.0-SNAPSHOT` |
| Grupo Maven | `org.eesppj` |
| Artefacto Maven | `SistemaReportesApp` |
| Java de destino | **Java 20**, mediante `<release>20</release>` en el compilador Maven. |
| JDK recomendado para esta entrega | **JDK 21**; también puede utilizarse JDK 20. |
| Apache Maven mediante wrapper | **3.8.5** |
| Maven Wrapper | **3.1.0** |
| Codificación de fuentes | **UTF-8** |
| Persistencia | Archivo local `sistema_reportes.db`, mediante SQLite JDBC. |

`SNAPSHOT` identifica una versión de desarrollo; no representa por sí mismo una publicación estable etiquetada en GitHub.

### Bibliotecas declaradas

| Biblioteca | Artefacto o componentes | Versión | Uso |
| --- | --- | --- | --- |
| JavaFX | `javafx-controls`, `javafx-fxml` | **20.0.1** | Interfaz y carga de pantallas FXML. |
| SQLite JDBC | `org.xerial:sqlite-jdbc` | **3.42.0.0** | Acceso al motor SQLite local. |
| JasperReports | `net.sf.jasperreports:jasperreports` | **6.20.5** | Reportes PDF con plantillas JRXML. |
| Apache POI | `poi`, `poi-ooxml` | **5.2.3** | Lectura y escritura de Excel. |
| Log4j Core | `org.apache.logging.log4j:log4j-core` | **2.18.0** | Infraestructura de registro utilizada por las bibliotecas. |
| AtlantaFX | `io.github.mkpaz:atlantafx-base` | **2.0.1** | Apariencia de la interfaz. |
| Ikonli | `ikonli-javafx`, `ikonli-feather-pack` | **12.3.1** | Iconos de la aplicación. |
| JUnit Jupiter | `junit-jupiter-api`, `junit-jupiter-engine` | **5.10.2** | Dependencias para pruebas, con alcance Maven `test`. |

SQLite JDBC incluye el acceso al motor; no necesitas instalar un servidor de base de datos. La versión del controlador no debe confundirse con una instalación independiente de la herramienta de consola `sqlite3`.

### Complementos de compilación

| Complemento Maven | Versión | Finalidad |
| --- | --- | --- |
| `maven-resources-plugin` | **3.3.1** | Copiar recursos. |
| `maven-jar-plugin` | **3.4.2** | Crear el JAR. |
| `maven-surefire-plugin` | **3.2.5** | Ejecutar pruebas. |
| `maven-compiler-plugin` | **3.13.0** | Compilar las fuentes para Java 20. |
| `javafx-maven-plugin` | **0.0.8** | Ejecutar JavaFX desde Maven. |
| `maven-shade-plugin` | **3.2.4** | Incorporar las dependencias al JAR ejecutable. |

## 3. Requisitos

### Para ejecutar el JAR incluido

- Un entorno de escritorio Windows. Se recomienda Windows 10 u 11 de 64 bits con un JDK de la misma arquitectura.
- **Java 20 o superior**. Para reproducir el entorno recomendado de esta entrega, utiliza **JDK 21**.
- Permiso de lectura y escritura en la carpeta donde se extraiga el proyecto.
- Espacio disponible para la base, reportes y copias de seguridad.
- Un visor PDF y una aplicación compatible con Excel para abrir las exportaciones.

No necesitas instalar Maven, un IDE ni un servidor SQLite para ejecutar el JAR. El funcionamiento habitual con la base local no requiere conexión a Internet.

### Para compilar o modificar el proyecto

- Un **JDK 20 o superior**; se recomienda JDK 21, con `java` y `javac` disponibles.
- La carpeta completa del proyecto, incluidos `pom.xml`, `mvnw.cmd`, `mvnw` y `.mvn/wrapper/`.
- Internet para la primera descarga de Maven y dependencias, o una caché que ya contenga todos los artefactos necesarios.
- Un IDE compatible con Java y Maven, si deseas trabajar con un editor gráfico.

El wrapper descarga la versión configurada de Maven; no es obligatorio instalar Maven por separado. La herramienta **SQLite 3 de consola** es opcional y solo se necesita para importar manualmente el SQL o realizar consultas externas.

### Linux y macOS

El proyecto incluye el script `mvnw`. JavaFX utiliza componentes nativos según el sistema y la arquitectura: para probarlo fuera de Windows, compila en el sistema de destino. La compatibilidad del ejecutable incluido fuera de Windows no se ha validado en esta entrega.

## 4. Configurar Java en Windows

### Comprobar la instalación

Abre PowerShell y ejecuta:

```powershell
java -version
javac -version
```

Ambos comandos deben mostrar una versión compatible. Si vas a utilizar JDK 21, comprueba que los dos indiquen `21` como versión principal. El sufijo concreto, por ejemplo `21.0.x`, depende de tu instalación.

Si `java` funciona y `javac` no existe, comprueba que hayas instalado un **JDK** y que su carpeta `bin` esté en `PATH`.

### Seleccionar el JDK para la terminal actual

Si tu JDK está en `C:\Program Files\Java\jdk-21`, puedes seleccionarlo así:

```powershell
$env:JAVA_HOME = "C:\Program Files\Java\jdk-21"
$env:Path = "$env:JAVA_HOME\bin;$env:Path"
java -version
javac -version
```

Sustituye la ruta por la ubicación real de tu JDK. `JAVA_HOME` apunta a la carpeta del JDK, **sin añadir `\bin`**. Estos cambios solo afectan a la sesión actual de PowerShell.

Desde la raíz del proyecto, comprueba también el Java que utiliza Maven:

```powershell
.\mvnw.cmd -v
```

La salida debe identificar **Apache Maven 3.8.5** y un Java compatible. El wrapper de Windows requiere que `JAVA_HOME` esté configurado correctamente.

## 5. Ejecutar la aplicación

### Opción A: doble clic en Windows

1. Extrae **todo el ZIP** en una carpeta donde puedas escribir.
2. Abre la carpeta `ESPPJ` que contiene `INICIAR.cmd` y `SistemaReportesApp-Integrado.jar`.
3. Mantén `sistema_reportes.db` junto a esos archivos para utilizar los datos simulados incluidos.
4. Haz doble clic en **`INICIAR.cmd`**.
5. Espera a que aparezca la pantalla de acceso.

El iniciador establece su propia carpeta como directorio de trabajo. Primero considera `java` y `JAVA_HOME`; después busca los directorios estándar `jdk-20` y `jdk-21` bajo `%ProgramFiles%\Java`, en ese orden. Por ello, `jdk-21` tiene prioridad si ambos están presentes.

Si necesitas seleccionar explícitamente otra instalación de Java, utiliza la opción B.

### Opción B: PowerShell

En estos ejemplos, `C:\proyectos\ESPPJ` representa la carpeta donde extrajiste el proyecto. Sustitúyela por tu ruta real:

```powershell
Set-Location "C:\proyectos\ESPPJ"
java -jar .\SistemaReportesApp-Integrado.jar
```

También puedes indicar el ejecutable del JDK directamente:

```powershell
& "C:\Program Files\Java\jdk-21\bin\java.exe" -jar .\SistemaReportesApp-Integrado.jar
```

### Opción C: Símbolo del sistema, CMD

```bat
cd /d "C:\proyectos\ESPPJ"
java -jar SistemaReportesApp-Integrado.jar
```

Ejecuta siempre desde la carpeta que contiene la base que deseas utilizar. La aplicación abre `sistema_reportes.db` mediante una ruta relativa al directorio de trabajo; iniciar desde otra ubicación puede abrir o crear una base diferente.

No ejecutes el programa desde la vista interna de un ZIP: necesita una carpeta extraída para guardar sus archivos.

## 6. Primer acceso

La base de demostración incluida contiene esta cuenta:

| Campo | Valor |
| --- | --- |
| Usuario | `admin` |
| Contraseña | `admin123` |

1. Introduce las credenciales en la pantalla de acceso.
2. Pulsa el botón de ingreso y comprueba que aparezca el menú o Dashboard.
3. Antes de utilizar información real, cambia las credenciales desde **Credenciales**.

Estos datos corresponden a la base incluida. Si conservas una base existente con otra cuenta, utiliza las credenciales de esa base.

Al iniciar, la aplicación prepara las tablas y migraciones necesarias. Si no existe la base, SQLite puede crear una nueva; esta inicialización no reconstruye todos los movimientos simulados del ZIP.

## 7. Compilar y ejecutar desde las fuentes

Ejecuta los comandos desde la raíz del proyecto, donde está `pom.xml`.

### Compilar en Windows con PowerShell

```powershell
.\mvnw.cmd clean package
```

### Compilar en Windows con CMD

```bat
mvnw.cmd clean package
```

### Compilar en Linux o macOS

Con `JAVA_HOME` y `PATH` apuntando a un JDK compatible:

```sh
sh mvnw clean package
```

La primera ejecución puede tardar por las descargas. Maven conserva las dependencias en la caché del usuario, normalmente `.m2/repository`. El proceso debe terminar con **`BUILD SUCCESS`**.

### Ejecutar el JAR recién compilado

El JAR principal se genera en:

```text
target/SistemaReportesApp-1.0-SNAPSHOT.jar
```

Desde la raíz del proyecto, en PowerShell:

```powershell
java -jar .\target\SistemaReportesApp-1.0-SNAPSHOT.jar
```

Mantener la raíz como carpeta de trabajo permite utilizar la base situada allí. No cambies a `target/` antes de ejecutar si deseas conservar ese contexto de datos.

Maven Shade incorpora las dependencias y configura como punto de entrada `org.eesppj.sistemareportesapp.MainApp`. Si aparece un archivo con prefijo `original-`, utiliza el JAR principal indicado arriba para ejecutar la distribución con dependencias.

### Actualizar el ejecutable de INICIAR.cmd

Después de una compilación correcta y con la aplicación cerrada:

```powershell
Copy-Item .\target\SistemaReportesApp-1.0-SNAPSHOT.jar .\SistemaReportesApp-Integrado.jar -Force
```

El comando sustituye el JAR de la raíz. Conserva una copia del ejecutable anterior y de los datos antes de actualizar una instalación existente.

`SistemaReportesApp-Integrado.jar` es el nombre de distribución que espera el iniciador; Maven genera inicialmente el nombre asociado al artefacto y su versión.

### Ejecutar con Maven durante el desarrollo

PowerShell:

```powershell
.\mvnw.cmd clean javafx:run
```

Linux o macOS:

```sh
sh mvnw clean javafx:run
```

El complemento JavaFX utiliza `org.eesppj.sistemareportesapp.HelloApplication`, dentro del módulo `org.eesppj.sistemareportesapp`.

Si ya tienes Maven instalado, puedes usar `mvn clean package` o `mvn clean javafx:run`. El wrapper permite utilizar la versión fijada por este proyecto.

## 8. Abrir en IntelliJ IDEA

1. Selecciona **Open** y abre la carpeta del proyecto o su `pom.xml`.
2. Importa como proyecto **Maven**.
3. Configura **Project SDK** con JDK 21 o JDK 20.
4. Configura el JDK de Maven con la misma versión y utiliza el wrapper cuando el IDE lo permita.
5. Espera a que termine la resolución de dependencias.
6. Ejecuta el objetivo Maven `javafx:run`, o compila con `clean package` y ejecuta el JAR generado.
7. Comprueba que el directorio de trabajo sea la raíz del proyecto.

No añadas manualmente una versión de JavaFX diferente de la declarada en Maven. Si faltan clases, recarga el proyecto Maven y comprueba el JDK seleccionado antes de modificar dependencias.

## 9. Estructura del proyecto

```text
ESPPJ/
├── .mvn/wrapper/                         Maven Wrapper
├── licenses/                            Avisos de terceros
├── src/main/
│   ├── java/
│   │   ├── module-info.java              Descriptor del módulo Java
│   │   └── org/eesppj/sistemareportesapp/
│   │       ├── controller/               Controladores de la interfaz
│   │       ├── dao/                      Acceso a datos
│   │       ├── db/                       Inicialización y migraciones
│   │       ├── model/                    Modelos de datos
│   │       ├── service/                  Reportes y operaciones
│   │       ├── ui/                       Componentes de interfaz
│   │       └── util/                     Utilidades de apoyo
│   └── resources/                        FXML, CSS, imágenes, SQL y JRXML
├── .gitignore
├── datos_simulados.sql                   Reconstrucción de la base de ejemplo
├── INICIAR.cmd                          Iniciador para Windows
├── mvnw                                 Wrapper para Linux y macOS
├── mvnw.cmd                             Wrapper para Windows
├── pom.xml                              Configuración y dependencias Maven
├── README.md
├── sistema_reportes.db                  Base SQLite de demostración
└── SistemaReportesApp-Integrado.jar      Ejecutable distribuido
```

`target/` aparece al compilar y contiene archivos generados. No es necesario conservarla para importar las fuentes.

## 10. Datos simulados

La base incluida contiene un escenario ficticio del año **2026**:

| Información | Cantidad inicial |
| --- | ---: |
| Usuarios de demostración | 1 |
| Personas | 12 |
| Proveedores de compras y servicios | 5 |
| Proveedores de Caja Chica | 5 |
| Artículos | 8 |
| Registros de Banda Sinfónica | 5 |
| Bienes patrimoniales | 6 |
| Órdenes de compra | 4 |
| Órdenes de servicio | 3 |
| PECOSA | 4 |
| Periodos documentales | 1, denominado `2026` |
| Periodos de Caja Chica | 2 |
| Gastos de Caja Chica | 4 |
| Reposiciones de Caja Chica | 1 |
| Encargos Internos | 3 |
| Gastos de Encargos Internos | 6 |

Se conservan los catálogos de **54 oficinas** y **37 clasificadores presupuestarios**. Las cantidades cambian a medida que se utiliza el programa.

Los nombres `DEMO`, documentos, proveedores y movimientos son ficticios. No acreditan identidades ni tienen validez para trámites o registros reales.

### Reconstruir la base de demostración

`datos_simulados.sql` contiene el esquema y los datos para reconstruir esta base. Debe importarse en un archivo **nuevo y vacío**, no en una base con información existente.

Con la herramienta `sqlite3` instalada y disponible en `PATH`, ejecuta desde la raíz:

```sh
sqlite3 demo_nueva.db ".read datos_simulados.sql"
sqlite3 demo_nueva.db "PRAGMA integrity_check; PRAGMA foreign_key_check;"
```

La comprobación de integridad debe devolver `ok`; la comprobación de claves foráneas no debe devolver filas.

Para usar la base reconstruida en una instalación de demostración:

1. Cierra la aplicación.
2. Conserva una copia de la carpeta actual y sus reportes.
3. Comprueba que `demo_nueva.db` se haya creado y validado.
4. Renombra la base actual y después asigna el nombre operativo a la nueva.

Ejemplo en PowerShell, si el nombre de respaldo todavía no existe:

```powershell
Rename-Item .\sistema_reportes.db sistema_reportes.respaldo.db
Rename-Item .\demo_nueva.db sistema_reportes.db
```

Si ya existe `sistema_reportes.respaldo.db`, elige otro nombre antes de continuar. Cambiar la base no elimina ni reorganiza los PDF y Excel de prácticas anteriores.

## 11. Base de datos y archivos generados

### Almacenamiento local

La conexión configurada en `DatabaseManager` es:

```text
jdbc:sqlite:sistema_reportes.db
```

Esta versión no necesita un servidor SQL, puerto, usuario de base de datos ni archivo `.env`. El archivo operativo se resuelve desde la carpeta de ejecución.

El usuario y la contraseña de la pantalla de acceso corresponden a cuentas de la aplicación almacenadas en esa base.

### Organización de los archivos

| Ubicación | Contenido |
| --- | --- |
| `sistema_reportes.db` | Registros operativos. |
| `Backups/` | Copias de la base y respaldos de operaciones especiales. |
| `Reportes_PDF/` y `Reportes_Excel/` | Salidas del contexto documental inicial, cuando corresponda. |
| `<periodo>/Reportes_PDF/` | PDF de un periodo con denominación. |
| `<periodo>/Reportes_Excel/` | Excel de un periodo con denominación. |
| `Finanzas/Reportes_PDF/Caja_Chica/` | PDF de Caja Chica. |
| `Finanzas/Reportes_Excel/Caja_Chica/` | Excel de Caja Chica. |
| `Finanzas/Reportes_PDF/Encargos_Internos/` | PDF de Encargos Internos. |
| `Finanzas/Reportes_Excel/Encargos_Internos/` | Excel de Encargos Internos. |

`<periodo>` representa la denominación elegida, por ejemplo `2026`. Las carpetas se crean según las operaciones realizadas; no es necesario que todas existan al extraer el ZIP.

El periodo documental general, los periodos de Caja Chica y los Encargos Internos mantienen sus propios contextos. Comprueba la selección del módulo antes de registrar o consultar documentos.

## 12. Respaldos y actualizaciones

### Crear una copia de seguridad

Desde el Dashboard, utiliza **Copia de seguridad** y revisa la confirmación y la ubicación del archivo generado en `Backups/`.

Para conservar una instalación completa, guarda también sus carpetas de reportes. La copia de la base no incorpora los archivos PDF y Excel externos.

### Trasladar o recuperar una instalación

1. Cierra la aplicación antes de mover o sustituir archivos.
2. Conserva una copia de la instalación que vas a modificar.
3. Copia la base y las carpetas documentales correspondientes al mismo respaldo.
4. Ejecuta desde la carpeta recuperada.
5. Comprueba acceso, periodo y algunos registros antes de continuar trabajando.

No combines bases mediante copias parciales ni sustituyas una base real por la demostración para actualizar el ejecutable.

### Actualizar una instalación existente

1. Guarda la base, los reportes y el ejecutable anterior.
2. Prepara el nuevo JAR en una carpeta separada.
3. Comprueba el funcionamiento utilizando una copia de los datos.
4. Con la aplicación cerrada, sustituye el ejecutable correspondiente.
5. Conserva la base existente cuando deban mantenerse sus registros.
6. Inicia y revisa el resultado de las migraciones y el acceso a la información.

## 13. Pruebas y comprobaciones

El proyecto declara JUnit Jupiter **5.10.2** y Maven Surefire **3.2.5**. Esta entrega no incluye `src/test/`; declarar JUnit no significa que exista una suite automatizada completa.

Para ejecutar las pruebas que se incorporen al proyecto:

```powershell
.\mvnw.cmd test
```

Después de compilar, realiza estas comprobaciones en una copia de demostración:

1. Inicia sesión y consulta Personal, Proveedores e Inventario.
2. Registra una compra y verifica el aumento de existencias una sola vez.
3. Registra una PECOSA y comprueba la cantidad despachada y el stock resultante.
4. Consulta o registra un servicio y revisa sus importes.
5. Revisa fondo, gasto y saldo en Caja Chica y Encargos Internos.
6. Genera un PDF y un Excel; ábrelos y comprueba su contenido.
7. Crea y localiza una copia de seguridad.
8. Cierra y vuelve a iniciar para comprobar la conservación de los registros.

Un resultado `BUILD SUCCESS` confirma la compilación y las fases ejecutadas, pero no verifica por sí solo todos los flujos de la interfaz.

## 14. Solución de problemas

| Problema o mensaje | Qué revisar y cómo continuar |
| --- | --- |
| `java` no se reconoce | Revisa la instalación del JDK y su carpeta `bin` en `PATH`; también puedes utilizar la ruta completa del ejecutable. |
| `javac` no se reconoce | Comprueba que instalaste un JDK y no únicamente un entorno de ejecución. |
| `JAVA_HOME not found` o ruta inválida | Define `JAVA_HOME` con la carpeta del JDK y verifica que contenga `bin/java.exe`. |
| Maven utiliza otro Java | Compara `java -version`, `javac -version` y `.\mvnw.cmd -v`; alinea `JAVA_HOME`, `PATH` y el JDK del IDE. |
| `release version 20 not supported` | Maven está utilizando un JDK anterior a 20. Selecciona JDK 20 o 21 y verifica `.\mvnw.cmd -v`. |
| `UnsupportedClassVersionError` | El Java que ejecuta el JAR es anterior al requerido. Utiliza JDK 21 o un entorno compatible con Java 20. |
| PowerShell no encuentra `mvnw.cmd` | Sitúate en la raíz y utiliza `.\mvnw.cmd clean package`. |
| `Unable to access jarfile` | Comprueba nombre y ubicación del JAR; extrae el ZIP completo. |
| Falla una descarga Maven | Revisa Internet, proxy y acceso al repositorio. El modo `-o` solo funciona si todos los artefactos ya están en caché. |
| Faltan componentes JavaFX, módulos o bibliotecas nativas | Usa el JAR principal con dependencias o `javafx:run`. Revisa Java, sistema y arquitectura; compila en la plataforma de destino cuando corresponda. |
| Aparece otra base o faltan datos | Revisa el directorio de trabajo y su archivo `sistema_reportes.db`. Usa `INICIAR.cmd` o inicia desde la carpeta correcta. |
| No funciona la cuenta de demostración | Comprueba que estás usando la base incluida y que sus credenciales no cambiaron. Una base existente puede contener otra cuenta. |
| Error de escritura, base de solo lectura o fallo al exportar | Comprueba permisos de la carpeta y disponibilidad del archivo de destino. |
| `database is locked` | Cierra otras instancias o herramientas que estén modificando la misma base y vuelve a intentar. |
| Un PDF no aparece en el historial | Revisa periodo, tipo, filtros y existencia física del archivo. |
| El reporte se guarda pero no se abre | Localiza el archivo y comprueba el visor PDF o la aplicación compatible con Excel. |
| Número repetido, stock insuficiente o saldo insuficiente | Comprueba el periodo y el registro original; corrige los datos desde la aplicación antes de volver a guardar. |

Si el problema continúa, ejecuta el JAR desde una terminal y conserva el mensaje completo, el módulo y la operación que lo produjo. No borres la base para intentar resolver un error de Java o de compilación.

## 15. Actualizar el README en GitHub

Coloca este archivo como **`README.md` en la raíz del proyecto**, junto a `pom.xml`, dentro de tu repositorio local. Si el proyecto está en una subcarpeta del repositorio, utiliza la ruta correspondiente al preparar el commit.

Para revisar y publicar únicamente el README desde la raíz del proyecto versionado:

```sh
git status
git diff -- README.md
git add README.md
git diff --cached -- README.md
git commit -m "docs: detallar instalación, versiones y uso del sistema"
git push
```

`git push` necesita que el remoto y la rama de seguimiento estén configurados. Conserva la carpeta `.git` de tu clon cuando reemplaces archivos con el contenido del ZIP.

Antes de publicar otros cambios, revisa los archivos incluidos. Mantén los reportes, respaldos y bases con información real separados de los datos ficticios de esta demostración.

## 16. Licencias

Los avisos de terceros se conservan en `licenses/` y dentro de las dependencias distribuidas. Consulta sus condiciones antes de redistribuir bibliotecas, fuentes u otros recursos.

Este README describe la instalación y el uso del proyecto; no concede una licencia adicional sobre el código ni reemplaza las licencias de sus dependencias.