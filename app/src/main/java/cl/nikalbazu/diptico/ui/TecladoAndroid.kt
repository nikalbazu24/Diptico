@file:OptIn(androidx.compose.ui.ExperimentalComposeUiApi::class)

package cl.nikalbazu.diptico.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.TextRange
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.*
import cl.nikalbazu.diptico.estado.*
import kotlinx.coroutines.delay

/** Campo real de Android. Mantiene composición de IME y selección mientras refleja su valor arriba. */
@Composable
internal fun CampoAndroidSincronizado(e: Estado, ejemplo: String, secreto: Boolean, alto: Float, alListo: () -> Unit) {
    val p = LocalPaleta.current
    val esc = LocalEscala.current
    val teclado = LocalSoftwareKeyboardController.current
    val foco = remember(e.panel, e.textoPara) { FocusRequester() }
    fun seleccion(): TextRange {
        val cursor = Diptico.cursorDe(e)
        return TextRange(e.ancla?.coerceIn(0, e.borrador.length) ?: cursor, cursor)
    }
    var valor by remember(e.panel, e.textoPara) { mutableStateOf(TextFieldValue(e.borrador, seleccion())) }
    LaunchedEffect(e.borrador, e.cursor, e.ancla) {
        val rango = seleccion()
        if (valor.text != e.borrador || valor.selection != rango) {
            valor = TextFieldValue(e.borrador, rango)
        }
    }
    LaunchedEffect(foco) {
        delay(150)
        try { foco.requestFocus(); teclado?.show() } catch (ex: IllegalStateException) { Fallas.anotar(ex) }
    }
    val multilinea = e.panel == Panel.PASO || e.textoPara in setOf("notas", "reporte_fallas")
    BasicTextField(
        value = valor,
        onValueChange = { nuevo ->
            val estado = borradorNativo(e, nuevo.text, nuevo.selection.start, nuevo.selection.end)
            val cursor = Diptico.cursorDe(estado)
            val rango = TextRange(estado.ancla ?: cursor, cursor)
            // No interrumpir sugerencias, acentos ni escritura por gestos mientras compone la IME.
            valor = if (estado.borrador == nuevo.text && rango == nuevo.selection) nuevo
                else TextFieldValue(estado.borrador, rango)
            Diptico.cambiarTextoNativo(valor.text, valor.selection.start, valor.selection.end)
        },
        textStyle = TextStyle(color = p.tinta, fontSize = esc.s(17), fontFamily = Fredoka, fontWeight = FontWeight.Medium),
        cursorBrush = SolidColor(Uva),
        singleLine = !multilinea,
        visualTransformation = if (secreto) PasswordVisualTransformation() else VisualTransformation.None,
        keyboardOptions = KeyboardOptions(
            capitalization = if (secreto) KeyboardCapitalization.None else KeyboardCapitalization.Sentences,
            keyboardType = if (secreto) KeyboardType.Password else KeyboardType.Text,
            imeAction = if (multilinea) ImeAction.Default else ImeAction.Done,
        ),
        keyboardActions = KeyboardActions(onDone = { teclado?.hide(); alListo() }),
        modifier = Modifier.fillMaxWidth().focusRequester(foco).testTag("entrada-android")
            .clip(RoundedCornerShape(esc.d(16))).background(p.fondo)
            .border(esc.d(2), p.linea, RoundedCornerShape(esc.d(16)))
            .padding(esc.d(10)).heightIn(min = esc.d(alto - 24f)),
        decorationBox = { campo -> Box { if (valor.text.isEmpty()) Texto(ejemplo, 17f, color = p.tenue); campo() } },
    )
}

/** En la pantalla secundaria se enfoca la entrada Android, no un teclado dibujado por Díptico. */
@Composable
internal fun TecladoAndroidInferior(e: Estado) {
    val p = LocalPaleta.current
    val esc = LocalEscala.current
    val teclado = LocalSoftwareKeyboardController.current
    Box(Modifier.fillMaxSize().background(p.fondo2).sinCerrar().imePadding()) {
        Column(
            Modifier.fillMaxWidth().align(Alignment.TopCenter).padding(esc.d(12)),
            verticalArrangement = Arrangement.spacedBy(esc.d(7)),
        ) {
            CampoAndroidSincronizado(e, "Escribe", e.textoSecreto, 50f, { Diptico.terminarTexto() })
            Row(horizontalArrangement = Arrangement.spacedBy(esc.d(8))) {
                BotonGrande("B · Cancelar", p.fondo, p.tinta, Modifier.weight(1f)) { teclado?.hide(); Diptico.cerrarPanel() }
                BotonGrande("Guardar", Uva, SobreUva, Modifier.weight(1f)) { teclado?.hide(); Diptico.terminarTexto() }
            }
        }
    }
}
