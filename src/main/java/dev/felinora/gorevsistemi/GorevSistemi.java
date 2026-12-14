package dev.felinora.gorevsistemi;

import net.kyori.adventure.key.Key;
import net.kyori.adventure.sound.Sound;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.event.ClickEvent;
import net.kyori.adventure.text.format.TextDecoration;
import net.kyori.adventure.text.minimessage.MiniMessage;
import net.kyori.adventure.text.serializer.legacy.LegacyComponentSerializer;
import net.kyori.adventure.title.Title;
import org.bukkit.Bukkit;
import org.bukkit.GameMode;
import org.bukkit.block.Block;
import org.bukkit.command.PluginCommand;
import org.bukkit.configuration.ConfigurationSection;
import org.bukkit.configuration.file.YamlConfiguration;
import org.bukkit.entity.Player;
import org.bukkit.plugin.java.JavaPlugin;

import java.io.File;
import java.io.IOException;
import java.time.*;
import java.time.temporal.TemporalAdjusters;
import java.util.*;
import java.util.concurrent.ConcurrentHashMap;
import java.util.function.Consumer;

public final class GorevSistemi extends JavaPlugin {

    static final MiniMessage MM = MiniMessage.miniMessage();

    final EnumMap<Kategori, Havuz> havuzlar = new EnumMap<>(Kategori.class);
    final Map<UUID, OyuncuVeri> veriler = new HashMap<>();
    final Map<UUID, Soru> sorular = new ConcurrentHashMap<>();
    final Map<UUID, Double> yurume = new HashMap<>();
    /** Son "etkin" görev ilerlemesinin aksiyon barında gösterildiği an (yürüme/oynama bunu ezmesin diye). */
    final Map<UUID, Long> sonAksiyon = new HashMap<>();
    private final Map<String, LinkedHashSet<Long>> koyulan = new HashMap<>();

    record Soru(Consumer<String> cevap, Runnable iptal) {}

    // --- ayarlar ---
    ZoneId bolge;
    int sifirlamaSaati;
    boolean kisiyeOzel, otomatikOdul, aksiyonBar, duyuru, koyulanSayilmaz, spawnerSayilmaz, yaraticiSayilmaz;
    Set<String> haricDunyalar = Set.of();
    String onek;
    boolean yuruVar, oynaVar;

    private File gorevDosyasi, veriDosyasi, oyuncuKlasoru;

    @Override
    public void onEnable() {
        saveDefaultConfig();
        gorevDosyasi = new File(getDataFolder(), "gorevler.yml");
        veriDosyasi = new File(getDataFolder(), "veri.yml");
        oyuncuKlasoru = new File(getDataFolder(), "oyuncular");
        if (!gorevDosyasi.exists()) saveResource("gorevler.yml", false);
        oyuncuKlasoru.mkdirs();
        hepsiniYukle();

        Komut komut = new Komut(this);
        for (String ad : new String[]{"gunlukgorev", "haftalikgorev", "aylikgorev", "gorevler"}) {
            PluginCommand pc = Objects.requireNonNull(getCommand(ad));
            pc.setExecutor(komut);
            pc.setTabCompleter(komut);
        }
        getServer().getPluginManager().registerEvents(new Dinleyici(this), this);
        for (Player p : Bukkit.getOnlinePlayers()) oyuncuYukle(p.getUniqueId());

        Bukkit.getScheduler().runTaskTimer(this, this::dakikalik, 1200L, 1200L);
        Bukkit.getScheduler().runTaskTimer(this, this::kirlileriKaydet, 6000L, 6000L);
    }

    @Override
    public void onDisable() {
        for (OyuncuVeri v : veriler.values()) oyuncuKaydet(v);
        veriKaydet();
    }

    void hepsiniYukle() {
        reloadConfig();
        var c = getConfig();
        try { bolge = ZoneId.of(c.getString("saat-dilimi", "Europe/Istanbul")); }
        catch (Exception e) { bolge = ZoneId.systemDefault(); getLogger().warning("Geçersiz saat-dilimi, sistem saati kullanılıyor."); }
        sifirlamaSaati = Math.max(0, Math.min(23, c.getInt("sifirlama-saati", 0)));
        kisiyeOzel = c.getString("secim", "herkes-ayni").equalsIgnoreCase("kisiye-ozel");
        otomatikOdul = c.getBoolean("otomatik-odul", false);
        aksiyonBar = c.getBoolean("aksiyon-bar", true);
        duyuru = c.getBoolean("tamamlama-duyurusu", false);
        koyulanSayilmaz = c.getBoolean("koyulan-bloklar-sayilmaz", true);
        spawnerSayilmaz = c.getBoolean("spawner-moblari-sayilmaz", false);
        yaraticiSayilmaz = c.getBoolean("yaratici-mod-sayilmaz", true);
        haricDunyalar = new HashSet<>(c.getStringList("haric-dunyalar"));
        onek = c.getString("onek", "<dark_gray>[<gold>Görevler</gold>]</dark_gray> ");
        gorevleriYukle();

        YamlConfiguration v = YamlConfiguration.loadConfiguration(veriDosyasi);
        for (Havuz h : havuzlar.values()) {
            h.donem = v.getString(h.kat.anahtar + ".donem", "");
            h.secilen.clear();
            h.secilen.addAll(v.getStringList(h.kat.anahtar + ".secilen"));
        }
    }

    // ------------------------------------------------------------------ görev dosyası

    void gorevleriYukle() {
        YamlConfiguration y = YamlConfiguration.loadConfiguration(gorevDosyasi);
        havuzlar.clear();
        for (Kategori k : Kategori.values()) {
            Havuz h = new Havuz(k);
            ConfigurationSection s = y.getConfigurationSection(k.anahtar);
            if (s != null) {
                h.adet = Math.max(0, s.getInt("adet", 3));
                h.bonus.yukle(s.getConfigurationSection("bonus"));
                ConfigurationSection gs = s.getConfigurationSection("gorevler");
                if (gs != null) for (String id : gs.getKeys(false)) {
                    ConfigurationSection g = gs.getConfigurationSection(id);
                    if (g != null) h.gorevler.put(id, Gorev.yukle(id, g));
                }
            }
            havuzlar.put(k, h);
        }
        bayrakGuncelle();
    }

    void gorevleriKaydet() {
        YamlConfiguration y = new YamlConfiguration();
        y.options().setHeader(List.of(
                "GorevSistemi - görev havuzları. Oyun içinden /gunlukgorev duzenle ile de düzenlenebilir.",
                "tur: OLDUR, OYUNCU_OLDUR, KAZ, KOY, BALIK, URET, PISIR, YE, CIFTLESTIR, EVCILLESTIR, KIRK, BUYULE, TICARET, YURU, OYNA",
                "hedef: Material / EntityType adları, #tag (#logs, #diamond_ores) veya boş = hepsi",
                "esyalar: 'DIAMOND:3' ya da oyun içinden konulan eşyalar için 'veri:...'",
                "komutlar: konsoldan çalışır, %oyuncu% = oyuncu adı. Değişiklikten sonra /gunlukgorev yenile"));
        for (Havuz h : havuzlar.values()) {
            ConfigurationSection s = y.createSection(h.kat.anahtar);
            s.set("adet", h.adet);
            ConfigurationSection b = s.createSection("bonus");
            h.bonus.kaydet(b);
            ConfigurationSection gs = s.createSection("gorevler");
            for (Gorev g : h.gorevler.values()) g.kaydet(gs.createSection(g.id));
        }
        try { y.save(gorevDosyasi); } catch (IOException e) { getLogger().severe("gorevler.yml kaydedilemedi: " + e.getMessage()); }
        bayrakGuncelle();
    }

    void bayrakGuncelle() {
        yuruVar = oynaVar = false;
        for (Havuz h : havuzlar.values()) for (Gorev g : h.gorevler.values()) {
            if (!g.aktif) continue;
            if (g.tur == Tur.YURU) yuruVar = true;
            if (g.tur == Tur.OYNA) oynaVar = true;
        }
    }

    void veriKaydet() {
        YamlConfiguration v = new YamlConfiguration();
        for (Havuz h : havuzlar.values()) {
            v.set(h.kat.anahtar + ".donem", h.donem);
            v.set(h.kat.anahtar + ".secilen", h.secilen);
        }
        try { v.save(veriDosyasi); } catch (IOException e) { getLogger().severe("veri.yml kaydedilemedi: " + e.getMessage()); }
    }

    // ------------------------------------------------------------------ oyuncu verisi

    OyuncuVeri oyuncuYukle(UUID id) {
        return veriler.computeIfAbsent(id, u -> OyuncuVeri.yukle(new File(oyuncuKlasoru, u + ".yml"), u));
    }

    /** Çevrimdışı oyuncu için: varsa bellekteki, yoksa diskteki veri (belleğe eklemeden). */
    OyuncuVeri veriAl(UUID id) {
        OyuncuVeri v = veriler.get(id);
        return v != null ? v : OyuncuVeri.yukle(new File(oyuncuKlasoru, id + ".yml"), id);
    }

    void oyuncuKaydet(OyuncuVeri v) {
        try { v.kaydet(new File(oyuncuKlasoru, v.id + ".yml")); }
        catch (IOException e) { getLogger().severe("Oyuncu verisi kaydedilemedi " + v.id + ": " + e.getMessage()); }
    }

    private void kirlileriKaydet() {
        for (OyuncuVeri v : veriler.values()) if (v.kirli) oyuncuKaydet(v);
    }

    // ------------------------------------------------------------------ dönemler

    private LocalDate gun() {
        return ZonedDateTime.now(bolge).minusHours(sifirlamaSaati).toLocalDate();
    }

    String donemAnahtari(Kategori k) {
        LocalDate d = gun();
        return switch (k) {
            case GUNLUK -> d.toString();
            case HAFTALIK -> "H" + d.with(TemporalAdjusters.previousOrSame(DayOfWeek.MONDAY));
            case AYLIK -> YearMonth.from(d).toString();
        };
    }

    ZonedDateTime sonrakiSifirlama(Kategori k) {
        LocalDate d = gun();
        LocalDate s = switch (k) {
            case GUNLUK -> d.plusDays(1);
            case HAFTALIK -> d.with(TemporalAdjusters.previousOrSame(DayOfWeek.MONDAY)).plusWeeks(1);
            case AYLIK -> d.withDayOfMonth(1).plusMonths(1);
        };
        return s.atTime(sifirlamaSaati, 0).atZone(bolge);
    }

    String kalanSure(Kategori k) {
        Duration d = Duration.between(ZonedDateTime.now(bolge), sonrakiSifirlama(k));
        long dk = Math.max(0, d.toMinutes());
        long g = dk / 1440, s = dk % 1440 / 60, m = dk % 60;
        StringBuilder sb = new StringBuilder();
        if (g > 0) sb.append(g).append("g ");
        if (g > 0 || s > 0) sb.append(s).append("s ");
        sb.append(m).append("dk");
        return sb.toString();
    }

    private void globalDonemKontrol(Havuz h) {
        String cur = donemAnahtari(h.kat);
        if (cur.equals(h.donem)) return;
        h.donem = cur;
        h.secilen.clear();
        secimTamamla(h.secilen, h);
        veriKaydet();
    }

    /** Oyuncunun bu kategorideki verisi; dönem değiştiyse sıfırlar. true = sıfırlandı. */
    private boolean oyuncuDonemKontrol(OyuncuVeri v, Kategori k) {
        String cur = donemAnahtari(k);
        OyuncuVeri.KatVeri kv = v.kat(k);
        if (cur.equals(kv.donem)) return false;
        boolean eskiVardi = !kv.donem.isEmpty();
        kv.sifirla();
        kv.donem = cur;
        v.kirli = true;
        return eskiVardi;
    }

    /** Seçimden silinmiş/pasif görevleri atar, eksikse havuzdan rastgele tamamlar, fazlaysa kırpar. */
    boolean secimTamamla(List<String> secim, Havuz h) {
        boolean degisti = secim.removeIf(id -> { Gorev g = h.gorevler.get(id); return g == null || !g.aktif; });
        while (secim.size() > h.adet) { secim.remove(secim.size() - 1); degisti = true; }
        if (secim.size() < h.adet) {
            List<String> aday = new ArrayList<>();
            for (Gorev g : h.gorevler.values()) if (g.aktif && !secim.contains(g.id)) aday.add(g.id);
            Collections.shuffle(aday);
            for (String id : aday) {
                if (secim.size() >= h.adet) break;
                secim.add(id);
                degisti = true;
            }
        }
        return degisti;
    }

    /** Oyuncunun bu dönemki görevleri (sırasıyla). */
    List<Gorev> aktifGorevler(OyuncuVeri v, Kategori k) {
        Havuz h = havuzlar.get(k);
        oyuncuDonemKontrol(v, k);
        if (h.adet <= 0) {
            List<Gorev> l = new ArrayList<>();
            for (Gorev g : h.gorevler.values()) if (g.aktif) l.add(g);
            return l;
        }
        List<String> sec;
        if (kisiyeOzel) {
            sec = v.kat(k).secilen;
            if (secimTamamla(sec, h)) v.kirli = true;
        } else {
            globalDonemKontrol(h);
            sec = h.secilen;
            if (secimTamamla(sec, h)) veriKaydet();
        }
        List<Gorev> l = new ArrayList<>();
        for (String id : sec) { Gorev g = h.gorevler.get(id); if (g != null) l.add(g); }
        return l;
    }

    void yenidenSec(Kategori k) {
        Havuz h = havuzlar.get(k);
        if (kisiyeOzel) {
            for (OyuncuVeri v : veriler.values()) { v.kat(k).secilen.clear(); v.kirli = true; }
        } else {
            h.donem = donemAnahtari(k);
            h.secilen.clear();
            secimTamamla(h.secilen, h);
            veriKaydet();
        }
    }

    private void dakikalik() {
        for (Havuz h : havuzlar.values()) if (!kisiyeOzel) globalDonemKontrol(h);
        for (Player p : Bukkit.getOnlinePlayers()) {
            OyuncuVeri v = veriler.get(p.getUniqueId());
            if (v == null) continue;
            for (Kategori k : Kategori.values()) {
                if (oyuncuDonemKontrol(v, k)) {
                    yaz(p, k.renk + k.ad + " görevler yenilendi!" + kapat(k) + " <gray>Görmek için <click:run_command:'/" + k.komut
                            + "'><yellow><u>/" + k.komut + "</u></yellow></click>");
                    ses(p, "block.note_block.pling", 1.4f);
                }
            }
            if (oynaVar) ilerle(p, Tur.OYNA, "", 1);
        }
    }

    // ------------------------------------------------------------------ ilerleme

    void ilerle(Player pl, Tur tur, String hedef, int n) {
        if (n <= 0) return;
        GameMode gm = pl.getGameMode();
        if (yaraticiSayilmaz && (gm == GameMode.CREATIVE || gm == GameMode.SPECTATOR)) return;
        if (haricDunyalar.contains(pl.getWorld().getName())) return;
        OyuncuVeri v = veriler.get(pl.getUniqueId());
        if (v == null) return;
        for (Kategori k : Kategori.values()) {
            List<Gorev> list = aktifGorevler(v, k);
            OyuncuVeri.KatVeri kv = v.kat(k);
            for (Gorev g : list) {
                if (g.tur != tur || !g.eslesir(hedef)) continue;
                int eski = kv.ilerleme.getOrDefault(g.id, 0);
                if (eski >= g.miktar) continue;
                int yeni = (int) Math.min(g.miktar, (long) eski + n);
                kv.ilerleme.put(g.id, yeni);
                v.kirli = true;
                if (yeni >= g.miktar) tamamlandi(pl, v, k, g, list);
                else if (aksiyonBar) aksiyonGoster(pl, tur, k, g, yeni);
            }
        }
    }

    /** MiniMessage kapanış etiketi: "<green>" -> "</green>". */
    static String kapat(Kategori k) {
        return k.renk.replace("<", "</");
    }

    /** Yürüme ve oynama süresi sürekli ilerler; son 3 saniyede başka bir görev (zombi, kazma...) ilerlediyse
     *  aksiyon barını onun üstüne yazmaz. */
    private void aksiyonGoster(Player pl, Tur tur, Kategori k, Gorev g, int yeni) {
        long simdi = System.currentTimeMillis();
        if (tur == Tur.YURU || tur == Tur.OYNA) {
            Long son = sonAksiyon.get(pl.getUniqueId());
            if (son != null && simdi - son < 3000) return;
        } else {
            sonAksiyon.put(pl.getUniqueId(), simdi);
        }
        pl.sendActionBar(MM.deserialize(k.renk + "[" + k.ad + "]" + kapat(k) + " ")
                .append(yazi(g.ad)).append(Component.text("  ")).append(cubuk(yeni, g.miktar, 10)));
    }

    private void tamamlandi(Player pl, OyuncuVeri v, Kategori k, Gorev g, List<Gorev> list) {
        pl.showTitle(Title.title(MM.deserialize("<gold>✔ Görev Tamamlandı"), yazi(g.ad),
                Title.Times.times(Duration.ofMillis(250), Duration.ofMillis(2000), Duration.ofMillis(500))));
        ses(pl, "ui.toast.challenge_complete", 1f);
        if (duyuru) {
            Component m = MM.deserialize(onek + "<yellow>" + pl.getName() + "</yellow> <gray>bir " + k.ad.toLowerCase(new Locale("tr"))
                    + " görevi tamamladı: ").append(yazi(g.ad));
            Bukkit.broadcast(m);
        }
        if (otomatikOdul) {
            odulAl(pl, v, k, g);
        } else {
            pl.sendMessage(MM.deserialize(onek).append(yazi(g.ad)).append(MM.deserialize(
                    " <green>tamamlandı!</green> <click:run_command:'/" + k.komut + "'><hover:show_text:'Görev menüsünü aç'><yellow><u>[Ödülü al]</u></yellow></hover></click>")));
        }
        OyuncuVeri.KatVeri kv = v.kat(k);
        boolean hepsi = list.stream().allMatch(x -> kv.ilerleme.getOrDefault(x.id, 0) >= x.miktar);
        Havuz h = havuzlar.get(k);
        if (hepsi && !h.bonus.bos() && !kv.bonusAlindi) {
            if (otomatikOdul) bonusAl(pl, v, k);
            else yaz(pl, "<gold>Tüm " + k.ad.toLowerCase(new Locale("tr")) + " görevleri bitti!</gold> <gray>Bonus ödülün menüde seni bekliyor.");
        }
    }

    boolean tamamMi(OyuncuVeri v, Kategori k, Gorev g) {
        return v.kat(k).ilerleme.getOrDefault(g.id, 0) >= g.miktar;
    }

    boolean odulAl(Player pl, OyuncuVeri v, Kategori k, Gorev g) {
        OyuncuVeri.KatVeri kv = v.kat(k);
        if (!tamamMi(v, k, g) || kv.alinan.contains(g.id)) return false;
        kv.alinan.add(g.id);
        v.kirli = true;
        g.odul.ver(pl);
        ses(pl, "entity.player.levelup", 1.2f);
        pl.sendMessage(MM.deserialize(onek + "<green>Ödül alındı: </green>").append(yazi(g.ad)));
        return true;
    }

    boolean bonusHazir(OyuncuVeri v, Kategori k) {
        List<Gorev> l = aktifGorevler(v, k);
        if (l.isEmpty() || havuzlar.get(k).bonus.bos() || v.kat(k).bonusAlindi) return false;
        for (Gorev g : l) if (!tamamMi(v, k, g)) return false;
        return true;
    }

    boolean bonusAl(Player pl, OyuncuVeri v, Kategori k) {
        if (!bonusHazir(v, k)) return false;
        v.kat(k).bonusAlindi = true;
        v.kirli = true;
        havuzlar.get(k).bonus.ver(pl);
        ses(pl, "ui.toast.challenge_complete", 1.3f);
        yaz(pl, "<gold>✦ " + k.ad + " tamamlama bonusu alındı!");
        return true;
    }

    // ------------------------------------------------------------------ koyulan bloklar

    private static long paketle(Block b) {
        return ((long) b.getX() & 0x3FFFFFF) << 38 | ((long) b.getZ() & 0x3FFFFFF) << 12 | ((long) b.getY() & 0xFFF);
    }

    void koyulanEkle(Block b) {
        LinkedHashSet<Long> s = koyulan.computeIfAbsent(b.getWorld().getName(), w -> new LinkedHashSet<>());
        s.add(paketle(b));
        if (s.size() > 300_000) { Iterator<Long> it = s.iterator(); it.next(); it.remove(); }
    }

    /** Blok oyuncu tarafından koyulduysa true döner ve kaydı siler. */
    boolean koyulanMiSil(Block b) {
        LinkedHashSet<Long> s = koyulan.get(b.getWorld().getName());
        return s != null && s.remove(paketle(b));
    }

    // ------------------------------------------------------------------ sohbet soruları

    void sor(Player p, String soru, Consumer<String> cevap, Runnable iptal) {
        Bukkit.getScheduler().runTask(this, () -> {
            p.closeInventory();
            sorular.put(p.getUniqueId(), new Soru(cevap, iptal));
            yaz(p, soru);
            yaz(p, "<gray>Vazgeçmek için <red>iptal</red> yaz.");
        });
    }

    // ------------------------------------------------------------------ yardımcılar

    /** MiniMessage (veya &a gibi eski renk kodları) → italik olmayan Component. */
    static Component yazi(String s) {
        Component c = s.indexOf('&') >= 0 && s.indexOf('<') < 0
                ? LegacyComponentSerializer.legacyAmpersand().deserialize(s) : MM.deserialize(s);
        return c.decoration(TextDecoration.ITALIC, false);
    }

    static Component cubuk(int n, int m, int uzunluk) {
        int dolu = m <= 0 ? uzunluk : (int) ((long) n * uzunluk / m);
        long yuzde = m <= 0 ? 100 : (long) n * 100 / m;
        return MM.deserialize("<green>" + "■".repeat(dolu) + "<dark_gray>" + "■".repeat(uzunluk - dolu)
                + " <white>" + n + "<gray>/" + m + " <yellow>%" + yuzde).decoration(TextDecoration.ITALIC, false);
    }

    void yaz(org.bukkit.command.CommandSender s, String mm) {
        s.sendMessage(MM.deserialize(onek + mm));
    }

    static void ses(Player p, String ad, float perde) {
        p.playSound(Sound.sound(Key.key(ad), Sound.Source.MASTER, 1f, perde));
    }

    void sonra(Runnable r) { Bukkit.getScheduler().runTask(this, r); }

    static ClickEvent komutTikla(String k) { return ClickEvent.runCommand(k); }
}
