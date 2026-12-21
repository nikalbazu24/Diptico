package cl.nikalbazu.diptico.data

import java.text.Normalizer

/**
 * Reglas de la plataforma Fangames (consola `rpgmaker`): qué carpeta es un juego y cuáles parecen repetidos.
 * Aparte de Biblioteca para poder probarlas sin Android.
 */
object Fangames {
    /**
     * Archivos que marcan una carpeta como juego de RPG Maker. Game.ini es el que busca Navia XP
     * (FolderPickerActivity.findGameIni, verificado en su APK 0.2.5); Game.exe, mkxp.json y los archivos
     * cifrados de RPG Maker XP / VX / VX Ace (Game.rgssad, .rgss2a, .rgss3a) son los de cualquier juego publicado.
     */
    val ARCHIVOS = setOf("game.ini", "game.exe", "mkxp.json", "game.rgssad", "game.rgss2a", "game.rgss3a")

    fun esJuego(nombresDentro: Collection<String>): Boolean = nombresDentro.any { it.lowercase() in ARCHIVOS }

    /** Título comparable: sin tildes, mayúsculas, versiones ni símbolos («Pokémon Z v1.2» = «pokemon z»). */
    fun normal(titulo: String): String {
        val sinTildes = Normalizer.normalize(titulo, Normalizer.Form.NFD).replace(Regex("\\p{M}+"), "")
        return sinTildes.lowercase()
            .replace(Regex("[\\[(].*?[\\])]"), " ")
            .replace(Regex("\\bv(er(sion|sión)?)?\\.?\\s*\\d+(\\.\\d+)*\\b"), " ")
            .replace(Regex("[^a-z0-9]+"), " ")
            .trim()
    }

    /** Fangames que parecen el mismo juego en dos carpetas (mismo título normalizado). */
    fun duplicados(juegos: List<Juego>): List<List<Juego>> = juegos
        .filter { it.consolaId == Consolas.RPGMAKER }
        .groupBy { normal(it.titulo) }
        .filterKeys { it.isNotEmpty() }
        .values.filter { it.size > 1 }
}
