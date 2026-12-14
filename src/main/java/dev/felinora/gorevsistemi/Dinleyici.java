package dev.felinora.gorevsistemi;

import io.papermc.paper.event.player.AsyncChatEvent;
import io.papermc.paper.event.player.PlayerTradeEvent;
import net.kyori.adventure.text.serializer.plain.PlainTextComponentSerializer;
import org.bukkit.Bukkit;
import org.bukkit.Material;
import org.bukkit.Tag;
import org.bukkit.block.Block;
import org.bukkit.block.data.Ageable;
import org.bukkit.entity.Item;
import org.bukkit.entity.LivingEntity;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.block.BlockBreakEvent;
import org.bukkit.event.block.BlockPlaceEvent;
import org.bukkit.event.enchantment.EnchantItemEvent;
import org.bukkit.event.entity.EntityBreedEvent;
import org.bukkit.event.entity.EntityDeathEvent;
import org.bukkit.event.entity.EntityTameEvent;
import org.bukkit.event.inventory.*;
import org.bukkit.event.player.*;
import org.bukkit.inventory.ItemStack;

final class Dinleyici implements Listener {
    private final GorevSistemi p;

    Dinleyici(GorevSistemi p) { this.p = p; }

    // ------------------------------------------------------------------ giriş / çıkış

    @EventHandler
    void giris(PlayerJoinEvent e) {
        p.oyuncuYukle(e.getPlayer().getUniqueId());
    }

    @EventHandler
    void cikis(PlayerQuitEvent e) {
        var id = e.getPlayer().getUniqueId();
        OyuncuVeri v = p.veriler.remove(id);
        if (v != null) p.oyuncuKaydet(v);
        p.yurume.remove(id);
        p.sonAksiyon.remove(id);
        p.sorular.remove(id);
    }

    // ------------------------------------------------------------------ görev olayları

    @EventHandler(priority = EventPriority.MONITOR, ignoreCancelled = true)
    void kir(BlockBreakEvent e) {
        Block b = e.getBlock();
        boolean koyulan = p.koyulanMiSil(b);
        if (ekin(b)) {
            // ekinler oyuncu ekse bile sayılır, ama sadece olgunsa
            Ageable a = (Ageable) b.getBlockData();
            if (a.getAge() < a.getMaximumAge()) return;
        } else if (koyulan && p.koyulanSayilmaz) return;
        p.ilerle(e.getPlayer(), Tur.KAZ, b.getType().name(), 1);
    }

    private static boolean ekin(Block b) {
        Material m = b.getType();
        return b.getBlockData() instanceof Ageable
                && (Tag.CROPS.isTagged(m) || m == Material.NETHER_WART || m == Material.COCOA);
    }

    @EventHandler(priority = EventPriority.MONITOR, ignoreCancelled = true)
    void koy(BlockPlaceEvent e) {
        p.koyulanEkle(e.getBlockPlaced());
        p.ilerle(e.getPlayer(), Tur.KOY, e.getBlockPlaced().getType().name(), 1);
    }

    @EventHandler(priority = EventPriority.MONITOR)
    void olum(EntityDeathEvent e) {
        LivingEntity ent = e.getEntity();
        Player katil = ent.getKiller();
        if (katil == null || katil == ent) return;
        if (ent instanceof Player) {
            p.ilerle(katil, Tur.OYUNCU_OLDUR, "PLAYER", 1);
            return;
        }
        if (p.spawnerSayilmaz && ent.fromMobSpawner()) return;
        p.ilerle(katil, Tur.OLDUR, ent.getType().name(), 1);
    }

    @EventHandler(priority = EventPriority.MONITOR, ignoreCancelled = true)
    void balik(PlayerFishEvent e) {
        if (e.getState() != PlayerFishEvent.State.CAUGHT_FISH || !(e.getCaught() instanceof Item it)) return;
        p.ilerle(e.getPlayer(), Tur.BALIK, it.getItemStack().getType().name(), 1);
    }

    @EventHandler(priority = EventPriority.MONITOR, ignoreCancelled = true)
    void uret(CraftItemEvent e) {
        if (!(e.getWhoClicked() instanceof Player pl)) return;
        ItemStack sonuc = e.getRecipe().getResult();
        int adet = sonuc.getAmount();
        if (e.isShiftClick()) {
            int min = Integer.MAX_VALUE;
            for (ItemStack i : e.getInventory().getMatrix())
                if (i != null && !i.getType().isAir()) min = Math.min(min, i.getAmount());
            if (min == Integer.MAX_VALUE) min = 1;
            adet *= min;
        } else {
            ItemStack imlec = e.getCursor();
            if (imlec != null && !imlec.getType().isAir()
                    && (!imlec.isSimilar(sonuc) || imlec.getAmount() + adet > imlec.getMaxStackSize())) return;
        }
        p.ilerle(pl, Tur.URET, sonuc.getType().name(), adet);
    }

    @EventHandler(priority = EventPriority.MONITOR)
    void pisir(FurnaceExtractEvent e) {
        p.ilerle(e.getPlayer(), Tur.PISIR, e.getItemType().name(), e.getItemAmount());
    }

    @EventHandler(priority = EventPriority.MONITOR, ignoreCancelled = true)
    void ye(PlayerItemConsumeEvent e) {
        p.ilerle(e.getPlayer(), Tur.YE, e.getItem().getType().name(), 1);
    }

    @EventHandler(priority = EventPriority.MONITOR, ignoreCancelled = true)
    void ciftlestir(EntityBreedEvent e) {
        if (e.getBreeder() instanceof Player pl) p.ilerle(pl, Tur.CIFTLESTIR, e.getEntity().getType().name(), 1);
    }

    @EventHandler(priority = EventPriority.MONITOR, ignoreCancelled = true)
    void evcillestir(EntityTameEvent e) {
        if (e.getOwner() instanceof Player pl) p.ilerle(pl, Tur.EVCILLESTIR, e.getEntity().getType().name(), 1);
    }

    @EventHandler(priority = EventPriority.MONITOR, ignoreCancelled = true)
    void kirk(PlayerShearEntityEvent e) {
        p.ilerle(e.getPlayer(), Tur.KIRK, e.getEntity().getType().name(), 1);
    }

    @EventHandler(priority = EventPriority.MONITOR, ignoreCancelled = true)
    void buyule(EnchantItemEvent e) {
        p.ilerle(e.getEnchanter(), Tur.BUYULE, e.getItem().getType().name(), 1);
    }

    @EventHandler(priority = EventPriority.MONITOR, ignoreCancelled = true)
    void ticaret(PlayerTradeEvent e) {
        p.ilerle(e.getPlayer(), Tur.TICARET, e.getTrade().getResult().getType().name(), 1);
    }

    @EventHandler(priority = EventPriority.MONITOR, ignoreCancelled = true)
    void yuru(PlayerMoveEvent e) {
        if (!p.yuruVar) return;
        Player pl = e.getPlayer();
        if (pl.isFlying() || pl.isGliding() || pl.isInsideVehicle()) return;
        double dx = e.getTo().getX() - e.getFrom().getX(), dz = e.getTo().getZ() - e.getFrom().getZ();
        double d = Math.sqrt(dx * dx + dz * dz);
        if (d <= 0 || d > 5) return; // ışınlanma vb.
        double top = p.yurume.merge(pl.getUniqueId(), d, Double::sum);
        if (top >= 1) {
            int n = (int) top;
            p.yurume.put(pl.getUniqueId(), top - n);
            p.ilerle(pl, Tur.YURU, "", n);
        }
    }

    // ------------------------------------------------------------------ sohbet soruları (menü düzenleme)

    @SuppressWarnings("deprecation")
    @EventHandler(priority = EventPriority.LOWEST)
    void eskiSohbet(AsyncPlayerChatEvent e) {
        if (p.sorular.containsKey(e.getPlayer().getUniqueId())) e.setCancelled(true);
    }

    @EventHandler(priority = EventPriority.LOWEST)
    void sohbet(AsyncChatEvent e) {
        GorevSistemi.Soru s = p.sorular.remove(e.getPlayer().getUniqueId());
        if (s == null) return;
        e.setCancelled(true);
        String yazi = PlainTextComponentSerializer.plainText().serialize(e.message()).trim();
        Bukkit.getScheduler().runTask(p, () -> {
            if (yazi.equalsIgnoreCase("iptal")) s.iptal().run();
            else s.cevap().accept(yazi);
        });
    }

    // ------------------------------------------------------------------ menüler

    @EventHandler
    void tikla(InventoryClickEvent e) {
        if (!(e.getView().getTopInventory().getHolder() instanceof Menu m)) return;
        if (!(e.getWhoClicked() instanceof Player pl)) return;
        int raw = e.getRawSlot();
        int boyut = e.getView().getTopInventory().getSize();
        if (e.getAction() == InventoryAction.COLLECT_TO_CURSOR) { e.setCancelled(true); return; }
        if (raw >= 0 && raw < boyut) {
            if (m.serbest(raw)) return;
            e.setCancelled(true);
            m.tikla(e, pl, raw);
        } else if (!m.altSerbest() || e.isShiftClick() && !m.shiftSerbest()) {
            e.setCancelled(true);
        }
    }

    @EventHandler
    void surukle(InventoryDragEvent e) {
        if (!(e.getView().getTopInventory().getHolder() instanceof Menu m)) return;
        int boyut = e.getView().getTopInventory().getSize();
        for (int raw : e.getRawSlots()) if (raw < boyut && !m.serbest(raw)) { e.setCancelled(true); return; }
    }

    @EventHandler
    void kapat(InventoryCloseEvent e) {
        if (e.getInventory().getHolder() instanceof Menu m && e.getPlayer() instanceof Player pl) m.kapandi(pl);
    }
}
