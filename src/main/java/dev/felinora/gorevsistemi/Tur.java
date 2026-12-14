package dev.felinora.gorevsistemi;

import org.bukkit.Material;

/** Görevin neyi saydığı. Hedef: blok/eşya için Material adı, mob için EntityType adı. */
enum Tur {
    OLDUR("Mob öldür", Material.IRON_SWORD, false, "Mob türü: ZOMBIE, SKELETON..."),
    OYUNCU_OLDUR("Oyuncu öldür", Material.PLAYER_HEAD, true, ""),
    KAZ("Blok kaz", Material.IRON_PICKAXE, false, "Blok: STONE, DIAMOND_ORE, #logs..."),
    KOY("Blok koy", Material.BRICKS, false, "Blok: OAK_PLANKS, #wool..."),
    BALIK("Balık tut", Material.FISHING_ROD, false, "Eşya: COD, SALMON... (boş = hepsi)"),
    URET("Eşya üret (craft)", Material.CRAFTING_TABLE, false, "Eşya: BREAD, TORCH..."),
    PISIR("Fırından çıkar", Material.FURNACE, false, "Eşya: IRON_INGOT, COOKED_BEEF..."),
    YE("Yemek ye", Material.COOKED_BEEF, false, "Eşya: BREAD, GOLDEN_CARROT..."),
    CIFTLESTIR("Hayvan çiftleştir", Material.WHEAT, false, "Mob türü: COW, SHEEP..."),
    EVCILLESTIR("Evcilleştir", Material.BONE, false, "Mob türü: WOLF, CAT..."),
    KIRK("Kırk (makas)", Material.SHEARS, false, "Mob türü: SHEEP, MOOSHROOM..."),
    BUYULE("Büyü bas", Material.ENCHANTING_TABLE, false, "Eşya: DIAMOND_SWORD, BOOK..."),
    TICARET("Köylüyle ticaret", Material.EMERALD, false, "Alınan eşya: EMERALD, BOOK..."),
    YURU("Blok yürü", Material.LEATHER_BOOTS, true, ""),
    OYNA("Dakika oyna", Material.CLOCK, true, "");

    final String ad, ipucu;
    final Material ikon;
    final boolean hedefsiz;

    Tur(String ad, Material ikon, boolean hedefsiz, String ipucu) {
        this.ad = ad;
        this.ikon = ikon;
        this.hedefsiz = hedefsiz;
        this.ipucu = ipucu;
    }

    static Tur bul(String s) {
        try { return valueOf(s.toUpperCase(java.util.Locale.ROOT)); } catch (Exception e) { return null; }
    }
}
