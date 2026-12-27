package com.example.colorfultetris

import android.app.Activity
import android.content.Context
import android.graphics.*
import android.media.AudioManager
import android.media.ToneGenerator
import android.os.Bundle
import android.view.MotionEvent
import android.view.View
import kotlin.random.Random

class MainActivity : Activity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        window.statusBarColor = Color.rgb(10, 14, 30)
        window.navigationBarColor = Color.rgb(10, 14, 30)
        setContentView(TetrisView(this))
    }
}

private class TetrisView(context: Context) : View(context) {
    private enum class Mode { CLASSIC, SPRINT }
    private var screen = "home"
    private var mode = Mode.CLASSIC
    private var soundOn = true
    private val prefs = context.getSharedPreferences("tetris_scores", Context.MODE_PRIVATE)
    private var highScore = prefs.getInt("high_score", 0)
    private val tone = ToneGenerator(AudioManager.STREAM_MUSIC, 65)

    private val cols = 10
    private val rows = 20
    private val board = Array(rows) { IntArray(cols) }
    private val shapes = listOf(
        arrayOf(intArrayOf(1,1,1,1)),
        arrayOf(intArrayOf(1,1), intArrayOf(1,1)),
        arrayOf(intArrayOf(0,1,0), intArrayOf(1,1,1)),
        arrayOf(intArrayOf(1,0,0), intArrayOf(1,1,1)),
        arrayOf(intArrayOf(0,0,1), intArrayOf(1,1,1)),
        arrayOf(intArrayOf(1,1,0), intArrayOf(0,1,1)),
        arrayOf(intArrayOf(0,1,1), intArrayOf(1,1,0))
    )
    private val palette = intArrayOf(
        Color.TRANSPARENT, Color.rgb(36,205,255), Color.rgb(255,211,55),
        Color.rgb(177,91,255), Color.rgb(255,145,54), Color.rgb(65,226,135),
        Color.rgb(255,83,117), Color.rgb(72,126,255)
    )
    private var shape = shapes[0]
    private var nextShape = shapes[1]
    private var colorId = 1
    private var nextColorId = 2
    private var px = 3
    private var py = 0
    private var score = 0
    private var level = 1
    private var lines = 0
    private var paused = false
    private var gameOver = false
    private var lastTick = System.currentTimeMillis()
    private val paint = Paint(Paint.ANTI_ALIAS_FLAG)
    private val rect = RectF()
    private var boardTop = 180f
    private var cell = 20f
    private var boardLeft = 20f
    private var downX = 0f
    private var downY = 0f

    init { isFocusable = true; pickNext(); spawn() }

    private fun playTone(t: Int) { if (soundOn) tone.startTone(t, 90) }
    private fun pickNext() {
        val i = Random.nextInt(shapes.size)
        nextShape = shapes[i]
        nextColorId = i + 1
    }
    private fun spawn() {
        shape = nextShape.map { it.copyOf() }.toTypedArray()
        colorId = nextColorId
        pickNext()
        px = (cols - shape[0].size) / 2
        py = 0
        if (collides(px, py, shape)) {
            gameOver = true
            playTone(ToneGenerator.TONE_PROP_NACK)
            if (score > highScore) {
                highScore = score
                prefs.edit().putInt("high_score", highScore).apply()
            }
        }
    }
    private fun collides(x: Int, y: Int, s: Array<IntArray>): Boolean {
        for (r in s.indices) for (c in s[r].indices) if (s[r][c] != 0) {
            val bx=x+c; val by=y+r
            if (bx !in 0 until cols || by >= rows) return true
            if (by >= 0 && board[by][bx] != 0) return true
        }
        return false
    }
    private fun move(dx: Int, dy: Int): Boolean {
        if (!collides(px+dx, py+dy, shape)) {
            px += dx; py += dy
            if (dx != 0) playTone(ToneGenerator.TONE_PROP_BEEP)
            return true
        }
        return false
    }
    private fun rotate() {
        val h=shape.size; val w=shape[0].size
        val rotated=Array(w) { r -> IntArray(h) { c -> shape[h-1-c][r] } }
        when {
            !collides(px,py,rotated) -> shape=rotated
            !collides(px-1,py,rotated) -> { px--; shape=rotated }
            !collides(px+1,py,rotated) -> { px++; shape=rotated }
        }
        playTone(ToneGenerator.TONE_DTMF_5)
    }
    private fun lockPiece() {
        for (r in shape.indices) for (c in shape[r].indices)
            if (shape[r][c] != 0 && py+r in 0 until rows && px+c in 0 until cols)
                board[py+r][px+c]=colorId
        var cleared=0
        for (r in rows-1 downTo 0) if (board[r].all { it != 0 }) {
            for (y in r downTo 1) board[y]=board[y-1].copyOf()
            board[0]=IntArray(cols); cleared++
        }
        if (cleared>0) {
            lines += cleared
            score += when(cleared) { 1->100; 2->300; 3->500; else->800 } * level
            level=lines/10+1
            playTone(ToneGenerator.TONE_PROP_ACK)
            if (mode == Mode.SPRINT && lines >= 20) {
                gameOver=true
                if (score>highScore) { highScore=score; prefs.edit().putInt("high_score",highScore).apply() }
            }
        } else playTone(ToneGenerator.TONE_PROP_BEEP)
        spawn()
    }
    private fun restart() {
        for (r in 0 until rows) board[r]=IntArray(cols)
        score=0; level=1; lines=0; paused=false; gameOver=false
        pickNext(); spawn(); lastTick=System.currentTimeMillis()
    }
    private fun startGame(m: Mode) { mode=m; restart(); screen="game"; invalidate() }
    private fun tick() {
        if (screen!="game" || paused || gameOver) return
        if (!move(0,1)) lockPiece()
    }

    override fun onDraw(canvas: Canvas) {
        super.onDraw(canvas)
        val w=width.toFloat(); val h=height.toFloat()
        canvas.drawColor(Color.rgb(10,14,30))
        paint.color=Color.rgb(18,25,48); rect.set(12f,12f,w-12f,h-12f)
        canvas.drawRoundRect(rect,28f,28f,paint)
        if (screen=="home") drawHome(canvas,w,h) else drawGame(canvas,w,h)
        postInvalidateDelayed(45)
    }

    private fun drawHome(c: Canvas,w:Float,h:Float) {
        paint.textAlign=Paint.Align.CENTER; paint.typeface=Typeface.create("sans-serif-black",Typeface.BOLD)
        paint.color=Color.WHITE; paint.textSize=38f
        c.drawText("BLOCK DROP",w/2,h*.20f,paint)
        paint.textSize=15f; paint.color=Color.rgb(159,180,230)
        c.drawText("COLORFUL TETRIS",w/2,h*.20f+28f,paint)
        val colors=intArrayOf(1,2,3,4,5,6,7)
        val size=minOf(w*.075f,34f)
        for (i in colors.indices) {
            val x=w/2+(i-3)*(size+4)
            drawMiniCell(c,x-size/2,h*.32f,size,palette[colors[i]])
        }
        paint.textSize=18f; paint.color=Color.WHITE
        c.drawText("BEST SCORE  $highScore",w/2,h*.43f,paint)
        homeButton(c,w/2,h*.56f,"CLASSIC MODE",Color.rgb(42,105,210))
        homeButton(c,w/2,h*.66f,"SPRINT MODE  •  20 LINES",Color.rgb(123,70,205))
        homeButton(c,w/2,h*.76f,if(soundOn) "SOUND: ON" else "SOUND: OFF",Color.rgb(40,55,90))
        paint.textSize=12f; paint.color=Color.rgb(140,157,195)
        c.drawText("CLASSIC: play for the highest score",w/2,h*.87f,paint)
        c.drawText("SPRINT: clear 20 lines to win",w/2,h*.90f,paint)
    }

    private fun drawGame(c: Canvas,w:Float,h:Float) {
        paint.textAlign=Paint.Align.CENTER; paint.typeface=Typeface.create("sans-serif-black",Typeface.BOLD)
        paint.textSize=25f; paint.color=Color.WHITE
        c.drawText(if(mode==Mode.CLASSIC) "CLASSIC" else "SPRINT",w/2,48f,paint)
        paint.textAlign=Paint.Align.LEFT; paint.typeface=Typeface.DEFAULT_BOLD
        paint.textSize=12f; paint.color=Color.rgb(159,180,220)
        c.drawText("SCORE",22f,82f,paint); c.drawText("BEST",w*.34f,82f,paint)
        c.drawText("LEVEL",w*.65f,82f,paint)
        paint.textSize=20f; paint.color=Color.WHITE
        c.drawText(score.toString(),22f,108f,paint)
        c.drawText(highScore.toString(),w*.34f,108f,paint)
        c.drawText(level.toString(),w*.65f,108f,paint)
        paint.textSize=11f; paint.color=Color.rgb(159,180,220)
        c.drawText(if(mode==Mode.SPRINT) "LINES  $lines / 20" else "LINES  $lines",w/2,132f,paint)

        cell=minOf((w-48f)/cols,(h-390f)/rows).coerceAtLeast(11f)
        val boardW=cell*cols
        boardLeft=(w-boardW)/2
        boardTop=150f
        paint.color=Color.rgb(25,34,61)
        rect.set(boardLeft-5,boardTop-5,boardLeft+boardW+5,boardTop+cell*rows+5)
        c.drawRoundRect(rect,12f,12f,paint)
        for(r in 0 until rows) for(col in 0 until cols) {
            val id=board[r][col]
            drawCell(c,boardLeft+col*cell,boardTop+r*cell,if(id==0) Color.rgb(37,48,78) else palette[id])
        }
        for(r in shape.indices) for(col in shape[r].indices) if(shape[r][col]!=0) {
            val x=px+col; val y=py+r
            if(y>=0) drawCell(c,boardLeft+x*cell,boardTop+y*cell,palette[colorId])
        }
        val previewX=w*.79f; val previewY=108f
        paint.textAlign=Paint.Align.CENTER; paint.textSize=10f; paint.color=Color.rgb(159,180,220)
        c.drawText("NEXT",previewX,80f,paint)
        val mini=cell*.55f
        for(r in nextShape.indices) for(col in nextShape[r].indices) if(nextShape[r][col]!=0)
            drawMiniCell(c,previewX+(col-nextShape[0].size/2f)*mini,previewY+r*mini,mini,palette[nextColorId])

        val cy=boardTop+cell*rows+30f
        drawButton(c,w*.18f,cy+20f,"◀")
        drawButton(c,w*.50f,cy+20f,"▼")
        drawButton(c,w*.82f,cy+20f,"▶")
        drawButton(c,w*.27f,cy+91f,"↻")
        drawButton(c,w*.73f,cy+91f,if(paused) "PLAY" else "PAUSE")
        paint.textAlign=Paint.Align.CENTER; paint.textSize=11f; paint.color=Color.rgb(150,168,207)
        c.drawText("ROTATE",w*.27f,cy+126f,paint); c.drawText("PAUSE",w*.73f,cy+126f,paint)

        if(paused || gameOver) {
            paint.color=Color.argb(220,7,11,26)
            rect.set(18f,boardTop+cell*6,w-18f,boardTop+cell*14)
            c.drawRoundRect(rect,18f,18f,paint)
            paint.textAlign=Paint.Align.CENTER; paint.color=Color.WHITE
            paint.textSize=26f; paint.typeface=Typeface.DEFAULT_BOLD
            c.drawText(if(gameOver) if(mode==Mode.SPRINT && lines>=20) "YOU WIN!" else "GAME OVER" else "PAUSED",w/2,boardTop+cell*9,paint)
            paint.textSize=14f
            c.drawText(if(gameOver) "Tap to play again" else "Tap to resume",w/2,boardTop+cell*10,paint)
            paint.textSize=12f; paint.color=Color.rgb(164,181,220)
            c.drawText("HOME",w/2,boardTop+cell*11,paint)
        }
    }

    private fun drawMiniCell(c:Canvas,x:Float,y:Float,s:Float,color:Int) {
        paint.color=color; rect.set(x,y,x+s*.88f,y+s*.88f); c.drawRoundRect(rect,s*.14f,s*.14f,paint)
        paint.color=Color.argb(65,255,255,255); rect.set(x+s*.12f,y+s*.10f,x+s*.75f,y+s*.28f)
        c.drawRoundRect(rect,s*.06f,s*.06f,paint)
    }
    private fun drawCell(c:Canvas,x:Float,y:Float,color:Int) {
        val inset=cell*.07f; paint.color=color
        rect.set(x+inset,y+inset,x+cell-inset,y+cell-inset)
        c.drawRoundRect(rect,cell*.16f,cell*.16f,paint)
        if(color!=Color.rgb(37,48,78)) {
            paint.color=Color.argb(75,255,255,255)
            rect.set(x+inset*2,y+inset*2,x+cell-inset*2,y+cell*.34f)
            c.drawRoundRect(rect,cell*.1f,cell*.1f,paint)
        }
    }
    private fun drawButton(c:Canvas,cx:Float,cy:Float,label:String) {
        paint.color=Color.rgb(38,52,91); c.drawCircle(cx,cy,25f,paint)
        paint.color=Color.rgb(82,111,190); c.drawCircle(cx,cy,21f,paint)
        paint.color=Color.WHITE; paint.textAlign=Paint.Align.CENTER
        paint.textSize=if(label.length>2) 9f else 24f; paint.typeface=Typeface.DEFAULT_BOLD
        c.drawText(label,cx,cy+8f,paint)
    }
    private fun homeButton(c:Canvas,cx:Float,cy:Float,label:String,color:Int) {
        paint.color=color; rect.set(cx-145f,cy-25f,cx+145f,cy+25f)
        c.drawRoundRect(rect,16f,16f,paint)
        paint.color=Color.WHITE; paint.textAlign=Paint.Align.CENTER
        paint.typeface=Typeface.DEFAULT_BOLD; paint.textSize=14f
        c.drawText(label,cx,cy+5f,paint)
    }

    override fun onTouchEvent(e:MotionEvent):Boolean {
        val w=width.toFloat(); val h=height.toFloat()
        if(e.action==MotionEvent.ACTION_DOWN) { downX=e.x; downY=e.y; return true }
        if(e.action!=MotionEvent.ACTION_UP) return true
        if(screen=="home") {
            when {
                downY in (h*.52f)..(h*.61f) -> startGame(Mode.CLASSIC)
                downY in (h*.62f)..(h*.71f) -> startGame(Mode.SPRINT)
                downY in (h*.72f)..(h*.81f) -> { soundOn=!soundOn; playTone(ToneGenerator.TONE_PROP_BEEP) }
            }
            invalidate(); return true
        }
        if((paused || gameOver) && downY in (boardTop+cell*6)..(boardTop+cell*14)) {
            when {
                downY > boardTop+cell*10.5f -> { screen="home"; paused=false }
                gameOver -> restart()
                else -> { paused=false; lastTick=System.currentTimeMillis() }
            }
            invalidate(); return true
        }
        val controlsY=boardTop+cell*rows+2f
        if(downY>=controlsY) {
            if(downY<controlsY+55f) {
                when { downX<w*.34f -> move(-1,0); downX>w*.66f -> move(1,0); else -> if(!move(0,1)) lockPiece() }
            } else {
                if(downX<w*.5f) rotate() else paused=!paused
            }
        } else if(downY in boardTop..(boardTop+cell*rows)) {
            val dx=e.x-downX; val dy=e.y-downY
            if(kotlin.math.abs(dx)>kotlin.math.abs(dy)) { if(dx<0) move(-1,0) else move(1,0) }
            else if(dy>12) { if(!move(0,1)) lockPiece() }
            else if(dy < -12) rotate()
        }
        invalidate(); return true
    }

    override fun onDetachedFromWindow() {
        tone.release()
        super.onDetachedFromWindow()
    }
}
