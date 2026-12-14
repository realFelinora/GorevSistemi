package dev.felinora.gorevsistemi;

import net.kyori.adventure.text.Component;
import org.bukkit.Material;
import org.bukkit.entity.Player;
import org.bukkit.event.inventory.InventoryClickEvent;
import org.bukkit.inventory.ItemStack;

import java.util.ArrayList;
import java.util.List;

/** Ödül düzenleyici: üstteki 36 slota eşya koy/çıkar, alttan XP ve komut ekle. Kapatınca kaydedilir. */
final class OdulMenu extends Menu {
    private static final int ALAN = 36;
    private final Oduller o;
    private final Runnable geri;
    private final String baslik;

    OdulMenu(GorevSistemi p, Oduller o, String baslik, Runnable geri) {
        super(p, 54, GorevSistemi.MM.deserialize("<dark_red>✎ <dark_gray>" + baslik));
        this.o = o;
        this.geri = geri;
        this.baslik = baslik;
        for (int i = 0; i < Math.min(ALAN, o.esyalar.size()); i++) inv.setItem(i, o.esyalar.get(i).clone());
        butonlar();
    }

    private void butonlar() {
        doldur(Material.GRAY_STAINED_GLASS_PANE, 36, 37, 38, 39, 40, 41, 42, 43, 44, 46, 48, 50, 52);
        inv.setItem(45, esya(Material.ARROW, "<white>◀ Kaydet ve geri dön"));
        inv.setItem(47, esya(Material.EXPERIENCE_BOTTLE, "<green><b>XP Ödülü: <white>" + o.xp,
                "<green>Sol <gray>+10   <green>Shift+Sol <gray>+100",
                "<red>Sağ <gray>-10   <red>Shift+Sağ <gray>-100"));
        inv.setItem(49, esya(Material.BOOK, "<gold><b>Nasıl kullanılır?",
                "<gray>Üstteki boşluğa koyduğun her eşya",
                "<gray>ödül olur, çıkardığın silinir.",
                "<gray>Büyülü/isimli eşyalar da olur.",
                "",
                "<green>Menüden çıkınca kaydedilir."));
        List<Component> kl = new ArrayList<>();
        kl.add(GorevSistemi.MM.deserialize("<gray>Konsoldan çalışır. <white>%oyuncu%</white> = oyuncu adı"));
        kl.add(GorevSistemi.MM.deserialize("<dark_gray>ör: eco give %oyuncu% 500"));
        kl.add(Component.empty());
        if (o.komutlar.isEmpty()) kl.add(GorevSistemi.MM.deserialize("<dark_gray>Henüz komut yok"));
        for (int i = 0; i < o.komutlar.size(); i++) {
            String[] k = o.komutlar.get(i);
            kl.add(GorevSistemi.MM.deserialize("<white>" + (i + 1) + ". <yellow>/" + GorevSistemi.MM.escapeTags(k[0])));
            if (!k[1].isEmpty()) kl.add(GorevSistemi.MM.deserialize("   <gray>→ ").append(GorevSistemi.yazi(k[1])));
        }
        kl.add(Component.empty());
        kl.add(GorevSistemi.MM.deserialize("<green>Sol tık <gray>komut ekle"));
        kl.add(GorevSistemi.MM.deserialize("<red>Sağ tık <gray>son komutu sil"));
        inv.setItem(51, esya(Material.COMMAND_BLOCK, GorevSistemi.MM.deserialize("<light_purple><b>Komut Ödülleri: <white>" + o.komutlar.size()), kl));
        inv.setItem(53, esya(Material.EMERALD, "<green><b>Önizleme", "<gray>Oyuncular ödülü şöyle görür:"));
        ItemStack on = inv.getItem(53);
        var meta = on.getItemMeta();
        List<Component> l = new ArrayList<>(meta.lore());
        esyalariOku();
        l.addAll(o.satirlar());
        meta.lore(l);
        on.setItemMeta(meta);
    }

    private void esyalariOku() {
        o.esyalar.clear();
        for (int i = 0; i < ALAN; i++) {
            ItemStack it = inv.getItem(i);
            if (it != null && !it.getType().isAir()) o.esyalar.add(it.clone());
        }
    }

    @Override boolean serbest(int slot) { return slot < ALAN; }
    @Override boolean shiftSerbest() { return true; }

    @Override
    void tikla(InventoryClickEvent e, Player pl, int slot) {
        switch (slot) {
            case 45 -> p.sonra(geri);
            case 47 -> {
                int d = e.isShiftClick() ? 100 : 10;
                o.xp = Math.max(0, o.xp + (e.isRightClick() ? -d : d));
                GorevSistemi.ses(pl, "ui.button.click", 1.4f);
                butonlar();
                p.gorevleriKaydet();
            }
            case 51 -> {
                if (e.isRightClick()) {
                    if (!o.komutlar.isEmpty()) o.komutlar.remove(o.komutlar.size() - 1);
                    butonlar();
                    p.gorevleriKaydet();
                    return;
                }
                p.sor(pl, "<yellow>Komutu yaz <gray>(başında / olmadan). <white>%oyuncu%</white> = oyuncu adı. ör: <white>eco give %oyuncu% 500",
                        komut -> p.sor(pl, "<yellow>Oyuncuların göreceği açıklamayı yaz <gray>(ör: <gold>500$</gold>). Boş bırakmak için <white>-</white> yaz.",
                                aciklama -> {
                                    o.komutlar.add(new String[]{komut.startsWith("/") ? komut.substring(1) : komut,
                                            aciklama.equals("-") ? "" : aciklama});
                                    p.gorevleriKaydet();
                                    yeniden(pl);
                                }, () -> yeniden(pl)),
                        () -> yeniden(pl));
            }
            default -> {}
        }
    }

    private void yeniden(Player pl) {
        new OdulMenu(p, o, baslik, geri).ac(pl);
    }

    @Override
    void kapandi(Player pl) {
        esyalariOku();
        p.gorevleriKaydet();
    }
}
