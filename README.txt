AMULETO DE CONSERVACION - Paper 26.3

ESTADO
Este paquete contiene el codigo fuente del plugin, no un JAR compilado.
Se prepara contra Paper API 26.3.build.277-stable y Java 25.

FUNCIONAMIENTO
- El comando /amuleto give <jugador> entrega el objeto identificable internamente.
- Si el jugador lo lleva en el inventario normal/hotbar al morir,
  conserva inventario y experiencia.
- El jugador muere normalmente.
- El objeto no se consume.
- No cambia la gamerule global keepInventory.
- No revisa mochilas, cofres de ender ni contenedores externos.

COMPILAR
Requisitos: JDK 25 y Maven 3.9 o superior.
Desde esta carpeta ejecutar:
  mvn clean package
El JAR se genera en:
  target/amuleto-conservacion-1.0.0.jar

INSTALAR
1. Hacer una copia de seguridad del servidor.
2. Subir el JAR a /plugins.
3. Reiniciar el servidor (no usar /reload).
4. Desde consola ejecutar: amuleto give NOMBRE_DEL_JUGADOR
   (sin / en consola).
5. Probar primero con un jugador de prueba y un inventario desechable.

COMPATIBILIDAD Y CONFLICTOS
El plugin solo escucha PlayerDeathEvent y modifica ese evento cuando detecta su propio
marcador persistente. No modifica archivos, configuraciones, gamerules ni datos de otros
plugins. Ningun plugin puede garantizarse libre de conflictos absolutos: otro plugin que
cambie el resultado de PlayerDeathEvent en una prioridad posterior podria interferir.

NOTA
El item entregado inicialmente es un tótem sin decoración especial. El nombre y aspecto
se pueden ajustar después de comprobar la mecánica.
