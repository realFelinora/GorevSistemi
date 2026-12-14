package dev.felinora.gorevsistemi;

import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.format.NamedTextColor;
import org.bukkit.Material;
import org.bukkit.entity.Player;
import org.bukkit.event.inventory.InventoryClickEvent;
import org.bukkit.inventory.ItemStack;

import java.util.ArrayList;
import java.util.List;

/** Yetkili menüsü: bir kategorinin görev havuzu. */
final class HavuzMenu extends Menu {
    private final Kategori kat;
    private final List<Gorev> sira = new ArrayList<>();

    HavuzMenu(GorevSistemi p, Kategori kat) {
        super(p, 54, GorevSistemi.MM.deserialize("<dark_red>✎ <dark_gray>" + kat.ad + " Görev Havuzu"));
        this.kat = kat;
        ciz();
    }

    void ciz() {
        inv.clear();
        sira.clear();
        Havuz h = p.havuzlar.get(kat);
        List<String> secili = p.kisiyeOzel ? List.of() : h.secilen;
        int i = 0;
        for (Gorev g : h.gorevler.values()) {
            if (i >= 45) break;
            List<Component> lore = new ArrayList<>();
            lore.add(GorevSistemi.MM.deserialize("<gray>ID: <white>" + g.id));
            lore.add(GorevSistemi.MM.deserialize("<gray>Tür: <yellow>" + g.tur.ad));
            if (!g.tur.hedefsiz) lore.add(GorevSistemi.MM.deserialize("<gray>Hedef: <aqua>" + g.hedefYazi()));
            lore.add(GorevSistemi.MM.deserialize("<gray>Miktar: <white>" + g.miktar));
            lore.add(Component.empty());
            lore.add(Component.text("Ödüller:", NamedTextColor.GOLD));
            lore.addAll(g.odul.satirlar());
            lore.add(Component.empty());
            if (!g.aktif) lore.add(GorevSistemi.MM.deserialize("<red>✘ Pasif (seçilmez)"));
            else if (h.adet <= 0) lore.add(GorevSistemi.MM.deserialize("<green>✔ Herkese açık (adet: hepsi)"));
            else if (secili.contains(g.id)) lore.add(GorevSistemi.MM.deserialize("<green>✔ Bu dönem seçili"));
            lore.add(GorevSistemi.MM.deserialize("<yellow>▶ Düzenlemek için tıkla"));
            ItemStack it = esya(g.aktif ? g.ikon : Material.GRAY_DYE, GorevSistemi.yazi(g.ad), lore);
            if (secili.contains(g.id) || (h.adet <= 0 && g.aktif)) parlat(it);
            inv.setItem(i++, it);
            sira.add(g);
        }
        doldur(Material.GRAY_STAINED_GLASS_PANE, 45, 46, 47, 48, 49, 50, 51, 52, 53);
        sekmeler(kat);
        inv.setItem(48, esya(Material.COMPARATOR, "<yellow><b>Dönem başına görev: <white>" + (h.adet <= 0 ? "hepsi" : h.adet),
                "<gray>Her dönem havuzdan kaç görev",
                "<gray>rastgele seçilsin. <dark_gray>(0 = hepsi)",
                "",
                "<green>Sol tık <gray>+1   <red>Sağ tık <gray>-1"));
        inv.setItem(49, esya(Material.NETHER_STAR, "<green><b>+ Yeni Görev", "<gray>Havuza yeni bir görev ekler", "<gray>ve düzenleme menüsünü açar."));
        List<Component> bl = new ArrayList<>();
        bl.add(GorevSistemi.MM.deserialize("<gray>Dönemin tüm görevlerini bitirenlere"));
        bl.add(GorevSistemi.MM.deserialize("<gray>verilen ekstra ödül."));
        bl.add(Component.empty());
        bl.addAll(h.bonus.satirlar());
        bl.add(Component.empty());
        bl.add(GorevSistemi.MM.deserialize("<yellow>▶ Düzenlemek için tıkla"));
        inv.setItem(50, esya(Material.CHEST, GorevSistemi.MM.deserialize("<gold><b>✦ Tamamlama Bonusu"), bl));
        inv.setItem(51, esya(Material.ENDER_EYE, "<aqua><b>Seçimi Yenile",
                p.kisiyeOzel ? "<gray>Çevrimiçi oyuncuların bu dönemki" : "<gray>Bu dönemin görevlerini yeniden",
                p.kisiyeOzel ? "<gray>görevlerini yeniden seçer." : "<gray>rastgele seçer. <dark_gray>(ilerleme korunur)",
                "", "<red>Shift + tık <gray>ile onayla"));
        inv.setItem(53, esya(Material.SPYGLASS, "<white><b>Oyuncu Görünümü", "<gray>Menüyü oyuncuların gördüğü gibi aç."));
    }

    @Override
    void tikla(InventoryClickEvent e, Player pl, int slot) {
        Havuz h = p.havuzlar.get(kat);
        if (slot < 45) {
            if (slot < sira.size()) new DuzenleMenu(p, kat, sira.get(slot)).ac(pl);
            return;
        }
        Kategori k = sekme(slot, inv.getSize());
        if (k != null) { if (k != kat) new HavuzMenu(p, k).ac(pl); return; }
        switch (slot) {
            case 48 -> {
                h.adet = Math.max(0, h.adet + (e.isRightClick() ? -1 : 1));
                p.gorevleriKaydet();
                GorevSistemi.ses(pl, "ui.button.click", 1.2f);
                ciz();
            }
            case 49 -> {
                if (h.gorevler.size() >= 45) { p.yaz(pl, "<red>Bir havuzda en fazla 45 görev olabilir."); return; }
                Gorev g = new Gorev(h.yeniId());
                g.hedef.add("STONE");
                g.ikon = Material.STONE;
                g.ad = "<white>10 Taş Kaz";
                g.hedefCoz();
                h.gorevler.put(g.id, g);
                p.gorevleriKaydet();
                new DuzenleMenu(p, kat, g).ac(pl);
            }
            case 50 -> new OdulMenu(p, h.bonus, kat.ad + " Bonusu", () -> new HavuzMenu(p, kat).ac(pl)).ac(pl);
            case 51 -> {
                if (!e.isShiftClick()) { p.yaz(pl, "<gray>Onaylamak için <yellow>Shift + tık</yellow> yap."); return; }
                p.yenidenSec(kat);
                p.yaz(pl, "<green>" + kat.ad + " görevleri yeniden seçildi.");
                ciz();
            }
            case 53 -> new GorevMenu(p, pl, kat).ac(pl);
            default -> {}
        }
    }
}
