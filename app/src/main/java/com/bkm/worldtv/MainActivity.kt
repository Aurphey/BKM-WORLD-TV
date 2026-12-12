package com.bkm.worldtv

import android.app.Activity
import android.os.Bundle
import android.graphics.Color
import android.graphics.Typeface
import android.graphics.drawable.GradientDrawable
import android.view.Gravity
import android.view.View
import android.widget.*
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.auth.FirebaseAuth

class MainActivity : Activity() {

    private val navy = Color.rgb(7, 22, 45)
    private val panel = Color.rgb(16, 39, 70)
    private val gold = Color.rgb(218, 181, 105)
    private val white = Color.WHITE
    private val muted = Color.rgb(180, 194, 214)

    private var currentPage = "home"

    private val regions = listOf(
        "Afrique", "Europe", "Asie",
        "Amériques", "Océanie", "Moyen-Orient"
    )

    private fun dp(v: Int) =
        (v * resources.displayMetrics.density).toInt()

    private fun makeText(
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

    private fun makeCard(): LinearLayout {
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

    private fun space(parent: LinearLayout, height: Int) {
        parent.addView(
            View(this),
            LinearLayout.LayoutParams(1, dp(height))
        )
    }

    private fun section(parent: LinearLayout, title: String) {
        parent.addView(makeText(title, 19f, gold, true))
        space(parent, 12)
    }

    private fun actionButton(
        parent: LinearLayout,
        label: String,
        action: () -> Unit
    ) {
        val button = Button(this).apply {
            text = label
            setTextColor(navy)
            setBackgroundColor(gold)
            textSize = 14f
            setOnClickListener { action() }
        }
        parent.addView(button)
    }

    private fun regionCard(
        parent: LinearLayout,
        region: String
    ) {
        val item = makeCard()
        val row = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
        }

        row.addView(
            makeText("🌍  $region", 16f, white, true),
            LinearLayout.LayoutParams(0, -2, 1f)
        )
        row.addView(makeText("›", 25f, gold, true))

        item.addView(row)
        item.setOnClickListener { showRegion(region) }

        val params = LinearLayout.LayoutParams(-1, -2)
        params.bottomMargin = dp(9)
        parent.addView(item, params)
    }

    private fun emptyCatalogue(parent: LinearLayout) {
        val empty = makeCard()
        empty.gravity = Gravity.CENTER

        empty.addView(makeText("📺", 36f, gold))
        space(empty, 10)
        empty.addView(
            makeText("Aucune chaîne disponible", 17f, white, true)
        )
        space(empty, 8)
        empty.addView(
            makeText(
                "Les chaînes seront ajoutées après vérification " +
                    "de leurs autorisations de diffusion.",
                13f,
                muted
            )
        )
        parent.addView(empty)
    }


    private fun loadChannels(
        parent: LinearLayout,
        region: String? = null
    ) {
        val status = makeText("Chargement des chaînes...", 14f, muted)
        parent.addView(status)

        var query = FirebaseFirestore.getInstance()
            .collection("channels")
            .whereEqualTo("published", true)

        if (region != null) {
            query = query.whereEqualTo("region", region)
        }

        query.get()
            .addOnSuccessListener { snapshot ->
                parent.removeView(status)

                if (snapshot.isEmpty) {
                    emptyCatalogue(parent)
                } else {
                    snapshot.documents.forEach { document ->
                        val card = makeCard()
                        val name = document.getString("name")
                            ?: "Chaîne sans nom"
                        val description = document.getString("description")
                            ?: "Aucune description"

                        card.addView(makeText(name, 17f, gold, true))
                        space(card, 8)
                        card.addView(makeText(description, 13f, muted))

                        val params = LinearLayout.LayoutParams(-1, -2)
                        params.bottomMargin = dp(10)
                        parent.addView(card, params)
                    }
                }
            }
            .addOnFailureListener {
                parent.removeView(status)
                parent.addView(
                    makeText(
                        "Erreur de chargement. Vérifiez votre connexion Internet.",
                        14f,
                        muted
                    )
                )
            }
    }

    private fun createPage(title: String): LinearLayout {
        val content = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(dp(20), dp(24), dp(20), dp(30))
            setBackgroundColor(navy)
        }

        val header = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
        }

        header.addView(
            makeText("BKM WORLD TV", 21f, gold, true),
            LinearLayout.LayoutParams(0, -2, 1f)
        )
        header.addView(makeText("✦ PREMIUM", 12f, gold, true))

        content.addView(header)
        space(content, 25)

        if (title.isNotEmpty()) {
            content.addView(makeText(title, 23f, white, true))
            space(content, 16)
        }

        if (currentPage != "home") {
            actionButton(content, "‹  RETOUR À L'ACCUEIL") {
                showHome()
            }
            space(content, 22)
        }

        return content
    }

    private fun display(content: LinearLayout) {
        val scroll = ScrollView(this).apply {
            setBackgroundColor(navy)
            addView(content)
        }
        setContentView(scroll)
    }


    private fun showAdminLogin() {
        currentPage = "admin-login"
        val content = createPage("Espace administrateur")

        content.addView(
            makeText("Connectez-vous avec votre compte Firebase.", 14f, muted)
        )
        space(content, 18)

        val email = EditText(this).apply {
            hint = "Adresse e-mail"
            inputType = android.text.InputType.TYPE_CLASS_TEXT or
                android.text.InputType.TYPE_TEXT_VARIATION_EMAIL_ADDRESS
            setTextColor(white)
            setHintTextColor(muted)
        }

        val password = EditText(this).apply {
            hint = "Mot de passe"
            inputType = android.text.InputType.TYPE_CLASS_TEXT or
                android.text.InputType.TYPE_TEXT_VARIATION_PASSWORD
            setTextColor(white)
            setHintTextColor(muted)
        }

        content.addView(email)
        space(content, 10)
        content.addView(password)
        space(content, 18)

        actionButton(content, "SE CONNECTER") {
            val address = email.text.toString().trim()
            val secret = password.text.toString()

            if (address.isEmpty() || secret.isEmpty()) {
                Toast.makeText(
                    this,
                    "Saisissez votre e-mail et votre mot de passe.",
                    Toast.LENGTH_LONG
                ).show()
            } else {
                FirebaseAuth.getInstance()
                    .signInWithEmailAndPassword(address, secret)
                    .addOnSuccessListener {
                        FirebaseAuth.getInstance().currentUser
                            ?.getIdToken(true)
                            ?.addOnSuccessListener { token ->
                                if (token.claims["admin"] == true) {
                                    showAdminDashboard()
                                } else {
                                    FirebaseAuth.getInstance().signOut()
                                    Toast.makeText(
                                        this,
                                        "Accès refusé : rôle administrateur absent.",
                                        Toast.LENGTH_LONG
                                    ).show()
                                }
                            }
                            ?.addOnFailureListener {
                                FirebaseAuth.getInstance().signOut()
                                Toast.makeText(
                                    this,
                                    "Vérification administrateur impossible.",
                                    Toast.LENGTH_LONG
                                ).show()
                            }
                    }
                    .addOnFailureListener {
                        Toast.makeText(
                            this,
                            "Connexion refusée. Vérifiez vos identifiants.",
                            Toast.LENGTH_LONG
                        ).show()
                    }
            }
        }

        display(content)
    }

    private fun showAdminDashboard() {
        currentPage = "admin"
        val content = createPage("Tableau de bord")

        content.addView(
            makeText(
                "Identité vérifiée : accès administrateur autorisé.",
                15f,
                gold,
                true
            )
        )
        space(content, 18)

        content.addView(
            makeText(
                "La gestion des chaînes sera ajoutée dans la prochaine étape.",
                14f,
                muted
            )
        )
        space(content, 20)

        actionButton(content, "SE DÉCONNECTER") {
            FirebaseAuth.getInstance().signOut()
            showHome()
        }

        display(content)
    }

    private fun showHome() {
        currentPage = "home"
        val content = createPage("")

        val hero = makeCard()
        hero.addView(makeText("WORLD ENTERTAINMENT", 12f, gold, true))
        space(hero, 14)
        hero.addView(makeText("THE WORLD IS ON TV", 27f, white, true))
        space(hero, 10)
        hero.addView(
            makeText(
                "Votre télévision, partout dans le monde.",
                14f,
                muted
            )
        )
        space(hero, 18)

        actionButton(hero, "DÉCOUVRIR LES CHAÎNES") {
            showCatalogue()
        }

        content.addView(hero)
        space(content, 14)
        actionButton(content, "ESPACE ADMINISTRATEUR") {
            showAdminLogin()
        }
        space(content, 30)
        section(content, "Explorer le monde")

        regions.forEach { region ->
            regionCard(content, region)
        }

        space(content, 22)
        section(content, "Chaînes internationales")
        emptyCatalogue(content)

        space(content, 30)
        val footer = makeText(
            "BKM WORLD TV © 2026 • PREMIUM EDITION",
            11f,
            muted
        )
        footer.gravity = Gravity.CENTER
        content.addView(footer)

        display(content)
    }

    private fun showCatalogue() {
        currentPage = "catalogue"
        val content = createPage("Catalogue international")

        content.addView(
            makeText(
                "Choisissez une région pour explorer les chaînes.",
                14f,
                muted
            )
        )
        space(content, 22)
        section(content, "Toutes les régions")

        regions.forEach { region ->
            regionCard(content, region)
        }

        space(content, 18)
        section(content, "Disponibilité")
        loadChannels(content)

        display(content)
    }

    private fun showRegion(region: String) {
        currentPage = "region"
        val content = createPage(region)

        content.addView(
            makeText(
                "Explorez les chaînes disponibles dans cette région.",
                14f,
                muted
            )
        )
        space(content, 22)
        section(content, "Chaînes de $region")
        loadChannels(content, region)

        space(content, 18)
        content.addView(
            makeText(
                "Le catalogue sera alimenté progressivement avec " +
                    "des chaînes dont les droits de diffusion auront été vérifiés.",
                13f,
                muted
            )
        )

        display(content)
    }

    @Suppress("DEPRECATION")
    override fun onBackPressed() {
        if (currentPage != "home") {
            showHome()
        } else {
            super.onBackPressed()
        }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        window.statusBarColor = navy
        window.navigationBarColor = navy

        showHome()
    }
}
