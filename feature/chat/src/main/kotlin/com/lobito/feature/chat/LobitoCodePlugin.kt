package com.lobito.feature.chat

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.graphics.Color
import android.text.Spannable
import android.text.SpannableStringBuilder
import android.text.Spanned
import android.text.style.BackgroundColorSpan
import android.text.style.ForegroundColorSpan
import android.text.style.RelativeSizeSpan
import android.text.style.TypefaceSpan
import android.widget.Toast
import io.noties.markwon.AbstractMarkwonPlugin
import io.noties.markwon.MarkwonSpansFactory
import io.noties.markwon.MarkwonVisitor
import io.noties.markwon.core.MarkwonTheme
import android.graphics.Canvas
import android.graphics.Paint
import android.text.style.LineBackgroundSpan
import io.noties.markwon.RenderProps
import io.noties.markwon.SpannableBuilder
import org.commonmark.node.Code
import org.commonmark.node.FencedCodeBlock
import org.commonmark.node.IndentedCodeBlock

/**
 * LobitoCodePlugin — Bloques de código con fondo oscuro y botón copiar
 * Se integra en Markwon como plugin personalizado
 */
class LobitoCodePlugin(private val context: Context) : AbstractMarkwonPlugin() {
    class FullWidthBg(private val color: Int) : LineBackgroundSpan {
        override fun drawBackground(c: Canvas, p: Paint, left: Int, right: Int, top: Int, baseline: Int, bottom: Int, text: CharSequence, start: Int, end: Int, lnum: Int) {
            val old = p.color; p.color = color
            c.drawRect(left.toFloat(), top.toFloat(), right.toFloat(), bottom.toFloat(), p)
            p.color = old
        }
    }
    override fun configureTheme(builder: MarkwonTheme.Builder) {
        builder.headingTextSizeMultipliers(floatArrayOf(1.35f, 1.25f, 1.15f, 1.05f, 1f, 1f))
            .headingBreakHeight(0)
            .codeTextColor(Color.parseColor("#6A3DF0"))
            .codeBackgroundColor(Color.parseColor("#EDE7FF"))
            .blockQuoteColor(Color.parseColor("#6A3DF0"))
            .linkColor(Color.parseColor("#6A3DF0"))
    }


    // Span visual para inline code: fuente monospace + fondo
    class InlineCodeSpan : BackgroundColorSpan(Color.parseColor("#EDE7FF"))

    override fun configureSpansFactory(builder: MarkwonSpansFactory.Builder) {
        // Inline code: fondo oscuro + texto cyan + monospace
        builder.setFactory(Code::class.java) { _, _ ->
            arrayOf(
                BackgroundColorSpan(Color.parseColor("#EDE7FF")),
                ForegroundColorSpan(Color.parseColor("#6A3DF0")),
                TypefaceSpan("monospace"),
                RelativeSizeSpan(0.9f)
            )
        }
    }

    override fun configureVisitor(builder: MarkwonVisitor.Builder) {
        // Fenced code block: ``` código ```
        builder.on(FencedCodeBlock::class.java) { visitor, node ->
            val code = node.literal?.trim() ?: ""
            val language = node.info?.trim() ?: ""
            val sb = visitor.builder()

            sb.append("\n")

            // Header: lenguaje + botón copiar como texto clicable
            val displayLang = when {
                language == "csv" -> "📗 Excel"
                language in listOf("documento","document","doc","docx","word","pdf","markdown","md","texto") -> "📘 Documento"
                language.startsWith("archivo:") -> "🗜 ZIP · " + language.removePrefix("archivo:")
                language.isBlank() -> "código"
                else -> language
            }
            val header = "  $displayLang  "
            val copyLabel = "  📋  "
            val fullHeader = "$header   $copyLabel\n"

            val headerStart = sb.length
            sb.append(fullHeader)
            val headerEnd = sb.length

            // Estilo del header
            sb.setSpan(
                FullWidthBg(Color.parseColor("#E6E1F5")),
                headerStart, headerEnd, Spanned.SPAN_EXCLUSIVE_EXCLUSIVE
            )
            sb.setSpan(
                ForegroundColorSpan(Color.parseColor("#6A3DF0")),
                headerStart, headerEnd - copyLabel.length, Spanned.SPAN_EXCLUSIVE_EXCLUSIVE
            )
            // Botón copiar — ForegroundColor diferente
            sb.setSpan(
                ForegroundColorSpan(Color.parseColor("#0E7C86")),
                headerEnd - copyLabel.length, headerEnd, Spanned.SPAN_EXCLUSIVE_EXCLUSIVE
            )
            sb.setSpan(
                TypefaceSpan("monospace"),
                headerStart, headerEnd, Spanned.SPAN_EXCLUSIVE_EXCLUSIVE
            )

            // Añadir ClickableSpan sobre el botón copiar
            val copyStart = headerEnd - copyLabel.length
            sb.setSpan(
                object : android.text.style.ClickableSpan() {
                    override fun onClick(widget: android.view.View) {
                        copyToClipboard(code)
                    }
                    override fun updateDrawState(ds: android.text.TextPaint) {
                        ds.color = Color.parseColor("#0E7C86")
                        ds.isUnderlineText = false
                    }
                },
                copyStart, headerEnd, Spanned.SPAN_EXCLUSIVE_EXCLUSIVE
            )

            // Cuerpo del código
            val codeStart = sb.length
            sb.append(code)
            val codeEnd = sb.length

            sb.setSpan(
                FullWidthBg(Color.parseColor("#F1EFF7")),
                codeStart, codeEnd, Spanned.SPAN_EXCLUSIVE_EXCLUSIVE
            )
            sb.setSpan(
                ForegroundColorSpan(Color.parseColor("#2B2B33")),
                codeStart, codeEnd, Spanned.SPAN_EXCLUSIVE_EXCLUSIVE
            )
            sb.setSpan(
                TypefaceSpan("monospace"),
                codeStart, codeEnd, Spanned.SPAN_EXCLUSIVE_EXCLUSIVE
            )
            sb.setSpan(
                RelativeSizeSpan(0.88f),
                codeStart, codeEnd, Spanned.SPAN_EXCLUSIVE_EXCLUSIVE
            )

            sb.append("\n\n")
        }

        // Indented code block (4 espacios)
        builder.on(IndentedCodeBlock::class.java) { visitor, node ->
            val code = node.literal?.trim() ?: ""
            val sb = visitor.builder()
            sb.append("\n")
            val start = sb.length
            sb.append(code)
            val end = sb.length
            sb.setSpan(FullWidthBg(Color.parseColor("#F1EFF7")), start, end, Spanned.SPAN_EXCLUSIVE_EXCLUSIVE)
            sb.setSpan(ForegroundColorSpan(Color.parseColor("#2B2B33")), start, end, Spanned.SPAN_EXCLUSIVE_EXCLUSIVE)
            sb.setSpan(TypefaceSpan("monospace"), start, end, Spanned.SPAN_EXCLUSIVE_EXCLUSIVE)
            sb.setSpan(RelativeSizeSpan(0.88f), start, end, Spanned.SPAN_EXCLUSIVE_EXCLUSIVE)
            sb.append("\n\n")
        }
    }

    fun copyToClipboard(text: String) {
        val cb = context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
        cb.setPrimaryClip(ClipData.newPlainText("Lobito Code", text))
        Toast.makeText(context, "🐺 Código copiado", Toast.LENGTH_SHORT).show()
    }
}
