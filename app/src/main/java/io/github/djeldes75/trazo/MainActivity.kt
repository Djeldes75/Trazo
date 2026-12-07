package io.github.djeldes75.trazo

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import android.graphics.Typeface
import android.net.Uri
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import android.util.TypedValue
import android.view.View
import android.view.ViewGroup
import android.widget.AdapterView
import android.widget.ArrayAdapter
import android.widget.EditText
import android.widget.TextView
import android.widget.Toast
import androidx.activity.result.contract.ActivityResultContracts
import androidx.appcompat.app.AlertDialog
import androidx.appcompat.app.AppCompatActivity
import androidx.appcompat.widget.AppCompatSpinner
import androidx.core.content.res.ResourcesCompat
import androidx.core.widget.doAfterTextChanged
import com.google.android.material.button.MaterialButton
import com.google.android.material.materialswitch.MaterialSwitch
import com.google.android.material.slider.Slider
import com.google.mlkit.common.model.DownloadConditions
import com.google.mlkit.common.model.RemoteModelManager
import com.google.mlkit.vision.digitalink.recognition.DigitalInkRecognition
import com.google.mlkit.vision.digitalink.recognition.DigitalInkRecognitionModel
import com.google.mlkit.vision.digitalink.recognition.DigitalInkRecognitionModelIdentifier
import com.google.mlkit.vision.digitalink.recognition.DigitalInkRecognizer
import com.google.mlkit.vision.digitalink.recognition.DigitalInkRecognizerOptions
import java.io.File

class MainActivity : AppCompatActivity() {

    // Idiomas de reconocimiento (nombre que ves → código de ML Kit)
    private val languages = listOf(
        "Español" to "es",
        "English" to "en-US",
        "Lietuvių" to "lt",
    )

    /**
     * Una fuente de la lista. [res] es un archivo de la carpeta res/font
     * (vienen dentro de la app); si es null, se usa [family] del sistema.
     */
    private class FontChoice(val key: String, val label: String, val res: Int? = null, val family: String? = null)

    // Las fuentes más usadas para apuntes. Las famosas (Arial, Calibri, Times…) son de pago,
    // así que se usan sus gemelas libres, que se ven casi igual y tienen el mismo ancho.
    private val builtInFonts = listOf(
        // para leer
        FontChoice("roboto", "Roboto · la de Android", family = "sans-serif"),
        FontChoice("arial", "Liberation Sans · como Arial", R.font.liberation_sans),
        FontChoice("calibri", "Carlito · como Calibri", R.font.carlito),
        FontChoice("verdana", "DejaVu Sans · como Verdana", R.font.dejavu_sans),
        FontChoice("times", "Liberation Serif · como Times New Roman", R.font.liberation_serif),
        FontChoice("georgia", "Gelasio · como Georgia", R.font.gelasio),
        FontChoice("garamond", "EB Garamond", R.font.eb_garamond),
        FontChoice("comic", "Comic Relief · como Comic Sans", R.font.comic_relief),
        FontChoice("mono", "Máquina de escribir", family = "monospace"),
        // letra a mano
        FontChoice("patrick", "Patrick Hand · a mano", R.font.patrick_hand),
        FontChoice("caveat", "Caveat · a mano", R.font.caveat),
        FontChoice("kalam", "Kalam · a mano", R.font.kalam),
        FontChoice("indie", "Indie Flower · a mano", R.font.indie_flower),
        FontChoice("shadows", "Shadows Into Light · a mano", R.font.shadows_into_light),
        FontChoice("architects", "Architects Daughter · a mano", R.font.architects_daughter),
        // decorativas (para títulos)
        FontChoice("corsiva", "Chorus · como Monotype Corsiva", R.font.tex_gyre_chorus),
        FontChoice("anton", "Anton · títulos", R.font.anton),
    )
    private val typefaceCache = mutableMapOf<String, Typeface>()

    private lateinit var inkView: InkView
    private lateinit var textOut: EditText
    private lateinit var status: TextView
    private lateinit var padHint: TextView
    private lateinit var fontSpinner: AppCompatSpinner
    private lateinit var autoSwitch: MaterialSwitch

    private val prefs by lazy { getSharedPreferences("trazo", Context.MODE_PRIVATE) }
    private val customFontFile by lazy { File(filesDir, "mi_fuente.ttf") }
    private var customFont: Typeface? = null

    private var recognizer: DigitalInkRecognizer? = null
    private var modelReady = false
    private val modelManager = RemoteModelManager.getInstance()

    // Conversión automática: espera un momento después del último trazo
    private val handler = Handler(Looper.getMainLooper())
    private val autoConvert = Runnable { convert() }
    private val autoDelayMs = 1200L

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_main)

        inkView = findViewById(R.id.inkView)
        textOut = findViewById(R.id.textOut)
        status = findViewById(R.id.status)
        padHint = findViewById(R.id.padHint)
        fontSpinner = findViewById(R.id.fontSpinner)
        autoSwitch = findViewById(R.id.autoSwitch)

        // Lo que tenías escrito la última vez
        textOut.setText(prefs.getString("text", ""))
        textOut.doAfterTextChanged { prefs.edit().putString("text", it?.toString() ?: "").apply() }

        setupLanguage()
        setupFonts()
        setupSize()

        autoSwitch.isChecked = prefs.getBoolean("auto", true)
        autoSwitch.setOnCheckedChangeListener { _, on ->
            prefs.edit().putBoolean("auto", on).apply()
            if (!on) handler.removeCallbacks(autoConvert)
        }

        inkView.onStrokeEnded = {
            handler.removeCallbacks(autoConvert)
            if (autoSwitch.isChecked) handler.postDelayed(autoConvert, autoDelayMs)
        }
        inkView.onEmptyChanged = { empty ->
            padHint.visibility = if (empty) View.VISIBLE else View.GONE
            // si vuelves a escribir, se espera de nuevo antes de convertir
            if (!empty) handler.removeCallbacks(autoConvert)
        }

        findViewById<MaterialButton>(R.id.convertBtn).setOnClickListener { convert() }
        findViewById<MaterialButton>(R.id.undoBtn).setOnClickListener { inkView.undo() }
        findViewById<MaterialButton>(R.id.clearBtn).setOnClickListener {
            handler.removeCallbacks(autoConvert); inkView.clear()
        }
        findViewById<MaterialButton>(R.id.copyBtn).setOnClickListener { copyText() }
        findViewById<MaterialButton>(R.id.shareBtn).setOnClickListener { shareText() }
        findViewById<MaterialButton>(R.id.clearTextBtn).setOnClickListener { askClearText() }
        findViewById<MaterialButton>(R.id.importFontBtn).setOnClickListener {
            pickFont.launch(arrayOf("font/ttf", "font/otf", "font/sfnt", "application/x-font-ttf",
                "application/x-font-otf", "application/vnd.ms-opentype", "application/octet-stream"))
        }
    }

    override fun onDestroy() {
        handler.removeCallbacks(autoConvert)
        recognizer?.close()
        super.onDestroy()
    }

    // ---------------- Idioma y modelo de reconocimiento ----------------

    private fun setupLanguage() {
        val spinner = findViewById<AppCompatSpinner>(R.id.languageSpinner)
        spinner.adapter = ArrayAdapter(this, android.R.layout.simple_spinner_dropdown_item, languages.map { it.first })
        val saved = languages.indexOfFirst { it.second == prefs.getString("lang", "es") }.coerceAtLeast(0)
        spinner.setSelection(saved)
        spinner.onItemSelectedListener = object : AdapterView.OnItemSelectedListener {
            override fun onItemSelected(p: AdapterView<*>?, v: View?, pos: Int, id: Long) {
                val tag = languages[pos].second
                prefs.edit().putString("lang", tag).apply()
                loadModel(tag)
            }
            override fun onNothingSelected(p: AdapterView<*>?) {}
        }
    }

    private fun loadModel(tag: String) {
        modelReady = false
        recognizer?.close(); recognizer = null
        val id = try { DigitalInkRecognitionModelIdentifier.fromLanguageTag(tag) } catch (e: Exception) { null }
        if (id == null) { status.text = getString(R.string.not_understood); return }
        val model = DigitalInkRecognitionModel.builder(id).build()
        recognizer = DigitalInkRecognition.getClient(DigitalInkRecognizerOptions.builder(model).build())

        modelManager.isModelDownloaded(model).addOnSuccessListener { downloaded ->
            if (downloaded) {
                modelReady = true; status.text = getString(R.string.ready)
            } else {
                status.text = getString(R.string.downloading)
                modelManager.download(model, DownloadConditions.Builder().build())
                    .addOnSuccessListener { modelReady = true; status.text = getString(R.string.ready) }
                    .addOnFailureListener { status.text = getString(R.string.need_internet) }
            }
        }
    }

    // ---------------- Convertir la letra en texto ----------------

    private fun convert() {
        handler.removeCallbacks(autoConvert)
        val rec = recognizer
        if (inkView.isEmpty) return
        if (rec == null || !modelReady) { status.text = getString(R.string.downloading); return }
        status.text = getString(R.string.recognizing)
        rec.recognize(inkView.buildInk())
            .addOnSuccessListener { result ->
                val text = result.candidates.firstOrNull()?.text
                if (text.isNullOrBlank()) {
                    status.text = getString(R.string.not_understood)
                } else {
                    appendText(text)
                    inkView.clear()
                    status.text = getString(R.string.ready)
                }
            }
            .addOnFailureListener { status.text = getString(R.string.not_understood) }
    }

    /** Agrega lo reconocido donde está el cursor, con un espacio si hace falta. */
    private fun appendText(add: String) {
        val editable = textOut.text
        val pos = if (textOut.hasFocus()) textOut.selectionEnd.coerceIn(0, editable.length) else editable.length
        val before = if (pos > 0) editable[pos - 1] else '\n'
        val piece = if (before.isWhitespace()) add else " $add"
        editable.insert(pos, piece)
        textOut.setSelection(pos + piece.length)
    }

    // ---------------- Fuentes ----------------

    private val customKey = "custom"

    /** La lista completa: las incluidas y, si cargaste una, la tuya al final. */
    private fun fontChoices(): List<FontChoice> =
        builtInFonts + (if (customFont != null) listOf(FontChoice(customKey, getString(R.string.my_font))) else emptyList())

    private fun typefaceOf(f: FontChoice): Typeface {
        if (f.key == customKey) return customFont ?: Typeface.DEFAULT
        return typefaceCache.getOrPut(f.key) {
            val loaded = try { f.res?.let { ResourcesCompat.getFont(this, it) } } catch (e: Exception) { null }
            loaded ?: Typeface.create(f.family ?: "sans-serif", Typeface.NORMAL)
        }
    }

    private fun setupFonts() {
        if (customFontFile.exists()) customFont = try { Typeface.createFromFile(customFontFile) } catch (e: Exception) { null }
        refreshFontSpinner(prefs.getString("fontKey", "patrick") ?: "patrick")
        fontSpinner.onItemSelectedListener = object : AdapterView.OnItemSelectedListener {
            override fun onItemSelected(p: AdapterView<*>?, v: View?, pos: Int, id: Long) {
                val f = fontChoices()[pos]
                prefs.edit().putString("fontKey", f.key).apply()
                textOut.typeface = typefaceOf(f)
            }
            override fun onNothingSelected(p: AdapterView<*>?) {}
        }
    }

    private fun refreshFontSpinner(selectKey: String) {
        val list = fontChoices()
        // cada nombre se muestra escrito con su propia fuente, para ver cómo se ve antes de elegir
        fontSpinner.adapter = object : ArrayAdapter<String>(this, android.R.layout.simple_spinner_dropdown_item, list.map { it.label }) {
            override fun getView(position: Int, convertView: View?, parent: ViewGroup): View =
                styled(super.getView(position, convertView, parent), list[position])
            override fun getDropDownView(position: Int, convertView: View?, parent: ViewGroup): View =
                styled(super.getDropDownView(position, convertView, parent), list[position])
            private fun styled(v: View, f: FontChoice): View {
                (v as? TextView)?.apply { typeface = typefaceOf(f); setTextSize(TypedValue.COMPLEX_UNIT_SP, 18f) }
                return v
            }
        }
        val pos = list.indexOfFirst { it.key == selectKey }.coerceAtLeast(0)
        fontSpinner.setSelection(pos)
        textOut.typeface = typefaceOf(list[pos])
    }

    // Elegir un archivo .ttf u .otf del teléfono o la tablet
    private val pickFont = registerForActivityResult(ActivityResultContracts.OpenDocument()) { uri: Uri? ->
        if (uri == null) return@registerForActivityResult
        try {
            val tmp = File(cacheDir, "fuente_nueva.ttf")
            contentResolver.openInputStream(uri)?.use { input -> tmp.outputStream().use { input.copyTo(it) } }
            val tf = Typeface.createFromFile(tmp)           // si no es una fuente, aquí falla
            tmp.copyTo(customFontFile, overwrite = true); tmp.delete()
            customFont = tf
            refreshFontSpinner(customKey)                    // elige "Mi fuente"
            Toast.makeText(this, R.string.font_ok, Toast.LENGTH_SHORT).show()
        } catch (e: Exception) {
            Toast.makeText(this, R.string.font_bad, Toast.LENGTH_LONG).show()
        }
    }

    // ---------------- Tamaño ----------------

    private fun setupSize() {
        val slider = findViewById<Slider>(R.id.sizeSlider)
        slider.value = prefs.getFloat("size", 22f).coerceIn(slider.valueFrom, slider.valueTo)
        textOut.setTextSize(TypedValue.COMPLEX_UNIT_SP, slider.value)
        slider.addOnChangeListener { _, value, _ ->
            textOut.setTextSize(TypedValue.COMPLEX_UNIT_SP, value)
            prefs.edit().putFloat("size", value).apply()
        }
    }

    // ---------------- Copiar, compartir, borrar ----------------

    private fun copyText() {
        val cm = getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
        cm.setPrimaryClip(ClipData.newPlainText(getString(R.string.app_name), textOut.text.toString()))
        Toast.makeText(this, R.string.copied, Toast.LENGTH_SHORT).show()
    }

    private fun shareText() {
        val send = Intent(Intent.ACTION_SEND).apply {
            type = "text/plain"
            putExtra(Intent.EXTRA_TEXT, textOut.text.toString())
        }
        startActivity(Intent.createChooser(send, getString(R.string.share)))
    }

    private fun askClearText() {
        AlertDialog.Builder(this)
            .setMessage(R.string.clear_text_q)
            .setPositiveButton(R.string.yes_clear) { _, _ -> textOut.setText("") }
            .setNegativeButton(R.string.cancel, null)
            .show()
    }
}
