package dev.felinora.gorevsistemi;

import org.bukkit.Material;
import org.bukkit.entity.Player;
import org.bukkit.event.inventory.InventoryClickEvent;
import org.bukkit.inventory.ItemStack;

import java.util.Locale;

/** Yetkili menüsü: tek bir görevi düzenleme. */
final class DuzenleMenu extends Menu {
    private final Kategori kat;
    private final Gorev g;

    DuzenleMenu(GorevSistemi p, Kategori kat, Gorev g) {
        super(p, 54, GorevSistemi.MM.deserialize("<dark_red>✎ <dark_gray>Görev: " + g.id));
        this.kat = kat;
        this.g = g;
        ciz();
    }

    void ciz() {
        inv.clear();
        cerceve();
        // önizleme
        inv.setItem(4, GorevMenu.gorevEsyasi(g, 0, false));

        inv.setItem(19, esya(g.ikon, "<yellow><b>İkon",
                "<gray>Şu an: <white>" + g.ikon.name(),
                "", "<green>Elindeki eşyayı buraya tıklat", "<gray>ikon o eşya olsun."));
        inv.setItem(21, esya(Material.NAME_TAG, GorevSistemi.MM.deserialize("<yellow><b>Ad: ").append(GorevSistemi.yazi(g.ad)),
                java.util.List.of(GorevSistemi.MM.deserialize("<gray>Renk: <green>\\<green></green> veya &a"),
                        GorevSistemi.MM.deserialize(""), GorevSistemi.MM.deserialize("<green>▶ Değiştirmek için tıkla"))));
        inv.setItem(23, esya(g.tur.ikon, "<yellow><b>Tür: <white>" + g.tur.ad,
                "<gray>Görevin neyi saydığı.",
                "", "<green>Sol tık <gray>sonraki   <red>Sağ tık <gray>önceki"));
        if (g.tur.hedefsiz) {
            inv.setItem(25, esya(Material.STRUCTURE_VOID, "<yellow><b>Hedef", "<gray>Bu tür hedef kullanmaz."));
        } else {
            inv.setItem(25, esya(Material.TARGET, "<yellow><b>Hedef: <aqua>" + kisalt(g.hedefYazi()),
                    "<gray>" + g.tur.ipucu,
                    "",
                    "<green>Sol tık <gray>yazarak ayarla",
                    "<green>Elinde eşya/blok/yumurta ile tık <gray>ekle",
                    "<red>Sağ tık <gray>hepsi (hedefsiz)"));
        }
        inv.setItem(29, esya(Material.EXPERIENCE_BOTTLE, "<yellow><b>Miktar: <white>" + g.miktar,
                "<green>Sol <gray>+1   <green>Shift+Sol <gray>+10",
                "<red>Sağ <gray>-1   <red>Shift+Sağ <gray>-10"));
        inv.setItem(30, esya(Material.OAK_SIGN, "<yellow><b>Miktarı Yaz", "<gray>Sohbete sayıyı yazarak ayarla."));
        inv.setItem(32, esya(Material.CHEST, "<gold><b>Ödüller",
                "<gray>Eşya, XP ve komut ödüllerini", "<gray>düzenle.", "", "<green>▶ Tıkla"));
        inv.setItem(33, esya(g.aktif ? Material.LIME_DYE : Material.GRAY_DYE,
                g.aktif ? "<green><b>Aktif" : "<red><b>Pasif",
                "<gray>Pasif görevler seçilmez ama", "<gray>silinmez.", "", "<yellow>▶ Değiştirmek için tıkla"));

        inv.setItem(45, esya(Material.ARROW, "<white>◀ Geri"));
        inv.setItem(47, esya(Material.EMERALD, "<green>Ödülleri Test Et", "<gray>Ödüller sana verilir."));
        inv.setItem(53, esya(Material.LAVA_BUCKET, "<red><b>Görevi Sil", "<gray>Geri alınamaz!", "", "<red>Shift + Sağ tık <gray>ile sil"));
    }

    private static String kisalt(String s) { return s.length() > 32 ? s.substring(0, 29) + "..." : s; }

    private void degisti() {
        p.gorevleriKaydet();
        ciz();
    }

    @Override
    void tikla(InventoryClickEvent e, Player pl, int slot) {
        ItemStack imlec = e.getCursor();
        boolean imlecDolu = imlec != null && !imlec.getType().isAir();
        switch (slot) {
            case 19 -> {
                if (!imlecDolu) { p.yaz(pl, "<gray>Envanterinden bir eşya al ve ikon slotuna tıklat."); return; }
                g.ikon = imlec.getType();
                degisti();
            }
            case 21 -> p.sor(pl, "<yellow>Görevin yeni adını yaz. <gray>(ör: <green>50 Zombi Öldür</green> veya &a50 Zombi Öldür)",
                    s -> { g.ad = s; p.gorevleriKaydet(); yeniden(pl); }, () -> yeniden(pl));
            case 23 -> {
                Tur[] t = Tur.values();
                int i = (g.tur.ordinal() + (e.isRightClick() ? t.length - 1 : 1)) % t.length;
                g.tur = t[i];
                g.hedefCoz();
                GorevSistemi.ses(pl, "ui.button.click", 1.2f);
                degisti();
            }
            case 25 -> {
                if (g.tur.hedefsiz) return;
                if (imlecDolu) {
                    String ad = imlec.getType().name();
                    if (ad.endsWith("_SPAWN_EGG")) ad = ad.substring(0, ad.length() - 10);
                    g.hedef.removeIf(h -> h.equalsIgnoreCase("hepsi"));
                    if (!g.hedef.contains(ad)) g.hedef.add(ad);
                    g.hedefCoz();
                    degisti();
                } else if (e.isRightClick()) {
                    g.hedef.clear();
                    g.hedefCoz();
                    degisti();
                } else {
                    p.sor(pl, "<yellow>Hedefleri virgülle yaz. <gray>" + g.tur.ipucu + "  <dark_gray>(hepsi = hedefsiz)",
                            s -> {
                                g.hedef.clear();
                                for (String h : s.split("[,\\s]+")) {
                                    if (h.isBlank()) continue;
                                    g.hedef.add(h.startsWith("#") ? h.toLowerCase(Locale.ROOT) : h.toUpperCase(Locale.ROOT));
                                }
                                if (g.hedef.stream().anyMatch(h -> h.equalsIgnoreCase("HEPSI"))) g.hedef.clear();
                                g.hedefCoz();
                                p.gorevleriKaydet();
                                yeniden(pl);
                            }, () -> yeniden(pl));
                }
            }
            case 29 -> {
                int d = e.isShiftClick() ? 10 : 1;
                g.miktar = Math.max(1, g.miktar + (e.isRightClick() ? -d : d));
                GorevSistemi.ses(pl, "ui.button.click", 1.4f);
                degisti();
            }
            case 30 -> p.sor(pl, "<yellow>Miktarı yaz. <gray>(ör: 200)", s -> {
                try {
                    g.miktar = Math.max(1, Integer.parseInt(s.replace(".", "")));
                    p.gorevleriKaydet();
                } catch (NumberFormatException ex) {
                    p.yaz(pl, "<red>Geçerli bir sayı değil: " + s);
                }
                yeniden(pl);
            }, () -> yeniden(pl));
            case 32 -> new OdulMenu(p, g.odul, "Ödüller: " + g.id, () -> yeniden(pl)).ac(pl);
            case 33 -> { g.aktif = !g.aktif; degisti(); }
            case 45 -> new HavuzMenu(p, kat).ac(pl);
            case 47 -> { g.odul.ver(pl); p.yaz(pl, "<green>Ödüller sana verildi (test)."); }
            case 53 -> {
                if (!(e.isShiftClick() && e.isRightClick())) { p.yaz(pl, "<gray>Silmek için <red>Shift + Sağ tık</red> yap."); return; }
                p.havuzlar.get(kat).gorevler.remove(g.id);
                p.gorevleriKaydet();
                p.yaz(pl, "<red>Görev silindi: </red><white>" + g.id);
                new HavuzMenu(p, kat).ac(pl);
            }
            default -> {}
        }
    }

    private void yeniden(Player pl) {
        // görev bu arada silindiyse havuza dön
        if (p.havuzlar.get(kat).gorevler.get(g.id) != g) new HavuzMenu(p, kat).ac(pl);
        else new DuzenleMenu(p, kat, g).ac(pl);
    }
}
