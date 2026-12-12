package com.bkm.worldtv

import android.app.Activity
import android.os.Bundle
import android.graphics.Color
import android.view.Gravity
import android.widget.*

class MainActivity : Activity() {

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        window.statusBarColor = Color.rgb(12, 43, 82)

        val root = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            gravity = Gravity.CENTER
            setPadding(28, 35, 28, 35)
            setBackgroundColor(Color.rgb(239, 246, 255))
        }

        val title = TextView(this).apply {
            text = "BKM WORLD TV"
            textSize = 32f
            setTextColor(Color.rgb(12, 43, 82))
            gravity = Gravity.CENTER
        }

        val subtitle = TextView(this).apply {
            text = "WORLD ENTERTAINMENT"
            textSize = 14f
            setTextColor(Color.rgb(40, 110, 180))
            gravity = Gravity.CENTER
        }

        val welcome = TextView(this).apply {
            text = "\nBienvenue dans votre télévision mondiale !"
            textSize = 17f
            setTextColor(Color.DKGRAY)
            gravity = Gravity.CENTER
        }

        val code = EditText(this).apply {
            hint = "Entrez votre code d'activation"
            textSize = 16f
            setSingleLine(true)
        }

        val activate = Button(this).apply {
            text = "ACTIVER MON ACCÈS"
            setTextColor(Color.WHITE)
            setBackgroundColor(Color.rgb(20, 91, 170))
            setOnClickListener {
                Toast.makeText(
                    this@MainActivity,
                    "Le système d'activation sera connecté au serveur.",
                    Toast.LENGTH_LONG
                ).show()
            }
        }

        val footer = TextView(this).apply {
            text = "\nBKM WORLD TV © 2026"
            textSize = 12f
            gravity = Gravity.CENTER
            setTextColor(Color.GRAY)
        }

        root.addView(title)
        root.addView(subtitle)
        root.addView(welcome)
        root.addView(code)
        root.addView(activate)
        root.addView(footer)

        setContentView(root)
    }
}
