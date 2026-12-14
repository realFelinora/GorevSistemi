package dev.felinora.gorevsistemi;

import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.format.NamedTextColor;
import net.kyori.adventure.text.format.TextDecoration;
import org.bukkit.Bukkit;
import org.bukkit.Material;
import org.bukkit.configuration.ConfigurationSection;
import org.bukkit.entity.Player;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.ItemMeta;

import java.util.*;
import java.util.regex.Pattern;

/** Bir görevin (veya tamamlama bonusunun) ödülleri: eşyalar, konsol komutları, XP. */
final class Oduller {
    private static final Pattern BASIT = Pattern.compile("[A-Za-z_]+(:\\d+)?");

    final List<ItemStack> esyalar = new ArrayList<>();
    final List<String[]> komutlar = new ArrayList<>(); // {komut, açıklama}
    int xp;

    boolean bos() { return esyalar.isEmpty() && komutlar.isEmpty() && xp <= 0; }

    void yukle(ConfigurationSection s) {
        esyalar.clear();
        komutlar.clear();
        xp = 0;
        if (s == null) return;
        xp = Math.max(0, s.getInt("xp"));
        for (String e : s.getStringList("esyalar")) {
            try {
                if (e.startsWith("veri:")) {
                    esyalar.add(ItemStack.deserializeBytes(Base64.getDecoder().decode(e.substring(5))));
                } else if (BASIT.matcher(e).matches()) {
                    String[] p = e.split(":");
                    Material m = Material.matchMaterial(p[0]);
                    if (m != null && m.isItem()) esyalar.add(new ItemStack(m, p.length > 1 ? Integer.parseInt(p[1]) : 1));
                }
            } catch (Exception ex) {
                Bukkit.getLogger().warning("[GorevSistemi] Okunamayan ödül eşyası: " + e);
            }
        }
        for (Object o : s.getList("komutlar", List.of())) {
            if (o instanceof String str) komutlar.add(new String[]{str, ""});
            else if (o instanceof Map<?, ?> m && m.get("komut") != null)
                komutlar.add(new String[]{String.valueOf(m.get("komut")), m.get("aciklama") == null ? "" : String.valueOf(m.get("aciklama"))});
        }
    }

    void kaydet(ConfigurationSection s) {
        if (xp > 0) s.set("xp", xp);
        if (!komutlar.isEmpty()) {
            List<Map<String, Object>> l = new ArrayList<>();
            for (String[] k : komutlar) {
                Map<String, Object> m = new LinkedHashMap<>();
                m.put("komut", k[0]);
                if (!k[1].isEmpty()) m.put("aciklama", k[1]);
                l.add(m);
            }
            s.set("komutlar", l);
        }
        if (!esyalar.isEmpty()) {
            List<String> l = new ArrayList<>();
            for (ItemStack it : esyalar) {
                if (it.isSimilar(new ItemStack(it.getType()))) l.add(it.getType().name() + ":" + it.getAmount());
                else l.add("veri:" + Base64.getEncoder().encodeToString(it.serializeAsBytes()));
            }
            s.set("esyalar", l);
        }
    }

    /** GUI'de gösterilecek ödül satırları. */
    List<Component> satirlar() {
        List<Component> l = new ArrayList<>();
        for (ItemStack it : esyalar) {
            ItemMeta meta = it.getItemMeta();
            Component ad = meta != null && meta.hasDisplayName() && meta.displayName() != null
                    ? meta.displayName() : Component.translatable(it.translationKey());
            l.add(Component.text(" • ", NamedTextColor.DARK_GRAY)
                    .append(Component.text(it.getAmount() + "x ", NamedTextColor.WHITE))
                    .append(ad.colorIfAbsent(NamedTextColor.AQUA)));
        }
        if (xp > 0) l.add(Component.text(" • ", NamedTextColor.DARK_GRAY).append(Component.text("+" + xp + " XP", NamedTextColor.GREEN)));
        for (String[] k : komutlar) {
            Component c = k[1].isEmpty() ? Component.text("Özel ödül", NamedTextColor.LIGHT_PURPLE) : GorevSistemi.yazi(k[1]);
            l.add(Component.text(" • ", NamedTextColor.DARK_GRAY).append(c));
        }
        if (l.isEmpty()) l.add(Component.text(" Ödül yok", NamedTextColor.DARK_GRAY));
        l.replaceAll(c -> c.decoration(TextDecoration.ITALIC, false));
        return l;
    }

    void ver(Player p) {
        for (ItemStack it : esyalar) {
            for (ItemStack artan : p.getInventory().addItem(it.clone()).values())
                p.getWorld().dropItemNaturally(p.getLocation(), artan);
        }
        if (xp > 0) p.giveExp(xp);
        for (String[] k : komutlar) {
            String komut = k[0].replace("%oyuncu%", p.getName()).replace("%player%", p.getName())
                    .replace("%uuid%", p.getUniqueId().toString());
            if (komut.startsWith("/")) komut = komut.substring(1);
            Bukkit.dispatchCommand(Bukkit.getConsoleSender(), komut);
        }
    }
}
