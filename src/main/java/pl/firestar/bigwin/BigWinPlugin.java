package pl.firestar.bigwin;

import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.format.TextDecoration;
import net.kyori.adventure.text.serializer.legacy.LegacyComponentSerializer;
import org.bukkit.command.PluginCommand;
import org.bukkit.plugin.PluginManager;
import org.bukkit.plugin.java.JavaPlugin;

public final class BigWinPlugin extends JavaPlugin {

    public static final LegacyComponentSerializer LEGACY = LegacyComponentSerializer.legacyAmpersand();

    private StarManager stars;
    private ChatInput chat;
    private Gui gui;

    @Override
    public void onEnable() {
        saveDefaultConfig();
        stars = new StarManager(this);
        stars.load();
        chat = new ChatInput(this);
        gui = new Gui(this);

        PluginManager pm = getServer().getPluginManager();
        pm.registerEvents(chat, this);
        pm.registerEvents(gui, this);
        pm.registerEvents(new ItemListener(this), this);

        BigWinCommand cmd = new BigWinCommand(this);
        PluginCommand pc = getCommand("bigwin");
        if (pc != null) {
            pc.setExecutor(cmd);
            pc.setTabCompleter(cmd);
        }
        getLogger().info("BigWin wlaczony. Gwiazdek: " + stars.all().size());
    }

    @Override
    public void onDisable() {
        if (stars != null) stars.save();
    }

    public void reload() {
        reloadConfig();
        stars.load();
    }

    public StarManager stars() { return stars; }
    public ChatInput chat() { return chat; }
    public Gui gui() { return gui; }

    public Component color(String s) {
        return LEGACY.deserialize(s);
    }

    /** Linia do lore/nazwy bez domyslnej kursywy. */
    public Component line(String s) {
        return LEGACY.deserialize(s).decoration(TextDecoration.ITALIC, false);
    }

    public String raw(String key) {
        return getConfig().getString("messages." + key, key);
    }

    /** Wiadomosc z prefixem. Pary: {klucz}, wartosc. */
    public Component msg(String key, String... kv) {
        String s = raw(key);
        for (int i = 0; i + 1 < kv.length; i += 2) s = s.replace(kv[i], kv[i + 1]);
        return LEGACY.deserialize(getConfig().getString("prefix", "") + s);
    }
}
