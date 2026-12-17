package pl.firestar.bigwin;

import org.bukkit.Bukkit;
import org.bukkit.command.Command;
import org.bukkit.command.CommandExecutor;
import org.bukkit.command.CommandSender;
import org.bukkit.command.TabCompleter;
import org.bukkit.entity.Player;
import org.bukkit.inventory.ItemStack;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.stream.Collectors;

public final class BigWinCommand implements CommandExecutor, TabCompleter {

    private static final List<String> SUBS = List.of(
            "admin", "create", "delete", "edit", "list", "give", "roll", "preview",
            "addcmd", "setname", "setmodel", "reload");

    private final BigWinPlugin plugin;

    public BigWinCommand(BigWinPlugin plugin) {
        this.plugin = plugin;
    }

    @Override
    public boolean onCommand(CommandSender s, Command c, String label, String[] a) {
        if (a.length == 0) {
            help(s);
            return true;
        }
        String sub = a[0].toLowerCase();

        if (sub.equals("preview")) {
            if (!s.hasPermission("bigwin.preview")) { s.sendMessage(plugin.msg("no-permission")); return true; }
        } else if (!s.hasPermission("bigwin.admin")) {
            s.sendMessage(plugin.msg("no-permission"));
            return true;
        }

        switch (sub) {
            case "admin" -> {
                if (!(s instanceof Player p)) { s.sendMessage(plugin.msg("only-player")); return true; }
                plugin.gui().openMain(p);
            }
            case "create" -> {
                if (a.length < 2) { s.sendMessage(plugin.color("&7/bigwin create <id>")); return true; }
                String id = a[1].toLowerCase();
                if (!id.matches("[a-z0-9_-]+")) { s.sendMessage(plugin.msg("invalid-id")); return true; }
                Star st = plugin.stars().create(id);
                if (st == null) { s.sendMessage(plugin.msg("star-exists")); return true; }
                s.sendMessage(plugin.msg("star-created", "{id}", id));
                if (s instanceof Player p) plugin.gui().openEditor(p, st);
            }
            case "delete" -> {
                Star st = star(s, a, 1);
                if (st == null) return true;
                plugin.stars().remove(st.id);
                s.sendMessage(plugin.msg("star-deleted", "{id}", st.id));
            }
            case "edit" -> {
                if (!(s instanceof Player p)) { s.sendMessage(plugin.msg("only-player")); return true; }
                Star st = star(s, a, 1);
                if (st != null) plugin.gui().openEditor(p, st);
            }
            case "list" -> {
                s.sendMessage(plugin.color("&6&lBigWin &8» &7Gwiazdki:"));
                for (Star st : plugin.stars().all()) {
                    s.sendMessage(plugin.color(" &8- &f" + st.id + " &7(dropow: &f" + st.drops.size() + "&7) " + st.name));
                }
            }
            case "give" -> {
                Star st = star(s, a, 1);
                if (st == null) return true;
                Player target = a.length > 2 ? Bukkit.getPlayerExact(a[2]) : (s instanceof Player p ? p : null);
                if (target == null) { s.sendMessage(plugin.msg("unknown-player")); return true; }
                int amount = 1;
                if (a.length > 3) {
                    try { amount = Math.max(1, Integer.parseInt(a[3])); }
                    catch (NumberFormatException ex) { s.sendMessage(plugin.msg("invalid-number")); return true; }
                }
                target.getInventory().addItem(plugin.stars().createItem(st, amount)).values()
                        .forEach(l -> target.getWorld().dropItemNaturally(target.getLocation(), l));
                s.sendMessage(plugin.msg("given", "{amount}", String.valueOf(amount), "{id}", st.id, "{player}", target.getName()));
                target.sendMessage(plugin.msg("received"));
            }
            case "roll" -> {
                // /bigwin roll <id> <gracz>  - natychmiastowe losowanie (np. jako nagroda w crate: komenda konsoli)
                Star st = star(s, a, 1);
                if (st == null) return true;
                if (a.length < 3) { s.sendMessage(plugin.color("&7/bigwin roll <id> <gracz>")); return true; }
                Player target = Bukkit.getPlayerExact(a[2]);
                if (target == null) { s.sendMessage(plugin.msg("unknown-player")); return true; }
                Drop d = plugin.stars().roll(st);
                if (d == null) { s.sendMessage(plugin.msg("no-drops")); return true; }
                plugin.stars().award(target, st, d);
                s.sendMessage(plugin.msg("rolled", "{player}", target.getName()));
            }
            case "preview" -> {
                Star st = star(s, a, 1);
                if (st == null) return true;
                Player target = a.length > 2 && s.hasPermission("bigwin.admin") ? Bukkit.getPlayerExact(a[2])
                        : (s instanceof Player p ? p : null);
                if (target == null) { s.sendMessage(plugin.msg("unknown-player")); return true; }
                plugin.gui().openPreview(target, st);
            }
            case "addcmd" -> {
                // /bigwin addcmd <id> <waga> <komenda...>  (ikona = item w rece)
                if (!(s instanceof Player p)) { s.sendMessage(plugin.msg("only-player")); return true; }
                if (a.length < 4) { s.sendMessage(plugin.color("&7/bigwin addcmd <id> <waga> <komenda z %player%>")); return true; }
                Star st = star(s, a, 1);
                if (st == null) return true;
                ItemStack hand = p.getInventory().getItemInMainHand();
                if (hand.getType().isAir()) { s.sendMessage(plugin.msg("need-item")); return true; }
                if (st.drops.size() >= 45) { s.sendMessage(plugin.msg("drops-full")); return true; }
                double w;
                try { w = Double.parseDouble(a[2].replace(',', '.')); if (w <= 0) throw new NumberFormatException(); }
                catch (NumberFormatException ex) { s.sendMessage(plugin.msg("invalid-number")); return true; }
                Drop d = new Drop(hand.clone(), w);
                d.command = String.join(" ", Arrays.copyOfRange(a, 3, a.length));
                if (d.command.startsWith("/")) d.command = d.command.substring(1);
                st.drops.add(d);
                plugin.stars().save();
                s.sendMessage(plugin.msg("drop-added"));
            }
            case "setname" -> {
                Star st = star(s, a, 1);
                if (st == null) return true;
                if (a.length < 3) { s.sendMessage(plugin.color("&7/bigwin setname <id> <nazwa>")); return true; }
                st.name = String.join(" ", Arrays.copyOfRange(a, 2, a.length));
                plugin.stars().save();
                s.sendMessage(plugin.msg("input-saved"));
            }
            case "setmodel" -> {
                Star st = star(s, a, 1);
                if (st == null) return true;
                if (a.length < 3) { s.sendMessage(plugin.color("&7/bigwin setmodel <id> <liczba|off>")); return true; }
                if (a[2].equalsIgnoreCase("off")) st.customModelData = null;
                else {
                    try { st.customModelData = Integer.parseInt(a[2]); }
                    catch (NumberFormatException ex) { s.sendMessage(plugin.msg("invalid-number")); return true; }
                }
                plugin.stars().save();
                s.sendMessage(plugin.msg("input-saved"));
            }
            case "reload" -> {
                plugin.reload();
                s.sendMessage(plugin.msg("reloaded"));
            }
            default -> help(s);
        }
        return true;
    }

    private Star star(CommandSender s, String[] a, int idx) {
        if (a.length <= idx) {
            s.sendMessage(plugin.msg("unknown-star"));
            return null;
        }
        Star st = plugin.stars().get(a[idx]);
        if (st == null) s.sendMessage(plugin.msg("unknown-star"));
        return st;
    }

    private void help(CommandSender s) {
        s.sendMessage(plugin.color("&6&lBigWin &8» &7Komendy:"));
        String[] lines = {
                "/bigwin admin &8- panel administracyjny",
                "/bigwin create <id> &8- nowa gwiazdka",
                "/bigwin edit <id> &8- edytor dropow",
                "/bigwin delete <id>",
                "/bigwin list",
                "/bigwin give <id> [gracz] [ilosc]",
                "/bigwin roll <id> <gracz> &8- losuj od razu (do crate'ow)",
                "/bigwin preview <id> [gracz]",
                "/bigwin addcmd <id> <waga> <komenda> &8- drop z komenda (ikona = item w rece)",
                "/bigwin setname <id> <nazwa>",
                "/bigwin setmodel <id> <liczba|off>",
                "/bigwin reload"
        };
        for (String l : lines) s.sendMessage(plugin.color(" &e" + l));
    }

    @Override
    public List<String> onTabComplete(CommandSender s, Command c, String label, String[] a) {
        if (!s.hasPermission("bigwin.admin")) {
            return a.length == 1 ? List.of("preview") : List.of();
        }
        if (a.length == 1) return filter(SUBS, a[0]);
        String sub = a[0].toLowerCase();
        if (a.length == 2 && List.of("delete", "edit", "give", "roll", "preview", "addcmd", "setname", "setmodel").contains(sub)) {
            List<String> ids = new ArrayList<>();
            plugin.stars().all().forEach(st -> ids.add(st.id));
            return filter(ids, a[1]);
        }
        if (a.length == 3 && List.of("give", "roll", "preview").contains(sub)) {
            return filter(Bukkit.getOnlinePlayers().stream().map(Player::getName).collect(Collectors.toList()), a[2]);
        }
        if (a.length == 3 && sub.equals("setmodel")) return filter(List.of("off"), a[2]);
        return List.of();
    }

    private List<String> filter(List<String> src, String prefix) {
        String p = prefix.toLowerCase();
        return src.stream().filter(x -> x.toLowerCase().startsWith(p)).collect(Collectors.toList());
    }
}
