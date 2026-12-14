# GorevSistemi

Paper sunucuları için **Türkçe günlük, haftalık ve aylık görev eklentisi**.
Oyuncu `/gunlukgorev` yazar, görevlerini ilerleme çubuklarıyla menüde görür, bitirince tek tıkla ödülünü alır.
Görevler ve ödüller **oyun içinden, menüyle** düzenlenir. Dosya düzenlemen gerekmez.

**⬇️ İndir:** [GitHub Releases](../../releases)

<p>
  <img src="docs/menu.jpg" alt="Görev menüsü ve ilerleme çubuğu" height="230">
  <img src="docs/odul.jpg" alt="Ödül alındı" height="230">
</p>
<p>
  <img src="docs/tamamlandi.jpg" alt="Görev Tamamlandı başlığı" height="230">
  <img src="docs/zombi.jpg" alt="Zombi görevi" height="230">
</p>

## Özellikler
- **3 dönem:** günlük, haftalık ve aylık görevler. Her dönemin kendi havuzu var, görevler bu havuzdan rastgele seçilir. Günlük görevler her gün, haftalıklar pazartesi, aylıklar ayın 1'inde yenilenir. Saat dilimi ve yenilenme saati ayarlanabilir
- **Menü:** her görev ilerleme çubuğu, yüzdesi ve ödül listesiyle görünür. Sekmelerle dönemler arasında geçilir. Biten göreve tıkla, ödülünü al. **Tümünü Al** bekleyen bütün ödülleri tek seferde verir
- **Tamamlama bonusu:** dönemin bütün görevlerini bitiren oyuncu ekstra bir bonus ödül alır
- **Anlık geri bildirim:** ilerlerken hotbarın üstünde çubuk görünür. Görev bitince ekrana "✔ Görev Tamamlandı" başlığı gelir ve ses çalar
- **15 görev türü:** mob öldür, oyuncu öldür, blok kaz, blok koy, balık tut, eşya üret, fırından çıkar, yemek ye, hayvan çiftleştir, evcilleştir, makasla kırk, büyü bas, köylüyle ticaret, blok yürü, dakika oyna
- **Esnek hedefler:** tek bir blok, mob ya da eşya (`ZOMBIE`, `DIAMOND_ORE`), birden fazlası ya da etiket (`#logs`, `#diamond_ores`). Boş bırakılırsa hepsi sayılır
- **Ödüller:** eşya (elindeki eşyayı büyüsü ve ismiyle olduğu gibi koyabilirsin), XP ve konsol komutları (`%oyuncu%`; örneğin para, rütbe, kasa anahtarı)
- **Oyun içi editör:** `/gunlukgorev duzenle` ile görev ekle, sil, aç ya da kapat. İkonu imlecindeki eşyadan al, adı, hedefi ve miktarı sohbete yazarak ayarla. Ödülleri sandık menüsüne eşya koyarak belirle
- **Herkese aynı ya da kişiye özel:** o dönem bütün oyuncular aynı görevleri alabilir ya da her oyuncuya havuzdan farklı görevler seçilebilir
- **Hile önleme:** oyuncunun kendi koyup kırdığı bloklar sayılmaz (ekinler olgunsa sayılır). Yaratıcı ve izleyici modda ilerleme olmaz. İstersen spawner mobları sayılmaz, istediğin dünyalar hariç tutulabilir
- **Renkli yazılar:** görev adları ve mesajlar MiniMessage biçiminde (renk, gradyan)

## Komutlar
| Komut | Açıklama |
|---|---|
| `/gunlukgorev` | Günlük görevler menüsü |
| `/haftalikgorev` | Haftalık görevler menüsü |
| `/aylikgorev` | Aylık görevler menüsü |
| `/gorevler` | Görev menüsü |

Yetkili alt komutları her dönemin kendi komutuyla kullanılır (örnek: `/haftalikgorev duzenle`):

| Alt komut | Açıklama |
|---|---|
| `duzenle` | Görev havuzunu, ödülleri ve bonusu menüyle düzenle |
| `yenidensec` | Bu dönemin görevlerini yeniden seç |
| `sifirla <oyuncu>` | Oyuncunun bu dönemki ilerlemesini sıfırla |
| `ayarla <oyuncu> <görevId> <miktar>` | İlerlemeyi elle ayarla |
| `yenile` | Ayarları ve görevleri yeniden yükle |

Diğer adları: `/gunluk`, `/gg`, `/haftalik`, `/aylik`, `/gorev`, `/dailyquest`, `/weeklyquest`, `/monthlyquest`, `/quests`

## İzinler
| İzin | Varsayılan | Açıklama |
|---|---|---|
| `gorevsistemi.kullan` | herkes | Görev menülerini açar |
| `gorevsistemi.admin` | OP | Görevleri, ödülleri ve oyuncu ilerlemesini düzenler |

## Kurulum
1. [Releases](../../releases) kısmından `GorevSistemi-x.x.x.jar` dosyasını indirin.
2. Sunucunun `plugins` klasörüne atın ve sunucuyu yeniden başlatın.

Başka eklenti gerekmez. İlk açılışta örnek görevlerle dolu bir `gorevler.yml` oluşur. Bunları menüden ya da dosyadan değiştirebilirsiniz.

## Ayarlar (özet)
```yaml
saat-dilimi: Europe/Istanbul
sifirlama-saati: 0                # görevlerin yenilendiği saat (0-23)
secim: herkes-ayni                # herkes-ayni / kisiye-ozel
otomatik-odul: false              # true: ödül görev bitince direkt verilir
aksiyon-bar: true                 # ilerlerken hotbarın üstünde çubuk
tamamlama-duyurusu: false         # görev bitince sunucuya duyur
koyulan-bloklar-sayilmaz: true
spawner-moblari-sayilmaz: false
yaratici-mod-sayilmaz: true
haric-dunyalar: []
```

Örnek görev (`gorevler.yml`):
```yaml
haftalik:
  adet: 3                         # her dönem kaç görev seçilsin
  gorevler:
    zombi:
      ad: "<green>300 Zombi Öldür"
      ikon: ZOMBIE_HEAD
      tur: OLDUR
      hedef: [ZOMBIE, ZOMBIE_VILLAGER, HUSK, DROWNED]
      miktar: 300
      odul:
        xp: 500
        esyalar: ["DIAMOND:3"]
        komutlar:
          - {komut: "eco give %oyuncu% 1000", aciklama: "1000$"}
```

**Uyumluluk:** Paper 1.20.1 ve üstü (1.21.11'de test edildi; Spigot desteklenmez), Java 17+

## Derleme
```sh
./gradlew build
# çıktı: build/libs/GorevSistemi-1.0.0.jar (JDK 25 gerekir)
```

## English
Daily, weekly and monthly quest plugin for Paper 1.20.1+ (Turkish messages). Players see their quests with progress bars in a menu and claim rewards with one click; finishing every quest of a period gives a completion bonus. 15 quest types (kill mobs, mine, place, fish, craft, smelt, eat, breed, tame, shear, enchant, trade, walk, playtime), targets by material/entity name or tag, rewards as items, XP and console commands. Quests and rewards are edited in game through a GUI (`/dailyquest duzenle`).

## Lisans
MIT
