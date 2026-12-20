package cl.nikalbazu.diptico

import cl.nikalbazu.diptico.estado.Actualizador
import org.json.JSONArray
import org.json.JSONObject
import org.junit.Assert.*
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner

@RunWith(RobolectricTestRunner::class)
class CanalDipticoTest {
    private fun release(tag: String, vararg nombres: String, borrador: Boolean = false): JSONObject =
        JSONObject().put("tag_name", tag).put("draft", borrador).put("assets", JSONArray().apply {
            nombres.forEach { nombre -> put(JSONObject().put("name", nombre).put("state", "uploaded")
                .put("size", 100).put("browser_download_url", "https://github.com/nikalbazu24/Origami/releases/download/$tag/$nombre")) }
        })

    @Test fun separaOrigamiYCandidatas() {
        val lista = JSONArray().put(release("v3.0.7-beta.999", "Origami-v3.0.7-beta.999.apk"))
            .put(release("v2.0.1-beta.998", "Origami-v3.0.0.apk"))
            .put(release("diptico-v3.1.0-rc.997", "Diptico-v3.1.0-rc.997.apk"))
            .put(release("origami-v3.1.0-beta.996", "Diptico-v3.1.0-beta.996.apk"))
            .put(release("diptico-v3.1.0-beta.995", "Origami-v3.1.0-beta.995.apk"))
            .put(release("diptico-v3.1.0-beta.994", "Diptico-v3.1.0-beta.994.apk", borrador = true))
        assertNull(Actualizador.seleccionarVersion(lista, 943, false))
    }

    @Test fun eligeSoloLaVarianteYVersionCorrectas() {
        val lista = JSONArray().put(release("diptico-v3.1.0-beta.945", "Diptico-v3.1.0-beta.945.apk", "Diptico-v3.1.0-beta.945-movil.apk"))
            .put(release("diptico-v3.1.0-beta.946", "Diptico-v3.1.0-beta.946.apk"))
            .put(release("diptico-v3.1.0-beta.940", "Diptico-v3.1.0-beta.940.apk"))
        assertEquals(946, Actualizador.seleccionarVersion(lista, 943, false)?.numero)
        assertEquals(945, Actualizador.seleccionarVersion(lista, 943, true)?.numero)
        assertNull(Actualizador.seleccionarVersion(lista, 946, false))
    }
}
