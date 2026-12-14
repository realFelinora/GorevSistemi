package dev.felinora.gorevsistemi;

import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.format.TextDecoration;
import org.bukkit.Bukkit;
import org.bukkit.Material;
import org.bukkit.enchantments.Enchantment;
import org.bukkit.entity.Player;
import org.bukkit.event.inventory.InventoryClickEvent;
import org.bukkit.inventory.Inventory;
import org.bukkit.inventory.InventoryHolder;
import org.bukkit.inventory.ItemFlag;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.ItemMeta;
import org.jetbrains.annotations.NotNull;

import java.util.ArrayList;
import java.util.List;

/** Tüm GUI'lerin ortak tabanı. Tıklamalar Dinleyici üzerinden buraya gelir. */
abstract class Menu implements InventoryHolder {
    protected final GorevSistemi p;
    protected final Inventory inv;

    Menu(GorevSistemi p, int boyut, Component baslik) {
        this.p = p;
        this.inv = Bukkit.createInventory(this, boyut, baslik);
    }

    abstract void tikla(InventoryClickEvent e, Player pl, int slot);

    /** Oyuncunun eşya koyup alabildiği üst slotlar. */
    boolean serbest(int slot) { return false; }
    /** Alttaki (oyuncu) envanterine normal tıklama serbest mi. */
    boolean altSerbest() { return true; }
    /** Alttan üste shift-click serbest mi. */
    boolean shiftSerbest() { return false; }

    void kapandi(Player pl) {}

    void ac(Player pl) { pl.openInventory(inv); }

    @Override
    public @NotNull Inventory getInventory() { return inv; }

    // ---------------------------------------------------------------- eşya yardımcıları

    static ItemStack esya(Material m, Component ad, List<Component> lore) {
        ItemStack i = new ItemStack(m);
        ItemMeta meta = i.getItemMeta();
        meta.displayName(ad.decoration(TextDecoration.ITALIC, false));
        if (lore != null && !lore.isEmpty()) {
            List<Component> l = new ArrayList<>();
            for (Component c : lore) l.add(c.decoration(TextDecoration.ITALIC, false));
            meta.lore(l);
        }
        meta.addItemFlags(ItemFlag.values());
        i.setItemMeta(meta);
        return i;
    }

    static ItemStack esya(Material m, String adMM, String... loreMM) {
        List<Component> l = new ArrayList<>();
        for (String s : loreMM) l.add(GorevSistemi.MM.deserialize(s));
        return esya(m, GorevSistemi.MM.deserialize(adMM), l);
    }

    static ItemStack parlat(ItemStack i) {
        ItemMeta meta = i.getItemMeta();
        meta.addEnchant(Enchantment.LURE, 1, true);
        meta.addItemFlags(ItemFlag.HIDE_ENCHANTS);
        i.setItemMeta(meta);
        return i;
    }

    void doldur(Material m, int... slotlar) {
        ItemStack cam = esya(m, "<dark_gray>·");
        for (int s : slotlar) inv.setItem(s, cam);
    }

    void cerceve() {
        int n = inv.getSize();
        ItemStack cam = esya(Material.BLACK_STAINED_GLASS_PANE, "<dark_gray>·");
        for (int i = 0; i < n; i++) if (i < 9 || i >= n - 9 || i % 9 == 0 || i % 9 == 8) inv.setItem(i, cam);
    }

    /** Kategori sekmeleri (45, 46, 47). */
    void sekmeler(Kategori secili) {
        int s = inv.getSize() - 9;
        for (Kategori k : Kategori.values()) {
            ItemStack it = esya(k.ikon, k.renk + "<b>" + k.ad + " Görevler",
                    k == secili ? "<green>▶ Şu an buradasın" : "<gray>Geçmek için tıkla");
            if (k == secili) parlat(it);
            inv.setItem(s + k.ordinal(), it);
        }
    }

    static Kategori sekme(int slot, int boyut) {
        int i = slot - (boyut - 9);
        return i >= 0 && i < Kategori.values().length ? Kategori.values()[i] : null;
    }
}
