# Amuleto de Conservación

Plugin para **Paper 26.3**. Agrega un amuleto que protege el inventario y la experiencia del jugador si muere en el End.

## Cómo funciona

- El amuleto es un corazón del mar llamado **Amuleto de Conservación**.
- Tiene que estar en el inventario normal o en la hotbar.
- Solo se activa si el jugador muere en **The End**.
- Al activarse, consume el amuleto y guarda los objetos, la armadura, la mano secundaria y la experiencia.
- El jugador reaparece normalmente y recupera lo que llevaba.
- No cambia la regla global `keepInventory`.
- No funciona si el amuleto está en una mochila, en el cofre de Ender o en otro contenedor.
- Por defecto, cada jugador solo puede tener un amuleto en su inventario. Esta regla se puede desactivar en `plugins/AmuletoConservacion/config.yml`.
- El mensaje que aparece cuando se activa el amuleto también se puede editar en `messages.activation`, usando códigos de color con `&`.

## Descargar e instalar

1. Descargá el archivo **amuleto-conservacion.jar** desde [Releases](https://github.com/EAdam3056/keepinventory-item/releases/latest).
2. Subilo a la carpeta `plugins` del servidor.
3. Reiniciá el servidor.

No hace falta instalar nada en el cliente.

## Comando

Entregar un amuleto:

```
/amuleto give <jugador>
```

Requiere el permiso `amuleto.admin` (por defecto, operadores).

## Compatibilidad

Hecho para **Paper 26.3**. El plugin también contempla la interacción con GraveDiggerX: cuando se activa el amuleto, vacía temporalmente el inventario antes de que ese plugin procese la muerte y lo restaura al reaparecer.

Como con cualquier combinación de plugins que intervienen en la muerte o el respawn, conviene probarlo en un servidor de prueba antes de instalarlo en un servidor importante.

## Compilar desde el código fuente

Requisitos: **JDK 25** y **Maven**.

Desde la carpeta del proyecto:

```bash
mvn clean package
```

El JAR se genera en `target/`.

## Actualizaciones

El plugin consulta las publicaciones de GitHub al iniciar. Si encuentra una versión más nueva con el archivo `amuleto-conservacion.jar`, la descarga en `plugins/update`. Paper la instala al reiniciar el servidor.

---

[Ver código fuente](https://github.com/EAdam3056/keepinventory-item) · [Descargar última versión](https://github.com/EAdam3056/keepinventory-item/releases/latest)
