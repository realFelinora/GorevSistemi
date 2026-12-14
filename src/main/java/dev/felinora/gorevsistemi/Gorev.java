package dev.felinora.gorevsistemi;

import org.bukkit.Bukkit;
import org.bukkit.Material;
import org.bukkit.NamespacedKey;
import org.bukkit.Tag;
import org.bukkit.configuration.ConfigurationSection;
import org.bukkit.entity.EntityType;

import java.util.*;

/** Havuzdaki tek bir görev tanımı ("50 Zombi Öldür" gibi). */
final class Gorev {
    final String id;
    String ad = "<white>Yeni Görev";
    Material ikon = Material.PAPER;
    Tur tur = Tur.KAZ;
    final List<String> hedef = new ArrayList<>();
    int miktar = 10;
    boolean aktif = true;
    final Oduller odul = new Oduller();

    private Set<String> hedefSeti; // null = her şey sayılır

    Gorev(String id) { this.id = id; }

    static Gorev yukle(String id, ConfigurationSection s) {
        Gorev g = new Gorev(id);
        g.ad = s.getString("ad", "<white>" + id);
        Tur t = Tur.bul(s.getString("tur", "KAZ"));
        g.tur = t == null ? Tur.KAZ : t;
        Material m = Material.matchMaterial(s.getString("ikon", ""));
        g.ikon = m != null && m.isItem() ? m : g.tur.ikon;
        if (s.isList("hedef")) g.hedef.addAll(s.getStringList("hedef"));
        else if (s.isString("hedef")) g.hedef.add(s.getString("hedef"));
        g.miktar = Math.max(1, s.getInt("miktar", 10));
        g.aktif = s.getBoolean("aktif", true);
        g.odul.yukle(s.getConfigurationSection("odul"));
        g.hedefCoz();
        return g;
    }

    void kaydet(ConfigurationSection s) {
        s.set("ad", ad);
        s.set("ikon", ikon.name());
        s.set("tur", tur.name());
        if (!hedef.isEmpty() && !tur.hedefsiz) s.set("hedef", new ArrayList<>(hedef));
        s.set("miktar", miktar);
        if (!aktif) s.set("aktif", false);
        ConfigurationSection o = s.createSection("odul");
        odul.kaydet(o);
    }

    /** Hedef listesini (#tag'ler dahil) hızlı aranacak bir kümeye çevirir. */
    void hedefCoz() {
        hedefSeti = new HashSet<>();
        for (String h : hedef) {
            String s = h.trim();
            if (s.isEmpty()) continue;
            if (s.equalsIgnoreCase("hepsi") || s.equals("*")) { hedefSeti = null; return; }
            if (s.startsWith("#")) {
                NamespacedKey key = NamespacedKey.fromString(s.substring(1).toLowerCase(Locale.ROOT));
                if (key == null) continue;
                for (String reg : new String[]{Tag.REGISTRY_BLOCKS, Tag.REGISTRY_ITEMS}) {
                    Tag<Material> t = Bukkit.getTag(reg, key, Material.class);
                    if (t != null) for (Material m : t.getValues()) hedefSeti.add(m.name());
                }
                Tag<EntityType> te = Bukkit.getTag(Tag.REGISTRY_ENTITY_TYPES, key, EntityType.class);
                if (te != null) for (EntityType e : te.getValues()) hedefSeti.add(e.name());
            } else {
                hedefSeti.add(s.toUpperCase(Locale.ROOT).replace("MINECRAFT:", ""));
            }
        }
        if (hedefSeti.isEmpty()) hedefSeti = null;
    }

    boolean eslesir(String ad) {
        return tur.hedefsiz || hedefSeti == null || hedefSeti.contains(ad);
    }

    String hedefYazi() {
        if (tur.hedefsiz) return "-";
        return hedef.isEmpty() ? "Hepsi" : String.join(", ", hedef);
    }
}
