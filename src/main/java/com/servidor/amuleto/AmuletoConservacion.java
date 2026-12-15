package com.servidor.amuleto;

import org.bukkit.Bukkit;
import org.bukkit.Material;
import org.bukkit.NamespacedKey;
import org.bukkit.command.Command;
import org.bukkit.command.CommandSender;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.entity.PlayerDeathEvent;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.ItemMeta;
import org.bukkit.persistence.PersistentDataType;
import org.bukkit.plugin.java.JavaPlugin;

public final class AmuletoConservacion extends JavaPlugin implements Listener {
    private NamespacedKey amuletKey;

    @Override
    public void onEnable() {
        amuletKey = new NamespacedKey(this, "amuleto_conservacion");
        getServer().getPluginManager().registerEvents(this, this);
        getLogger().info("Amuleto de Conservacion activado.");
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
        ItemStack item = new ItemStack(Material.TOTEM_OF_UNDYING);
        ItemMeta meta = item.getItemMeta();
        meta.setDisplayName("Amuleto de Conservacion");
        meta.getPersistentDataContainer().set(amuletKey, PersistentDataType.BYTE, (byte) 1);
        item.setItemMeta(meta);
        return item;
    }

    private boolean hasAmulet(org.bukkit.inventory.PlayerInventory inventory) {
        // Solo inventario normal y hotbar; excluye armadura y mano secundaria.
        for (ItemStack item : inventory.getStorageContents()) {
            if (isAmulet(item)) return true;
        }
        return false;
    }

    private boolean isAmulet(ItemStack item) {
        if (item == null || item.getType().isAir() || !item.hasItemMeta()) return false;
        ItemMeta meta = item.getItemMeta();
        Byte marker = meta.getPersistentDataContainer().get(amuletKey, PersistentDataType.BYTE);
        return marker != null && marker == (byte) 1;
    }

    @EventHandler(priority = EventPriority.HIGHEST, ignoreCancelled = true)
    public void onPlayerDeath(PlayerDeathEvent event) {
        if (!hasAmulet(event.getEntity().getInventory())) return;

        // Es una configuracion por evento/jugador: no modifica keepInventory global.
        event.setKeepInventory(true);
        event.getDrops().clear();
        event.setKeepLevel(true);
        event.setDroppedExp(0);
    }
}
