package dev.felinora.gorevsistemi;

import org.bukkit.configuration.ConfigurationSection;
import org.bukkit.configuration.file.YamlConfiguration;

import java.io.File;
import java.io.IOException;
import java.util.*;

/** Bir oyuncunun her kategorideki dönem ilerlemesi. oyuncular/<uuid>.yml */
final class OyuncuVeri {
    static final class KatVeri {
        String donem = "";
        final List<String> secilen = new ArrayList<>();      // kisiye-ozel modda
        final Map<String, Integer> ilerleme = new HashMap<>();
        final Set<String> alinan = new HashSet<>();           // ödülü alınan görevler
        boolean bonusAlindi;

        void sifirla() {
            secilen.clear();
            ilerleme.clear();
            alinan.clear();
            bonusAlindi = false;
        }
    }

    final UUID id;
    final EnumMap<Kategori, KatVeri> katlar = new EnumMap<>(Kategori.class);
    boolean kirli;

    OyuncuVeri(UUID id) {
        this.id = id;
        for (Kategori k : Kategori.values()) katlar.put(k, new KatVeri());
    }

    KatVeri kat(Kategori k) { return katlar.get(k); }

    static OyuncuVeri yukle(File f, UUID id) {
        OyuncuVeri v = new OyuncuVeri(id);
        if (!f.exists()) return v;
        YamlConfiguration y = YamlConfiguration.loadConfiguration(f);
        for (Kategori k : Kategori.values()) {
            ConfigurationSection s = y.getConfigurationSection(k.anahtar);
            if (s == null) continue;
            KatVeri kv = v.kat(k);
            kv.donem = s.getString("donem", "");
            kv.secilen.addAll(s.getStringList("secilen"));
            ConfigurationSection il = s.getConfigurationSection("ilerleme");
            if (il != null) for (String g : il.getKeys(false)) kv.ilerleme.put(g, il.getInt(g));
            kv.alinan.addAll(s.getStringList("alinan"));
            kv.bonusAlindi = s.getBoolean("bonus-alindi");
        }
        return v;
    }

    void kaydet(File f) throws IOException {
        YamlConfiguration y = new YamlConfiguration();
        for (Kategori k : Kategori.values()) {
            KatVeri kv = kat(k);
            if (kv.donem.isEmpty()) continue;
            ConfigurationSection s = y.createSection(k.anahtar);
            s.set("donem", kv.donem);
            if (!kv.secilen.isEmpty()) s.set("secilen", kv.secilen);
            if (!kv.ilerleme.isEmpty()) s.createSection("ilerleme", kv.ilerleme);
            if (!kv.alinan.isEmpty()) s.set("alinan", new ArrayList<>(kv.alinan));
            if (kv.bonusAlindi) s.set("bonus-alindi", true);
        }
        y.save(f);
        kirli = false;
    }
}
