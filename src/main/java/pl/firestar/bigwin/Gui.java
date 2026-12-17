package pl.firestar.bigwin;

import net.kyori.adventure.text.Component;
import org.bukkit.Bukkit;
import org.bukkit.Material;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.bukkit.event.inventory.ClickType;
import org.bukkit.event.inventory.InventoryClickEvent;
import org.bukkit.event.inventory.InventoryDragEvent;
import org.bukkit.inventory.Inventory;
import org.bukkit.inventory.InventoryHolder;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.ItemMeta;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

/** Panel administracyjny (lista gwiazdek + edytor dropow) oraz podglad dla graczy. */
public final class Gui implements Listener {

    public abstract static class BwHolder implements InventoryHolder {
        protected Inventory inv;
        @Override public Inventory getInventory() { return inv; }
    }

    public static final class MainHolder extends BwHolder {
        final List<String> ids = new ArrayList<>();
    }

    public static final class EditorHolder extends BwHolder {
        final Star star;
        EditorHolder(Star star) { this.star = star; }
    }

    public static final class PreviewHolder extends BwHolder { }

    private static final int DROP_SLOTS = 45;

    private final BigWinPlugin plugin;

    public Gui(BigWinPlugin plugin) {
        this.plugin = plugin;
    }

    private void later(Runnable r) {
        Bukkit.getScheduler().runTask(plugin, r);
    }

    // ============================================================ otwieranie

    public void openMain(Player p) {
        MainHolder h = new MainHolder();
        Inventory inv = Bukkit.createInventory(h, 54, plugin.color("&6&lBigWin &8» &7Panel administracyjny"));
        h.inv = inv;
        int i = 0;
        for (Star s : plugin.stars().all()) {
            if (i >= DROP_SLOTS) break;
            ItemStack it = plugin.stars().createItem(s, 1);
            ItemMeta m = it.getItemMeta();
            List<Component> lore = new ArrayList<>();
            if (m.lore() != null) lore.addAll(m.lore());
            lore.add(Component.empty());
            lore.add(plugin.line("&8ID: &7" + s.id));
            lore.add(plugin.line("&7Dropow: &f" + s.drops.size()));
            lore.add(Component.empty());
            lore.add(plugin.line("&eLPM &7- edytuj dropy"));
            lore.add(plugin.line("&ePPM &7- daj sobie gwiazdke"));
            m.lore(lore);
            it.setItemMeta(m);
            inv.setItem(i, it);
            h.ids.add(s.id);
            i++;
        }
        ItemStack filler = simple(Material.GRAY_STAINED_GLASS_PANE, " ");
        for (int k = 45; k < 54; k++) inv.setItem(k, filler);
        inv.setItem(49, simple(Material.BOOK, "&aNowa gwiazdka", "&7Utworz komenda:", "&f/bigwin create <id>"));
        p.openInventory(inv);
    }

    public void openEditor(Player p, Star s) {
        openEditor(p, s, true);
    }

    public void openEditor(Player p, Star s, boolean help) {
        EditorHolder h = new EditorHolder(s);
        Inventory inv = Bukkit.createInventory(h, 54, plugin.color("&6&lBigWin &8» &7Edycja: &f" + s.id));
        h.inv = inv;
        render(h);
        p.openInventory(inv);
        if (help) p.sendMessage(plugin.msg("editor-help"));
    }

    public void openPreview(Player p, Star s) {
        if (s.drops.isEmpty()) {
            p.sendMessage(plugin.msg("no-drops"));
            return;
        }
        PreviewHolder h = new PreviewHolder();
        String title = plugin.getConfig().getString("preview.title", "&6&lBigWin").replace("%star%", s.name);
        Inventory inv = Bukkit.createInventory(h, 54, plugin.color(title));
        h.inv = inv;
        double total = s.totalWeight();
        boolean chances = plugin.getConfig().getBoolean("preview.show-chances", true);
        int i = 0;
        for (Drop d : s.drops) {
            if (i >= 54) break;
            ItemStack it = d.item.clone();
            if (chances) {
                ItemMeta m = it.getItemMeta();
                List<Component> lore = new ArrayList<>();
                if (m.lore() != null) lore.addAll(m.lore());
                lore.add(Component.empty());
                lore.add(plugin.line("&7Szansa: &e" + fmt(total <= 0 ? 0 : d.weight / total * 100) + "%"));
                m.lore(lore);
                it.setItemMeta(m);
            }
            inv.setItem(i++, it);
        }
        p.openInventory(inv);
    }

    // ============================================================ renderowanie edytora

    private void render(EditorHolder h) {
        Inventory inv = h.inv;
        Star s = h.star;
        inv.clear();
        for (int i = 0; i < DROP_SLOTS && i < s.drops.size(); i++) {
            inv.setItem(i, dropIcon(s, s.drops.get(i)));
        }
        ItemStack filler = simple(Material.GRAY_STAINED_GLASS_PANE, " ");
        for (int i = 45; i < 54; i++) inv.setItem(i, filler);

        inv.setItem(45, simple(Material.NAME_TAG, "&eNazwa gwiazdki",
                "&7Aktualna: &r" + s.name, "", "&eKliknij &7- zmien (czat)"));
        inv.setItem(46, simple(Material.PAPER, "&eCustomModelData",
                "&7Aktualne: &f" + (s.customModelData == null ? "brak" : s.customModelData), "",
                "&eLPM &7- ustaw (czat)", "&ePPM &7- usun"));
        inv.setItem(47, simple(s.material, "&eIkona gwiazdki",
                "&7Material: &f" + s.material.name(), "",
                "&eKliknij z przedmiotem na kursorze", "&7aby zmienic material"));
        inv.setItem(48, simple(Material.GLOWSTONE_DUST, "&ePolysk (enchant glint)",
                "&7Aktualnie: " + (s.glow ? "&aWLACZONY" : "&cWYLACZONY"), "", "&eKliknij &7- przelacz"));
        inv.setItem(49, simple(Material.COMPASS, "&eTest losowania",
                "&7Losuje drop i pokazuje tylko Tobie", "&7(nic nie dostajesz)", "", "&eKliknij"));
        inv.setItem(50, simple(Material.CHEST, "&ePodglad dla graczy", "&eKliknij"));
        inv.setItem(51, simple(Material.NETHER_STAR, "&aDaj gwiazdke",
                "&eLPM &7- 1 sztuka", "&eSHIFT+LPM &7- 16 sztuk"));
        inv.setItem(52, simple(Material.BARRIER, "&cUsun gwiazdke", "&7Wymaga &fSHIFT+klik"));
        inv.setItem(53, simple(Material.ARROW, "&7Wroc do listy"));
    }

    private ItemStack dropIcon(Star s, Drop d) {
        ItemStack it = d.item.clone();
        ItemMeta m = it.getItemMeta();
        List<Component> lore = new ArrayList<>();
        if (m.lore() != null) lore.addAll(m.lore());
        double total = s.totalWeight();
        double chance = total <= 0 ? 0 : d.weight / total * 100;
        lore.add(Component.empty());
        lore.add(plugin.line("&8&m                         "));
        lore.add(plugin.line("&7Waga: &f" + fmt(d.weight) + " &8(&e" + fmt(chance) + "%&8)"));
        if (d.command != null) lore.add(plugin.line("&7Komenda: &f" + d.command));
        lore.add(plugin.line("&7Nazwa w ogloszeniu: &f" + (d.name == null ? "auto" : d.name)));
        lore.add(Component.empty());
        lore.add(plugin.line("&eLPM/PPM &7- waga +1 / -1"));
        lore.add(plugin.line("&eSHIFT+LPM/PPM &7- waga +10 / -10"));
        lore.add(plugin.line("&eF &7- wpisz wage na czacie"));
        lore.add(plugin.line("&eCTRL+Q &7- nazwa w ogloszeniu"));
        lore.add(plugin.line("&eQ &7- usun drop"));
        m.lore(lore);
        it.setItemMeta(m);
        return it;
    }

    // ============================================================ klikniecia

    @EventHandler
    public void onClick(InventoryClickEvent e) {
        if (!(e.getView().getTopInventory().getHolder() instanceof BwHolder holder)) return;
        e.setCancelled(true);
        if (!(e.getWhoClicked() instanceof Player p)) return;
        if (holder instanceof PreviewHolder) return;
        if (!p.hasPermission("bigwin.admin")) return;
        if (holder instanceof MainHolder mh) mainClick(p, mh, e);
        else if (holder instanceof EditorHolder eh) editorClick(p, eh, e);
    }

    @EventHandler
    public void onDrag(InventoryDragEvent e) {
        if (e.getView().getTopInventory().getHolder() instanceof BwHolder) e.setCancelled(true);
    }

    private void mainClick(Player p, MainHolder h, InventoryClickEvent e) {
        int raw = e.getRawSlot();
        if (raw < 0 || raw >= h.ids.size()) return;
        Star s = plugin.stars().get(h.ids.get(raw));
        if (s == null) return;
        if (e.getClick() == ClickType.LEFT || e.getClick() == ClickType.SHIFT_LEFT) {
            later(() -> openEditor(p, s));
        } else if (e.getClick() == ClickType.RIGHT || e.getClick() == ClickType.SHIFT_RIGHT) {
            giveItem(p, plugin.stars().createItem(s, 1));
        }
    }

    private void editorClick(Player p, EditorHolder h, InventoryClickEvent e) {
        Star s = h.star;
        int raw = e.getRawSlot();
        ClickType c = e.getClick();

        // --- dolny ekwipunek gracza: dodaj item jako drop
        if (raw >= 54) {
            ItemStack cur = e.getCurrentItem();
            if (cur == null || cur.getType().isAir()) return;
            if (plugin.stars().getStar(cur) != null) return;
            if (s.drops.size() >= DROP_SLOTS) {
                p.sendMessage(plugin.msg("drops-full"));
                return;
            }
            s.drops.add(new Drop(cur.clone(), plugin.getConfig().getDouble("default-drop-weight", 1.0)));
            changed(h);
            return;
        }
        if (raw < 0) return;

        // --- sloty z dropami
        if (raw < DROP_SLOTS) {
            if (raw >= s.drops.size()) return;
            Drop d = s.drops.get(raw);
            switch (c) {
                case LEFT -> d.weight = round(d.weight + 1);
                case RIGHT -> d.weight = Math.max(0.1, round(d.weight - 1));
                case SHIFT_LEFT -> d.weight = round(d.weight + 10);
                case SHIFT_RIGHT -> d.weight = Math.max(0.1, round(d.weight - 10));
                case DROP -> s.drops.remove(raw);
                case SWAP_OFFHAND, MIDDLE -> {
                    later(() -> plugin.chat().ask(p, plugin.msg("input-weight"), in -> {
                        try {
                            double w = Double.parseDouble(in.replace(',', '.'));
                            if (w <= 0) throw new NumberFormatException();
                            d.weight = round(w);
                            plugin.stars().save();
                            p.sendMessage(plugin.msg("input-saved"));
                        } catch (NumberFormatException ex) {
                            p.sendMessage(plugin.msg("invalid-number"));
                        }
                        openEditor(p, s, false);
                    }));
                    return;
                }
                case CONTROL_DROP -> {
                    later(() -> plugin.chat().ask(p, plugin.msg("input-dropname"), in -> {
                        d.name = in.equals("-") ? null : in;
                        plugin.stars().save();
                        p.sendMessage(plugin.msg("input-saved"));
                        openEditor(p, s, false);
                    }));
                    return;
                }
                default -> { return; }
            }
            changed(h);
            return;
        }

        // --- dolny rzad przyciskow
        switch (raw) {
            case 45 -> later(() -> plugin.chat().ask(p, plugin.msg("input-name"), in -> {
                s.name = in;
                plugin.stars().save();
                p.sendMessage(plugin.msg("input-saved"));
                openEditor(p, s, false);
            }));
            case 46 -> {
                if (c == ClickType.RIGHT || c == ClickType.SHIFT_RIGHT) {
                    s.customModelData = null;
                    changed(h);
                } else {
                    later(() -> plugin.chat().ask(p, plugin.msg("input-model"), in -> {
                        try {
                            s.customModelData = Integer.parseInt(in.trim());
                            plugin.stars().save();
                            p.sendMessage(plugin.msg("input-saved"));
                        } catch (NumberFormatException ex) {
                            p.sendMessage(plugin.msg("invalid-number"));
                        }
                        openEditor(p, s, false);
                    }));
                }
            }
            case 47 -> {
                ItemStack cursor = e.getCursor();
                if (cursor != null && !cursor.getType().isAir() && cursor.getType().isItem()) {
                    s.material = cursor.getType();
                    changed(h);
                } else {
                    p.sendMessage(plugin.msg("need-item"));
                }
            }
            case 48 -> {
                s.glow = !s.glow;
                changed(h);
            }
            case 49 -> {
                Drop d = plugin.stars().roll(s);
                if (d == null) p.sendMessage(plugin.msg("no-drops"));
                else p.sendMessage(plugin.msg("test-roll").append(plugin.stars().dropName(d)));
            }
            case 50 -> later(() -> openPreview(p, s));
            case 51 -> giveItem(p, plugin.stars().createItem(s, e.isShiftClick() ? 16 : 1));
            case 52 -> {
                if (!e.isShiftClick()) {
                    p.sendMessage(plugin.msg("shift-delete"));
                } else {
                    plugin.stars().remove(s.id);
                    p.sendMessage(plugin.msg("star-deleted", "{id}", s.id));
                    later(() -> openMain(p));
                }
            }
            case 53 -> later(() -> openMain(p));
            default -> { }
        }
    }

    private void changed(EditorHolder h) {
        plugin.stars().save();
        render(h);
    }

    // ============================================================ pomocnicze

    private void giveItem(Player p, ItemStack it) {
        p.getInventory().addItem(it).values()
                .forEach(left -> p.getWorld().dropItemNaturally(p.getLocation(), left));
    }

    private ItemStack simple(Material mat, String name, String... lore) {
        ItemStack it = new ItemStack(mat);
        ItemMeta m = it.getItemMeta();
        m.displayName(name.isBlank() ? Component.text(" ") : plugin.line(name));
        if (lore.length > 0) {
            List<Component> l = new ArrayList<>();
            for (String s : lore) l.add(s.isEmpty() ? Component.empty() : plugin.line(s));
            m.lore(l);
        }
        it.setItemMeta(m);
        return it;
    }

    private static double round(double v) {
        return Math.round(v * 100.0) / 100.0;
    }

    private static String fmt(double v) {
        return String.format(Locale.US, "%.2f", v).replaceAll("\\.?0+$", "");
    }
}
