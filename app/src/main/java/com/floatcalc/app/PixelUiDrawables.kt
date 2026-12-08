package com.floatcalc.app

import android.content.Context
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.ColorFilter
import android.graphics.Paint
import android.graphics.PixelFormat
import android.graphics.Rect
import android.graphics.drawable.Drawable
import android.view.View
import android.widget.Button
import kotlin.math.max
import kotlin.math.min
import kotlin.math.roundToInt

/**
 * Crisp non-antialiased pixel-art pill & bevel geometry engine matching the
 * chunky layered 16-bit Pixel Retro aesthetic. Visual rendering only.
 */
internal object PixelArtDraw {
    /**
     * Draws a solid pixel-stepped rounded pill using an explicit per-row corner
     * inset profile (in pixel-grid units [p]), creating authentic curved pixel
     * corners (e.g. [4, 2, 1, 1]) instead of thin straight diagonals.
     */
    fun drawPixelPill(
        canvas: Canvas,
        left: Float,
        top: Float,
        right: Float,
        bottom: Float,
        p: Float,
        cornerInsets: IntArray,
        paint: Paint
    ) {
        val w = right - left
        val h = bottom - top
        if (w <= 0f || h <= 0f) return
        val maxRows = ((h / (2f * p)).toInt()).coerceAtMost(cornerInsets.size)
        if (maxRows <= 0) {
            canvas.drawRect(left, top, right, bottom, paint)
            return
        }

        // Top curved pixel strips
        for (i in 0 until maxRows) {
            val insetPx = (cornerInsets[i] * p).coerceAtMost(w * 0.45f)
            val stripTop = top + i * p
            val stripBottom = stripTop + p
            if (left + insetPx < right - insetPx) {
                canvas.drawRect(left + insetPx, stripTop, right - insetPx, stripBottom, paint)
            }
        }
        // Full-width center body
        val bodyTop = top + maxRows * p
        val bodyBottom = bottom - maxRows * p
        if (bodyBottom > bodyTop) {
            canvas.drawRect(left, bodyTop, right, bodyBottom, paint)
        }
        // Bottom mirrored curved pixel strips
        for (i in 0 until maxRows) {
            val insetPx = (cornerInsets[i] * p).coerceAtMost(w * 0.45f)
            val stripBottom = bottom - i * p
            val stripTop = stripBottom - p
            if (left + insetPx < right - insetPx) {
                canvas.drawRect(left + insetPx, stripTop, right - insetPx, stripBottom, paint)
            }
        }
    }

    /**
     * Draws a vertically clipped slice of a pixel pill between [clipTop, clipBottom].
     */
    fun drawPixelPillBand(
        canvas: Canvas,
        left: Float,
        top: Float,
        right: Float,
        bottom: Float,
        p: Float,
        cornerInsets: IntArray,
        clipTop: Float,
        clipBottom: Float,
        paint: Paint
    ) {
        if (clipBottom <= clipTop) return
        canvas.save()
        canvas.clipRect(left, clipTop, right, clipBottom)
        drawPixelPill(canvas, left, top, right, bottom, p, cornerInsets, paint)
        canvas.restore()
    }

    /**
     * Shrinks a corner inset profile by [delta] units for nested inner layers
     * so inner fills hug outer stepped pixel borders cleanly.
     */
    fun shrinkInsets(insets: IntArray, delta: Int = 1): IntArray {
        val shrunk = insets.map { (it - delta).coerceAtLeast(0) }.dropLastWhile { it == 0 }
        return if (shrunk.isEmpty()) intArrayOf(1) else shrunk.toIntArray()
    }
}

/**
 * Chunky pixel-art outer window cabinet with thick layered cream-gold border,
 * warm bronze 3D bottom bevel, stepped pixel corners, and corner pixel ornaments.
 */
internal class PixelWindowFrameDrawable(
    private val pixelSize: Float,
    private val showBottomFlourishes: Boolean = true
) : Drawable() {
    private val paint = Paint().apply {
        isAntiAlias = false
        style = Paint.Style.FILL
    }

    private val outerInsets = intArrayOf(3, 2, 1)
    private val innerInsets = intArrayOf(2, 1)

    private val colorOuterDark = Color.parseColor("#110703")
    private val colorGoldTop = Color.parseColor("#FCE4AE")
    private val colorGoldMid = Color.parseColor("#E9BA72")
    private val colorGoldBottom = Color.parseColor("#C27E35")
    private val colorInnerSeam = Color.parseColor("#3D2110")
    private val colorInterior = Color.parseColor("#1B0E07")
    private val colorFlourishBright = Color.parseColor("#FCE2A8")
    private val colorFlourishMid = Color.parseColor("#D69648")

    override fun draw(canvas: Canvas) {
        val b = bounds
        if (b.isEmpty) return
        val p = max(3f, pixelSize.roundToInt().toFloat())
        val l = b.left.toFloat()
        val t = b.top.toFloat()
        val r = b.right.toFloat()
        val bt = b.bottom.toFloat()

        // 1. Outer dark pixel silhouette
        paint.color = colorOuterDark
        PixelArtDraw.drawPixelPill(canvas, l, t, r, bt, p, outerInsets, paint)

        // 2. Thick chunky cream-gold outer cabinet frame (2p sides/top, 2.5p layered bottom)
        val bl = l + p
        val btop = t + p
        val br = r - p
        val bb = bt - p
        val midY = btop + (bb - btop) * 0.78f
        val lowY = bb - p * 3f

        paint.color = colorGoldTop
        PixelArtDraw.drawPixelPillBand(canvas, bl, btop, br, bb, p, outerInsets, btop, midY, paint)
        paint.color = colorGoldMid
        PixelArtDraw.drawPixelPillBand(canvas, bl, btop, br, bb, p, outerInsets, midY, lowY, paint)
        paint.color = colorGoldBottom
        PixelArtDraw.drawPixelPillBand(canvas, bl, btop, br, bb, p, outerInsets, lowY, bb, paint)

        // 3. Crisp inner dark bevel seam
        val sl = bl + p * 1.6f
        val st = btop + p * 1.6f
        val sr = br - p * 1.6f
        val sb = bb - p * 2.2f
        paint.color = colorInnerSeam
        PixelArtDraw.drawPixelPill(canvas, sl, st, sr, sb, p, innerInsets, paint)

        // 4. Deep espresso interior
        val il = sl + p * 0.6f
        val itop = st + p * 0.6f
        val ir = sr - p * 0.6f
        val ib = sb - p * 0.8f
        paint.color = colorInterior
        PixelArtDraw.drawPixelPill(canvas, il, itop, ir, ib, p, innerInsets, paint)

        // 5. Bold golden pixel corner flourishes in bottom-left and bottom-right
        if (showBottomFlourishes) {
            drawCornerFlourish(canvas, il + p, ib - p, p, 1f)
            drawCornerFlourish(canvas, ir - p, ib - p, p, -1f)
        }
    }

    private fun drawCornerFlourish(
        canvas: Canvas,
        ox: Float,
        oy: Float,
        u: Float,
        sx: Float
    ) {
        fun px(gx: Int, gy: Int, color: Int) {
            paint.color = color
            val x1 = ox + gx * u * sx
            val x2 = x1 + u * sx
            val y1 = oy - (gy + 1) * u
            val y2 = oy - gy * u
            canvas.drawRect(min(x1, x2), y1, max(x1, x2), y2, paint)
        }
        px(0, 2, colorFlourishBright)
        px(1, 1, colorFlourishBright)
        px(2, 0, colorFlourishBright)
        px(0, 0, colorFlourishMid)
        px(1, 0, colorFlourishMid)
    }

    override fun setAlpha(alpha: Int) {
        paint.alpha = alpha
        invalidateSelf()
    }

    override fun setColorFilter(colorFilter: ColorFilter?) {
        paint.colorFilter = colorFilter
        invalidateSelf()
    }

    @Deprecated("Drawable opacity is retained for API 21 compatibility")
    override fun getOpacity(): Int = PixelFormat.TRANSLUCENT
}

/**
 * Chunky 16-bit Pixel Retro beveled pill button with:
 * - Curved stepped pixel corners (e.g. [4, 2, 1, 1])
 * - Bright cream highlight rim along top & upper sides
 * - Warm mid-rim lip + darker gold/colored 3D bevel along bottom
 * - Deep dark shadow underneath
 * - Clean solid interior face with crisp 1p top highlight & 1p bottom shade
 */
internal class PixelButtonDrawable(
    private val pixelSize: Float,
    private val cornerInsets: IntArray,
    private val fillColor: Int,
    private val innerTopHighlight: Int,
    private val innerBottomShadow: Int,
    private val borderTop: Int,
    private val borderMid: Int,
    private val borderBottom: Int,
    private val outerOutline: Int = Color.parseColor("#110703"),
    private val withDropShadow: Boolean = true
) : Drawable() {
    private val paint = Paint().apply {
        isAntiAlias = false
        style = Paint.Style.FILL
    }
    private val innerInsets = PixelArtDraw.shrinkInsets(cornerInsets, 1)

    override fun draw(canvas: Canvas) {
        val b = bounds
        if (b.isEmpty) return
        val p = max(2f, pixelSize.roundToInt().toFloat())
        val l = b.left.toFloat()
        val t = b.top.toFloat()
        val r = b.right.toFloat()
        val bt = b.bottom.toFloat()

        // Reserve 1p at very bottom for drop shadow when enabled
        val shadowH = if (withDropShadow) p else 0f
        val bodyBottom = bt - shadowH

        // 1. Deep bottom pixel shadow (sits 1p below the 3D bottom bevel)
        if (withDropShadow) {
            paint.color = outerOutline
            PixelArtDraw.drawPixelPill(canvas, l, t + p, r, bt, p, cornerInsets, paint)
        }

        // 2. Outer dark pixel silhouette
        paint.color = outerOutline
        PixelArtDraw.drawPixelPill(canvas, l, t, r, bodyBottom, p, cornerInsets, paint)

        // 3. Darker gold/colored 3D lower bevel ledge (extends to bottom of body inside outline)
        val rl = l + p
        val rt = t + p
        val rr = r - p
        val rbBevel = bodyBottom - p
        if (rr <= rl || rbBevel <= rt) return

        paint.color = borderBottom
        PixelArtDraw.drawPixelPill(canvas, rl, rt, rr, rbBevel, p, cornerInsets, paint)

        // 4. Bright cream top/side rim + warm mid-gold lower lip (leaves 1p of borderBottom visible underneath!)
        val rbRim = (rbBevel - p).coerceAtLeast(rt + p)
        val rimSplitY = rt + (rbRim - rt) * 0.68f
        paint.color = borderTop
        PixelArtDraw.drawPixelPillBand(canvas, rl, rt, rr, rbRim, p, cornerInsets, rt, rimSplitY, paint)
        paint.color = borderMid
        PixelArtDraw.drawPixelPillBand(canvas, rl, rt, rr, rbRim, p, cornerInsets, rimSplitY, rbRim, paint)

        // 5. Inner colored button face with crisp 1p top highlight & 1p bottom shade
        val fl = rl + p
        val ft = rt + p
        val fr = rr - p
        val fb = rbRim - p
        if (fr <= fl || fb <= ft) return

        // Inner top highlight strip
        paint.color = innerTopHighlight
        PixelArtDraw.drawPixelPill(canvas, fl, ft, fr, fb, p, innerInsets, paint)

        // Inner bottom shadow strip
        paint.color = innerBottomShadow
        PixelArtDraw.drawPixelPillBand(canvas, fl, ft, fr, fb, p, innerInsets, fb - p, fb, paint)

        // Clean, solid, vibrant main button face (no horizontal mid-button stripes)
        val mainTop = ft + p
        val mainBottom = fb - p
        if (mainBottom > mainTop) {
            paint.color = fillColor
            PixelArtDraw.drawPixelPillBand(
                canvas, fl, ft, fr, fb, p, innerInsets, mainTop, mainBottom, paint
            )
        }
    }

    override fun setAlpha(alpha: Int) {
        paint.alpha = alpha
        invalidateSelf()
    }

    override fun setColorFilter(colorFilter: ColorFilter?) {
        paint.colorFilter = colorFilter
        invalidateSelf()
    }

    @Deprecated("Drawable opacity is retained for API 21 compatibility")
    override fun getOpacity(): Int = PixelFormat.TRANSLUCENT
}

/**
 * Chunky multi-layer pixel-art parchment display panel (and FORMULA VAULT banner):
 * - Deep outer shadow + thick bright cream-gold outer bezel
 * - Darker amber-bronze 3D bottom ledge
 * - Crisp dark espresso inner pixel border
 * - Clean uniform warm parchment interior (#FCE0B0)
 * - Bold dark pixel corner brackets in all 4 corners
 */
internal class PixelParchmentBoxDrawable(
    private val pixelSize: Float,
    private val cornerInsets: IntArray = intArrayOf(3, 2, 1),
    private val ornamentScale: Float = 1f
) : Drawable() {
    private val paint = Paint().apply {
        isAntiAlias = false
        style = Paint.Style.FILL
    }
    private val innerInsets = PixelArtDraw.shrinkInsets(cornerInsets, 1)

    private val colorOuterDark = Color.parseColor("#110703")
    private val colorGoldTop = Color.parseColor("#FCE4AE")
    private val colorGoldMid = Color.parseColor("#EAB96E")
    private val colorGoldBottom = Color.parseColor("#BA742C")
    private val colorInnerBorder = Color.parseColor("#1A0C06")
    private val colorCream = Color.parseColor("#FCE0B0")
    private val colorCreamEdge = Color.parseColor("#F4CE95")

    override fun draw(canvas: Canvas) {
        val b = bounds
        if (b.isEmpty) return
        val p = max(3f, pixelSize.roundToInt().toFloat())
        val l = b.left.toFloat()
        val t = b.top.toFloat()
        val r = b.right.toFloat()
        val bt = b.bottom.toFloat()

        // 1. Outer dark shadow/outline
        paint.color = colorOuterDark
        PixelArtDraw.drawPixelPill(canvas, l, t, r, bt, p, cornerInsets, paint)

        // 2. Darker bronze 3D bottom ledge under gold bezel
        val gl = l + p
        val gt = t + p
        val gr = r - p
        val gb = bt - p
        paint.color = colorGoldBottom
        PixelArtDraw.drawPixelPill(canvas, gl, gt, gr, gb, p, cornerInsets, paint)

        // 3. Thick chunky cream-gold outer bezel (leaving 1.2p bronze bottom lip visible)
        val gbTop = gb - p * 1.2f
        val splitY = gt + (gbTop - gt) * 0.72f
        paint.color = colorGoldTop
        PixelArtDraw.drawPixelPillBand(canvas, gl, gt, gr, gbTop, p, cornerInsets, gt, splitY, paint)
        paint.color = colorGoldMid
        PixelArtDraw.drawPixelPillBand(canvas, gl, gt, gr, gbTop, p, cornerInsets, splitY, gbTop, paint)

        // 4. Thick crisp dark espresso inner pixel border
        val dl = gl + p * 1.5f
        val dt = gt + p * 1.5f
        val dr = gr - p * 1.5f
        val db = gbTop - p * 1.5f
        paint.color = colorInnerBorder
        PixelArtDraw.drawPixelPill(canvas, dl, dt, dr, db, p, innerInsets, paint)

        // 5. Clean solid warm parchment screen interior
        val cl = dl + p
        val ct = dt + p
        val cr = dr - p
        val cb = db - p
        if (cr <= cl || cb <= ct) return

        paint.color = colorCream
        PixelArtDraw.drawPixelPill(canvas, cl, ct, cr, cb, p, innerInsets, paint)
        // Subtle 1p warm bottom edge inside screen
        paint.color = colorCreamEdge
        PixelArtDraw.drawPixelPillBand(canvas, cl, ct, cr, cb, p, innerInsets, cb - p, cb, paint)

        // 6. Bold chunky pixel corner flourishes inside all 4 corners
        paint.color = colorInnerBorder
        val u = max(2f, (p * ornamentScale).roundToInt().toFloat())
        val pad = p * 1.2f
        drawCornerScroll(canvas, cl + pad, ct + pad, u, 1f, 1f)
        drawCornerScroll(canvas, cr - pad, ct + pad, u, -1f, 1f)
        drawCornerScroll(canvas, cl + pad, cb - pad, u, 1f, -1f)
        drawCornerScroll(canvas, cr - pad, cb - pad, u, -1f, -1f)
    }

    private fun drawCornerScroll(
        canvas: Canvas,
        ox: Float,
        oy: Float,
        u: Float,
        sx: Float,
        sy: Float
    ) {
        fun px(gx: Int, gy: Int) {
            val x1 = ox + gx * u * sx
            val y1 = oy + gy * u * sy
            val x2 = x1 + u * sx
            val y2 = y1 + u * sy
            canvas.drawRect(min(x1, x2), min(y1, y2), max(x1, x2), max(y1, y2), paint)
        }
        // Chunky retro stepped corner ornament matching Image 1
        px(1, 0)
        px(2, 0)
        px(0, 1)
        px(1, 1)
        px(0, 2)
    }

    override fun setAlpha(alpha: Int) {
        paint.alpha = alpha
        invalidateSelf()
    }

    override fun setColorFilter(colorFilter: ColorFilter?) {
        paint.colorFilter = colorFilter
        invalidateSelf()
    }

    @Deprecated("Drawable opacity is retained for API 21 compatibility")
    override fun getOpacity(): Int = PixelFormat.TRANSLUCENT
}

/**
 * Chunky dark espresso card frame with layered cream-gold border & bronze bottom bevel
 * (used for Formula Vault cards and Formula Detail frame).
 */
internal class PixelDarkCardDrawable(
    private val pixelSize: Float,
    private val cornerInsets: IntArray = intArrayOf(3, 1, 1),
    private val showCornerOrnaments: Boolean = false
) : Drawable() {
    private val paint = Paint().apply {
        isAntiAlias = false
        style = Paint.Style.FILL
    }
    private val innerInsets = PixelArtDraw.shrinkInsets(cornerInsets, 1)

    private val colorOuterDark = Color.parseColor("#0F0703")
    private val colorBorderTop = Color.parseColor("#FCE2A8")
    private val colorBorderBottom = Color.parseColor("#C27E35")
    private val colorInterior = Color.parseColor("#160B06")
    private val colorOrnamentBright = Color.parseColor("#FCE2A8")
    private val colorOrnamentMid = Color.parseColor("#D49449")

    override fun draw(canvas: Canvas) {
        val b = bounds
        if (b.isEmpty) return
        val p = max(2.5f, pixelSize.roundToInt().toFloat())
        val l = b.left.toFloat()
        val t = b.top.toFloat()
        val r = b.right.toFloat()
        val bt = b.bottom.toFloat()

        // 1. Outer dark outline
        paint.color = colorOuterDark
        PixelArtDraw.drawPixelPill(canvas, l, t, r, bt, p, cornerInsets, paint)

        // 2. Layered cream-gold / bronze border
        val bl = l + p
        val btop = t + p
        val br = r - p
        val bb = bt - p
        val splitY = btop + (bb - btop) * 0.72f
        paint.color = colorBorderTop
        PixelArtDraw.drawPixelPillBand(canvas, bl, btop, br, bb, p, cornerInsets, btop, splitY, paint)
        paint.color = colorBorderBottom
        PixelArtDraw.drawPixelPillBand(canvas, bl, btop, br, bb, p, cornerInsets, splitY, bb, paint)

        // 3. Dark espresso interior
        val il = bl + p
        val itop = btop + p
        val ir = br - p
        val ib = bb - p * 1.4f
        paint.color = colorInterior
        PixelArtDraw.drawPixelPill(canvas, il, itop, ir, ib, p, innerInsets, paint)

        // 4. Optional golden pixel ornaments in all 4 inner corners
        if (showCornerOrnaments) {
            val pad = p
            drawGoldCorner(canvas, il + pad, itop + pad, p, 1f, 1f)
            drawGoldCorner(canvas, ir - pad, itop + pad, p, -1f, 1f)
            drawGoldCorner(canvas, il + pad, ib - pad, p, 1f, -1f)
            drawGoldCorner(canvas, ir - pad, ib - pad, p, -1f, -1f)
        }
    }

    private fun drawGoldCorner(
        canvas: Canvas,
        ox: Float,
        oy: Float,
        u: Float,
        sx: Float,
        sy: Float
    ) {
        fun px(gx: Int, gy: Int, color: Int) {
            paint.color = color
            val x1 = ox + gx * u * sx
            val y1 = oy + gy * u * sy
            val x2 = x1 + u * sx
            val y2 = y1 + u * sy
            canvas.drawRect(min(x1, x2), min(y1, y2), max(x1, x2), max(y1, y2), paint)
        }
        px(0, 0, colorOrnamentBright)
        px(1, 0, colorOrnamentBright)
        px(0, 1, colorOrnamentBright)
        px(2, 1, colorOrnamentMid)
        px(1, 2, colorOrnamentMid)
    }

    override fun setAlpha(alpha: Int) {
        paint.alpha = alpha
        invalidateSelf()
    }

    override fun setColorFilter(colorFilter: ColorFilter?) {
        paint.colorFilter = colorFilter
        invalidateSelf()
    }

    @Deprecated("Drawable opacity is retained for API 21 compatibility")
    override fun getOpacity(): Int = PixelFormat.TRANSLUCENT
}

/**
 * Crisp pixel-art bitmap sprites for math & operator glyphs so symbols like
 * ^, !, √, π, (, ), %, #, ÷, ×, −, +, =, . ALWAYS render chunky, centered,
 * and pixel-sharp regardless of device font fallback quirks.
 */
internal object PixelMathSprites {
    private val sprites: Map<String, Array<String>> = mapOf(
        "^" to arrayOf(
            "...##...",
            "..####..",
            ".##..##.",
            "##....##",
            "##....##"
        ),
        "!" to arrayOf(
            "##",
            "##",
            "##",
            "##",
            "##",
            "..",
            "##",
            "##"
        ),
        "√" to arrayOf(
            "......#####",
            ".....##....",
            ".....##....",
            "....##.....",
            "##..##.....",
            ".####......",
            "..##......."
        ),
        "π" to arrayOf(
            ".#########",
            "##########",
            "##.##..##.",
            "...##..##.",
            "...##..##.",
            "..##...###",
            "..##....##"
        ),
        "(" to arrayOf(
            "..##",
            ".##.",
            "##..",
            "##..",
            "##..",
            "##..",
            "##..",
            ".##.",
            "..##"
        ),
        ")" to arrayOf(
            "##..",
            ".##.",
            "..##",
            "..##",
            "..##",
            "..##",
            "..##",
            ".##.",
            "##.."
        ),
        "%" to arrayOf(
            "###....##",
            "#.#...##.",
            "###..##..",
            "....##...",
            "...##....",
            "..##..###",
            ".##...#.#",
            "##....###"
        ),
        "#" to arrayOf(
            "..##..##..",
            "..##..##..",
            "##########",
            "##########",
            "..##..##..",
            "##########",
            "##########",
            "..##..##..",
            "..##..##.."
        ),
        "÷" to arrayOf(
            "....##....",
            "....##....",
            "..........",
            "##########",
            "##########",
            "..........",
            "....##....",
            "....##...."
        ),
        "×" to arrayOf(
            "##.....##",
            "###...###",
            ".###.###.",
            "..#####..",
            "...###...",
            "..#####..",
            ".###.###.",
            "###...###",
            "##.....##"
        ),
        "−" to arrayOf(
            "##########",
            "##########"
        ),
        "+" to arrayOf(
            "....##....",
            "....##....",
            "....##....",
            "##########",
            "##########",
            "....##....",
            "....##....",
            "....##...."
        ),
        "=" to arrayOf(
            "##########",
            "##########",
            "..........",
            "..........",
            "##########",
            "##########"
        ),
        "." to arrayOf(
            "###",
            "###",
            "###"
        )
    )

    fun get(symbol: String): Array<String>? = sprites[symbol]
}

/**
 * Calculator Button subclass that renders:
 * - Crisp pixel-art math sprites (with automatic 1px pixel-grid outline) for math symbols
 * - Dead-centered custom vector icons (e.g. pixel backspace tag)
 * - Clean, bold, pixel-outlined text for digits & function names
 * Preserves 100% Button API & dynamic label compatibility.
 */
internal class PixelCalcButton(
    context: Context,
    private val outlineColor: Int = Color.TRANSPARENT,
    private val centerIcon: Drawable? = null
) : Button(context) {

    private val density = resources.displayMetrics.density
    private val drawPaint = Paint(Paint.ANTI_ALIAS_FLAG)
    private val spritePaint = Paint().apply {
        isAntiAlias = false
        style = Paint.Style.FILL
    }
    private val iconBounds = Rect()

    override fun onDraw(canvas: Canvas) {
        if (centerIcon != null) {
            val iw = centerIcon.intrinsicWidth.takeIf { it > 0 } ?: (30 * density).roundToInt()
            val ih = centerIcon.intrinsicHeight.takeIf { it > 0 } ?: (21 * density).roundToInt()
            val maxW = (width - paddingLeft - paddingRight - (16 * density).roundToInt()).coerceAtLeast(1)
            val maxH = (height - paddingTop - paddingBottom - (14 * density).roundToInt()).coerceAtLeast(1)
            val scale = min(1.05f, min(maxW.toFloat() / iw, maxH.toFloat() / ih))
            val dw = (iw * scale).roundToInt()
            val dh = (ih * scale).roundToInt()
            val left = (width - dw) / 2
            val top = (height - dh) / 2 - (2 * density).roundToInt()
            iconBounds.set(left, top, left + dw, top + dh)
            centerIcon.bounds = iconBounds
            centerIcon.draw(canvas)
            return
        }

        val label = text?.toString().orEmpty()
        if (label.isEmpty()) return

        // Use ultra-crisp pixel sprite for math/operator symbols
        val sprite = PixelMathSprites.get(label)
        if (sprite != null) {
            drawPixelSprite(canvas, sprite)
            return
        }

        drawPaint.set(paint)
        drawPaint.textAlign = Paint.Align.CENTER

        // Auto-fit slightly if a long label (e.g. sin⁻¹, log₂) approaches inner padding
        val availableWidth = (width - (16 * density)).coerceAtLeast(12f)
        val measured = drawPaint.measureText(label)
        if (measured > availableWidth && measured > 0f) {
            drawPaint.textSize = drawPaint.textSize * (availableWidth / measured)
        }

        val fm = drawPaint.fontMetrics
        val cx = width / 2f
        // Shift slightly upward to center on the raised 3D button face above the thick bottom bevel
        val cy = (height - (5f * density)) / 2f - (fm.descent + fm.ascent) / 2f

        if (outlineColor != Color.TRANSPARENT) {
            val offset = max(1.5f, (1.4f * density).roundToInt().toFloat())
            drawPaint.style = Paint.Style.FILL
            drawPaint.color = outlineColor
            canvas.drawText(label, cx - offset, cy, drawPaint)
            canvas.drawText(label, cx + offset, cy, drawPaint)
            canvas.drawText(label, cx, cy - offset, drawPaint)
            canvas.drawText(label, cx, cy + offset, drawPaint)
            canvas.drawText(label, cx - offset, cy - offset, drawPaint)
            canvas.drawText(label, cx + offset, cy - offset, drawPaint)
            canvas.drawText(label, cx - offset, cy + offset, drawPaint)
            canvas.drawText(label, cx + offset, cy + offset, drawPaint)
            canvas.drawText(label, cx, cy + offset * 1.5f, drawPaint)
        }

        drawPaint.style = Paint.Style.FILL
        drawPaint.color = currentTextColor
        canvas.drawText(label, cx, cy, drawPaint)
    }

    private fun drawPixelSprite(canvas: Canvas, rows: Array<String>) {
        val gridH = rows.size
        val gridW = rows.maxOfOrNull { it.length } ?: return
        val maxW = (width - (18 * density)).coerceAtLeast(8f)
        val maxH = (height - (20 * density)).coerceAtLeast(8f)
        val baseUnit = (2.15f * density)
        val u = min(baseUnit, min(maxW / (gridW + 2), maxH / (gridH + 2)))
            .roundToInt()
            .coerceAtLeast(2)
            .toFloat()

        val totalW = gridW * u
        val totalH = gridH * u
        val startX = ((width - totalW) / 2f).roundToInt().toFloat()
        val startY = (((height - (5f * density)) - totalH) / 2f).roundToInt().toFloat()

        // 1. Crisp 1-pixel dark pixel outline around every filled pixel block
        if (outlineColor != Color.TRANSPARENT) {
            spritePaint.color = outlineColor
            val pad = max(2f, (u * 0.72f).roundToInt().toFloat())
            for (r in 0 until gridH) {
                val line = rows[r]
                for (c in line.indices) {
                    if (line[c] == '#') {
                        val x = startX + c * u
                        val y = startY + r * u
                        canvas.drawRect(x - pad, y - pad, x + u + pad, y + u + pad, spritePaint)
                        // Extra bottom drop shadow for 3D depth
                        canvas.drawRect(x - pad * 0.5f, y + u, x + u + pad * 0.5f, y + u + pad * 1.3f, spritePaint)
                    }
                }
            }
        }

        // 2. Crisp solid foreground sprite pixels
        spritePaint.color = currentTextColor
        for (r in 0 until gridH) {
            val line = rows[r]
            for (c in line.indices) {
                if (line[c] == '#') {
                    val x = startX + c * u
                    val y = startY + r * u
                    canvas.drawRect(x, y, x + u, y + u, spritePaint)
                }
            }
        }
    }
}

/**
 * Three crisp vertical warm-white pixel dots used as the rightmost header drag grip.
 */
internal class PixelGripView(context: Context) : View(context) {
    private val density = resources.displayMetrics.density
    private val paint = Paint().apply {
        isAntiAlias = false
        style = Paint.Style.FILL
    }
    private val outlineColor = Color.parseColor("#110703")
    private val dotBright = Color.parseColor("#FFF2D4")
    private val dotShade = Color.parseColor("#D8A65C")

    override fun onDraw(canvas: Canvas) {
        super.onDraw(canvas)
        val p = max(2f, (1.8f * density).roundToInt().toFloat())
        val dotSize = p * 2.4f
        val gap = p * 2.4f
        val totalH = dotSize * 3f + gap * 2f
        val startY = (height - totalH) / 2f
        val cx = (width - dotSize) / 2f

        for (i in 0 until 3) {
            val y = startY + i * (dotSize + gap)
            paint.color = outlineColor
            canvas.drawRect(cx - p * 0.6f, y - p * 0.6f, cx + dotSize + p * 0.6f, y + dotSize + p * 0.6f, paint)
            paint.color = dotBright
            canvas.drawRect(cx, y, cx + dotSize, y + dotSize, paint)
            paint.color = dotShade
            canvas.drawRect(cx, y + dotSize - p * 0.8f, cx + dotSize, y + dotSize, paint)
        }
    }
}
