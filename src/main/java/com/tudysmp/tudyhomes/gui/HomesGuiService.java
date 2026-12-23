package com.tudysmp.tudyhomes.gui;

import com.tudysmp.tudyhomes.model.Home;
import com.tudysmp.tudyhomes.service.MessageService;
import com.tudysmp.tudyhomes.service.SoundService;
import com.tudysmp.tudyhomes.storage.HomeStorage;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.format.TextDecoration;
import net.kyori.adventure.text.minimessage.tag.resolver.Placeholder;
import net.kyori.adventure.text.minimessage.tag.resolver.TagResolver;
import org.bukkit.Bukkit;
import org.bukkit.Material;
import org.bukkit.configuration.file.FileConfiguration;
import org.bukkit.entity.Player;
import org.bukkit.inventory.Inventory;
import org.bukkit.inventory.InventoryHolder;
import org.bukkit.inventory.ItemFlag;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.ItemMeta;
import org.bukkit.plugin.java.JavaPlugin;
import org.jetbrains.annotations.NotNull;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;

public final class HomesGuiService {

    public static final int HOMES_PER_PAGE = 45;
    public static final int SLOT_PREV = 45;
    public static final int SLOT_INFO = 49;
    public static final int SLOT_NEXT = 53;

    public static final int SLOT_CANCEL = 11;
    public static final int SLOT_PREVIEW = 13;
    public static final int SLOT_CONFIRM = 15;

    public static final class HomesMenuHolder implements InventoryHolder {
        private final int page;
        private final Map<Integer, Home> slotHomes = new HashMap<>();
        private Inventory inventory;

        public HomesMenuHolder(int page) {
            this.page = page;
        }

        public int page() {
            return page;
        }

        public Map<Integer, Home> slotHomes() {
            return slotHomes;
        }

        public void setInventory(Inventory inventory) {
            this.inventory = inventory;
        }

        @Override
        public @NotNull Inventory getInventory() {
            return inventory;
        }
    }

    public static final class ConfirmDeleteHolder implements InventoryHolder {
        private final Home home;
        private final int returnPage;
        private Inventory inventory;

        public ConfirmDeleteHolder(Home home, int returnPage) {
            this.home = home;
            this.returnPage = returnPage;
        }

        public Home home() {
            return home;
        }

        public int returnPage() {
            return returnPage;
        }

        public void setInventory(Inventory inventory) {
            this.inventory = inventory;
        }

        @Override
        public @NotNull Inventory getInventory() {
            return inventory;
        }
    }

    private final JavaPlugin plugin;
    private final HomeStorage homeStorage;
    private final MessageService messageService;
    private final SoundService soundService;

    public HomesGuiService(
            JavaPlugin plugin,
            HomeStorage homeStorage,
            MessageService messageService,
            SoundService soundService
    ) {
        this.plugin = plugin;
        this.homeStorage = homeStorage;
        this.messageService = messageService;
        this.soundService = soundService;
    }

    public void openHomesMenu(Player player, int requestedPage) {
        FileConfiguration cfg = plugin.getConfig();
        List<Home> homes = homeStorage.getHomes(player.getUniqueId());
        int totalPages = Math.max(1, (int) Math.ceil((double) homes.size() / HOMES_PER_PAGE));
        int page = Math.max(0, Math.min(requestedPage, totalPages - 1));

        String titleRaw = cfg.getString("gui.homes.title", "<dark_gray>EVLER · <aqua><player></aqua>");
        Component title = messageService.parse(titleRaw, Placeholder.unparsed("player", player.getName()));

        HomesMenuHolder holder = new HomesMenuHolder(page);
        Inventory inv = Bukkit.createInventory(holder, 54, title);
        holder.setInventory(inv);

        int start = page * HOMES_PER_PAGE;
        int end = Math.min(homes.size(), start + HOMES_PER_PAGE);
        for (int i = start; i < end; i++) {
            int slot = i - start;
            Home home = homes.get(i);
            inv.setItem(slot, buildHomeItem(home));
            holder.slotHomes().put(slot, home);
        }

        ItemStack filler = createFiller(cfg.getString("gui.homes.filler-material", "GRAY_STAINED_GLASS_PANE"));
        for (int slot = 45; slot < 54; slot++) {
            inv.setItem(slot, filler);
        }

        if (page > 0) {
            Material prevMat = resolveMaterial(cfg.getString("gui.homes.prev-page-material", "ARROW"), Material.ARROW);
            String prevName = cfg.getString("gui.homes.prev-page-name", "<aqua>← Önceki Sayfa</aqua>");
            inv.setItem(SLOT_PREV, createItem(prevMat, prevName, List.of()));
        }

        if (page + 1 < totalPages) {
            Material nextMat = resolveMaterial(cfg.getString("gui.homes.next-page-material", "ARROW"), Material.ARROW);
            String nextName = cfg.getString("gui.homes.next-page-name", "<aqua>Sonraki Sayfa →</aqua>");
            inv.setItem(SLOT_NEXT, createItem(nextMat, nextName, List.of()));
        }

        int maxHomes = homeStorage.getMaxHomes(player);
        Material infoMat = resolveMaterial(cfg.getString("gui.homes.info-material", "OAK_DOOR"), Material.OAK_DOOR);
        String infoName = cfg.getString("gui.homes.info-name", "<aqua>Ev Bilgisi</aqua>");
        List<String> infoLore = cfg.getStringList("gui.homes.info-lore");
        inv.setItem(SLOT_INFO, createItem(
                infoMat,
                infoName,
                infoLore,
                Placeholder.unparsed("current", String.valueOf(homes.size())),
                Placeholder.unparsed("limit", homeStorage.formatLimit(maxHomes)),
                Placeholder.unparsed("page", String.valueOf(page + 1)),
                Placeholder.unparsed("total_pages", String.valueOf(totalPages))
        ));

        player.openInventory(inv);
        soundService.play(player, "gui-open");
    }

    public void openConfirmDeleteMenu(Player player, Home home, int returnPage) {
        FileConfiguration cfg = plugin.getConfig();
        String titleRaw = cfg.getString("gui.confirm-delete.title", "<gray>EV SİLİNSİN Mİ? · <white><home></white>");
        Component title = messageService.parse(titleRaw, Placeholder.unparsed("home", home.name()));

        ConfirmDeleteHolder holder = new ConfirmDeleteHolder(home, returnPage);
        Inventory inv = Bukkit.createInventory(holder, 27, title);
        holder.setInventory(inv);

        ItemStack filler = createFiller(cfg.getString("gui.confirm-delete.filler-material", "GRAY_STAINED_GLASS_PANE"));
        for (int slot = 0; slot < 27; slot++) {
            inv.setItem(slot, filler);
        }

        Material cancelMat = resolveMaterial(cfg.getString("gui.confirm-delete.cancel-material", "RED_CONCRETE"), Material.RED_CONCRETE);
        String cancelName = cfg.getString("gui.confirm-delete.cancel-name", "<red>İPTAL</red>");
        List<String> cancelLore = cfg.getStringList("gui.confirm-delete.cancel-lore");
        inv.setItem(SLOT_CANCEL, createItem(cancelMat, cancelName, cancelLore, Placeholder.unparsed("home", home.name())));

        inv.setItem(SLOT_PREVIEW, buildHomeItem(home));

        Material confirmMat = resolveMaterial(cfg.getString("gui.confirm-delete.confirm-material", "LIME_CONCRETE"), Material.LIME_CONCRETE);
        String confirmName = cfg.getString("gui.confirm-delete.confirm-name", "<green>ONAYLA</green>");
        List<String> confirmLore = cfg.getStringList("gui.confirm-delete.confirm-lore");
        inv.setItem(SLOT_CONFIRM, createItem(confirmMat, confirmName, confirmLore, Placeholder.unparsed("home", home.name())));

        player.openInventory(inv);
        soundService.play(player, "gui-click");
    }

    private ItemStack buildHomeItem(Home home) {
        FileConfiguration cfg = plugin.getConfig();
        String envKey = home.environment().toLowerCase(Locale.ROOT);
        if (!cfg.contains("dimensions." + envKey)) {
            envKey = "custom";
        }

        String dimName = cfg.getString("dimensions." + envKey + ".name", "Dünya");
        String matName = cfg.getString("dimensions." + envKey + ".material", "GRASS_BLOCK");
        Material material = resolveMaterial(matName, Material.GRASS_BLOCK);

        String itemName = cfg.getString("gui.homes.home-item-name", "<aqua><home></aqua>");
        List<String> loreTemplates = cfg.getStringList("gui.homes.home-item-lore");

        return createItem(
                material,
                itemName,
                loreTemplates,
                Placeholder.unparsed("home", home.name()),
                Placeholder.unparsed("dimension", dimName),
                Placeholder.unparsed("date", home.formattedDate())
        );
    }

    private ItemStack createFiller(String materialName) {
        ItemStack stack = new ItemStack(resolveMaterial(materialName, Material.GRAY_STAINED_GLASS_PANE));
        ItemMeta meta = stack.getItemMeta();
        if (meta != null) {
            meta.displayName(Component.empty());
            meta.addItemFlags(ItemFlag.values());
            stack.setItemMeta(meta);
        }
        return stack;
    }

    private ItemStack createItem(Material material, String nameRaw, List<String> loreRaw, TagResolver... resolvers) {
        ItemStack stack = new ItemStack(material);
        ItemMeta meta = stack.getItemMeta();
        if (meta != null) {
            meta.displayName(messageService.parse(nameRaw, resolvers).decoration(TextDecoration.ITALIC, false));
            if (loreRaw != null && !loreRaw.isEmpty()) {
                List<Component> lore = new ArrayList<>(loreRaw.size());
                for (String line : loreRaw) {
                    lore.add(messageService.parse(line, resolvers).decoration(TextDecoration.ITALIC, false));
                }
                meta.lore(lore);
            }
            meta.addItemFlags(ItemFlag.values());
            stack.setItemMeta(meta);
        }
        return stack;
    }

    private Material resolveMaterial(String name, Material fallback) {
        if (name == null || name.isBlank()) {
            return fallback;
        }
        Material mat = Material.matchMaterial(name.trim());
        return mat != null ? mat : fallback;
    }
}
