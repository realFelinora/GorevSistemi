package dev.felinora.gorevsistemi;

import org.bukkit.Bukkit;
import org.bukkit.OfflinePlayer;
import org.bukkit.command.Command;
import org.bukkit.command.CommandSender;
import org.bukkit.command.TabExecutor;
import org.bukkit.entity.Player;
import org.jetbrains.annotations.NotNull;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

/** /gunlukgorev, /haftalikgorev, /aylikgorev, /gorevler */
final class Komut implements TabExecutor {
    private static final List<String> ALT = List.of("duzenle", "yenidensec", "sifirla", "ayarla", "yenile", "yardim");
    private final GorevSistemi p;

    Komut(GorevSistemi p) { this.p = p; }

    @Override
    public boolean onCommand(@NotNull CommandSender s, @NotNull Command cmd, @NotNull String label, String[] a) {
        Kategori kat = Kategori.komuttan(cmd.getName());
        boolean admin = s.hasPermission("gorevsistemi.admin");

        if (a.length == 0 || !admin) {
            if (!(s instanceof Player pl)) { p.yaz(s, "<red>Bu komut oyun içinden kullanılır."); return true; }
            if (!s.hasPermission("gorevsistemi.kullan")) { p.yaz(s, "<red>Yetkin yok."); return true; }
            new GorevMenu(p, pl, kat).ac(pl);
            return true;
        }

        switch (a[0].toLowerCase(Locale.ROOT)) {
            case "duzenle", "edit" -> {
                if (!(s instanceof Player pl)) { p.yaz(s, "<red>Oyun içinden kullan."); return true; }
                new HavuzMenu(p, kat).ac(pl);
            }
            case "yenidensec" -> {
                p.yenidenSec(kat);
                p.yaz(s, "<green>" + kat.ad + " görevleri yeniden seçildi.");
            }
            case "sifirla" -> {
                if (a.length < 2) { p.yaz(s, "<red>Kullanım: /" + label + " sifirla <oyuncu>"); return true; }
                OyuncuVeri v = veri(s, a[1]);
                if (v == null) return true;
                OyuncuVeri.KatVeri kv = v.kat(kat);
                kv.ilerleme.clear();
                kv.alinan.clear();
                kv.bonusAlindi = false;
                p.oyuncuKaydet(v);
                p.yaz(s, "<green>" + a[1] + " için bu dönemin " + kat.ad.toLowerCase(new Locale("tr")) + " ilerlemesi sıfırlandı.");
            }
            case "ayarla" -> {
                if (a.length < 4) { p.yaz(s, "<red>Kullanım: /" + label + " ayarla <oyuncu> <görevId> <miktar>"); return true; }
                Gorev g = p.havuzlar.get(kat).gorevler.get(a[2]);
                if (g == null) { p.yaz(s, "<red>Böyle bir görev yok: " + a[2]); return true; }
                int n;
                try { n = Math.max(0, Integer.parseInt(a[3])); } catch (NumberFormatException e) { p.yaz(s, "<red>Geçersiz sayı."); return true; }
                OyuncuVeri v = veri(s, a[1]);
                if (v == null) return true;
                p.aktifGorevler(v, kat); // dönem kontrolü
                v.kat(kat).ilerleme.put(g.id, Math.min(n, g.miktar));
                if (n < g.miktar) v.kat(kat).alinan.remove(g.id);
                p.oyuncuKaydet(v);
                p.yaz(s, "<green>" + a[1] + " → " + g.id + " = " + Math.min(n, g.miktar) + "/" + g.miktar);
            }
            case "yenile", "reload" -> {
                for (OyuncuVeri v : p.veriler.values()) if (v.kirli) p.oyuncuKaydet(v);
                p.hepsiniYukle();
                p.yaz(s, "<green>Ayarlar ve görevler yeniden yüklendi.");
            }
            default -> yardim(s, label);
        }
        return true;
    }

    private OyuncuVeri veri(CommandSender s, String ad) {
        Player on = Bukkit.getPlayerExact(ad);
        if (on != null) return p.oyuncuYukle(on.getUniqueId());
        @SuppressWarnings("deprecation") OfflinePlayer op = Bukkit.getOfflinePlayer(ad);
        if (!op.hasPlayedBefore()) { p.yaz(s, "<red>Oyuncu bulunamadı: " + ad); return null; }
        return p.veriAl(op.getUniqueId());
    }

    private void yardim(CommandSender s, String l) {
        p.yaz(s, "<gold>Görev Sistemi - yetkili komutları");
        for (String[] k : new String[][]{
                {"", "Görev menüsünü açar"},
                {" duzenle", "Görev havuzunu ve ödülleri GUI ile düzenle"},
                {" yenidensec", "Bu dönemin görevlerini yeniden seç"},
                {" sifirla <oyuncu>", "Oyuncunun bu dönemki ilerlemesini sıfırla"},
                {" ayarla <oyuncu> <id> <miktar>", "İlerlemeyi elle ayarla"},
                {" yenile", "config.yml ve gorevler.yml'yi yeniden yükle"}})
            s.sendMessage(GorevSistemi.MM.deserialize("<yellow>/" + l + GorevSistemi.MM.escapeTags(k[0]) + " <dark_gray>- <gray>" + k[1]));
    }

    @Override
    public List<String> onTabComplete(@NotNull CommandSender s, @NotNull Command cmd, @NotNull String label, String[] a) {
        if (!s.hasPermission("gorevsistemi.admin")) return List.of();
        List<String> l = new ArrayList<>();
        if (a.length == 1) {
            for (String x : ALT) if (x.startsWith(a[0].toLowerCase(Locale.ROOT))) l.add(x);
        } else if (a.length == 2 && (a[0].equalsIgnoreCase("sifirla") || a[0].equalsIgnoreCase("ayarla"))) {
            for (Player pl : Bukkit.getOnlinePlayers()) if (pl.getName().toLowerCase().startsWith(a[1].toLowerCase())) l.add(pl.getName());
        } else if (a.length == 3 && a[0].equalsIgnoreCase("ayarla")) {
            for (String id : p.havuzlar.get(Kategori.komuttan(cmd.getName())).gorevler.keySet()) if (id.startsWith(a[2])) l.add(id);
        }
        return l;
    }
}
