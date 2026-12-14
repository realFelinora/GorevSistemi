package dev.felinora.gorevsistemi;

import org.bukkit.Material;

/** Görev dönemleri. Her birinin kendi havuzu, komutu ve sıfırlanma zamanı var. */
enum Kategori {
    GUNLUK("gunluk", "Günlük", "<green>", Material.SUNFLOWER, "gunlukgorev"),
    HAFTALIK("haftalik", "Haftalık", "<aqua>", Material.CLOCK, "haftalikgorev"),
    AYLIK("aylik", "Aylık", "<light_purple>", Material.NETHER_STAR, "aylikgorev");

    final String anahtar, ad, renk, komut;
    final Material ikon;

    Kategori(String anahtar, String ad, String renk, Material ikon, String komut) {
        this.anahtar = anahtar;
        this.ad = ad;
        this.renk = renk;
        this.ikon = ikon;
        this.komut = komut;
    }

    static Kategori komuttan(String komut) {
        for (Kategori k : values()) if (k.komut.equalsIgnoreCase(komut)) return k;
        return GUNLUK;
    }
}
