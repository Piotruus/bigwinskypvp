package pl.firestar.bigwin;

import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.TextReplacementConfig;
import net.kyori.adventure.text.format.NamedTextColor;
import net.kyori.adventure.title.Title;
import net.kyori.adventure.util.Ticks;
import org.bukkit.Bukkit;
import org.bukkit.Material;
import org.bukkit.NamespacedKey;
import org.bukkit.configuration.ConfigurationSection;
import org.bukkit.configuration.file.FileConfiguration;
import org.bukkit.configuration.file.YamlConfiguration;
import org.bukkit.entity.Player;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.ItemMeta;
import org.bukkit.persistence.PersistentDataType;

import java.io.File;
import java.io.IOException;
import java.util.ArrayList;
import java.util.Collection;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ThreadLocalRandom;

import static pl.firestar.bigwin.BigWinPlugin.LEGACY;

public final class StarManager {

    private final BigWinPlugin plugin;
    private final Map<String, Star> stars = new LinkedHashMap<>();
    private final NamespacedKey key;
    private File file;

    public StarManager(BigWinPlugin plugin) {
        this.plugin = plugin;
        this.key = new NamespacedKey(plugin, "bigwin_star");
    }

    // ---------------------------------------------------------------- dane

    public Collection<Star> all() { return stars.values(); }

    public Star get(String id) { return id == null ? null : stars.get(id.toLowerCase()); }

    public Star create(String id) {
        id = id.toLowerCase();
        if (stars.containsKey(id)) return null;
        Star s = new Star(id);
        stars.put(id, s);
        save();
        return s;
    }

    public void remove(String id) {
        stars.remove(id.toLowerCase());
        save();
    }

    public void load() {
        stars.clear();
        file = new File(plugin.getDataFolder(), "stars.yml");
        if (!file.exists()) return;
        YamlConfiguration yml = YamlConfiguration.loadConfiguration(file);
        ConfigurationSection root = yml.getConfigurationSection("stars");
        if (root == null) return;
        for (String id : root.getKeys(false)) {
            ConfigurationSection sec = root.getConfigurationSection(id);
            if (sec == null) continue;
            Star s = new Star(id.toLowerCase());
            s.name = sec.getString("name", "&6&lBigWin");
            Material m = Material.matchMaterial(sec.getString("material", "NETHER_STAR"));
            s.material = (m != null && m.isItem() && !m.isAir()) ? m : Material.NETHER_STAR;
            if (sec.contains("custom-model-data")) s.customModelData = sec.getInt("custom-model-data");
            s.glow = sec.getBoolean("glow", true);
            s.title = sec.getString("title");
            s.subtitle = sec.getString("subtitle");
            ConfigurationSection ds = sec.getConfigurationSection("drops");
            if (ds != null) {
                for (String k : ds.getKeys(false)) {
                    ConfigurationSection d = ds.getConfigurationSection(k);
                    if (d == null) continue;
                    ItemStack it = d.getItemStack("item");
                    if (it == null) continue;
                    Drop drop = new Drop(it, d.getDouble("weight", 1.0));
                    drop.command = d.getString("command");
                    drop.name = d.getString("name");
                    s.drops.add(drop);
                }
            }
            stars.put(s.id, s);
        }
    }

    public void save() {
        if (file == null) file = new File(plugin.getDataFolder(), "stars.yml");
        YamlConfiguration out = new YamlConfiguration();
        for (Star s : stars.values()) {
            String p = "stars." + s.id + ".";
            out.set(p + "name", s.name);
            out.set(p + "material", s.material.name());
            if (s.customModelData != null) out.set(p + "custom-model-data", s.customModelData);
            out.set(p + "glow", s.glow);
            if (s.title != null) out.set(p + "title", s.title);
            if (s.subtitle != null) out.set(p + "subtitle", s.subtitle);
            for (int i = 0; i < s.drops.size(); i++) {
                Drop d = s.drops.get(i);
                String dp = p + "drops." + i + ".";
                out.set(dp + "item", d.item);
                out.set(dp + "weight", d.weight);
                if (d.command != null) out.set(dp + "command", d.command);
                if (d.name != null) out.set(dp + "name", d.name);
            }
        }
        try {
            plugin.getDataFolder().mkdirs();
            out.save(file);
        } catch (IOException ex) {
            plugin.getLogger().severe("Nie mozna zapisac stars.yml: " + ex.getMessage());
        }
    }

    // ---------------------------------------------------------------- item

    public ItemStack createItem(Star s, int amount) {
        ItemStack it = new ItemStack(s.material, Math.max(1, amount));
        ItemMeta m = it.getItemMeta();
        m.displayName(plugin.line(s.name));
        List<Component> lore = new ArrayList<>();
        for (String l : plugin.getConfig().getStringList("item.lore")) lore.add(plugin.line(l));
        m.lore(lore);
        if (s.customModelData != null) m.setCustomModelData(s.customModelData);
        if (s.glow) m.setEnchantmentGlintOverride(true);
        m.getPersistentDataContainer().set(key, PersistentDataType.STRING, s.id);
        it.setItemMeta(m);
        return it;
    }

    /** Zwraca gwiazdke, do ktorej nalezy item (albo null). */
    public Star getStar(ItemStack it) {
        if (it == null || it.getType().isAir() || !it.hasItemMeta()) return null;
        String id = it.getItemMeta().getPersistentDataContainer().get(key, PersistentDataType.STRING);
        return id == null ? null : stars.get(id);
    }

    // ---------------------------------------------------------------- losowanie

    public Drop roll(Star s) {
        double total = s.totalWeight();
        if (s.drops.isEmpty() || total <= 0) return null;
        double r = ThreadLocalRandom.current().nextDouble() * total;
        double acc = 0;
        for (Drop d : s.drops) {
            acc += d.weight;
            if (r < acc) return d;
        }
        return s.drops.get(s.drops.size() - 1);
    }

    /** Wydaje nagrode graczowi i ogłasza wygraną wszystkim. */
    public void award(Player p, Star s, Drop d) {
        if (d.command != null && !d.command.isBlank()) {
            Bukkit.dispatchCommand(Bukkit.getConsoleSender(), d.command.replace("%player%", p.getName()));
        } else {
            p.getInventory().addItem(d.item.clone())
                    .values().forEach(left -> p.getWorld().dropItemNaturally(p.getLocation(), left));
        }
        announce(p, s, d);
    }

    public Component dropName(Drop d) {
        if (d.name != null && !d.name.isBlank()) return LEGACY.deserialize(d.name);
        ItemMeta m = d.item.getItemMeta();
        Component c;
        if (m != null && m.hasDisplayName() && m.displayName() != null) c = m.displayName();
        else if (m != null && m.hasItemName()) c = m.itemName();
        else c = Component.translatable(d.item.getType().translationKey());
        if (d.item.getAmount() > 1) {
            c = c.append(Component.text(" x" + d.item.getAmount(), NamedTextColor.GRAY));
        }
        return c;
    }

    public void announce(Player winner, Star s, Drop d) {
        FileConfiguration cfg = plugin.getConfig();
        String titleRaw = s.title != null ? s.title : cfg.getString("announce.title", "&f&lGracz &f%player% &6&lBigWin");
        String subRaw = s.subtitle != null ? s.subtitle : cfg.getString("announce.subtitle", "&7trafil &f%drop%");

        Component dropName = dropName(d);
        TextReplacementConfig rep = TextReplacementConfig.builder().matchLiteral("%drop%").replacement(dropName).build();

        Component title = LEGACY.deserialize(titleRaw.replace("%player%", winner.getName()).replace("%star%", s.name)).replaceText(rep);
        Component sub = LEGACY.deserialize(subRaw.replace("%player%", winner.getName()).replace("%star%", s.name)).replaceText(rep);

        Title.Times times = Title.Times.times(
                Ticks.duration(cfg.getLong("announce.times.fade-in", 10)),
                Ticks.duration(cfg.getLong("announce.times.stay", 80)),
                Ticks.duration(cfg.getLong("announce.times.fade-out", 20)));
        Title t = Title.title(title, sub, times);

        boolean sound = cfg.getBoolean("announce.sound.enabled", true);
        String soundName = cfg.getString("announce.sound.name", "entity.player.levelup");
        float vol = (float) cfg.getDouble("announce.sound.volume", 1.0);
        float pitch = (float) cfg.getDouble("announce.sound.pitch", 1.0);

        for (Player pl : Bukkit.getOnlinePlayers()) {
            pl.showTitle(t);
            if (sound) pl.playSound(pl.getLocation(), soundName, vol, pitch);
        }

        if (cfg.getBoolean("announce.chat.enabled", false)) {
            String m = cfg.getString("announce.chat.message", "")
                    .replace("%player%", winner.getName()).replace("%star%", s.name);
            Bukkit.broadcast(LEGACY.deserialize(m).replaceText(rep));
        }
    }
}
