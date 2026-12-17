package pl.firestar.bigwin;

import org.bukkit.Bukkit;
import org.bukkit.Material;
import org.bukkit.entity.Player;
import org.bukkit.event.Event;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.block.Action;
import org.bukkit.event.inventory.InventoryClickEvent;
import org.bukkit.event.inventory.InventoryType;
import org.bukkit.event.player.PlayerInteractEvent;
import org.bukkit.inventory.EquipmentSlot;
import org.bukkit.inventory.Inventory;
import org.bukkit.inventory.ItemStack;

public final class ItemListener implements Listener {

    private final BigWinPlugin plugin;

    public ItemListener(BigWinPlugin plugin) {
        this.plugin = plugin;
    }

    /** PPM = otworz gwiazdke (losowanie), LPM = podglad dropow. */
    @EventHandler(priority = EventPriority.HIGH)
    public void onInteract(PlayerInteractEvent e) {
        if (e.getHand() != EquipmentSlot.HAND) return;
        if (e.getAction() == Action.PHYSICAL) return;

        Player p = e.getPlayer();
        ItemStack hand = p.getInventory().getItemInMainHand();
        Star s = plugin.stars().getStar(hand);
        if (s == null) return;

        e.setUseInteractedBlock(Event.Result.DENY);
        e.setUseItemInHand(Event.Result.DENY);
        e.setCancelled(true);

        boolean right = e.getAction() == Action.RIGHT_CLICK_AIR || e.getAction() == Action.RIGHT_CLICK_BLOCK;
        if (!right) {
            if (p.hasPermission("bigwin.preview")) plugin.gui().openPreview(p, s);
            return;
        }

        if (!p.hasPermission("bigwin.use")) {
            p.sendMessage(plugin.msg("no-permission"));
            return;
        }
        Drop d = plugin.stars().roll(s);
        if (d == null) {
            p.sendMessage(plugin.msg("no-drops"));
            return;
        }

        // zuzyj 1 sztuke
        int amount = hand.getAmount();
        if (amount <= 1) {
            p.getInventory().setItemInMainHand(new ItemStack(Material.AIR));
        } else {
            ItemStack copy = hand.clone();
            copy.setAmount(amount - 1);
            p.getInventory().setItemInMainHand(copy);
        }
        plugin.stars().award(p, s, d);
    }

    /** Klikniecie gwiazdki w skrzyni / GUI crate'a -> podglad dropow. */
    @EventHandler(priority = EventPriority.HIGH)
    public void onClick(InventoryClickEvent e) {
        if (!plugin.getConfig().getBoolean("container-click-preview", true)) return;
        if (!(e.getWhoClicked() instanceof Player p)) return;
        if (e.getView().getTopInventory().getHolder() instanceof Gui.BwHolder) return;

        Inventory ci = e.getClickedInventory();
        if (ci == null || ci.getType() == InventoryType.PLAYER || ci.getType() == InventoryType.CRAFTING) return;

        Star s = plugin.stars().getStar(e.getCurrentItem());
        if (s == null) return;

        // admin moze wyjac gwiazdke ze skrzyni SHIFT+klik
        if (p.hasPermission("bigwin.admin") && e.isShiftClick()) return;

        e.setCancelled(true);
        if (p.hasPermission("bigwin.preview")) {
            Bukkit.getScheduler().runTask(plugin, () -> plugin.gui().openPreview(p, s));
        }
    }
}
