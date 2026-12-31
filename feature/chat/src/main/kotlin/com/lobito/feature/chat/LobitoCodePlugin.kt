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
            .codeTextColor(Color.parseColor("#80DEEA"))
            .codeBackgroundColor(Color.parseColor("#1E1E2E"))
            .blockQuoteColor(Color.parseColor("#6A3DF0"))
            .linkColor(Color.parseColor("#6A3DF0"))
    }


    // Span visual para inline code: fuente monospace + fondo
    class InlineCodeSpan : BackgroundColorSpan(Color.parseColor("#1E1E2E"))

    override fun configureSpansFactory(builder: MarkwonSpansFactory.Builder) {
        // Inline code: fondo oscuro + texto cyan + monospace
        builder.setFactory(Code::class.java) { _, _ ->
            arrayOf(
                BackgroundColorSpan(Color.parseColor("#1E1E2E")),
                ForegroundColorSpan(Color.parseColor("#80DEEA")),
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
            val header = if (language.isNotBlank()) "  $language  " else "  código  "
            val copyLabel = "  📋 Copiar  "
            val fullHeader = "[$header]$copyLabel\n"

            val headerStart = sb.length
            sb.append(fullHeader)
            val headerEnd = sb.length

            // Estilo del header
            sb.setSpan(
                FullWidthBg(Color.parseColor("#2D2D3F")),
                headerStart, headerEnd, Spanned.SPAN_EXCLUSIVE_EXCLUSIVE
            )
            sb.setSpan(
                ForegroundColorSpan(Color.parseColor("#BB86FC")),
                headerStart, headerEnd - copyLabel.length, Spanned.SPAN_EXCLUSIVE_EXCLUSIVE
            )
            // Botón copiar — ForegroundColor diferente
            sb.setSpan(
                ForegroundColorSpan(Color.parseColor("#03DAC6")),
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
                        ds.color = Color.parseColor("#03DAC6")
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
                FullWidthBg(Color.parseColor("#12121F")),
                codeStart, codeEnd, Spanned.SPAN_EXCLUSIVE_EXCLUSIVE
            )
            sb.setSpan(
                ForegroundColorSpan(Color.parseColor("#E0E0E0")),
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
            sb.setSpan(FullWidthBg(Color.parseColor("#12121F")), start, end, Spanned.SPAN_EXCLUSIVE_EXCLUSIVE)
            sb.setSpan(ForegroundColorSpan(Color.parseColor("#E0E0E0")), start, end, Spanned.SPAN_EXCLUSIVE_EXCLUSIVE)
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
