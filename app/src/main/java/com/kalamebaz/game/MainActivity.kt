package com.kalamebaz.game

import android.app.Activity
import android.os.Bundle
import android.graphics.*
import android.view.MotionEvent
import android.view.View
import android.content.Context
import kotlin.math.*

private data class Stage(val tiles: String, val answers: List<String>, val rank: String)
class MainActivity : Activity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        window.statusBarColor = Color.rgb(13, 18, 35)
        window.navigationBarColor = Color.rgb(13, 18, 35)
        setContentView(GameView(this))
    }
}

private class GameView(ctx: Context) : View(ctx) {
    private val prefs = ctx.getSharedPreferences("kalamebaz_v4", Context.MODE_PRIVATE)
    private var level = prefs.getInt("level", 0).coerceIn(0, 49)
    private var coins = prefs.getInt("coins", 100)
    private var found = prefs.getStringSet("found_$level", emptySet())?.toMutableSet() ?: mutableSetOf()
    private var finished = prefs.getBoolean("finished", false)
    private var selected = mutableListOf<Int>()
    private var toast = ""
    private var toastUntil = 0L
    private val paint = Paint(3)
    private val stages = makeStages()
    private val bg = intArrayOf(Color.rgb(13,18,35), Color.rgb(24,34,60))
    private fun p(color:Int, size:Float=24f, bold:Boolean=false): Paint {
        paint.color=color; paint.textSize=size; paint.typeface=if(bold) Typeface.create("sans-serif",Typeface.BOLD) else Typeface.create("sans-serif",Typeface.NORMAL)
        paint.textAlign=Paint.Align.CENTER; paint.style=Paint.Style.FILL; return paint
    }
    private fun round(c:Canvas,x:Float,y:Float,w:Float,h:Float,r:Float,color:Int) {
        c.drawRoundRect(x,y,x+w,y+h,r,r,p(color))
    }
    override fun onDraw(c:Canvas) {
        super.onDraw(c)
        val w=width.toFloat(); val h=height.toFloat()
        c.drawColor(bg[0])
        val grad=LinearGradient(0f,0f,w,h,bg[0],bg[1],Shader.TileMode.CLAMP)
        c.drawRect(0f,0f,w,h,Paint().apply{shader=grad})
        if(finished) {
            c.drawText("کلمه‌باز",w/2,h*0.30f,p(Color.WHITE,34f,true))
            c.drawText("تبریک! هر ۵۰ مرحله را تمام کردی",w/2,h*0.44f,p(Color.rgb(255,205,95),22f,true))
            c.drawText("برای شروع دوباره صفحه را لمس کن",w/2,h*0.54f,p(Color.rgb(190,205,230),17f))
            return
        }
        val s=stages[level]
        c.drawText("کلمه‌باز",w/2,58f,p(Color.WHITE,30f,true))
        c.drawText("مرحله ${level+1} از ۵۰  •  ${s.rank}",w/2,96f,p(Color.rgb(177,196,235),16f,true))
        round(c,18f,116f,w-36f,54f,18f,Color.argb(65,255,255,255))
        c.drawText("🪙  $coins",w-76f,150f,p(Color.YELLOW,19f,true))
        c.drawText("پاسخ‌ها",w/2,207f,p(Color.WHITE,19f,true))
        val cols=if(s.answers.size>4) 3 else 2
        val cellW=(w-48f)/cols
        s.answers.forEachIndexed { i,a ->
            val x=24f+(i%cols)*cellW; val y=225f+(i/cols)*58f
            round(c,x,y,cellW-8f,48f,12f,if(found.contains(a)) Color.rgb(31,116,96) else Color.argb(75,255,255,255))
            c.drawText(if(found.contains(a)) a else "• • •",x+(cellW-8f)/2,y+31f,p(Color.WHITE,21f,true))
        }
        val wheelY=h-295f
        c.drawText("حروف را انتخاب کن",w/2,wheelY-34f,p(Color.rgb(185,202,235),16f))
        val chars=s.tiles.toList()
        val radius=min(w*0.26f,95f)
        val cx=w/2; val cy=wheelY+70f
        chars.forEachIndexed { i,ch ->
            val angle=(-PI/2 + 2*PI*i/chars.size).toFloat()
            val x=cx+cos(angle)*radius; val y=cy+sin(angle)*radius
            val chosen=selected.contains(i)
            c.drawCircle(x,y,29f,p(if(chosen) Color.rgb(255,177,66) else Color.rgb(64,94,155)))
            c.drawText(ch.toString(),x,y+9f,p(Color.WHITE,25f,true))
        }
        round(c,24f,h-116f,w-48f,30f,12f,Color.argb(65,255,255,255))
        c.drawText(if(selected.isEmpty()) "حروف را انتخاب کن" else selected.joinToString(""){chars[it].toString()},w/2,h-95f,p(Color.WHITE,18f,true))
        val bw=(w-48f)/3f
        round(c,16f,h-76f,bw-6f,52f,14f,Color.rgb(55,83,132))
        round(c,24f+bw,h-76f,bw-6f,52f,14f,Color.rgb(92,76,125))
        round(c,32f+2*bw,h-76f,bw-6f,52f,14f,Color.rgb(44,133,112))
        c.drawText("راهنما",16f+(bw-6f)/2f,h-44f,p(Color.WHITE,15f,true))
        c.drawText("پاک‌کردن",24f+bw+(bw-6f)/2f,h-44f,p(Color.WHITE,15f,true))
        c.drawText("بررسی",32f+2*bw+(bw-6f)/2f,h-44f,p(Color.WHITE,15f,true))
        if(toast.isNotEmpty() && System.currentTimeMillis()<toastUntil) {
            round(c,32f,h/2-30f,w-64f,60f,18f,Color.rgb(25,35,58))
            c.drawText(toast,w/2,h/2+7f,p(Color.WHITE,18f,true))
            postInvalidateDelayed(300)
        }
    }
    override fun onTouchEvent(e:MotionEvent):Boolean {
        if(e.action!=MotionEvent.ACTION_UP) return true
        val x=e.x; val y=e.y; val w=width.toFloat(); val h=height.toFloat()
        if(finished) {
            level=0; found.clear(); finished=false; save(); invalidate(); return true
        }
        val s=stages[level]; val chars=s.tiles.toList()
        val cy=h-225f; val radius=min(w*0.26f,95f)
        chars.forEachIndexed { i,ch ->
            val angle=(-PI/2 + 2*PI*i/chars.size).toFloat()
            val bx=w/2+cos(angle)*radius; val by=cy+sin(angle)*radius
            if(hypot(x-bx,y-by)<42f) {
                if(selected.contains(i)) selected.remove(i) else selected.add(i)
                invalidate(); return true
            }
        }
        if(y>h-82f) {
            val bw=(w-48f)/3f
            when {
                x<16f+bw -> {
                    if(coins>=25) {
                        val next=s.answers.firstOrNull{!found.contains(it)}
                        if(next!=null) {
                            found.add(next); coins-=25
                            if(found.containsAll(s.answers)) { coins+=20; if(level<49) { level++; toast="آفرین! مرحله کامل شد" } else { finished=true; toast="تبریک! بازی را تمام کردی" }; found.clear() }
                            else toast="یک جواب آشکار شد"
                            save()
                        } else toast="همه جواب‌ها پیدا شده‌اند"
                    } else toast="سکه کافی نیست"
                }
                x<24f+2*bw -> { selected.clear(); toast="حروف پاک شدند" }
                else -> {
                    val word=selected.joinToString(""){chars[it].toString()}
                    if(word in s.answers && !found.contains(word)) {
                        found.add(word); selected.clear()
                        if(found.containsAll(s.answers)) {
                            coins+=20
                            if(level<49) {
                                level++
                                toast="آفرین! مرحله کامل شد"
                            } else {
                                finished=true
                                toast="تبریک! بازی را تمام کردی"
                            }
                            found.clear()
                        } else toast="درست بود!"
                        save()
                    } else { toast=if(word.isEmpty()) "اول حروف را انتخاب کن" else "این جواب در این مرحله نیست"; selected.clear() }
                }
            }
            toastUntil=System.currentTimeMillis()+1400; invalidate(); return true
        }
        return true
    }
    private fun save(){ prefs.edit().putInt("level",level).putInt("coins",coins).putStringSet("found_$level",found.toSet()).putBoolean("finished",finished).apply() }
    private fun makeStages():List<Stage> {
        val raw = listOf(
            "بابا|بابا،باب،با",
            "آباد|آباد،باد،آب",
            "مادر|مادر،مار،دار",
            "کتاب|کتاب،تاب،بات",
            "باران|باران،بار،ران",
            "دوست|دوست،سود،دست",
            "مداد|مداد،داد،دام",
            "پرنده|پرنده،پر،در",
            "بهار|بهار،بار،راه",
            "دریا|دریا،یار،دار",
            "خانه|خانه،خان،نخ",
            "گلستان|گلستان،گل،سنگ",
            "ستاره|ستاره،سر،راه",
            "مدرسه|مدرسه،درس،رسم",
            "آسمان|آسمان،مان،نام",
            "پرواز|پرواز،راز،روز",
            "شادی|شادی،شاد،یاد",
            "کتابخانه|کتابخانه،خانه،کتاب",
            "دوستی|دوستی،دوست،سود",
            "زندگی|زندگی،زند،گی",
            "فرهنگ|فرهنگ،فر،رنگ",
            "دانش|دانش،دان،شد",
            "خورشید|خورشید،شیر،خیر",
            "باریک|باریک،بار،یار",
            "شکوفه|شکوفه،کوفه،کف",
            "پرستو|پرستو،پر،تور",
            "آرامش|آرامش،رام،شام",
            "مهربان|مهربان،مهر،بان",
            "آواز|آواز،واز،آوا",
            "گلدان|گلدان،گل،دال",
            "سپیده|سپیده،سپه،دیه",
            "آفتاب|آفتاب،تاب،آفت",
            "دلاور|دلاور،دل،دور",
            "پاییز|پاییز،پای،زیپ",
            "زمستان|زمستان،زمان،مان",
            "بهترین|بهترین،بهتر،ترین",
            "پرشور|پرشور،شور،پر",
            "اندیشه|اندیشه،اند،دیش",
            "ستایش|ستایش،سایش،ایش",
            "آفرین|آفرین،فر،نیر",
            "همراه|همراه،راه،ماه",
            "خاطره|خاطره،خاطر،راه",
            "توانا|توانا،توان،تا",
            "پیشرفت|پیشرفت،پیش،رفت",
            "امیدوار|امیدوار،امید،یار",
            "آگاهی|آگاهی،آگاه،گاه",
            "پویایی|پویایی،پویا،یای",
            "درخشان|درخشان،رخ،شان",
            "ماندگار|ماندگار،مان،دار",
            "کلمهباز|کلمه،باز،کلام"
        )
        val ranks=listOf("آسان","نسبتاً آسان","متوسط","سخت","استاد")
        return raw.mapIndexed { i,line ->
            val parts=line.split("|")
            Stage(parts[0],parts[1].split("،"),ranks[(i/10).coerceIn(0,4)])
        }
    }
}
