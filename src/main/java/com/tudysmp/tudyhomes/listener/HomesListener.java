package com.tudysmp.tudyhomes.listener;

import com.tudysmp.tudyhomes.gui.HomesGuiService;
import com.tudysmp.tudyhomes.model.Home;
import com.tudysmp.tudyhomes.service.MessageService;
import com.tudysmp.tudyhomes.service.SoundService;
import com.tudysmp.tudyhomes.service.TeleportService;
import com.tudysmp.tudyhomes.storage.HomeStorage;
import net.kyori.adventure.text.minimessage.tag.resolver.Placeholder;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.bukkit.event.inventory.ClickType;
import org.bukkit.event.inventory.InventoryClickEvent;
import org.bukkit.event.inventory.InventoryDragEvent;
import org.bukkit.event.player.PlayerJoinEvent;
import org.bukkit.event.player.PlayerMoveEvent;
import org.bukkit.event.player.PlayerQuitEvent;
import org.bukkit.inventory.InventoryHolder;

public final class HomesListener implements Listener {

    private final HomeStorage homeStorage;
    private final HomesGuiService guiService;
    private final TeleportService teleportService;
    private final MessageService messageService;
    private final SoundService soundService;

    public HomesListener(
            HomeStorage homeStorage,
            HomesGuiService guiService,
            TeleportService teleportService,
            MessageService messageService,
            SoundService soundService
    ) {
        this.homeStorage = homeStorage;
        this.guiService = guiService;
        this.teleportService = teleportService;
        this.messageService = messageService;
        this.soundService = soundService;
    }

    @EventHandler
    public void onJoin(PlayerJoinEvent event) {
        homeStorage.loadPlayerAsync(event.getPlayer().getUniqueId());
    }

    @EventHandler
    public void onQuit(PlayerQuitEvent event) {
        teleportService.cancelSilently(event.getPlayer().getUniqueId());
        homeStorage.unloadPlayer(event.getPlayer().getUniqueId());
    }

    @EventHandler
    public void onMove(PlayerMoveEvent event) {
        if (event.hasChangedBlock()) {
            teleportService.checkMovement(event.getPlayer(), event.getTo());
        }
    }

    @EventHandler
    public void onInventoryDrag(InventoryDragEvent event) {
        InventoryHolder holder = event.getInventory().getHolder();
        if (holder instanceof HomesGuiService.HomesMenuHolder
                || holder instanceof HomesGuiService.ConfirmDeleteHolder) {
            event.setCancelled(true);
        }
    }

    @EventHandler
    public void onInventoryClick(InventoryClickEvent event) {
        InventoryHolder holder = event.getInventory().getHolder();
        if (!(holder instanceof HomesGuiService.HomesMenuHolder)
                && !(holder instanceof HomesGuiService.ConfirmDeleteHolder)) {
            return;
        }

        event.setCancelled(true);

        if (!(event.getWhoClicked() instanceof Player player)) {
            return;
        }
        if (event.getClickedInventory() == null || !event.getClickedInventory().equals(event.getInventory())) {
            return;
        }

        int slot = event.getSlot();

        if (holder instanceof HomesGuiService.HomesMenuHolder homesHolder) {
            handleHomesMenuClick(player, homesHolder, slot, event.getClick());
        } else if (holder instanceof HomesGuiService.ConfirmDeleteHolder confirmHolder) {
            handleConfirmDeleteClick(player, confirmHolder, slot);
        }
    }

    private void handleHomesMenuClick(
            Player player,
            HomesGuiService.HomesMenuHolder holder,
            int slot,
            ClickType click
    ) {
        if (slot == HomesGuiService.SLOT_PREV && holder.page() > 0) {
            soundService.play(player, "gui-click");
            guiService.openHomesMenu(player, holder.page() - 1);
            return;
        }

        if (slot == HomesGuiService.SLOT_NEXT) {
            int totalHomes = homeStorage.getHomeCount(player.getUniqueId());
            int totalPages = Math.max(1, (int) Math.ceil((double) totalHomes / HomesGuiService.HOMES_PER_PAGE));
            if (holder.page() + 1 < totalPages) {
                soundService.play(player, "gui-click");
                guiService.openHomesMenu(player, holder.page() + 1);
            }
            return;
        }

        Home home = holder.slotHomes().get(slot);
        if (home == null) {
            return;
        }

        if (click.isRightClick()) {
            guiService.openConfirmDeleteMenu(player, home, holder.page());
        } else if (click.isLeftClick()) {
            player.closeInventory();
            teleportService.teleportToHome(player, home);
        }
    }

    private void handleConfirmDeleteClick(
            Player player,
            HomesGuiService.ConfirmDeleteHolder holder,
            int slot
    ) {
        if (slot == HomesGuiService.SLOT_CANCEL) {
            soundService.play(player, "gui-click");
            guiService.openHomesMenu(player, holder.returnPage());
            return;
        }

        if (slot == HomesGuiService.SLOT_CONFIRM) {
            Home removed = homeStorage.deleteHome(player.getUniqueId(), holder.home().name());
            if (removed != null) {
                messageService.send(player, "home-deleted", Placeholder.unparsed("home", removed.name()));
                soundService.play(player, "home-delete");
            }
            guiService.openHomesMenu(player, holder.returnPage());
        }
    }
}
