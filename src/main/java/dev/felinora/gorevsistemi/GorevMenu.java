package dev.felinora.gorevsistemi;

import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.format.NamedTextColor;
import org.bukkit.Material;
import org.bukkit.entity.Player;
import org.bukkit.event.inventory.InventoryClickEvent;
import org.bukkit.inventory.ItemStack;

import java.util.*;

/** Oyuncuların gördüğü görev menüsü: /gunlukgorev, /haftalikgorev, /aylikgorev */
final class GorevMenu extends Menu {
    private final Player pl;
    private final Kategori kat;
    private final Map<Integer, Gorev> slotlar = new HashMap<>();

    GorevMenu(GorevSistemi p, Player pl, Kategori kat) {
        super(p, 54, GorevSistemi.MM.deserialize("<dark_gray>" + kat.ad + " Görevler"));
        this.pl = pl;
        this.kat = kat;
        ciz();
    }

    static List<Integer> yerlesim(int n) {
        List<Integer> l = new ArrayList<>();
        if (n <= 4) {
            for (int i = 0; i < n; i++) l.add(22 - (n - 1) + i * 2);
        } else {
            int[] satirlar = {19, 28, 37};
            for (int i = 0; i < Math.min(n, 21); i++) l.add(satirlar[i / 7] + i % 7);
        }
        return l;
    }

    void ciz() {
        inv.clear();
        slotlar.clear();
        cerceve();
        OyuncuVeri v = p.oyuncuYukle(pl.getUniqueId());
        List<Gorev> list = p.aktifGorevler(v, kat);
        OyuncuVeri.KatVeri kv = v.kat(kat);
        int biten = 0;
        for (Gorev g : list) if (p.tamamMi(v, kat, g)) biten++;

        inv.setItem(4, parlat(esya(kat.ikon, kat.renk + "<b>" + kat.ad + " Görevler",
                "<gray>Yenilenmesine: <yellow>" + p.kalanSure(kat),
                "<gray>Tamamlanan: <white>" + biten + "<gray>/" + list.size(),
                "",
                "<dark_gray>Görevler dönem bitince sıfırlanır,",
                "<dark_gray>ödüllerini almayı unutma!")));

        List<Integer> yer = yerlesim(list.size());
        for (int i = 0; i < yer.size(); i++) {
            Gorev g = list.get(i);
            inv.setItem(yer.get(i), gorevEsyasi(g, kv.ilerleme.getOrDefault(g.id, 0), kv.alinan.contains(g.id)));
            slotlar.put(yer.get(i), g);
        }
        if (list.isEmpty())
            inv.setItem(22, esya(Material.BARRIER, "<red>Şu an görev yok", "<gray>Yetkililer henüz görev eklemedi."));

        sekmeler(kat);

        Havuz h = p.havuzlar.get(kat);
        if (!h.bonus.bos()) {
            List<Component> lore = new ArrayList<>();
            lore.add(GorevSistemi.MM.deserialize("<gray>Bu dönemin tüm görevlerini bitir,"));
            lore.add(GorevSistemi.MM.deserialize("<gray>ekstra ödülü kap!"));
            lore.add(Component.empty());
            lore.add(GorevSistemi.MM.deserialize("<gold>Bonus:"));
            lore.addAll(h.bonus.satirlar());
            lore.add(Component.empty());
            lore.add(GorevSistemi.MM.deserialize(kv.bonusAlindi ? "<green>✔ Alındı"
                    : p.bonusHazir(v, kat) ? "<yellow><b>▶ Tıkla ve al!" : "<red>✘ " + biten + "/" + list.size() + " tamamlandı"));
            ItemStack b = esya(kv.bonusAlindi ? Material.ENDER_CHEST : Material.CHEST,
                    GorevSistemi.MM.deserialize("<gold><b>✦ Tamamlama Bonusu"), lore);
            if (p.bonusHazir(v, kat)) parlat(b);
            inv.setItem(49, b);
        }

        boolean bekleyen = false;
        for (Gorev g : list) if (p.tamamMi(v, kat, g) && !kv.alinan.contains(g.id)) bekleyen = true;
        if (bekleyen || p.bonusHazir(v, kat))
            inv.setItem(51, parlat(esya(Material.HOPPER, "<green><b>Tümünü Al", "<gray>Bekleyen tüm ödülleri alır.")));
        if (pl.hasPermission("gorevsistemi.admin"))
            inv.setItem(53, esya(Material.WRITABLE_BOOK, "<red><b>Düzenle <gray>(yetkili)",
                    "<gray>Bu kategorinin görev havuzunu", "<gray>ve ödüllerini düzenle."));
    }

    static ItemStack gorevEsyasi(Gorev g, int ilerleme, boolean alindi) {
        boolean bitti = ilerleme >= g.miktar;
        List<Component> lore = new ArrayList<>();
        lore.add(GorevSistemi.MM.deserialize("<dark_gray>" + g.tur.ad + (g.tur.hedefsiz || g.hedef.isEmpty() ? "" : " • " + kisalt(g.hedefYazi()))));
        lore.add(Component.empty());
        lore.add(GorevSistemi.MM.deserialize("<gray>İlerleme:"));
        lore.add(Component.text(" ").append(GorevSistemi.cubuk(Math.min(ilerleme, g.miktar), g.miktar, 15)));
        lore.add(Component.empty());
        lore.add(Component.text("Ödüller:", NamedTextColor.GOLD));
        lore.addAll(g.odul.satirlar());
        lore.add(Component.empty());
        lore.add(GorevSistemi.MM.deserialize(alindi ? "<green>✔ Ödül alındı"
                : bitti ? "<yellow><b>▶ Tamamlandı! Ödülü almak için tıkla" : "<gray>⌛ Devam ediyor"));
        ItemStack it = esya(alindi ? Material.LIME_STAINED_GLASS_PANE : g.ikon, GorevSistemi.yazi(g.ad), lore);
        if (bitti && !alindi) parlat(it);
        return it;
    }

    private static String kisalt(String s) {
        return s.length() > 40 ? s.substring(0, 37) + "..." : s;
    }

    @Override
    void tikla(InventoryClickEvent e, Player pl, int slot) {
        OyuncuVeri v = p.oyuncuYukle(pl.getUniqueId());
        Gorev g = slotlar.get(slot);
        if (g != null) {
            if (!p.odulAl(pl, v, kat, g) && !p.tamamMi(v, kat, g)) GorevSistemi.ses(pl, "block.note_block.bass", 0.8f);
            ciz();
            return;
        }
        Kategori k = sekme(slot, inv.getSize());
        if (k != null && k != kat) { new GorevMenu(p, pl, k).ac(pl); GorevSistemi.ses(pl, "ui.button.click", 1.2f); return; }
        if (slot == 49) { if (!p.bonusAl(pl, v, kat)) GorevSistemi.ses(pl, "block.note_block.bass", 0.8f); ciz(); }
        else if (slot == 51) {
            for (Gorev x : p.aktifGorevler(v, kat)) p.odulAl(pl, v, kat, x);
            p.bonusAl(pl, v, kat);
            ciz();
        } else if (slot == 53 && pl.hasPermission("gorevsistemi.admin")) new HavuzMenu(p, kat).ac(pl);
    }
}
