package dev.felinora.gorevsistemi;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;

/** Bir kategorinin görev havuzu + o dönem herkes için seçilen görevler. */
final class Havuz {
    final Kategori kat;
    int adet = 3; // her dönem kaç görev seçilsin (0 = havuzdaki hepsi)
    final LinkedHashMap<String, Gorev> gorevler = new LinkedHashMap<>();
    final Oduller bonus = new Oduller();

    // herkes-ayni modunda: bu dönemin seçimi
    String donem = "";
    final List<String> secilen = new ArrayList<>();

    Havuz(Kategori kat) { this.kat = kat; }

    String yeniId() {
        int i = gorevler.size() + 1;
        while (gorevler.containsKey("gorev" + i)) i++;
        return "gorev" + i;
    }
}
