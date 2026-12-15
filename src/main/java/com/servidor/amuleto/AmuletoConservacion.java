package com.servidor.amuleto;

import java.io.File;
import java.io.InputStream;
import java.io.OutputStream;
import java.net.HttpURLConnection;
import java.net.URL;
import java.nio.file.Files;
import java.nio.file.StandardCopyOption;
import java.util.HashMap;
import java.util.Map;
import java.util.UUID;
import java.util.jar.JarFile;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

import org.bukkit.Bukkit;
import org.bukkit.ChatColor;
import org.bukkit.Material;
import org.bukkit.World;
import org.bukkit.NamespacedKey;
import org.bukkit.command.Command;
import org.bukkit.command.CommandSender;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.entity.EntityPickupItemEvent;
import org.bukkit.event.entity.PlayerDeathEvent;
import org.bukkit.event.inventory.InventoryClickEvent;
import org.bukkit.event.inventory.InventoryDragEvent;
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
        saveDefaultConfig();
        amuletKey = new NamespacedKey(this, "amuleto_conservacion");
        getServer().getPluginManager().registerEvents(this, this);
        getLogger().info("Amuleto de Conservacion activado. Integracion con GraveDiggerX habilitada.");
        Bukkit.getScheduler().runTaskLaterAsynchronously(this, this::checkForUpdates, 40L);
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

        if (getConfig().getBoolean("limit-one-per-player", true) && countAmulets(target.getInventory()) > 0) {
            sender.sendMessage(target.getName() + " ya tiene un Amuleto de Conservacion en su inventario.");
            return true;
        }

        target.getInventory().addItem(createAmulet()).values().forEach(item ->
            target.getWorld().dropItemNaturally(target.getLocation(), item));
        sender.sendMessage("Amuleto entregado a " + target.getName() + ".");
        target.sendMessage("Has recibido un Amuleto de Conservacion.");
        return true;
    }


    private static final String RELEASES_API = "https://api.github.com/repos/EAdam3056/keepinventory-item/releases/latest";
    private static final String RELEASE_ASSET_NAME = "amuleto-conservacion.jar";
    private static final long MAX_DOWNLOAD_BYTES = 25L * 1024L * 1024L;

    private void checkForUpdates() {
        HttpURLConnection connection = null;
        try {
            connection = (HttpURLConnection) new URL(RELEASES_API).openConnection();
            connection.setRequestMethod("GET");
            connection.setConnectTimeout(8000);
            connection.setReadTimeout(15000);
            connection.setRequestProperty("Accept", "application/vnd.github+json");
            connection.setRequestProperty("User-Agent", "AmuletoConservacion-Updater");
            if (connection.getResponseCode() != HttpURLConnection.HTTP_OK) {
                getLogger().warning("No se pudo consultar GitHub (HTTP " + connection.getResponseCode() + ").");
                return;
            }

            String json;
            try (InputStream in = connection.getInputStream()) {
                json = new String(in.readAllBytes(), java.nio.charset.StandardCharsets.UTF_8);
            }

            String latestTag = jsonValue(json, "tag_name");
            String downloadUrl = findAssetUrl(json, RELEASE_ASSET_NAME);
            if (latestTag == null || downloadUrl == null) {
                getLogger().info("No hay una versión publicada del amuleto para descargar todavía.");
                return;
            }

            String latestVersion = latestTag.startsWith("v") ? latestTag.substring(1) : latestTag;
            String currentVersion = getDescription().getVersion();
            if (!isNewerVersion(latestVersion, currentVersion)) {
                getLogger().info("El plugin está actualizado (versión " + currentVersion + ").");
                return;
            }
            downloadUpdate(downloadUrl, latestVersion);
        } catch (Exception ex) {
            getLogger().warning("No se pudo comprobar si hay actualizaciones: " + ex.getMessage());
        } finally {
            if (connection != null) connection.disconnect();
        }
    }

    private String jsonValue(String json, String key) {
        Matcher matcher = Pattern.compile("\"" + Pattern.quote(key) + "\"\\s*:\\s*\"([^\"]+)\"").matcher(json);
        return matcher.find() ? matcher.group(1) : null;
    }

    private String findAssetUrl(String json, String wantedName) {
        Matcher assetsMatcher = Pattern.compile("\"assets\"\\s*:\\s*\\[(.*?)\\]", Pattern.DOTALL).matcher(json);
        if (!assetsMatcher.find()) return null;
        Matcher objectMatcher = Pattern.compile("\\{(.*?)\\}", Pattern.DOTALL).matcher(assetsMatcher.group(1));
        while (objectMatcher.find()) {
            String object = objectMatcher.group(1);
            String name = jsonValue(object, "name");
            String url = jsonValue(object, "browser_download_url");
            if (wantedName.equals(name) && url != null && url.startsWith("https://github.com/")) return url;
        }
        return null;
    }

    private boolean isNewerVersion(String latest, String current) {
        try {
            String[] a = latest.split("[.-]");
            String[] b = current.replaceFirst("^[vV]", "").split("[.-]");
            for (int i = 0; i < Math.max(a.length, b.length); i++) {
                int av = i < a.length ? Integer.parseInt(a[i].replaceAll("[^0-9].*$", "")) : 0;
                int bv = i < b.length ? Integer.parseInt(b[i].replaceAll("[^0-9].*$", "")) : 0;
                if (av != bv) return av > bv;
            }
        } catch (NumberFormatException ignored) {
            getLogger().warning("No se pudo comparar la versión publicada con la instalada.");
        }
        return false;
    }

    private void downloadUpdate(String downloadUrl, String version) throws Exception {
        HttpURLConnection connection = (HttpURLConnection) new URL(downloadUrl).openConnection();
        connection.setConnectTimeout(10000);
        connection.setReadTimeout(30000);
        connection.setRequestProperty("User-Agent", "AmuletoConservacion-Updater");
        try {
            int status = connection.getResponseCode();
            if (status != HttpURLConnection.HTTP_OK) throw new IllegalStateException("GitHub respondió HTTP " + status + ".");
            if (connection.getContentLengthLong() > MAX_DOWNLOAD_BYTES) {
                throw new IllegalStateException("El archivo supera el límite permitido.");
            }

            File updateFolder = new File(getDataFolder().getParentFile(), "update");
            if (!updateFolder.exists() && !updateFolder.mkdirs()) {
                throw new IllegalStateException("No se pudo crear plugins/update.");
            }

            // Se conserva el nombre del JAR instalado para que Paper lo reemplace al reiniciar.
            File destination = new File(updateFolder, getFile().getName());
            File temporary = new File(updateFolder, getFile().getName() + ".download");
            try (InputStream in = connection.getInputStream();
                 OutputStream out = Files.newOutputStream(temporary.toPath())) {
                byte[] buffer = new byte[8192];
                long total = 0;
                int read;
                while ((read = in.read(buffer)) != -1) {
                    total += read;
                    if (total > MAX_DOWNLOAD_BYTES) throw new IllegalStateException("La descarga supera el límite permitido.");
                    out.write(buffer, 0, read);
                }
            }

            try (JarFile jar = new JarFile(temporary)) {
                if (jar.getEntry("plugin.yml") == null) throw new IllegalStateException("El archivo no contiene plugin.yml.");
            } catch (Exception invalidJar) {
                Files.deleteIfExists(temporary.toPath());
                throw invalidJar;
            }

            Files.move(temporary.toPath(), destination.toPath(), StandardCopyOption.REPLACE_EXISTING);
            getLogger().info("Actualización " + version + " descargada en plugins/update.");
            getLogger().info("Reinicia el servidor para instalarla.");
        } finally {
            connection.disconnect();
        }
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

    private int countAmulets(PlayerInventory inventory) {
        int count = 0;
        for (ItemStack item : inventory.getStorageContents()) {
            if (isAmulet(item)) count += item.getAmount();
        }
        for (ItemStack item : inventory.getArmorContents()) {
            if (isAmulet(item)) count += item.getAmount();
        }
        if (isAmulet(inventory.getItemInOffHand())) count += inventory.getItemInOffHand().getAmount();
        return count;
    }

    @EventHandler(priority = EventPriority.HIGH, ignoreCancelled = true)
    public void onAmuletPickup(EntityPickupItemEvent event) {
        if (!getConfig().getBoolean("limit-one-per-player", true)) return;
        if (!(event.getEntity() instanceof Player player)) return;
        if (isAmulet(event.getItem().getItemStack()) && countAmulets(player.getInventory()) > 0) {
            event.setCancelled(true);
        }
    }

    @EventHandler(priority = EventPriority.HIGH, ignoreCancelled = true)
    public void onAmuletInventoryClick(InventoryClickEvent event) {
        if (!getConfig().getBoolean("limit-one-per-player", true)) return;
        if (!(event.getWhoClicked() instanceof Player player)) return;
        if (countAmulets(player.getInventory()) == 0) return;

        ItemStack current = event.getCurrentItem();
        ItemStack cursor = event.getCursor();

        if (event.isShiftClick() && event.getClickedInventory() != player.getInventory() && isAmulet(current)) {
            event.setCancelled(true);
            return;
        }

        if (event.getClickedInventory() == player.getInventory() && isAmulet(cursor) && !isAmulet(current)) {
            event.setCancelled(true);
            return;
        }

        int hotbarButton = event.getHotbarButton();
        if (event.getClickedInventory() == player.getInventory() && hotbarButton >= 0
                && isAmulet(player.getInventory().getItem(hotbarButton)) && !isAmulet(current)) {
            event.setCancelled(true);
        }
    }

    @EventHandler(priority = EventPriority.HIGH, ignoreCancelled = true)
    public void onAmuletInventoryDrag(InventoryDragEvent event) {
        if (!getConfig().getBoolean("limit-one-per-player", true)) return;
        if (!(event.getWhoClicked() instanceof Player player)) return;
        if (countAmulets(player.getInventory()) == 0 || !isAmulet(event.getOldCursor())) return;

        int topSize = event.getView().getTopInventory().getSize();
        if (event.getRawSlots().stream().anyMatch(slot -> slot >= topSize)) {
            event.setCancelled(true);
        }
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

            String activationMessage = getConfig().getString("messages.activation",
                "&aEl Amuleto de Conservacion ha protegido tu inventario y experiencia.");
            player.sendMessage(ChatColor.translateAlternateColorCodes('&', activationMessage));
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
