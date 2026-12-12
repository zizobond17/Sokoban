package com.example.sokoban

import android.app.Activity
import android.os.Bundle
import android.graphics.Canvas
import android.graphics.Paint
import android.graphics.RectF
import android.graphics.Color
import android.view.Gravity
import android.view.View
import android.widget.Button
import android.widget.LinearLayout
import android.widget.TextView

class MainActivity : Activity() {

    private lateinit var board: SokobanView
    private lateinit var levelLabel: TextView

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        window.statusBarColor = Color.rgb(24, 20, 37)
        window.navigationBarColor = Color.rgb(24, 20, 37)

        val root = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(12, 10, 12, 10)
            setBackgroundColor(Color.rgb(24, 20, 37))
        }

        val title = TextView(this).apply {
            text = "SOKOBAN"
            textSize = 25f
            gravity = Gravity.CENTER
            setTextColor(Color.WHITE)
        }

        root.addView(title, LinearLayout.LayoutParams(-1, 48))

        levelLabel = TextView(this).apply {
            text = "المستوى 1"
            textSize = 17f
            gravity = Gravity.CENTER
            setTextColor(Color.WHITE)
        }

        root.addView(levelLabel, LinearLayout.LayoutParams(-1, 35))

        board = SokobanView(this) { done ->
            if (done) levelLabel.text = "أحسنت! اكتمل المستوى"
        }

        root.addView(
            board,
            LinearLayout.LayoutParams(-1, 0, 1f)
        )

        val controls = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            gravity = Gravity.CENTER
        }

        val row1 = LinearLayout(this).apply {
            gravity = Gravity.CENTER
        }

        row1.addView(controlButton("▲") {
            board.move(0, -1)
        })

        controls.addView(row1)

        val row2 = LinearLayout(this).apply {
            gravity = Gravity.CENTER
        }

        row2.addView(controlButton("◀") {
            board.move(-1, 0)
        })

        row2.addView(controlButton("▼") {
            board.move(0, 1)
        })

        row2.addView(controlButton("▶") {
            board.move(1, 0)
        })

        controls.addView(row2)

        root.addView(controls, LinearLayout.LayoutParams(-1, 135))

        val actions = LinearLayout(this).apply {
            gravity = Gravity.CENTER
        }

        actions.addView(actionButton("تراجع") {
            board.undo()
        })

        actions.addView(actionButton("إعادة") {
            board.reset()
        })

        actions.addView(actionButton("التالي") {
            board.nextLevel()
            levelLabel.text = "المستوى ${board.levelNumber}"
        })

        root.addView(actions, LinearLayout.LayoutParams(-1, 55))

        setContentView(root)
    }

    private fun controlButton(
        label: String,
        action: () -> Unit
    ) = Button(this).apply {

        text = label
        textSize = 24f
        setTextColor(Color.WHITE)

        setBackgroundTintList(
            android.content.res.ColorStateList.valueOf(
                Color.rgb(63, 57, 83)
            )
        )

        setOnClickListener { action() }

        layoutParams = LinearLayout.LayoutParams(76, 58).apply {
            setMargins(5, 3, 5, 3)
        }
    }

    private fun actionButton(
        label: String,
        action: () -> Unit
    ) = Button(this).apply {

        text = label
        textSize = 14f
        setTextColor(Color.WHITE)

        setBackgroundTintList(
            android.content.res.ColorStateList.valueOf(
                Color.rgb(45, 40, 62)
            )
        )

        setOnClickListener { action() }

        layoutParams = LinearLayout.LayoutParams(0, 48, 1f).apply {
            setMargins(4, 0, 4, 0)
        }
    }
}

private data class Snapshot(
    val player: Pair<Int, Int>,
    val boxes: Set<Pair<Int, Int>>
)

class SokobanView(
    context: android.content.Context,
    private val onComplete: (Boolean) -> Unit
) : View(context) {

    var levelNumber = 1
        private set

    private val levels = listOf(
        listOf(
            "#########",
            "##  .  ##",
            "##     ##",
            "#  $ $  #",
            "#.  @  .#",
            "#  $ $  #",
            "##     ##",
            "##  .  ##",
            "#########"
        ),
        listOf(
            "#########",
            "##  .  ##",
            "##     ##",
            "# $   $ #",
            "#.  @  .#",
            "# $   $ #",
            "##     ##",
            "##  .  ##",
            "#########"
        ),
        listOf(
            "#########",
            "##  .  ##",
            "##     ##",
            "# $ $ $ #",
            "#.  @  .#",
            "#   $   #",
            "##     ##",
            "##  .  ##",
            "#########"
        )
    )

    private var walls = mutableSetOf<Pair<Int, Int>>()
    private var goals = mutableSetOf<Pair<Int, Int>>()
    private var boxes = mutableSetOf<Pair<Int, Int>>()

    private var player = 4 to 4

    private val history = mutableListOf<Snapshot>()

    private var cols = 9
    private var rows = 9

    private val paint = Paint(Paint.ANTI_ALIAS_FLAG)

    private val grass1 = Color.rgb(24, 75, 42)
    private val grass2 = Color.rgb(31, 91, 48)

    private val pink = Color.rgb(185, 91, 139)
    private val pinkLight = Color.rgb(215, 132, 174)

    private val green = Color.rgb(92, 166, 37)
    private val blue = Color.rgb(0, 145, 255)

    init {
        loadLevel()
    }

    private fun loadLevel() {

        walls.clear()
        goals.clear()
        boxes.clear()
        history.clear()

        val map = levels[(levelNumber - 1) % levels.size]

        rows = map.size
        cols = map[0].length

        map.forEachIndexed { y, line ->

            line.forEachIndexed { x, c ->

                when (c) {
                    '#' -> walls.add(x to y)
                    '$' -> boxes.add(x to y)
                    '@' -> player = x to y
                    '.' -> goals.add(x to y)
                }
            }
        }

        invalidate()
        onComplete(false)
    }

    fun move(dx: Int, dy: Int) {

        val next = (player.first + dx) to (player.second + dy)

        if (
            next in walls ||
            next.first !in 0 until cols ||
            next.second !in 0 until rows
        ) return

        val nextBoxes = boxes.toMutableSet()

        if (next in nextBoxes) {

            val beyond = (next.first + dx) to (next.second + dy)

            if (
                beyond in walls ||
                beyond in nextBoxes ||
                beyond.first !in 0 until cols ||
                beyond.second !in 0 until rows
            ) return

            history.add(Snapshot(player, boxes.toSet()))

            nextBoxes.remove(next)
            nextBoxes.add(beyond)

            boxes = nextBoxes

        } else {

            history.add(Snapshot(player, boxes.toSet()))
        }

        player = next

        invalidate()

        if (goals.all { it in boxes }) {
            onComplete(true)
        }
    }

    fun undo() {

        val s = history.removeLastOrNull() ?: return

        player = s.player
        boxes = s.boxes.toMutableSet()

        invalidate()
        onComplete(false)
    }

    fun reset() {
        loadLevel()
    }

    fun nextLevel() {
        levelNumber++
        loadLevel()
    }

    override fun onDraw(canvas: Canvas) {

        super.onDraw(canvas)

        val cell = minOf(
            width.toFloat() / cols,
            height.toFloat() / rows
        ) * 0.90f

        val left = (width - cell * cols) / 2f
        val top = (height - cell * rows) / 2f

        paint.style = Paint.Style.FILL

        // خلفية اللوحة
        paint.color = Color.rgb(15, 32, 35)

        canvas.drawRoundRect(
            RectF(
                left - 7,
                top - 7,
                left + cell * cols + 7,
                top + cell * rows + 7
            ),
            8f,
            8f,
            paint
        )

        for (y in 0 until rows) {

            for (x in 0 until cols) {

                val r = RectF(
                    left + x * cell + 1,
                    top + y * cell + 1,
                    left + (x + 1) * cell - 1,
                    top + (y + 1) * cell - 1
                )

                // أرضية خضراء
                paint.color =
                    if ((x + y) % 2 == 0) grass1 else grass2

                canvas.drawRect(r, paint)

                // رسومات نباتات صغيرة
                if ((x * 3 + y * 7) % 3 == 0) {

                    paint.color = Color.rgb(54, 150, 65)

                    canvas.drawOval(
                        RectF(
                            r.centerX() - cell * 0.09f,
                            r.centerY() - cell * 0.16f,
                            r.centerX() + cell * 0.09f,
                            r.centerY() + cell * 0.16f
                        ),
                        paint
                    )
                }

                // جدران الطوب الوردي
                if (x to y in walls) {

                    paint.color = pink
                    canvas.drawRect(r, paint)

                    paint.color = pinkLight
                    paint.style = Paint.Style.STROKE
                    paint.strokeWidth = 1.2f

                    canvas.drawLine(
                        r.left,
                        r.centerY(),
                        r.right,
                        r.centerY(),
                        paint
                    )

                    canvas.drawLine(
                        r.centerX(),
                        r.top,
                        r.centerX(),
                        r.centerY(),
                        paint
                    )

                    canvas.drawLine(
                        r.left + cell / 4,
                        r.centerY(),
                        r.left + cell / 4,
                        r.bottom,
                        paint
                    )

                    paint.style = Paint.Style.FILL
                }

                // الأهداف الزرقاء
                if (x to y in goals) {

                    paint.color = blue

                    canvas.drawCircle(
                        r.centerX(),
                        r.centerY(),
                        cell * 0.30f,
                        paint
                    )
                }

                // الصناديق
                if (x to y in boxes) {

                    paint.color = Color.rgb(238, 225, 164)

                    canvas.drawRoundRect(
                        RectF(
                            r.left + cell * 0.12f,
                            r.top + cell * 0.12f,
                            r.right - cell * 0.12f,
                            r.bottom - cell * 0.12f
                        ),
                        3f,
                        3f,
                        paint
                    )

                    paint.color = Color.rgb(190, 169, 112)
                    paint.style = Paint.Style.STROKE
                    paint.strokeWidth = 2f

                    canvas.drawRect(
                        RectF(
                            r.left + cell * 0.20f,
                            r.top + cell * 0.20f,
                            r.right - cell * 0.20f,
                            r.bottom - cell * 0.20f
                        ),
                        paint
                    )

                    paint.style = Paint.Style.FILL
                }

                // شخصية اللاعب
                if (x to y == player) {

                    paint.color = Color.rgb(70, 100, 115)

                    canvas.drawCircle(
                        r.centerX(),
                        r.centerY(),
                        cell * 0.34f,
                        paint
                    )

                    paint.color = Color.rgb(185, 205, 210)

                    canvas.drawCircle(
                        r.centerX(),
                        r.centerY(),
                        cell * 0.25f,
                        paint
                    )

                    paint.color = Color.rgb(35, 45, 55)

                    canvas.drawCircle(
                        r.centerX() - cell * 0.09f,
                        r.centerY() - cell * 0.04f,
                        cell * 0.035f,
                        paint
                    )

                    canvas.drawCircle(
                        r.centerX() + cell * 0.09f,
                        r.centerY() - cell * 0.04f,
                        cell * 0.035f,
                        paint
                    )
                }
            }
        }

        // إطار أبيض حول ساحة اللعب
        paint.color = Color.WHITE
        paint.style = Paint.Style.STROKE
        paint.strokeWidth = 2f

        canvas.drawRect(
            RectF(
                left,
                top,
                left + cell * cols,
                top + cell * rows
            ),
            paint
        )

        paint.style = Paint.Style.FILL
    }
}
