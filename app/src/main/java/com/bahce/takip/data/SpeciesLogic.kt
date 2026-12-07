package com.bahce.takip.data

import java.time.LocalDate
import java.util.Locale

enum class IntervalUnit(val label: String) {
    DAY("gün"),
    WEEK("hafta"),
    MONTH("ay"),
    YEAR("yıl");

    companion object {
        fun from(name: String): IntervalUnit = entries.firstOrNull { it.name == name } ?: DAY
    }
}

fun addInterval(date: LocalDate, value: Int, unit: String): LocalDate {
    val v = value.toLong()
    return when (IntervalUnit.from(unit)) {
        IntervalUnit.DAY -> date.plusDays(v)
        IntervalUnit.WEEK -> date.plusWeeks(v)
        IntervalUnit.MONTH -> date.plusMonths(v)
        IntervalUnit.YEAR -> date.plusYears(v)
    }
}

fun intervalText(task: SpeciesTask): String =
    "her ${task.intervalValue} ${IntervalUnit.from(task.intervalUnit).label}"

/** "Zeytin (Olea europaea)" veya Latince ad yoksa yalnızca "Zeytin". */
fun speciesDisplayName(s: Species): String =
    if (!s.latinName.isNullOrBlank()) "${s.name} (${s.latinName})" else s.name

data class ApplyResult(val treeCount: Int, val added: Int, val skipped: Int)

data class CatalogEntry(val name: String, val latin: String)

/**
 * Yerleşik, internetsiz çalışan bitki türü kataloğu (ağaç, sebze, baharat, çiçek). Türkçe adı yazarken öneri verir,
 * seçilince Latince ad otomatik dolar.
 */
object SpeciesCatalog {
    val entries: List<CatalogEntry> = listOf(
        // Meyve ağaçları
        CatalogEntry("Elma", "Malus domestica"),
        CatalogEntry("Armut", "Pyrus communis"),
        CatalogEntry("Ayva", "Cydonia oblonga"),
        CatalogEntry("Muşmula", "Mespilus germanica"),
        CatalogEntry("Erik", "Prunus domestica"),
        CatalogEntry("Kiraz", "Prunus avium"),
        CatalogEntry("Vişne", "Prunus cerasus"),
        CatalogEntry("Şeftali", "Prunus persica"),
        CatalogEntry("Kayısı", "Prunus armeniaca"),
        CatalogEntry("Badem", "Prunus dulcis"),
        CatalogEntry("Zeytin", "Olea europaea"),
        CatalogEntry("İncir", "Ficus carica"),
        CatalogEntry("Nar", "Punica granatum"),
        CatalogEntry("Üzüm (Asma)", "Vitis vinifera"),
        CatalogEntry("Beyaz dut", "Morus alba"),
        CatalogEntry("Kara dut", "Morus nigra"),
        CatalogEntry("Ceviz", "Juglans regia"),
        CatalogEntry("Fındık", "Corylus avellana"),
        CatalogEntry("Antep fıstığı", "Pistacia vera"),
        CatalogEntry("Kestane", "Castanea sativa"),
        CatalogEntry("Limon", "Citrus × limon"),
        CatalogEntry("Portakal", "Citrus × sinensis"),
        CatalogEntry("Mandalina", "Citrus reticulata"),
        CatalogEntry("Greyfurt", "Citrus × paradisi"),
        CatalogEntry("Turunç", "Citrus × aurantium"),
        CatalogEntry("Trabzon hurması", "Diospyros kaki"),
        CatalogEntry("Hurma", "Phoenix dactylifera"),
        CatalogEntry("Avokado", "Persea americana"),
        CatalogEntry("Kivi", "Actinidia deliciosa"),
        CatalogEntry("Muz", "Musa × paradisiaca"),
        CatalogEntry("Yenidünya", "Eriobotrya japonica"),
        CatalogEntry("Hünnap", "Ziziphus jujuba"),
        CatalogEntry("Alıç", "Crataegus monogyna"),
        CatalogEntry("Kocayemiş", "Arbutus unedo"),
        CatalogEntry("Kızılcık", "Cornus mas"),
        // Süs ve orman ağaçları
        CatalogEntry("Defne", "Laurus nobilis"),
        CatalogEntry("Çınar", "Platanus orientalis"),
        CatalogEntry("Meşe", "Quercus spp."),
        CatalogEntry("Kızılçam", "Pinus brutia"),
        CatalogEntry("Fıstık çamı", "Pinus pinea"),
        CatalogEntry("Karaçam", "Pinus nigra"),
        CatalogEntry("Selvi", "Cupressus sempervirens"),
        CatalogEntry("Ardıç", "Juniperus communis"),
        CatalogEntry("Sedir", "Cedrus libani"),
        CatalogEntry("Ladin", "Picea abies"),
        CatalogEntry("Ihlamur", "Tilia spp."),
        CatalogEntry("Akasya", "Robinia pseudoacacia"),
        CatalogEntry("Salkım söğüt", "Salix babylonica"),
        CatalogEntry("Kavak", "Populus nigra"),
        CatalogEntry("Erguvan", "Cercis siliquastrum"),
        CatalogEntry("Katalpa", "Catalpa bignonioides"),
        CatalogEntry("Atkestanesi", "Aesculus hippocastanum"),
        CatalogEntry("Manolya", "Magnolia grandiflora"),
        CatalogEntry("Dişbudak", "Fraxinus excelsior"),
        CatalogEntry("Karaağaç", "Ulmus minor"),
        CatalogEntry("Akçaağaç", "Acer platanoides"),
        CatalogEntry("Huş", "Betula pendula"),
        CatalogEntry("Kızılağaç", "Alnus glutinosa"),
        CatalogEntry("Zakkum", "Nerium oleander"),
        CatalogEntry("Leylandi", "× Cuprocyparis leylandii"),
        // Sebze ve küçük meyveler
        CatalogEntry("Domates", "Solanum lycopersicum"),
        CatalogEntry("Biber", "Capsicum annuum"),
        CatalogEntry("Patlıcan", "Solanum melongena"),
        CatalogEntry("Salatalık", "Cucumis sativus"),
        CatalogEntry("Kabak", "Cucurbita pepo"),
        CatalogEntry("Fasulye", "Phaseolus vulgaris"),
        CatalogEntry("Bamya", "Abelmoschus esculentus"),
        CatalogEntry("Marul", "Lactuca sativa"),
        CatalogEntry("Ispanak", "Spinacia oleracea"),
        CatalogEntry("Havuç", "Daucus carota"),
        CatalogEntry("Soğan", "Allium cepa"),
        CatalogEntry("Sarımsak", "Allium sativum"),
        CatalogEntry("Patates", "Solanum tuberosum"),
        CatalogEntry("Mısır", "Zea mays"),
        CatalogEntry("Çilek", "Fragaria × ananassa"),
        CatalogEntry("Ahududu", "Rubus idaeus"),
        CatalogEntry("Böğürtlen", "Rubus fruticosus"),
        CatalogEntry("Yaban mersini", "Vaccinium corymbosum"),
        // Baharat ve aromatik bitkiler
        CatalogEntry("Nane", "Mentha spicata"),
        CatalogEntry("Fesleğen", "Ocimum basilicum"),
        CatalogEntry("Maydanoz", "Petroselinum crispum"),
        CatalogEntry("Dereotu", "Anethum graveolens"),
        CatalogEntry("Kekik", "Thymus vulgaris"),
        CatalogEntry("Biberiye", "Salvia rosmarinus"),
        CatalogEntry("Adaçayı", "Salvia officinalis"),
        CatalogEntry("Lavanta", "Lavandula angustifolia"),
        // Çiçek, çalı ve süs bitkileri
        CatalogEntry("Gül", "Rosa spp."),
        CatalogEntry("Ortanca", "Hydrangea macrophylla"),
        CatalogEntry("Yasemin", "Jasminum officinale"),
        CatalogEntry("Sardunya", "Pelargonium spp."),
        CatalogEntry("Karanfil", "Dianthus caryophyllus"),
        CatalogEntry("Lale", "Tulipa spp."),
        CatalogEntry("Nergis", "Narcissus spp."),
        CatalogEntry("Sümbül", "Hyacinthus orientalis"),
        CatalogEntry("Zambak", "Lilium spp."),
        CatalogEntry("Menekşe", "Viola odorata"),
        CatalogEntry("Hercai menekşe", "Viola × wittrockiana"),
        CatalogEntry("Petunya", "Petunia × hybrida"),
        CatalogEntry("Kasımpatı", "Chrysanthemum × morifolium"),
        CatalogEntry("Ayçiçeği", "Helianthus annuus"),
        CatalogEntry("Begonvil", "Bougainvillea glabra"),
        CatalogEntry("Hanımeli", "Lonicera spp."),
        CatalogEntry("Sarmaşık", "Hedera helix"),
        CatalogEntry("Şimşir", "Buxus sempervirens"),
        CatalogEntry("Orman gülü", "Rhododendron spp."),
        CatalogEntry("Aloe vera", "Aloe vera")
    )

    private val tr: Locale = Locale.forLanguageTag("tr")

    /** Türkçe karakterleri ve büyük/küçük harfi yok sayan karşılaştırma için sadeleştirir. */
    private fun norm(s: String): String = s.lowercase(tr)
        .replace('ı', 'i').replace('ç', 'c').replace('ğ', 'g')
        .replace('ö', 'o').replace('ş', 's').replace('ü', 'u')

    fun search(query: String, limit: Int = 5): List<CatalogEntry> {
        val q = norm(query.trim())
        if (q.length < 2) return emptyList()
        return entries
            .filter { norm(it.name).contains(q) || norm(it.latin).contains(q) }
            .take(limit)
    }
}
