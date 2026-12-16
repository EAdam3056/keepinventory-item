# Amuleto de Conservación

Plugin para **Paper 26.3**. Agrega un amuleto que protege el inventario y la experiencia del jugador si muere en el End.

## Cómo funciona

- El amuleto usa un corazón del mar con nombre, lore, modelo y brillo configurables desde `plugins/AmuletoConservacion/config.yml`.
- Tiene que estar en el inventario normal o en la hotbar.
- Solo se activa si el jugador muere en **The End**.
- Al activarse, consume el amuleto y guarda los objetos, la armadura, la mano secundaria y la experiencia.
- El jugador reaparece normalmente y recupera lo que llevaba.
- No cambia la regla global `keepInventory`.
- No funciona si el amuleto está en una mochila, en el cofre de Ender o en otro contenedor.
- La cantidad máxima de amuletos por jugador se configura en `plugins/AmuletoConservacion/config.yml` con `max-amulets-per-player` (1, 2, 3, etc.). El valor `0` permite una cantidad ilimitada.
- El nombre y el lore admiten MiniMessage (gradientes y formato); `item.item-model` configura el modelo y `item.glow` activa o desactiva el brillo. El material también se puede cambiar en `item.material`.
- El mensaje que aparece cuando se activa el amuleto también se puede editar en `messages.activation`, usando códigos de color con `&`.

## Descargar e instalar

1. Descargá el archivo **amuleto-conservacion.jar** desde [Releases](https://github.com/EAdam3056/keepinventory-item/releases/latest).
2. Subilo a la carpeta `plugins` del servidor.
3. Reiniciá el servidor.

No hace falta instalar nada en el cliente.

## Comandos

- `/amuleto give <jugador>`: entrega un amuleto.
- `/amuleto update`: comprueba GitHub y descarga la última versión disponible en segundo plano. Paper la instala al reiniciar.

Requieren el permiso `amuleto.admin` (por defecto, operadores).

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

Al iniciar, el plugin consulta las publicaciones de GitHub. Si encuentra una versión más nueva con el archivo `amuleto-conservacion.jar`, avisa a los administradores conectados. Ejecutá `/amuleto update` para descargarla sin apagar el servidor. El archivo queda en `plugins/update` y Paper la instala al reiniciar. No se intenta recargar el plugin en caliente.

---

[Ver código fuente](https://github.com/EAdam3056/keepinventory-item) · [Descargar última versión](https://github.com/EAdam3056/keepinventory-item/releases/latest)
