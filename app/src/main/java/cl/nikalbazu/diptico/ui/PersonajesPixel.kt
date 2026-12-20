package cl.nikalbazu.diptico.ui

import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.DrawScope

/** Los mismos ocho amigos de Díptico, redibujados a mano como sprites de 16×16, sin marcas ni franquicias. */
internal object PersonajesPixel {
    data class Sprite(val filas: List<String>, val principal: Color, val sombra: Color, val luz: Color, val acento: Color)
    private fun sprite(dibujo: String, m: Long, d: Long, l: Long, a: Long) =
        Sprite(dibujo.split('/'), Color(m), Color(d), Color(l), Color(a))
    private val dibujos = mapOf(
        "gato" to sprite("..KK.......KK.../..KMK.....KMK.../..KAAK...KAAK.../..KAAKKKKKAAK.../.KMLLLLLLLLMMK../.KMLDMLMLDLMMK../KMLLLLLLLLLLMDK./KMLLKKLLLKKLMDK./KMLLKWLLLKWLMDK./KMAAMLLLLMAAMDK./KMLLLLLAKLLLMDK./.KMMLLKMKLLMMDK./..KMMMMMMMMDK.../...KKDDDDKK...../.....KKKK.......", 0xFFF3EBFC, 0xFFB4A7D1, 0xFFFFFFFF, 0xFFEF92B5),
        "robot" to sprite(".......KK......./......KAAK....../.......KK......./.......KK......./...KKKKKKKKKK.../..KLLLLLLLLMMK../.KMLKKKKKKKMDK../KKMKAAAAAAAKDKK./KDMKAWAAWAAKDDK./KDMKAAAAAAAKDDK./KKMKAAAAAAAKDKK./.KMMKKKKKKKMMDK./..KMMMLLLMMDK.../...KDDDDDDDK..../....KKKKKKK.....", 0xFF9CB5CA, 0xFF52677D, 0xFFDBE7F4, 0xFF6DEADB),
        "bicho" to sprite("....KK....KK..../...KAAK..KAAK.../....KK....KK..../.....K....K...../....KKKKKKKK..../...KLLLLLLLLK.../..KLLMMMMMLLMK../.KLLMMKKMMKLMDK./.KLMMKWKMKWKMDK./KMMMMLLLLLLMMMDK/KMMAMMLKKLMMAMDK/KMMMMMMMMMMMMDDK/.KMMMMMMMMMMDDK./..KKDDDDDDDDKK../....KKKKKKKK....", 0xFF78D8AD, 0xFF309E78, 0xFFBEF5CD, 0xFFF6D37B),
        "dragon" to sprite("....KK....KK..../...KAAK..KAAK.../..KAAKKKKKAAK.../..KKLLLLLLKKK.../.KLLMMMMMMMMDK../.KLMMKKMMKKMDK../KMMMMKWMMKWMMDDK/KMMMLLLLLLMMDDDK/KMMMAAMMMMAMDDDK/.KMMMMKKKMMDDDK./.KKMMMMMMMDDKK../..KLLLLLMMDK..../.KKMLLLLMMDKK.../KDDKMMMMMDKDDK../.KKKKDDDKKKKK...", 0xFF80C7E8, 0xFF326CA3, 0xFFBCEBFA, 0xFFF8D181),
        "fantasma" to sprite(".....KKKKKK...../...KKLLLLLLKK.../..KLLLLLLLLLLK../.KLLLLMMMMMLLMK./.KLLMMMMMMMMMDK./KLMMMMKKMMKKMMDK/KLMMMMKWMMKWMMDK/KLMAAMMMMMMAMMDK/KLMMMMMKKMMMMMDK/KMMMMMMMMMMMDDDK/KMMMMMMMMMMDDDDK/KMMDDMMMMDDDDDDK/KMKKDDKKDDDKKDDK/.K..KK..KKK..KK.", 0xFFD5C7F2, 0xFF8776C2, 0xFFF9F0FF, 0xFFF2A7DF),
        "caballero" to sprite(".....KKKKKK...../....KAAAAAAK..../....KAALAAAK..../...KKKKKKKKKK.../..KLLLLLLLMMMK../.KLLMMMMMMMMMDK./.KLMKKKKKKKKMDK./KLMMKWWKKWWKMDDK/KLMMKKKKKKKKMDDK/KMMMMDMMMMMDDDDK/.KMMMMMMMMMDDDK./..KMMMAAMMDDDK../...KKMMMMMKK..../....KDDDDDK...../.....KKKKK......", 0xFF97A7BF, 0xFF4B5778, 0xFFE5EEFA, 0xFFF3B965),
        "zorro" to sprite("..KK........KK../..KMK......KMK../..KLKK....KKLK../..KLAKKKKKKALK../.KLLLMMMMMMLLDK./.KMMMLLLLLLMMDK./KMMMMKKLLKKMMMDK/KMMAMKWLLKWMAMDK/KMMAAALLLLAAAMDK/.KMAAAAAAAAAMDK./..KAAALKKLAADK../...KAAAAAAADK.../....KMAAAMDK..../.....KDDDK....../......KKK.......", 0xFFF3A260, 0xFFC0603F, 0xFFFFD092, 0xFFFFE7D3),
        "pixel" to sprite("....KKKKKKKK..../...KLLLLLLLLK.../..KLLLLMMMMMMK../.KLLMMMMMMMMMDK./.KLMMMMMMMMMMDK./KMMKKKKKKKKKKMDK/KMMKAAKAAKAAKMDK/KMMKAWKAAKAWKMDK/KMMKAAKAAKAAKMDK/KMMKKKKKKKKKKMDK/.KMMMMMLLMMMDK../.KMMMAAAAMMMDK../..KMMMMMMMMDK.../...KDDDDDDDK..../....KKKKKKK.....", 0xFF9F9AFF, 0xFF554BA5, 0xFFE5DEFF, 0xFF6FF5C7),
    )
    fun de(id: String): Sprite? = dibujos[id]
}

internal fun DrawScope.dibujarPersonajePixel(id: String, lado: Float): Boolean {
    val sprite = PersonajesPixel.de(id) ?: return false
    val u = lado / 16f
    val x0 = (size.width - lado) / 2f
    val y0 = (size.height - sprite.filas.size * u) / 2f
    sprite.filas.forEachIndexed { y, fila ->
        var x = 0
        while (x < fila.length) {
            val c = fila[x]
            var fin = x + 1
            while (fin < fila.length && fila[fin] == c) fin++
            val tono = when (c) {
                'K' -> Color(0xFF252039)
                'M' -> sprite.principal
                'D' -> sprite.sombra
                'L' -> sprite.luz
                'A' -> sprite.acento
                'W' -> Color.White
                else -> null
            }
            if (tono != null) drawRect(tono, Offset(x0 + x * u, y0 + y * u), Size((fin - x) * u, u))
            x = fin
        }
    }
    return true
}
