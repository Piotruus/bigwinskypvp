package pl.firestar.bigwin;

import org.bukkit.inventory.ItemStack;

/** Pojedynczy drop w gwiazdce. */
public final class Drop {
    public ItemStack item;      // item dawany graczowi (lub ikona, gdy jest komenda)
    public double weight;       // waga losowania
    public String command;      // opcjonalna komenda konsoli (%player%) - wtedy item nie jest dawany
    public String name;         // opcjonalna nazwa do ogloszenia (null = nazwa itemu)

    public Drop(ItemStack item, double weight) {
        this.item = item;
        this.weight = weight;
    }
}
