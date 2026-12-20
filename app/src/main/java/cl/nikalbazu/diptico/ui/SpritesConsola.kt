package cl.nikalbazu.diptico.ui

import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.lerp

/*
 * Íconos pixel hechos a mano (16×16) para las consolas que merecen uno propio en el estilo «Píxeles»:
 * Switch, Switch 2, Wii U, Android y los fan games de RPG Maker. Cada letra es un color:
 *   M principal · D oscuro · L claro (del color de la consola)   B azul · E azul oscuro · F azul claro
 *   K contorno · N pantalla · G brillo de pantalla · W blanco · Y amarillo · X gris de los mandos · C acento (color de la consola)
 *   . transparente
 * Los dibujos son originales de Díptico: formas genéricas, sin logos ni marcas.
 */
internal object SpritesConsola {
    private val SWITCH = listOf(
        "................",
        "................",
        "................",
        "MMMMKKKKKKKKBBBB",
        "MLLMKNNNNNNKBBFB",
        "MKKMKNGGNNNKBFBF",
        "MKKMKNGNNNNKBBFB",
        "MMMMKNNNNNNKBBBB",
        "MMMMKNNNNNNKBKKB",
        "MMDMKNNNNNNKBKKB",
        "DMMDKNNNNNNKEBBE",
        "DDDDKKKKKKKKEEEE",
        "................",
        "................",
        "................",
        "................",
    )
    private val SWITCH2 = listOf(
        "................",
        "................",
        "................",
        "..XXXKKKKKKKKXXX",
        "..XXXKNNNNNNKXXX",
        "..XCXKNWWWNNKXCX",
        "..XCXKNNNWNNKXCX",
        "..XXXKNNWWNNKXXX",
        "..XXXKNWNNNNKXXX",
        "..XCXKNWWWWNKXCX",
        "..XXXKNNNNNNKXXX",
        "..XXXKKKKKKKKXXX",
        "................",
        "................",
        "................",
        "................",
    )
    /** Fan games (RPG Maker, Navia XP): una gema de cristal con destellos. */
    private val FANGAMES = listOf(
        "................",
        "...Y.......W....",
        "....LLLLLLLL....",
        "...LLMMLLMMLD...",
        "..LLMMMLLMMMLD..",
        "..LLLLLLLLLLLD..",
        "...MMMMLLMMMD...",
        "...DMMMLLMMMD...",
        "....DMMLLMMD....",
        ".....DMLLMD.....",
        "......DLLD......",
        ".......DD.......",
        "................",
        "................",
        "................",
        "................",
    )

    private val WIIU = listOf(
        "................",
        "................",
        "................",
        ".KKKKKKKKKKKKKK.",
        "KMMMMNNNNNNMMMMK",
        "KMXXMNGGNNNMMWMK",
        "KMXXMNGNNNNMWMWK",
        "KMMMMNNNNNNMMWMK",
        "KMMMMNNNNNNMMMMK",
        "KDDDDNNNNNNDDDDK",
        ".KKKKKKKKKKKKKK.",
        "................",
        "................",
        "................",
        "................",
        "................",
    )

    private val ANDROID = listOf(
        "................",
        "....L......L....",
        ".....L....L.....",
        "....LMMMMMML....",
        "...LMMMMMMMMD...",
        "...MMWMMMMWMM...",
        "...DDDDDDDDDD...",
        "................",
        ".MM.LMMMMMMD.MM.",
        ".MM.MMMMMMMM.MM.",
        ".MM.MMMMMMMM.MM.",
        ".DD.MMMMMMMM.DD.",
        "....DMMMMMMD....",
        ".....MM..MM.....",
        ".....DD..DD.....",
        "................",
    )

    private val PORTATIL = listOf(
        "..KKKKKKKKKKKK..",
        ".KMMMMMMMMMMMMK.",
        ".KMLKNNNNKMLMMK.",
        ".KMKNNGGNNKMMMK.",
        ".KMKNGNNNNKMMMK.",
        ".KMKNNNNNNKMMMK.",
        ".KMKKKKKKKKMMMK.",
        ".KMMLMMMMMLMMMK.",
        ".KMKXMMMMMWMMMK.",
        ".KXXXMMMMMWMWMK.",
        ".KMKXMMMMMWMMMK.",
        ".KMDMMDMDDMMDDK.",
        "..KKKKKKKKKKKK..",
        "................",
        "................",
        "................",
    )

    private val DOBLE = listOf(
        "...KKKKKKKKKK...",
        "..KMMMMMMMMMMK..",
        "..KMKNNNNNNKMK..",
        "..KMKNGGNNNKMK..",
        "..KMKNNNNNNKMK..",
        "..KMKKKKKKKKMK..",
        "..KKKKKKKKKKKK..",
        "..KMMMMMMMMMMK..",
        "..KMKNNNNNNKMK..",
        "..KXKNGGNNNKWK..",
        "..KXKNNNNNNKWK..",
        "..KMKKKKKKKKMK..",
        "..KDDDDDDDDDDK..",
        "...KKKKKKKKKK...",
        "................",
        "................",
    )

    private val CARTUCHO = listOf(
        "....KKKKKKKK....",
        ".KKKLLLLLLLLKKK.",
        "KLLLLMMMMMMLLLLK",
        "KMMLKKKKKKKKMMMK",
        "KMMKNNNNNNNNKMMK",
        "KMMKNNGGNNNNKMMK",
        "KMMKNNNNNNNNKMMK",
        "KMMLKKKKKKKKMMMK",
        "KMMMMMMMMMMMMMMK",
        "KMMDDDDDDDDDDMMK",
        ".KDDDDDDDDDDDDK.",
        "..KKKKKKKKKKKK..",
        "................",
        "................",
        "................",
        "................",
    )

    private val DISCO = listOf(
        ".....KKKKKK.....",
        "...KKLLLLLLKK...",
        "..KLLMMMMMMMLK..",
        ".KLLMMMMMMMMMLK.",
        "KLLMMMGGMMMMMMLK",
        "KLMMMMGKKGMMMMMK",
        "KMMMMMGKKGMMMMMK",
        "KMMMMMMGGMMMMMDK",
        ".KMMMMMMMMMMMDK.",
        "..KMMMMMMMMMDK..",
        "...KKDDDDDDKK...",
        ".....KKKKKK.....",
        "................",
        "................",
        "................",
        "................",
    )

    private val SOBREMESA = listOf(
        "................",
        "................",
        "..KKKKKKKKKKKK..",
        ".KLLLLLLLLLLLLK.",
        "KLLLLMMMMMLLLLLK",
        "KMMKKKKKKKKMMMMK",
        "KMMMMLLLLLMMMMMK",
        "KMMKNNNNNNKMMMWK",
        "KMMMDDDDDDMMMMMK",
        "KDDDDDDDDDDDDDDK",
        ".KKKKKKKKKKKKKK.",
        "................",
        "................",
        "................",
        "................",
        "................",
    )

    private val ARCADE = listOf(
        "....KKKKKKKK....",
        "...KLLLLLLLLK...",
        "..KMMMMMMMMMMK..",
        "..KMKNNNNNNKMK..",
        "..KMKNGGNNNKMK..",
        "..KMKNNNNNNKMK..",
        "..KMKKKKKKKKMK..",
        "..KMMMMMMMMMMK..",
        ".KMMMXXMMWMMMMMK",
        ".KMMMXMMWMMWMMK.",
        ".KMMMMMMMMMMMDK.",
        ".KMKNNNNNNNKMDK.",
        ".KMKNNNNNNNKMDK.",
        "..KDDDDDDDDDDK..",
        "...KKKKKKKKKK...",
        "................",
    )

    private val PC = listOf(
        "................",
        ".KKKKKKKKKKKKKK.",
        "KMMMMMMMMMMMMMMK",
        "KMKNNNNNNNNNNKMK",
        "KMKNGGNNNNNNNKMK",
        "KMKNGNNNNNNNNKMK",
        "KMKNNNNNNNNNNKMK",
        "KMKKKKKKKKKKKKMK",
        "KMMMMMMMMMMMWMMK",
        ".KKKKKKKKKKKKKK.",
        "......KDDK......",
        "....KKDDDDKK....",
        "...KDDDDDDDDK...",
        "....KKKKKKKK....",
        "................",
        "................",
    )
    fun de(id: String): List<String>? = when (id) {
        "wiiu" -> WIIU
        "android", "androidapps", "androidgames" -> ANDROID
        "switch" -> SWITCH
        "switch2" -> SWITCH2
        "rpgmaker", "easyrpg" -> FANGAMES
        "gb", "sgb", "gbc", "gba", "gamegear", "lynx", "atarilynx", "ngp", "ngpc", "wonderswan", "wonderswancolor", "psp", "psvita" -> PORTATIL
        "nds", "n3ds" -> DOBLE
        "nes", "famicom", "snes", "sfc", "snesna", "n64", "genesis", "megadrive", "mastersystem", "atari2600", "atari7800", "neogeo", "pcengine", "tg16" -> CARTUCHO
        "gc", "dreamcast", "saturn", "saturnjp", "psx", "3do", "segacd", "megacd" -> DISCO
        "ps2", "ps3", "ps4", "xbox", "xbox360", "xboxone", "wii" -> SOBREMESA
        "arcade", "mame", "fbneo", "cps", "cps1", "cps2", "cps3" -> ARCADE
        "pc", "dos", "windows", "amiga", "c64", "msx", "zxspectrum", "steam" -> PC
        else -> null
    }
}

/** Pinta un sprite en la cuadrícula del lienzo (un cuadro por letra). */
internal fun DrawScope.dibujarSprite(sprite: List<String>, color: Color) {
    val u = size.minDimension / 16f
    val azul = Color(0xFF1FA2E8)
    fun tono(c: Char): Color? = when (c) {
        'M', 'C' -> color
        'D' -> lerp(color, Color.Black, 0.35f)
        'L' -> lerp(color, Color.White, 0.4f)
        'B' -> azul
        'E' -> lerp(azul, Color.Black, 0.3f)
        'F' -> lerp(azul, Color.White, 0.4f)
        'K' -> Color(0xFF15171F)
        'N' -> Color(0xFF22304F)
        'G' -> Color(0xFF8FB4FF)
        'W' -> Color.White
        'Y' -> Color(0xFFFFD54F)
        'X' -> Color(0xFF3A3F4E)
        else -> null
    }
    sprite.forEachIndexed { y, fila ->
        fila.forEachIndexed { x, c -> tono(c)?.let { drawRect(it, Offset(x * u, y * u), Size(u, u)) } }
    }
}
