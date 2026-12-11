package com.example.sokoban

import android.app.Activity
import android.os.Bundle
import android.graphics.Canvas
import android.graphics.Paint
import android.graphics.RectF
import android.view.Gravity
import android.view.View
import android.widget.Button
import android.widget.LinearLayout
import android.widget.TextView
import android.graphics.Color

class MainActivity : Activity() {
    private lateinit var board: SokobanView
    private lateinit var levelLabel: TextView
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        window.statusBarColor = Color.rgb(24, 20, 37)
        window.navigationBarColor = Color.rgb(24, 20, 37)
        val root = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL; setPadding(18, 14, 18, 14); setBackgroundColor(Color.rgb(24,20,37)) }
        val title = TextView(this).apply { text = "SOKOBAN"; textSize = 25f; gravity = Gravity.CENTER; setTextColor(Color.WHITE); letterSpacing = .18f }
        root.addView(title, LinearLayout.LayoutParams(-1, 48))
        levelLabel = TextView(this).apply { text = "المستوى 1"; textSize = 16f; gravity = Gravity.CENTER; setTextColor(Color.rgb(210,205,225)) }
        root.addView(levelLabel, LinearLayout.LayoutParams(-1, 34))
        board = SokobanView(this) { done -> if (done) levelLabel.text = "أحسنت! اكتمل المستوى" }
        root.addView(board, LinearLayout.LayoutParams(-1, 0, 1f))
        val controls = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL; gravity = Gravity.CENTER; setPadding(0, 12, 0, 0) }
        val row1 = LinearLayout(this).apply { gravity = Gravity.CENTER }
        row1.addView(controlButton("▲") { board.move(0, -1) })
        controls.addView(row1)
        val row2 = LinearLayout(this).apply { gravity = Gravity.CENTER }
        row2.addView(controlButton("◀") { board.move(-1, 0) })
        row2.addView(controlButton("▼") { board.move(0, 1) })
        row2.addView(controlButton("▶") { board.move(1, 0) })
        controls.addView(row2)
        root.addView(controls, LinearLayout.LayoutParams(-1, 150))
        val actions = LinearLayout(this).apply { gravity = Gravity.CENTER }
        actions.addView(actionButton("تراجع") { board.undo() })
        actions.addView(actionButton("إعادة") { board.reset() })
        actions.addView(actionButton("التالي") { board.nextLevel(); levelLabel.text = "المستوى ${board.levelNumber}" })
        root.addView(actions, LinearLayout.LayoutParams(-1, 54))
        setContentView(root)
    }
    private fun controlButton(label: String, action: () -> Unit) = Button(this).apply {
        text = label; textSize = 24f; setTextColor(Color.WHITE); setBackgroundTintList(android.content.res.ColorStateList.valueOf(Color.rgb(63,57,83)))
        setOnClickListener { action() }
        layoutParams = LinearLayout.LayoutParams(76, 62).apply { setMargins(5, 4, 5, 4) }
    }
    private fun actionButton(label: String, action: () -> Unit) = Button(this).apply {
        text = label; textSize = 14f; setTextColor(Color.WHITE); setBackgroundTintList(android.content.res.ColorStateList.valueOf(Color.rgb(45,40,62)))
        setOnClickListener { action() }
        layoutParams = LinearLayout.LayoutParams(0, 48, 1f).apply { setMargins(4, 0, 4, 0) }
    }
}

private data class Snapshot(val player: Pair<Int,Int>, val boxes: Set<Pair<Int,Int>>)

class SokobanView(context: android.content.Context, private val onComplete: (Boolean) -> Unit) : View(context) {
    var levelNumber = 1; private set
    private val levels = listOf(
        listOf("#########", "#       #", "#  .    #", "#  # $  #", "#  @    #", "#       #", "#########"),
        listOf("#########", "#       #", "# .     #", "#  ## $ #", "#   @   #", "#       #", "#########"),
        listOf("#########", "#       #", "#  .    #", "#   # $ #", "#  @    #", "#       #", "#########")
    )
    private var walls = mutableSetOf<Pair<Int,Int>>()
    private var goals = mutableSetOf<Pair<Int,Int>>()
    private var boxes = mutableSetOf<Pair<Int,Int>>()
    private var player = 4 to 4
    private val history = mutableListOf<Snapshot>()
    private var cols = 9; private var rows = 7
    private val paint = Paint(Paint.ANTI_ALIAS_FLAG)
    private val pink = Color.rgb(188, 91, 137)
    private val pinkLight = Color.rgb(209, 119, 159)
    private val green = Color.rgb(82, 160, 33)
    private val blue = Color.rgb(0, 111, 236)
    private val floor = Color.rgb(37, 29, 49)
    init { loadLevel() }
    private fun loadLevel() {
        walls.clear(); goals.clear(); boxes.clear(); history.clear()
        val map = levels[(levelNumber-1) % levels.size]
        rows = map.size; cols = map.maxOf { it.length }
        map.forEachIndexed { y, line -> line.forEachIndexed { x, c ->
            when(c) { '#' -> walls.add(x to y); '$' -> boxes.add(x to y); '@' -> player = x to y; '.' -> goals.add(x to y); '*' -> { boxes.add(x to y); goals.add(x to y) }; '+' -> { player = x to y; goals.add(x to y) } }
        } }
        // Goal dots are also shown in the reference-style board.
        if (goals.isEmpty()) goals.addAll(listOf(2 to 2, 6 to 4))
        invalidate(); onComplete(false)
    }
    fun move(dx: Int, dy: Int) {
        val next = (player.first + dx) to (player.second + dy)
        if (next in walls || next.first !in 0 until cols || next.second !in 0 until rows) return
        val nextBoxes = boxes.toMutableSet()
        if (next in nextBoxes) {
            val beyond = (next.first + dx) to (next.second + dy)
            if (beyond in walls || beyond in nextBoxes || beyond.first !in 0 until cols || beyond.second !in 0 until rows) return
            history.add(Snapshot(player, boxes.toSet())); nextBoxes.remove(next); nextBoxes.add(beyond)
            boxes = nextBoxes
        } else history.add(Snapshot(player, boxes.toSet()))
        player = next; invalidate()
        if (goals.isNotEmpty() && goals.all { it in boxes }) onComplete(true)
    }
    fun undo() { val s = history.removeLastOrNull() ?: return; player = s.player; boxes = s.boxes.toMutableSet(); invalidate(); onComplete(false) }
    fun reset() = loadLevel()
    fun nextLevel() { levelNumber++; loadLevel() }
    override fun onDraw(canvas: Canvas) {
        super.onDraw(canvas)
        val cell = minOf(width.toFloat()/cols, height.toFloat()/rows) * .91f
        val left = (width - cell*cols)/2f; val top = (height - cell*rows)/2f
        paint.style = Paint.Style.FILL
        canvas.drawRoundRect(RectF(left-10, top-10, left+cell*cols+10, top+cell*rows+10), 18f, 18f, paint.apply { color = floor })
        for (y in 0 until rows) for (x in 0 until cols) {
            val r = RectF(left+x*cell+2, top+y*cell+2, left+(x+1)*cell-2, top+(y+1)*cell-2)
            paint.color = if ((x+y)%2==0) pink else pinkLight
            canvas.drawRoundRect(r, 5f, 5f, paint)
            if (x to y in walls) { paint.color = green; canvas.drawRoundRect(RectF(r.left+2,r.top+2,r.right-2,r.bottom-2),5f,5f,paint) }
            if (x to y in goals) { paint.color = blue; canvas.drawCircle(r.centerX(), r.centerY(), cell*.24f, paint) }
            if (x to y in boxes) { paint.color = Color.rgb(72, 177, 54); canvas.drawRoundRect(RectF(r.left+cell*.13f,r.top+cell*.13f,r.right-cell*.13f,r.bottom-cell*.13f),7f,7f,paint) }
            if (x to y == player) { paint.color = Color.rgb(255, 225, 116); canvas.drawCircle(r.centerX(),r.centerY(),cell*.27f,paint); paint.color = Color.rgb(44,35,55); canvas.drawCircle(r.centerX()-cell*.08f,r.centerY()-cell*.04f,cell*.035f,paint); canvas.drawCircle(r.centerX()+cell*.08f,r.centerY()-cell*.04f,cell*.035f,paint) }
        }
    }
}
