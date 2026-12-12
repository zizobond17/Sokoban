package com.example.sokoban

import android.app.Activity
import android.os.Bundle
import android.graphics.Canvas
import android.graphics.Paint
import android.graphics.Color
import android.graphics.RectF
import android.view.Gravity
import android.view.View
import android.widget.Button
import android.widget.LinearLayout
import android.widget.TextView
import android.widget.Toast
import java.util.ArrayDeque

class MainActivity : Activity() {

    private lateinit var game: SokobanView
    private lateinit var levelLabel: TextView
    private var level = 1

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        window.statusBarColor = Color.rgb(24, 20, 37)
        window.navigationBarColor = Color.rgb(24, 20, 37)

        val root = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            gravity = Gravity.CENTER
            setPadding(12, 12, 12, 12)
            setBackgroundColor(Color.rgb(24, 20, 37))
        }

        val title = TextView(this).apply {
            text = "S O K O B A N"
            textSize = 27f
            gravity = Gravity.CENTER
            setTextColor(Color.WHITE)
        }
        root.addView(title)

        levelLabel = TextView(this).apply {
            text = "المستوى 1"
            textSize = 18f
            gravity = Gravity.CENTER
            setTextColor(Color.LTGRAY)
        }
        root.addView(levelLabel)

        game = SokobanView()

        root.addView(
            game,
            LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT,
                0,
                1f
            )
        )

        fun makeButton(text: String, action: () -> Unit): Button {
            return Button(this).apply {
                this.text = text
                textSize = 17f
                setTextColor(Color.WHITE)
                setBackgroundColor(Color.rgb(55, 47, 70))
                setOnClickListener { action() }
            }
        }

        val up = makeButton("▲") { game.move(0, -1) }
        val down = makeButton("▼") { game.move(0, 1) }
        val left = makeButton("◀") { game.move(-1, 0) }
        val right = makeButton("▶") { game.move(1, 0) }

        val topRow = LinearLayout(this).apply {
            gravity = Gravity.CENTER
            addView(up, LinearLayout.LayoutParams(75, 55))
        }
        root.addView(topRow)

        val directionRow = LinearLayout(this).apply {
            gravity = Gravity.CENTER
            addView(right, LinearLayout.LayoutParams(75, 55))
            addView(down, LinearLayout.LayoutParams(75, 55))
            addView(left, LinearLayout.LayoutParams(75, 55))
        }
        root.addView(directionRow)

        val actions = LinearLayout(this).apply {
            gravity = Gravity.CENTER
        }

        actions.addView(
            makeButton("التالي") {
                level++
                levelLabel.text = "المستوى $level"
                game.nextLevel(level)
            },
            LinearLayout.LayoutParams(0, 48, 1f)
        )

        actions.addView(
            makeButton("إعادة") {
                game.reset()
            },
            LinearLayout.LayoutParams(0, 48, 1f)
        )

        actions.addView(
            makeButton("تراجع") {
                game.undo()
            },
            LinearLayout.LayoutParams(0, 48, 1f)
        )

        root.addView(actions)

        // حقوق الملكية
        root.addView(TextView(this).apply {
            text = "Sokoban © 2026 | Developed by zizobond17 | All Rights Reserved."
            textSize = 10f
            gravity = Gravity.CENTER
            setTextColor(Color.LTGRAY)
        })

        setContentView(root)
    }

    private data class State(
        val player: Pair<Int, Int>,
        val boxes: Set<Pair<Int, Int>>
    )

    inner class SokobanView : View(this@MainActivity) {

        private val paint = Paint(Paint.ANTI_ALIAS_FLAG)

        private val walls = mutableSetOf<Pair<Int, Int>>()
        private val goals = mutableSetOf<Pair<Int, Int>>()
        private val boxes = mutableSetOf<Pair<Int, Int>>()

        private var player = Pair(4, 4)

        private val history = ArrayDeque<State>()

        private val grass = Color.rgb(65, 137, 42)
        private val brick = Color.rgb(177, 79, 143)
        private val brickLight = Color.rgb(220, 145, 190)
        private val boxColor = Color.rgb(222, 215, 163)
        private val blue = Color.rgb(0, 135, 235)
        private val background = Color.rgb(29, 66, 34)

        init {
            loadLevel(1)
        }

        private fun loadLevel(number: Int) {
            walls.clear()
            goals.clear()
            boxes.clear()
            history.clear()

            // الجدران الخارجية
            for (x in 0..8) {
                walls.add(Pair(x, 0))
                walls.add(Pair(x, 8))
            }

            for (y in 0..8) {
                walls.add(Pair(0, y))
                walls.add(Pair(8, y))
            }

            // جدران داخلية
            walls.add(Pair(4, 2))
            walls.add(Pair(4, 3))
            walls.add(Pair(4, 5))
            walls.add(Pair(4, 6))

            if (number % 2 == 0) {
                walls.add(Pair(3, 2))
                walls.add(Pair(5, 6))
            }

            if (number % 3 == 0) {
                walls.add(Pair(3, 6))
                walls.add(Pair(5, 2))
            }

            // أربعة أهداف زرقاء
            goals.add(Pair(2, 1))
            goals.add(Pair(6, 1))
            goals.add(Pair(2, 7))
            goals.add(Pair(6, 7))

            // أربعة صناديق
            boxes.add(Pair(2, 3))
            boxes.add(Pair(6, 3))
            boxes.add(Pair(2, 5))
            boxes.add(Pair(6, 5))

            player = Pair(4, 4)

            invalidate()
        }

        fun nextLevel(number: Int) {
            loadLevel(number)
        }

        fun reset() {
            loadLevel(level)
        }

        fun undo() {
            if (history.isNotEmpty()) {
                val old = history.removeLast()

                player = old.player

                boxes.clear()
                boxes.addAll(old.boxes)

                invalidate()
            }
        }

        fun move(dx: Int, dy: Int) {
            val next = Pair(
                player.first + dx,
                player.second + dy
            )

            if (walls.contains(next)) return

            if (boxes.contains(next)) {
                val beyond = Pair(
                    next.first + dx,
                    next.second + dy
                )

                if (walls.contains(beyond) || boxes.contains(beyond)) {
                    return
                }

                history.addLast(
                    State(player, boxes.toSet())
                )

                boxes.remove(next)
                boxes.add(beyond)

            } else {
                history.addLast(
                    State(player, boxes.toSet())
                )
            }

            player = next

            if (boxes.containsAll(goals)) {
                Toast.makeText(
                    this@MainActivity,
                    "أحسنت! أكملت المستوى",
                    Toast.LENGTH_SHORT
                ).show()
            }

            invalidate()
        }

        override fun onDraw(canvas: Canvas) {
            super.onDraw(canvas)

            canvas.drawColor(background)

            val cell = minOf(width / 9f, height / 9f)
            val boardWidth = cell * 9
            val boardHeight = cell * 9

            val startX = (width - boardWidth) / 2f
            val startY = (height - boardHeight) / 2f

            // خلفية اللوحة
            paint.color = Color.rgb(35, 78, 39)

            canvas.drawRoundRect(
                RectF(
                    startX - 8,
                    startY - 8,
                    startX + boardWidth + 8,
                    startY + boardHeight + 8
                ),
                12f,
                12f,
                paint
            )

            for (y in 0..8) {
                for (x in 0..8) {

                    val px = startX + x * cell
                    val py = startY + y * cell

                    val rect = RectF(
                        px + 1,
                        py + 1,
                        px + cell - 1,
                        py + cell - 1
                    )

                    if (walls.contains(Pair(x, y))) {
                        drawWall(canvas, rect)
                    } else {
                        drawGrass(canvas, rect)
                    }

                    if (goals.contains(Pair(x, y))) {
                        drawGoal(canvas, px, py, cell)
                    }

                    if (boxes.contains(Pair(x, y))) {
                        drawBox(canvas, px, py, cell)
                    }

                    if (player == Pair(x, y)) {
                        drawPlayer(canvas, px, py, cell)
                    }
                }
            }
        }

        private fun drawGrass(canvas: Canvas, rect: RectF) {
            paint.color = grass
            canvas.drawRect(rect, paint)

            paint.color = Color.rgb(91, 166, 57)

            val cx = rect.centerX()
            val cy = rect.centerY()

            canvas.drawCircle(cx - 5, cy, 1.5f, paint)
            canvas.drawCircle(cx + 5, cy - 5, 1.5f, paint)
            canvas.drawCircle(cx + 3, cy + 5, 1.5f, paint)
        }

        private fun drawWall(canvas: Canvas, rect: RectF) {
            paint.color = brick
            canvas.drawRect(rect, paint)

            paint.color = brickLight
            paint.strokeWidth = 1.5f

            val h = rect.height()
            val w = rect.width()

            canvas.drawLine(
                rect.left, rect.top + h / 3,
                rect.right, rect.top + h / 3,
                paint
            )

            canvas.drawLine(
                rect.left, rect.top + h * 2 / 3,
                rect.right, rect.top + h * 2 / 3,
                paint
            )

            canvas.drawLine(
                rect.left + w / 2, rect.top,
                rect.left + w / 2, rect.top + h / 3,
                paint
            )

            canvas.drawLine(
                rect.left + w / 3, rect.top + h / 3,
                rect.left + w / 3, rect.top + h * 2 / 3,
                paint
            )

            canvas.drawLine(
                rect.left + w * 2 / 3, rect.top + h * 2 / 3,
                rect.left + w * 2 / 3, rect.bottom,
                paint
            )
        }

        private fun drawGoal(
            canvas: Canvas,
            x: Float,
            y: Float,
            cell: Float
        ) {
            paint.color = blue

            canvas.drawCircle(
                x + cell / 2,
                y + cell / 2,
                cell * 0.28f,
                paint
            )
        }

        private fun drawBox(
            canvas: Canvas,
            x: Float,
            y: Float,
            cell: Float
        ) {
            val r = RectF(
                x + cell * 0.20f,
                y + cell * 0.20f,
                x + cell * 0.80f,
                y + cell * 0.80f
            )

            paint.color = boxColor
            canvas.drawRect(r, paint)

            paint.color = Color.rgb(157, 143, 103)
            paint.style = Paint.Style.STROKE
            paint.strokeWidth = 2f

            canvas.drawRect(r, paint)

            canvas.drawLine(
                r.left, r.centerY(),
                r.right, r.centerY(),
                paint
            )

            canvas.drawLine(
                r.centerX(), r.top,
                r.centerX(), r.bottom,
                paint
            )

            paint.style = Paint.Style.FILL
        }

        private fun drawPlayer(
            canvas: Canvas,
            x: Float,
            y: Float,
            cell: Float
        ) {
            val cx = x + cell / 2
            val cy = y + cell / 2

            paint.color = Color.rgb(100, 112, 119)

            canvas.drawCircle(
                cx,
                cy,
                cell * 0.30f,
                paint
            )

            paint.color = Color.BLACK

            canvas.drawCircle(
                cx - cell * 0.09f,
                cy - cell * 0.04f,
                cell * 0.035f,
                paint
            )

            canvas.drawCircle(
                cx + cell * 0.09f,
                cy - cell * 0.04f,
                cell * 0.035f,
                paint
            )
        }
    }
}
