package pl.firestar.bigwin;

import org.bukkit.Material;

import java.util.ArrayList;
import java.util.List;

/** Jedna gwiazdka BigWin (mozna miec ich wiele, kazda z wlasnymi dropami). */
public final class Star {
    public final String id;
    public String name = "&6&lBigWin";
    public Material material = Material.NETHER_STAR;
    public Integer customModelData = null;
    public boolean glow = true;
    public String title = null;      // opcjonalne nadpisanie tytulu ogloszenia
    public String subtitle = null;   // opcjonalne nadpisanie podtytulu
    public final List<Drop> drops = new ArrayList<>();

    public Star(String id) {
        this.id = id;
    }

    public double totalWeight() {
        double t = 0;
        for (Drop d : drops) t += d.weight;
        return t;
    }
}
