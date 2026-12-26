# Documentación del Proyecto — Onclick

Índice central de entregables de **Calidad del Software** (`DIS32/56682/26V06/B1/VP15G/VG002`, Tema 7 · cierre: domingo 3 de enero de 2027).  
**Autores actuales:** Jorge Luis Barón Moreno · Yesid Arroyo Sanchez · Kevin Albeiro Díaz Altamar.

| Carpeta | Entregable (formato de origen) | Descripción | Estado | Pendiente antes del 3 de enero |
|---|---|---|---|---|
| `plantilla/` | [Transactions-template-and-instructions-on-how-to-create-your-article-formatted (4).docx](plantilla/Transactions-template-and-instructions-on-how-to-create-your-article-formatted%20(4).docx) | Plantilla oficial Word IEEE de la universidad | **Listo** | — |
| `base-de-datos/` | [diccionario-datos-onclick.xlsx](base-de-datos/diccionario-datos-onclick.xlsx) | Libro Excel (Resumen, Columnas, Relaciones FK, Índices) | **Listo** | — |
| `base-de-datos/` | [esquema-onclick-estructura.sql](base-de-datos/esquema-onclick-estructura.sql) | DDL solo estructura MySQL 8 (sin datos ni credenciales) | **Listo** | — |
| `base-de-datos/` | [diagrama-er-onclick.png](base-de-datos/diagrama-er-onclick.png) | Diagrama ER en alta resolución *(fuente SVG en `fuentes/`)* | **Listo** | — |
| `uml/` | [01-casos-de-uso.png](uml/01-casos-de-uso.png) | UML Casos de Uso *(fuente en `fuentes/`)* | **Listo** | — |
| `uml/` | [02-clases.png](uml/02-clases.png) | UML Clases Laravel + Android *(fuente en `fuentes/`)* | **Listo** | — |
| `uml/` | [03-secuencia.png](uml/03-secuencia.png) | UML Secuencia 2FA OTP / GAS / API *(fuente en `fuentes/`)* | **Listo** | — |
| `uml/` | [04-despliegue-arquitectura.png](uml/04-despliegue-arquitectura.png) | UML Despliegue Render + Aiven + GAS + APK *(fuente en `fuentes/`)* | **Listo** | — |
| `uml/` | [diagramas-uml-onclick.pdf](uml/diagramas-uml-onclick.pdf) | Consolidado PDF imprimible con los 4 diagramas UML | **Listo** | — |
| `calidad/` | [matrices-calidad-iso-sonar.xlsx](calidad/matrices-calidad-iso-sonar.xlsx) | Matrices ISO/IEC 25010, ISO/IEC 27001 y hallazgos SonarQube | **Borrador** | Completar Coverage/Bugs/Code Smells/Comentarios desde export oficial |
| `calidad/` | [reporte-calidad-sonar-iso.docx](calidad/reporte-calidad-sonar-iso.docx) | Informe ejecutivo Word de calidad, SonarQube PR #1 y política de comentarios | **Borrador** | Adjuntar capturas/PDF en `evidencias-sonar/` |
| `pruebas/` | [plan-y-casos-de-prueba.xlsx](pruebas/plan-y-casos-de-prueba.xlsx) | Plan de pruebas ISO/IEC 29119 y verificación de endpoints | **Borrador** | Agregar capturas manuales (móvil, Android, `desktop/`) |
| `pruebas/` | [informe-pruebas-y-bug-r8.docx](pruebas/informe-pruebas-y-bug-r8.docx) | Informe Word de pruebas y resolución del bug R8 (AGP 9.5.3) | **Listo** | Adjuntar capturas en `capturas/` |
| `ieee/` | [articulo-onclick-borrador.docx](ieee/articulo-onclick-borrador.docx) | Borrador del artículo IEEE en Word (doble columna, 4 figuras PNG embebidas) | **Borrador** | Completar afiliación, correo de Kevin, métricas Sonar y exportar PDF final |

> **Nota:** Esta carpeta (`docs/`) está excluida de la imagen Docker en `.dockerignore`, por lo que no afecta el despliegue en Render.
