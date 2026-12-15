package com.zilo1002.cangxia.ui.templates

import android.content.Context
import android.graphics.Typeface
import androidx.core.content.res.ResourcesCompat
import com.zilo1002.cangxia.R
import com.zilo1002.cangxia.data.CloudFonts

/**
 * 2.2.0 模板市集: the fonts the templates are drawn with, exactly as the template drawings use them.
 * 思源宋体 / 思源黑体 come as one variable-weight file each (downloaded on first use, like the other Chinese fonts);
 * every weight (300 Light … 900 Black) is an instance of that file. Until the file is ready the system serif /
 * sans stands in, so a template always draws.
 */
object TplFonts {
    val SERIF_VF = CloudFonts.Spec("cx_noto_serif_sc_vf.ttf", 5711580L, "e0ffeb132f5a243f3ee4717b2a99d37e25cb80177d1d6175d9585f10f23918b4")
    val SANS_VF = CloudFonts.Spec("cx_noto_sans_sc_vf.ttf", 4083328L, "207744c8b2d315d23208d507cb34bca1eef2159fd7709fe22883e797126a81f0")

    enum class Family { SERIF, SANS, INSTRUMENT, INTER, MONO }

    private val cache = HashMap<String, Typeface>()
    @Volatile private var appContext: Context? = null

    fun init(context: Context) { appContext = context.applicationContext }

    /** Asks for both Chinese files (no-op once downloaded). */
    fun request() {
        CloudFonts.request(SERIF_VF)
        CloudFonts.request(SANS_VF)
    }

    /** Whether the Chinese files are on the device (templates redraw when this changes). */
    fun readyKey(): String = "${CloudFonts.isReady(SERIF_VF)}/${CloudFonts.isReady(SANS_VF)}"

    fun get(family: Family, weight: Int): Typeface {
        val key = "$family/$weight/${readyKey()}"
        synchronized(cache) { cache[key]?.let { return it } }
        val face = runCatching { load(family, weight) }.getOrNull() ?: fallback(family, weight)
        synchronized(cache) { cache[key] = face }
        return face
    }

    private fun load(family: Family, weight: Int): Typeface? = when (family) {
        Family.SERIF -> variable(SERIF_VF, weight)
        Family.SANS -> variable(SANS_VF, weight)
        Family.INSTRUMENT -> font(R.font.cx_tpl_instrument_serif)
        Family.INTER -> font(if (weight >= 550) R.font.cx_tpl_inter_semibold else R.font.cx_tpl_inter_regular)
        Family.MONO -> font(if (weight >= 600) R.font.cx_tpl_courier_prime_bold else R.font.cx_en_courier_prime)
    }

    private fun variable(spec: CloudFonts.Spec, weight: Int): Typeface? {
        val file = CloudFonts.fileFor(spec) ?: return null
        return Typeface.Builder(file).setFontVariationSettings("'wght' $weight").build()
    }

    private fun font(res: Int): Typeface? = appContext?.let { ResourcesCompat.getFont(it, res) }

    private fun fallback(family: Family, weight: Int): Typeface {
        val base = when (family) {
            Family.SERIF, Family.INSTRUMENT -> Typeface.SERIF
            Family.MONO -> Typeface.MONOSPACE
            else -> Typeface.SANS_SERIF
        }
        return if (android.os.Build.VERSION.SDK_INT >= 28) Typeface.create(base, weight.coerceIn(1, 1000), false)
        else Typeface.create(base, if (weight >= 600) Typeface.BOLD else Typeface.NORMAL)
    }
}
