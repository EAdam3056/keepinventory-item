package com.servidor.amuleto;

import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

import org.bukkit.Bukkit;
import org.bukkit.Material;
import org.bukkit.World;
import org.bukkit.NamespacedKey;
import org.bukkit.command.Command;
import org.bukkit.command.CommandSender;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.entity.PlayerDeathEvent;
import org.bukkit.event.player.PlayerRespawnEvent;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.PlayerInventory;
import org.bukkit.inventory.meta.ItemMeta;
import org.bukkit.persistence.PersistentDataType;
import org.bukkit.plugin.java.JavaPlugin;

public final class AmuletoConservacion extends JavaPlugin implements Listener {
    private NamespacedKey amuletKey;
    private final Map<UUID, DeathSnapshot> pendingRestores = new HashMap<>();

    @Override
    public void onEnable() {
        amuletKey = new NamespacedKey(this, "amuleto_conservacion");
        getServer().getPluginManager().registerEvents(this, this);
        getLogger().info("Amuleto de Conservacion activado. Integracion con GraveDiggerX habilitada.");
    }

    @Override
    public void onDisable() {
        pendingRestores.clear();
    }

    @Override
    public boolean onCommand(CommandSender sender, Command command, String label, String[] args) {
        if (!command.getName().equalsIgnoreCase("amuleto")) return false;
        if (!sender.hasPermission("amuleto.admin")) {
            sender.sendMessage("No tienes permiso para usar este comando.");
            return true;
        }
        if (args.length != 2 || !args[0].equalsIgnoreCase("give")) {
            sender.sendMessage("Uso: /amuleto give <jugador>");
            return true;
        }

        Player target = Bukkit.getPlayerExact(args[1]);
        if (target == null) {
            sender.sendMessage("Ese jugador no esta conectado.");
            return true;
        }

        target.getInventory().addItem(createAmulet()).values().forEach(item ->
            target.getWorld().dropItemNaturally(target.getLocation(), item));
        sender.sendMessage("Amuleto entregado a " + target.getName() + ".");
        target.sendMessage("Has recibido un Amuleto de Conservacion.");
        return true;
    }

    private ItemStack createAmulet() {
        // No es un totem: es un objeto normal identificado por PersistentDataContainer.
        ItemStack item = new ItemStack(Material.HEART_OF_THE_SEA);
        ItemMeta meta = item.getItemMeta();
        meta.setDisplayName("Amuleto de Conservacion");
        meta.getPersistentDataContainer().set(amuletKey, PersistentDataType.BYTE, (byte) 1);
        item.setItemMeta(meta);
        return item;
    }

    private int findAmuletSlot(PlayerInventory inventory) {
        // Solo los 36 espacios normales (hotbar + inventario).
        for (int slot = 0; slot < inventory.getStorageContents().length; slot++) {
            if (isAmulet(inventory.getItem(slot))) return slot;
        }
        return -1;
    }

    private boolean isAmulet(ItemStack item) {
        if (item == null || item.getType().isAir() || !item.hasItemMeta()) return false;
        Byte marker = item.getItemMeta().getPersistentDataContainer()
            .get(amuletKey, PersistentDataType.BYTE);
        return marker != null && marker == (byte) 1;
    }

    /*
     * GraveDiggerX toma una copia del inventario en PlayerDeathEvent con prioridad HIGHEST.
     * A LOWEST guardamos el inventario y lo vaciamos temporalmente: así GraveDiggerX
     * encuentra inventario y XP vacíos y no crea una tumba. Se restaura al reaparecer.
     */
    @EventHandler(priority = EventPriority.LOWEST)
    public void onPlayerDeath(PlayerDeathEvent event) {
        Player player = event.getEntity();
        // El amuleto solo funciona en el End.
        if (player.getWorld().getEnvironment() != World.Environment.THE_END) return;

        PlayerInventory playerInventory = player.getInventory();
        int amuletSlot = findAmuletSlot(playerInventory);
        if (amuletSlot < 0) return;

        // Se consume exactamente un amuleto al activarse.
        ItemStack amulet = playerInventory.getItem(amuletSlot);
        if (amulet != null) {
            if (amulet.getAmount() <= 1) playerInventory.setItem(amuletSlot, null);
            else amulet.setAmount(amulet.getAmount() - 1);
        }

        UUID id = player.getUniqueId();
        DeathSnapshot snapshot = new DeathSnapshot(
            cloneItems(playerInventory.getStorageContents()),
            cloneItems(playerInventory.getArmorContents()),
            cloneItem(playerInventory.getItemInOffHand()),
            player.getLevel(),
            player.getExp(),
            player.getTotalExperience()
        );

        pendingRestores.put(id, snapshot);

        // Evita drops y evita que el procesamiento normal borre/reordene el inventario.
        event.setKeepInventory(true);
        event.getDrops().clear();
        event.setKeepLevel(true);
        event.setDroppedExp(0);
        event.setNewExp(0);
        event.setNewLevel(0);
        event.setNewTotalExp(0);

        // GraveDiggerX calcula sus datos leyendo directamente al jugador en prioridad HIGHEST.
        player.getInventory().clear();
        player.getInventory().setArmorContents(new ItemStack[4]);
        player.getInventory().setItemInOffHand(null);
        player.setTotalExperience(0);
        player.setLevel(0);
        player.setExp(0.0f);

        getLogger().info("Amuleto activado para " + player.getName() + "; GraveDiggerX no recibira objetos para la tumba.");
    }

    @EventHandler(priority = EventPriority.MONITOR)
    public void onPlayerRespawn(PlayerRespawnEvent event) {
        Player player = event.getPlayer();
        DeathSnapshot snapshot = pendingRestores.remove(player.getUniqueId());
        if (snapshot == null) return;

        // Restaurar al tick siguiente para que otros listeners de respawn terminen primero.
        Bukkit.getScheduler().runTask(this, () -> {
            if (!player.isOnline()) {
                pendingRestores.put(player.getUniqueId(), snapshot);
                return;
            }

            PlayerInventory inventory = player.getInventory();
            inventory.setStorageContents(cloneItems(snapshot.storage));
            inventory.setArmorContents(cloneItems(snapshot.armor));
            inventory.setItemInOffHand(cloneItem(snapshot.offhand));

            // Restaurar primero nivel y barra; el total acumulado va al final.
            player.setLevel(snapshot.level);
            player.setExp(snapshot.expProgress);
            player.setTotalExperience(snapshot.totalExperience);
            player.updateInventory();

            player.sendMessage("§aEl Amuleto de Conservacion ha protegido tu inventario y experiencia.");
        });
    }

    private ItemStack[] cloneItems(ItemStack[] items) {
        ItemStack[] copy = new ItemStack[items.length];
        for (int i = 0; i < items.length; i++) {
            copy[i] = cloneItem(items[i]);
        }
        return copy;
    }

    private ItemStack cloneItem(ItemStack item) {
        return item == null ? null : item.clone();
    }

    private static final class DeathSnapshot {
        private final ItemStack[] storage;
        private final ItemStack[] armor;
        private final ItemStack offhand;
        private final int level;
        private final float expProgress;
        private final int totalExperience;

        private DeathSnapshot(ItemStack[] storage, ItemStack[] armor, ItemStack offhand,
                              int level, float expProgress, int totalExperience) {
            this.storage = storage;
            this.armor = armor;
            this.offhand = offhand;
            this.level = level;
            this.expProgress = expProgress;
            this.totalExperience = totalExperience;
        }
    }
}
