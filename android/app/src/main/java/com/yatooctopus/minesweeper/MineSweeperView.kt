package com.yatooctopus.minesweeper

import android.content.Context
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.Path
import android.graphics.RectF
import android.graphics.Typeface
import android.view.GestureDetector
import android.view.HapticFeedbackConstants
import android.view.MotionEvent
import android.view.View
import kotlin.math.cos
import kotlin.math.min
import kotlin.math.sin

class MineSweeperView(context: Context) : View(context) {

    private val game = MineSweeperGame()
    private var flagMode = false

    private val bgPaint = Paint().apply {
        color = Color.BLACK
    }
    private val cellClosedPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = Color.rgb(0, 0, 255)
    }
    private val cellOpenedPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = Color.rgb(28, 28, 36)
    }
    private val cellBombHitPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = Color.rgb(120, 24, 24)
    }
    private val linePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = Color.rgb(135, 206, 235) // Skyblue
        style = Paint.Style.STROKE
        strokeCap = Paint.Cap.SQUARE
    }
    private val buttonStrokePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = Color.rgb(135, 206, 235)
        style = Paint.Style.STROKE
    }
    private val buttonActiveFillPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = Color.rgb(25, 75, 110)
        style = Paint.Style.FILL
    }
    private val textPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        textAlign = Paint.Align.CENTER
        typeface = Typeface.DEFAULT_BOLD
    }
    private val bombPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = Color.rgb(30, 30, 30)
        style = Paint.Style.FILL
    }
    private val bombSpikePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = Color.rgb(30, 30, 30)
        style = Paint.Style.STROKE
        strokeCap = Paint.Cap.ROUND
    }
    private val bombHighlightPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = Color.rgb(255, 80, 80)
        style = Paint.Style.FILL
    }
    private val flagPolePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = Color.WHITE
        style = Paint.Style.STROKE
        strokeCap = Paint.Cap.ROUND
    }
    private val flagClothPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = Color.rgb(255, 70, 70)
        style = Paint.Style.FILL
    }

    private val boardRect = RectF()
    private val resetButtonRect = RectF()
    private val flagButtonRect = RectF()
    private val tempRect = RectF()
    private val flagPath = Path()
    private var cellStep = 0f
    private var lineWidth = 8f

    private val gestureDetector = GestureDetector(
        context,
        object : GestureDetector.SimpleOnGestureListener() {
            override fun onDown(e: MotionEvent): Boolean = true

            override fun onSingleTapUp(e: MotionEvent): Boolean {
                handleTap(e.x, e.y)
                return true
            }

            override fun onLongPress(e: MotionEvent) {
                handleLongPress(e.x, e.y)
            }
        }
    )

    override fun onSizeChanged(w: Int, h: Int, oldw: Int, oldh: Int) {
        super.onSizeChanged(w, h, oldw, oldh)
        computeLayout(w.toFloat(), h.toFloat())
    }

    private fun computeLayout(viewW: Float, viewH: Float) {
        val horizontalMargin = viewW * 0.04f
        val topPadding = viewH * 0.05f
        val headerHeight = min(viewH * 0.12f, viewW * 0.22f)
        val bottomMargin = viewH * 0.04f

        val availW = viewW - horizontalMargin * 2f
        val availH = viewH - topPadding - headerHeight - bottomMargin
        val boardSizePx = min(availW, availH)

        val left = (viewW - boardSizePx) / 2f
        val top = topPadding + headerHeight + (availH - boardSizePx) / 2f
        boardRect.set(left, top, left + boardSizePx, top + boardSizePx)

        cellStep = boardSizePx / game.boardSize
        lineWidth = (cellStep * 0.12f).coerceAtLeast(3f)
        linePaint.strokeWidth = lineWidth
        buttonStrokePaint.strokeWidth = (lineWidth * 0.45f).coerceAtLeast(2f)

        val btnHeight = headerHeight * 0.68f
        val btnTop = topPadding + (headerHeight - btnHeight) / 2f
        val resetWidth = boardSizePx * 0.28f
        resetButtonRect.set(
            boardRect.right - resetWidth,
            btnTop,
            boardRect.right,
            btnTop + btnHeight
        )

        val flagWidth = boardSizePx * 0.28f
        flagButtonRect.set(
            resetButtonRect.left - flagWidth - boardSizePx * 0.03f,
            btnTop,
            resetButtonRect.left - boardSizePx * 0.03f,
            btnTop + btnHeight
        )
    }

    override fun onTouchEvent(event: MotionEvent): Boolean {
        return gestureDetector.onTouchEvent(event) || super.onTouchEvent(event)
    }

    private fun handleTap(x: Float, y: Float) {
        when (game.state) {
            MineSweeperGame.State.START -> {
                game.beginGame()
                invalidate()
            }

            MineSweeperGame.State.CLEAR,
            MineSweeperGame.State.END -> {
                flagMode = false
                game.restartToStart()
                invalidate()
            }

            MineSweeperGame.State.GAME -> {
                if (resetButtonRect.contains(x, y)) {
                    flagMode = false
                    game.resetInGame()
                    invalidate()
                    return
                }
                if (flagButtonRect.contains(x, y)) {
                    flagMode = !flagMode
                    invalidate()
                    return
                }
                val cell = hitTestCell(x, y) ?: return
                if (flagMode) {
                    game.toggleFlag(cell.first, cell.second)
                } else {
                    game.tapCell(cell.first, cell.second)
                }
                invalidate()
            }
        }
    }

    private fun handleLongPress(x: Float, y: Float) {
        if (game.state != MineSweeperGame.State.GAME) return
        val cell = hitTestCell(x, y) ?: return
        game.toggleFlag(cell.first, cell.second)
        performHapticFeedback(HapticFeedbackConstants.LONG_PRESS)
        invalidate()
    }

    private fun hitTestCell(x: Float, y: Float): Pair<Int, Int>? {
        if (!boardRect.contains(x, y)) return null
        val colIndex = ((x - boardRect.left) / cellStep).toInt() + 1
        val rowIndex = ((y - boardRect.top) / cellStep).toInt() + 1
        if (rowIndex !in 1..game.boardSize || colIndex !in 1..game.boardSize) return null
        return rowIndex to colIndex
    }

    override fun onDraw(canvas: Canvas) {
        super.onDraw(canvas)
        canvas.drawRect(0f, 0f, width.toFloat(), height.toFloat(), bgPaint)

        when (game.state) {
            MineSweeperGame.State.START -> drawStartScreen(canvas)
            MineSweeperGame.State.GAME -> drawGameScreen(canvas)
            MineSweeperGame.State.CLEAR -> drawResultScreen(canvas, "げーむくりあー")
            MineSweeperGame.State.END -> drawEndScreen(canvas)
        }
    }

    private fun drawStartScreen(canvas: Canvas) {
        val cx = width / 2f
        textPaint.color = Color.WHITE
        textPaint.textSize = min(width, height) * 0.085f
        canvas.drawText("マインスイーパー", cx, height * 0.34f, textPaint)

        textPaint.color = Color.YELLOW
        textPaint.textSize = min(width, height) * 0.08f
        canvas.drawText("すたーと", cx, height * 0.58f, textPaint)

        textPaint.color = Color.rgb(135, 206, 235)
        textPaint.textSize = min(width, height) * 0.042f
        canvas.drawText("画面をタップして開始", cx, height * 0.67f, textPaint)
    }

    private fun drawResultScreen(canvas: Canvas, message: String) {
        val cx = width / 2f
        textPaint.color = Color.YELLOW
        textPaint.textSize = min(width, height) * 0.09f
        canvas.drawText(message, cx, height * 0.46f, textPaint)

        textPaint.color = Color.rgb(135, 206, 235)
        textPaint.textSize = min(width, height) * 0.042f
        canvas.drawText("タップしてタイトルへ戻る", cx, height * 0.56f, textPaint)
    }

    private fun drawEndScreen(canvas: Canvas) {
        drawBoard(canvas, revealAllBombs = true)

        val cx = width / 2f
        val bannerTop = boardRect.centerY() - cellStep * 1.1f
        val bannerBottom = boardRect.centerY() + cellStep * 1.1f
        bgPaint.color = Color.argb(215, 0, 0, 0)
        canvas.drawRect(boardRect.left, bannerTop, boardRect.right, bannerBottom, bgPaint)
        bgPaint.color = Color.BLACK

        textPaint.color = Color.YELLOW
        textPaint.textSize = min(width, height) * 0.085f
        canvas.drawText("げーむおーばー", cx, bannerTop + (bannerBottom - bannerTop) * 0.48f, textPaint)

        textPaint.color = Color.rgb(135, 206, 235)
        textPaint.textSize = min(width, height) * 0.04f
        canvas.drawText("タップしてリスタート", cx, bannerTop + (bannerBottom - bannerTop) * 0.80f, textPaint)
    }

    private fun drawGameScreen(canvas: Canvas) {
        // Header left: remaining bomb counter
        val counterText = "爆弾: ${game.remainingBombs()}"
        textPaint.color = Color.WHITE
        textPaint.textAlign = Paint.Align.LEFT
        textPaint.textSize = (resetButtonRect.height() * 0.48f).coerceAtLeast(24f)
        val baseline = resetButtonRect.centerY() - (textPaint.descent() + textPaint.ascent()) / 2f
        canvas.drawText(counterText, boardRect.left, baseline, textPaint)
        textPaint.textAlign = Paint.Align.CENTER

        // Flag mode toggle button
        val cornerRadius = resetButtonRect.height() * 0.2f
        if (flagMode) {
            canvas.drawRoundRect(flagButtonRect, cornerRadius, cornerRadius, buttonActiveFillPaint)
        }
        canvas.drawRoundRect(flagButtonRect, cornerRadius, cornerRadius, buttonStrokePaint)
        textPaint.color = if (flagMode) Color.YELLOW else Color.rgb(135, 206, 235)
        textPaint.textSize = (flagButtonRect.height() * 0.44f).coerceAtLeast(22f)
        canvas.drawText("旗", flagButtonRect.centerX(), baseline, textPaint)

        // Reset button
        canvas.drawRoundRect(resetButtonRect, cornerRadius, cornerRadius, buttonStrokePaint)
        textPaint.color = Color.rgb(135, 206, 235)
        textPaint.textSize = (resetButtonRect.height() * 0.44f).coerceAtLeast(22f)
        canvas.drawText("Reset", resetButtonRect.centerX(), baseline, textPaint)

        drawBoard(canvas, revealAllBombs = false)
    }

    private fun drawBoard(canvas: Canvas, revealAllBombs: Boolean) {
        val inset = lineWidth * 0.5f

        for (row in 1..game.boardSize) {
            for (col in 1..game.boardSize) {
                val left = boardRect.left + (col - 1) * cellStep + inset
                val top = boardRect.top + (row - 1) * cellStep + inset
                val right = boardRect.left + col * cellStep - inset
                val bottom = boardRect.top + row * cellStep - inset
                tempRect.set(left, top, right, bottom)

                val state = game.getCellState(row, col)
                when (state) {
                    0 -> {
                        canvas.drawRect(tempRect, cellClosedPaint)
                        if (game.isFlagged(row, col)) {
                            drawFlag(canvas, tempRect)
                        }
                    }

                    1 -> {
                        canvas.drawRect(tempRect, cellOpenedPaint)
                        val count = game.getAdjacentBombCount(row, col)
                        if (count > 0) {
                            textPaint.color = numberColor(count)
                            textPaint.textSize = tempRect.height() * 0.65f
                            val y = tempRect.centerY() - (textPaint.descent() + textPaint.ascent()) / 2f
                            canvas.drawText(count.toString(), tempRect.centerX(), y, textPaint)
                        }
                    }

                    2 -> {
                        canvas.drawRect(tempRect, cellBombHitPaint)
                        drawBomb(canvas, tempRect)
                    }

                    3 -> {
                        if (revealAllBombs) {
                            canvas.drawRect(tempRect, cellOpenedPaint)
                            drawBomb(canvas, tempRect)
                        } else {
                            canvas.drawRect(tempRect, cellClosedPaint)
                            if (game.isFlagged(row, col)) {
                                drawFlag(canvas, tempRect)
                            }
                        }
                    }
                }
            }
        }

        // Draw Skyblue grid lines matching the original Siv3D layout
        for (i in 0..game.boardSize) {
            val y = boardRect.top + i * cellStep
            canvas.drawLine(boardRect.left, y, boardRect.right, y, linePaint)
            val x = boardRect.left + i * cellStep
            canvas.drawLine(x, boardRect.top, x, boardRect.bottom, linePaint)
        }
    }

    private fun drawBomb(canvas: Canvas, rect: RectF) {
        val cx = rect.centerX()
        val cy = rect.centerY()
        val radius = min(rect.width(), rect.height()) * 0.28f
        val spikeLen = radius * 1.48f

        bombSpikePaint.strokeWidth = (radius * 0.28f).coerceAtLeast(2f)
        for (i in 0 until 4) {
            val angle = Math.toRadians((i * 45).toDouble())
            val dx = (cos(angle) * spikeLen).toFloat()
            val dy = (sin(angle) * spikeLen).toFloat()
            canvas.drawLine(cx - dx, cy - dy, cx + dx, cy + dy, bombSpikePaint)
        }
        canvas.drawCircle(cx, cy, radius, bombPaint)
        canvas.drawCircle(cx - radius * 0.3f, cy - radius * 0.3f, radius * 0.24f, bombHighlightPaint)
    }

    private fun drawFlag(canvas: Canvas, rect: RectF) {
        val poleX = rect.centerX() - rect.width() * 0.14f
        val topY = rect.top + rect.height() * 0.2f
        val bottomY = rect.bottom - rect.height() * 0.2f
        flagPolePaint.strokeWidth = (rect.width() * 0.08f).coerceAtLeast(2.5f)
        canvas.drawLine(poleX, topY, poleX, bottomY, flagPolePaint)

        flagPath.reset()
        flagPath.moveTo(poleX, topY)
        flagPath.lineTo(rect.centerX() + rect.width() * 0.26f, topY + rect.height() * 0.18f)
        flagPath.lineTo(poleX, topY + rect.height() * 0.36f)
        flagPath.close()
        canvas.drawPath(flagPath, flagClothPaint)
    }

    private fun numberColor(count: Int): Int = when (count) {
        1 -> Color.rgb(135, 206, 250)
        2 -> Color.rgb(144, 238, 144)
        3 -> Color.rgb(255, 110, 110)
        4 -> Color.rgb(186, 150, 255)
        5 -> Color.rgb(255, 165, 0)
        6 -> Color.rgb(0, 255, 255)
        else -> Color.YELLOW
    }
}
