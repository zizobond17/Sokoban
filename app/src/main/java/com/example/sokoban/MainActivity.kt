package com.example.sokoban

import android.app.Activity
import android.os.Bundle
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.RectF
import android.view.Gravity
import android.view.View
import android.widget.Button
import android.widget.LinearLayout
import android.widget.TextView
import android.widget.Toast
import java.util.ArrayDeque

class MainActivity : Activity() {

    private val boardSize = 9

    private var levelNumber = 1
    private var player = Pair(4, 7)

    private var boxes = mutableSetOf<Pair<Int, Int>>()
    private val walls = mutableSetOf<Pair<Int, Int>>()

    private val goals = setOf(
        Pair(1, 1),
        Pair(3, 1),
        Pair(5, 1),
        Pair(7, 1)
    )

    private lateinit var boardView: SokobanView
    private lateinit var levelText: TextView

    private val history = ArrayDeque<GameState>()

    private var levelCompleted = false
    private var maxUnlocked = 1

    private val preferences by lazy {
        getSharedPreferences("SokobanData", MODE_PRIVATE)
    }

    private data class GameState(
        val player: Pair<Int, Int>,
        val boxes: Set<Pair<Int, Int>>
    )

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        maxUnlocked = preferences.getInt("maxUnlocked", 1)
        levelNumber = preferences.getInt("currentLevel", 1)

        if (levelNumber > maxUnlocked || levelNumber > 100) {
            levelNumber = maxUnlocked.coerceAtMost(100)
        }

        createInterface()
        loadLevel()
    }

    // واجهة اللعبة
    private fun createInterface() {

        val root = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(8, 8, 8, 5)
            setBackgroundColor(Color.rgb(35, 55, 38))
        }

        levelText = TextView(this).apply {
            text = "المستوى 1 من 100"
            textSize = 21f
            gravity = Gravity.CENTER
            setTextColor(Color.WHITE)
        }

        root.addView(
            levelText,
            LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT,
                45
            )
        )

        boardView = SokobanView()

        root.addView(
            boardView,
            LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT,
                0,
                1f
            )
        )

        // أزرار الاتجاهات
        val directions = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            gravity = Gravity.CENTER
        }

        val row1 = LinearLayout(this).apply {
            gravity = Gravity.CENTER
        }

        val row2 = LinearLayout(this).apply {
            gravity = Gravity.CENTER
        }

        row1.addView(
            makeButton("⬆") {
                movePlayer(0, -1)
            },
            directionParams()
        )

        row2.addView(
            makeButton("⬅") {
                movePlayer(-1, 0)
            },
            directionParams()
        )

        row2.addView(
            makeButton("⬇") {
                movePlayer(0, 1)
            },
            directionParams()
        )

        row2.addView(
            makeButton("➡") {
                movePlayer(1, 0)
            },
            directionParams()
        )

        directions.addView(row1)
        directions.addView(row2)

        root.addView(
            directions,
            LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT,
                105
            )
        )

        // أزرار التحكم
        val actions = LinearLayout(this).apply {
            gravity = Gravity.CENTER
        }

        actions.addView(
            makeButton("التالي") {
                nextLevel()
            },
            actionParams()
        )

        actions.addView(
            makeButton("إعادة") {
                resetLevel()
            },
            actionParams()
        )

        actions.addView(
            makeButton("تراجع ↶") {
                undo()
            },
            actionParams()
        )

        root.addView(
            actions,
            LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT,
                52
            )
        )

        // حقوق الملكية
        root.addView(
            TextView(this).apply {
                text = "Sokoban © 2026 | Developed by zizobond17 | All Rights Reserved."
                textSize = 10f
                gravity = Gravity.CENTER
                setTextColor(Color.LTGRAY)
            },
            LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT,
                25
            )
        )

        setContentView(root)
    }

    private fun directionParams(): LinearLayout.LayoutParams {
        return LinearLayout.LayoutParams(75, 48).apply {
            setMargins(4, 2, 4, 2)
        }
    }

    private fun actionParams(): LinearLayout.LayoutParams {
        return LinearLayout.LayoutParams(0, 48, 1f).apply {
            setMargins(2, 0, 2, 0)
        }
    }

    private fun makeButton(
        title: String,
        action: () -> Unit
    ): Button {

        return Button(this).apply {
            text = title
            textSize = 16f
            setTextColor(Color.WHITE)
            setBackgroundColor(Color.rgb(65, 105, 75))
            setOnClickListener {
                action()
            }
        }
    }

    // إنشاء الجدران الخارجية
    private fun createWalls() {

        walls.clear()

        for (i in 0 until boardSize) {
            walls.add(Pair(i, 0))
            walls.add(Pair(i, 8))
            walls.add(Pair(0, i))
            walls.add(Pair(8, i))
        }
    }

    // توليد تصميم مختلف لكل مستوى
    private fun generateBoxes(number: Int): MutableSet<Pair<Int, Int>> {

        val result = mutableSetOf<Pair<Int, Int>>()

        val columns = listOf(1, 3, 5, 7)

        var value = number - 1

        for (column in columns) {

            val digit = value % 4
            value /= 4

            val boxY = 3 + digit

            result.add(Pair(column, boxY))
        }

        return result
    }

    // تحميل المستوى
    private fun loadLevel() {

        createWalls()

        player = Pair(4, 7)

        boxes = generateBoxes(levelNumber)

        history.clear()

        levelCompleted = false

        levelText.text = "المستوى $levelNumber من 100"

        preferences.edit()
            .putInt("currentLevel", levelNumber)
            .apply()

        boardView.invalidate()
    }

    // تحريك اللاعب
    private fun movePlayer(dx: Int, dy: Int) {

        if (levelCompleted) {
            return
        }

        val newX = player.first + dx
        val newY = player.second + dy

        val target = Pair(newX, newY)

        if (newX !in 0 until boardSize ||
            newY !in 0 until boardSize
        ) {
            return
        }

        if (walls.contains(target)) {
            return
        }

        // التحقق من وجود صندوق
        if (boxes.contains(target)) {

            val boxX = newX + dx
            val boxY = newY + dy

            val newBox = Pair(boxX, boxY)

            if (boxX !in 0 until boardSize ||
                boxY !in 0 until boardSize
            ) {
                return
            }

            if (walls.contains(newBox) ||
                boxes.contains(newBox)
            ) {
                return
            }
        }

        // حفظ الحركة السابقة
        history.addLast(
            GameState(
                player = player,
                boxes = boxes.toSet()
            )
        )

        // دفع الصندوق
        if (boxes.contains(target)) {

            boxes.remove(target)

            boxes.add(
                Pair(newX + dx, newY + dy)
            )
        }

        player = target

        boardView.invalidate()

        checkWin()
    }

    // التراجع عن آخر حركة
    private fun undo() {

        if (history.isEmpty()) {

            Toast.makeText(
                this,
                "لا توجد حركة سابقة",
                Toast.LENGTH_SHORT
            ).show()

            return
        }

        val previous = history.removeLast()

        player = previous.player

        boxes = previous.boxes.toMutableSet()

        levelCompleted = false

        boardView.invalidate()
    }

    // إعادة المستوى
    private fun resetLevel() {
        loadLevel()
    }

    // التحقق من الفوز
    private fun checkWin() {

        if (boxes.size == goals.size &&
            boxes.containsAll(goals)
        ) {

            levelCompleted = true

            if (levelNumber == 100) {

                Toast.makeText(
                    this,
                    "مبروك! أكملت اللعبة بالكامل! المستوى 100 هو الأخير.",
                    Toast.LENGTH_LONG
                ).show()

            } else {

                if (levelNumber + 1 > maxUnlocked) {

                    maxUnlocked = levelNumber + 1

                    preferences.edit()
                        .putInt("maxUnlocked", maxUnlocked)
                        .apply()
                }

                Toast.makeText(
                    this,
                    "أحسنت! أكملت المستوى $levelNumber. اضغط التالي.",
                    Toast.LENGTH_LONG
                ).show()
            }
        }
    }

    // الانتقال للمستوى التالي
    private fun nextLevel() {

        if (!levelCompleted) {

            Toast.makeText(
                this,
                "أكمل المستوى الحالي أولاً!",
                Toast.LENGTH_SHORT
            ).show()

            return
        }

        if (levelNumber >= 100) {

            Toast.makeText(
                this,
                "لقد أكملت جميع مستويات اللعبة! هذه هي النهاية.",
                Toast.LENGTH_LONG
            ).show()

            return
        }

        levelNumber++

        loadLevel()
    }

    // الرسم
    inner class SokobanView : View(this@MainActivity) {

        private val paint = Paint(Paint.ANTI_ALIAS_FLAG)

        override fun onDraw(canvas: Canvas) {

            super.onDraw(canvas)

            val cell = minOf(
                width.toFloat(),
                height.toFloat()
            ) / boardSize

            val offsetX = (width - cell * boardSize) / 2f
            val offsetY = (height - cell * boardSize) / 2f

            canvas.save()

            canvas.translate(offsetX, offsetY)

            // الأرضية
            for (y in 0 until boardSize) {

                for (x in 0 until boardSize) {

                    val left = x * cell
                    val top = y * cell

                    paint.color = Color.rgb(100, 170, 90)

                    canvas.drawRect(
                        left,
                        top,
                        left + cell,
                        top + cell,
                        paint
                    )

                    // تفاصيل العشب
                    paint.color = Color.rgb(125, 190, 105)

                    canvas.drawCircle(
                        left + cell * 0.25f,
                        top + cell * 0.28f,
                        cell * 0.035f,
                        paint
                    )

                    canvas.drawCircle(
                        left + cell * 0.75f,
                        top + cell * 0.70f,
                        cell * 0.035f,
                        paint
                    )
                }
            }

            // الأهداف
            for (goal in goals) {

                val cx = (goal.first + 0.5f) * cell
                val cy = (goal.second + 0.5f) * cell

                paint.color = Color.rgb(35, 120, 230)

                canvas.drawCircle(
                    cx,
                    cy,
                    cell * 0.30f,
                    paint
                )

                paint.color = Color.rgb(100, 180, 255)

                canvas.drawCircle(
                    cx,
                    cy,
                    cell * 0.16f,
                    paint
                )
            }

            // الجدران
            for (wall in walls) {

                val x = wall.first * cell
                val y = wall.second * cell

                paint.color = Color.rgb(205, 115, 135)

                canvas.drawRect(
                    x,
                    y,
                    x + cell,
                    y + cell,
                    paint
                )

                paint.color = Color.rgb(145, 65, 85)
                paint.strokeWidth = cell * 0.035f

                canvas.drawLine(
                    x,
                    y + cell * 0.5f,
                    x + cell,
                    y + cell * 0.5f,
                    paint
                )

                canvas.drawLine(
                    x + cell * 0.5f,
                    y,
                    x + cell * 0.5f,
                    y + cell * 0.5f,
                    paint
                )

                canvas.drawLine(
                    x + cell * 0.25f,
                    y + cell * 0.5f,
                    x + cell * 0.25f,
                    y + cell,
                    paint
                )

                canvas.drawLine(
                    x + cell * 0.75f,
                    y + cell * 0.5f,
                    x + cell * 0.75f,
                    y + cell,
                    paint
                )
            }

            // الصناديق
            for (box in boxes) {

                val x = box.first * cell
                val y = box.second * cell

                paint.color = Color.rgb(230, 195, 135)

                canvas.drawRoundRect(
                    RectF(
                        x + cell * 0.10f,
                        y + cell * 0.10f,
                        x + cell * 0.90f,
                        y + cell * 0.90f
                    ),
                    cell * 0.10f,
                    cell * 0.10f,
                    paint
                )

                paint.color = Color.rgb(140, 95, 55)

                paint.style = Paint.Style.STROKE
                paint.strokeWidth = cell * 0.06f

                canvas.drawRect(
                    x + cell * 0.25f,
                    y + cell * 0.25f,
                    x + cell * 0.75f,
                    y + cell * 0.75f,
                    paint
                )

                paint.style = Paint.Style.FILL
            }

            // اللاعب
            val px = (player.first + 0.5f) * cell
            val py = (player.second + 0.5f) * cell

            paint.color = Color.rgb(35, 95, 45)

            canvas.drawCircle(
                px,
                py,
                cell * 0.38f,
                paint
            )

            paint.color = Color.rgb(110, 220, 110)

            canvas.drawCircle(
                px,
                py,
                cell * 0.29f,
                paint
            )

            // العينان
            paint.color = Color.BLACK

            canvas.drawCircle(
                px - cell * 0.10f,
                py - cell * 0.06f,
                cell * 0.035f,
                paint
            )

            canvas.drawCircle(
                px + cell * 0.10f,
                py - cell * 0.06f,
                cell * 0.035f,
                paint
            )

            canvas.restore()
        }
    }
}
