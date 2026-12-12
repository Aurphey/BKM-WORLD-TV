package com.bkm.worldtv

import android.app.Activity
import android.os.Bundle
import android.graphics.Color
import android.graphics.Typeface
import android.graphics.drawable.GradientDrawable
import android.view.Gravity
import android.widget.*

class MainActivity : Activity() {

    private val navy = Color.rgb(7, 22, 45)
    private val panel = Color.rgb(16, 39, 70)
    private val gold = Color.rgb(218, 181, 105)
    private val white = Color.WHITE
    private val muted = Color.rgb(180, 194, 214)

    private fun dp(value: Int): Int =
        (value * resources.displayMetrics.density).toInt()

    private fun text(
        value: String,
        size: Float,
        color: Int,
        bold: Boolean = false
    ): TextView {
        return TextView(this).apply {
            text = value
            textSize = size
            setTextColor(color)
            if (bold) setTypeface(null, Typeface.BOLD)
        }
    }

    private fun card(): LinearLayout {
        return LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(dp(16), dp(16), dp(16), dp(16))
            background = GradientDrawable().apply {
                setColor(panel)
                cornerRadius = dp(16).toFloat()
                setStroke(dp(1), Color.rgb(65, 83, 111))
            }
        }
    }

    private fun addSpace(parent: LinearLayout, height: Int) {
        parent.addView(android.view.View(this), 
            LinearLayout.LayoutParams(1, dp(height)))
    }

    private fun section(parent: LinearLayout, title: String) {
        val heading = text(title, 19f, gold, true)
        parent.addView(heading)
        addSpace(parent, 12)
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        window.statusBarColor = navy
        window.navigationBarColor = navy

        val root = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setBackgroundColor(navy)
        }

        val scroll = ScrollView(this)
        val content = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(dp(20), dp(24), dp(20), dp(30))
        }

        // En-tête
        val header = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
        }

        val brand = text("BKM WORLD TV", 23f, gold, true)
        header.addView(brand,
            LinearLayout.LayoutParams(0, -2, 1f))

        val premium = text("✦ PREMIUM", 12f, gold, true)
        header.addView(premium)
        content.addView(header)

        addSpace(content, 28)

        // Bannière principale
        val hero = card()

        hero.addView(text("WORLD ENTERTAINMENT", 12f, gold, true))
        addSpace(hero, 14)
        hero.addView(text("THE WORLD IS ON TV", 27f, white, true))
        addSpace(hero, 10)
        hero.addView(text(
            "Votre télévision, partout dans le monde.",
            14f, muted
        ))
        addSpace(hero, 18)

        val live = Button(this).apply {
            text = "DÉCOUVRIR LES CHAÎNES"
            setTextColor(navy)
            setBackgroundColor(gold)
            setOnClickListener {
                Toast.makeText(
                    this@MainActivity,
                    "Le catalogue international arrive.",
                    Toast.LENGTH_SHORT
                ).show()
            }
        }
        hero.addView(live)
        content.addView(hero)

        addSpace(content, 30)

        // Régions du monde
        section(content, "Explorer le monde")

        val regions = listOf(
            "Afrique", "Europe", "Asie",
            "Amériques", "Océanie", "Moyen-Orient"
        )

        regions.forEach { region ->
            val regionCard = card()
            val row = LinearLayout(this).apply {
                orientation = LinearLayout.HORIZONTAL
                gravity = Gravity.CENTER_VERTICAL
            }

            row.addView(text("🌍  $region", 16f, white, true),
                LinearLayout.LayoutParams(0, -2, 1f))

            row.addView(text("›", 25f, gold, true))
            regionCard.addView(row)

            regionCard.setOnClickListener {
                Toast.makeText(
                    this,
                    "$region : catalogue en préparation",
                    Toast.LENGTH_SHORT
                ).show()
            }

            val params = LinearLayout.LayoutParams(-1, -2)
            params.bottomMargin = dp(9)
            content.addView(regionCard, params)
        }

        addSpace(content, 22)

        // Catalogue
        section(content, "Chaînes internationales")

        val empty = card()
        empty.gravity = Gravity.CENTER
        empty.addView(text("📺", 36f, gold))
        addSpace(empty, 10)
        empty.addView(text(
            "Votre catalogue mondial arrive",
            17f, white, true
        ))
        addSpace(empty, 8)
        empty.addView(text(
            "Les chaînes seront ajoutées après vérification " +
            "de leurs autorisations de diffusion.",
            13f, muted
        ))
        content.addView(empty)

        addSpace(content, 30)

        val footer = text(
            "BKM WORLD TV © 2026  •  PREMIUM EDITION",
            11f, muted
        )
        footer.gravity = Gravity.CENTER
        content.addView(footer)

        scroll.addView(content)
        root.addView(scroll)
        setContentView(root)
    }
}
