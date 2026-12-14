package com.bkm.worldtv

import android.app.Activity
import android.content.Intent
import android.os.Bundle
import androidx.media3.ui.PlayerView
import androidx.media3.exoplayer.ExoPlayer
import androidx.media3.common.MediaItem
import android.net.Uri
import android.graphics.Color
import android.graphics.BitmapFactory
import android.os.Handler
import android.os.Looper
import java.net.HttpURLConnection
import java.net.URL
import java.util.concurrent.Executors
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
    private var player: ExoPlayer? = null

    private val logoExecutor = Executors.newFixedThreadPool(3)
    private val mainHandler = Handler(Looper.getMainLooper())

    private fun loadLogo(imageView: ImageView, logoUrl: String) {
        imageView.tag = logoUrl

        if (!logoUrl.startsWith("https://")) {
            return
        }

        logoExecutor.execute {
            var connection: HttpURLConnection? = null

            try {
                connection = URL(logoUrl).openConnection() as HttpURLConnection
                connection.connectTimeout = 5000
                connection.readTimeout = 5000
                connection.instanceFollowRedirects = false
                connection.connect()

                val size = connection.contentLength

                if (connection.responseCode == HttpURLConnection.HTTP_OK &&
                    (size <= 0 || size <= 3 * 1024 * 1024)
                ) {
                    val bitmap = connection.inputStream.use { input ->
                        val output = java.io.ByteArrayOutputStream()
                        val buffer = ByteArray(8192)
                        var total = 0

                        while (true) {
                            val count = input.read(buffer)
                            if (count == -1) break

                            total += count
                            if (total > 3 * 1024 * 1024) {
                                throw IllegalStateException("Logo trop volumineux")
                            }

                            output.write(buffer, 0, count)
                        }

                        val bytes = output.toByteArray()

                        val bounds = BitmapFactory.Options().apply {
                            inJustDecodeBounds = true
                        }
                        BitmapFactory.decodeByteArray(
                            bytes, 0, bytes.size, bounds
                        )

                        if (bounds.outWidth <= 0 || bounds.outHeight <= 0) {
                            null
                        } else {
                            var sampleSize = 1

                            while (
                                bounds.outWidth / sampleSize > 1024 ||
                                bounds.outHeight / sampleSize > 1024
                            ) {
                                sampleSize *= 2
                            }

                            val options = BitmapFactory.Options().apply {
                                inSampleSize = sampleSize
                            }

                            BitmapFactory.decodeByteArray(
                                bytes, 0, bytes.size, options
                            )
                        }
                    }

                    if (bitmap != null) {
                        mainHandler.post {
                            if (imageView.tag == logoUrl) {
                                imageView.setImageBitmap(bitmap)
                            }
                        }
                    }
                }
            } catch (_: Exception) {
                // Le logo reste masqué si le téléchargement échoue.
            } finally {
                connection?.disconnect()
            }
        }
    }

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

                val documents = snapshot.documents

                if (documents.isEmpty()) {
                    emptyCatalogue(parent)
                    return@addOnSuccessListener
                }

                val search = EditText(this).apply {
                    hint = "Rechercher une chaîne..."
                    setTextColor(white)
                    setHintTextColor(muted)
                    textSize = 15f
                    setSingleLine(true)
                    setPadding(dp(14), dp(12), dp(14), dp(12))
                    background = GradientDrawable().apply {
                        setColor(panel)
                        cornerRadius = dp(12).toFloat()
                        setStroke(dp(1), Color.rgb(65, 83, 111))
                    }
                }

                parent.addView(
                    search,
                    LinearLayout.LayoutParams(-1, -2).apply {
                        bottomMargin = dp(12)
                    }
                )

                val regionOptions = listOf("Toutes les régions") +
                    documents.mapNotNull { it.getString("region") }
                        .filter { it.isNotBlank() }
                        .distinct()
                        .sorted()

                val regionFilter = Spinner(this)
                val adapter = ArrayAdapter(
                    this,
                    android.R.layout.simple_spinner_item,
                    regionOptions
                )
                adapter.setDropDownViewResource(
                    android.R.layout.simple_spinner_dropdown_item
                )
                regionFilter.adapter = adapter

                if (region != null && regionOptions.contains(region)) {
                    regionFilter.setSelection(regionOptions.indexOf(region))
                }

                parent.addView(
                    regionFilter,
                    LinearLayout.LayoutParams(-1, dp(48)).apply {
                        bottomMargin = dp(16)
                    }
                )

                val gridContainer = LinearLayout(this).apply {
                    orientation = LinearLayout.VERTICAL
                }
                parent.addView(gridContainer)

                val columns = when {
                    resources.configuration.screenWidthDp >= 900 -> 4
                    resources.configuration.screenWidthDp >= 600 -> 3
                    else -> 2
                }

                fun renderChannels() {
                    gridContainer.removeAllViews()

                    val term = search.text.toString().trim()
                        .lowercase()

                    val selectedRegion =
                        regionOptions[regionFilter.selectedItemPosition]

                    val filtered = documents.filter { document ->
                        val name = document.getString("name") ?: ""
                        val description =
                            document.getString("description") ?: ""
                        val documentRegion =
                            document.getString("region") ?: ""

                        val matchesSearch =
                            term.isEmpty() ||
                            name.lowercase().contains(term) ||
                            description.lowercase().contains(term)

                        val matchesRegion =
                            selectedRegion == "Toutes les régions" ||
                            documentRegion == selectedRegion

                        matchesSearch && matchesRegion
                    }

                    if (filtered.isEmpty()) {
                        gridContainer.addView(
                            makeText(
                                "Aucune chaîne ne correspond à votre recherche.",
                                14f,
                                muted
                            )
                        )
                        return
                    }

                    filtered.chunked(columns).forEach { group ->
                        val row = LinearLayout(this).apply {
                            orientation = LinearLayout.HORIZONTAL
                            gravity = Gravity.TOP
                        }

                        group.forEach { document ->
                            val name = document.getString("name")
                                ?: "Chaîne sans nom"
                            val description =
                                document.getString("description")
                                    ?: "Aucune description"
                            val channelRegion =
                                document.getString("region") ?: "International"
                            val logoUrl =
                                document.getString("logoUrl") ?: ""

                            val card = makeCard().apply {
                                setPadding(
                                    dp(10), dp(12), dp(10), dp(12)
                                )
                                isClickable = true
                                isFocusable = true
                                isFocusableInTouchMode = true

                                setOnFocusChangeListener { _, focused ->
                                    background = GradientDrawable().apply {
                                        setColor(panel)
                                        cornerRadius = dp(16).toFloat()
                                        setStroke(
                                            dp(if (focused) 2 else 1),
                                            if (focused) gold
                                            else Color.rgb(65, 83, 111)
                                        )
                                    }
                                }
                            }

                            val logo = ImageView(this).apply {
                                layoutParams = LinearLayout.LayoutParams(
                                    -1, dp(92)
                                )
                                scaleType = ImageView.ScaleType.FIT_CENTER
                                adjustViewBounds = true
                                contentDescription = "Logo de $name"
                            }

                            card.addView(logo)

                            if (logoUrl.isNotBlank()) {
                                loadLogo(logo, logoUrl)
                            }

                            space(card, 8)
                            card.addView(
                                makeText(name, 15f, gold, true)
                            )
                            space(card, 5)
                            card.addView(
                                makeText(channelRegion, 11f, gold)
                            )
                            space(card, 5)
                            card.addView(
                                makeText(description, 12f, muted)
                            )

                            card.setOnClickListener {
                                val streamUrl =
                                    document.getString("streamUrl") ?: ""
                                val officialUrl =
                                    document.getString("officialUrl") ?: ""

                                if (streamUrl.startsWith("https://")) {
                                    showPlayer(name, streamUrl)
                                } else {
                                    val uri = Uri.parse(officialUrl.trim())

                                    if (uri.scheme == "https" &&
                                        !uri.host.isNullOrBlank()
                                    ) {
                                        openOfficialPlatform(name, officialUrl)
                                    } else {
                                        Toast.makeText(
                                            this,
                                            "Flux ou plateforme officielle indisponible.",
                                            Toast.LENGTH_LONG
                                        ).show()
                                    }
                                }
                            }

                            row.addView(
                                card,
                                LinearLayout.LayoutParams(
                                    0, -2, 1f
                                ).apply {
                                    setMargins(
                                        dp(5), dp(4), dp(5), dp(10)
                                    )
                                }
                            )
                        }

                        repeat(columns - group.size) {
                            row.addView(
                                View(this),
                                LinearLayout.LayoutParams(0, 1, 1f)
                            )
                        }

                        gridContainer.addView(
                            row,
                            LinearLayout.LayoutParams(-1, -2)
                        )
                    }
                }

                search.addTextChangedListener(
                    object : android.text.TextWatcher {
                        override fun beforeTextChanged(
                            text: CharSequence?,
                            start: Int,
                            count: Int,
                            after: Int
                        ) {}

                        override fun onTextChanged(
                            text: CharSequence?,
                            start: Int,
                            before: Int,
                            count: Int
                        ) {
                            renderChannels()
                        }

                        override fun afterTextChanged(
                            text: android.text.Editable?
                        ) {}
                    }
                )

                regionFilter.onItemSelectedListener =
                    object : android.widget.AdapterView.OnItemSelectedListener {
                        override fun onItemSelected(
                            parentView: android.widget.AdapterView<*>?,
                            view: View?,
                            position: Int,
                            id: Long
                        ) {
                            renderChannels()
                        }

                        override fun onNothingSelected(
                            parentView: android.widget.AdapterView<*>?
                        ) {}
                    }

                renderChannels()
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


    private fun releasePlayer() {
        player?.release()
        player = null
    }

    private fun openOfficialPlatform(channelName: String, officialUrl: String) {
        val uri = Uri.parse(officialUrl.trim())

        if (uri.scheme != "https" || uri.host.isNullOrBlank()) {
            Toast.makeText(
                this,
                "Adresse officielle HTTPS indisponible.",
                Toast.LENGTH_LONG
            ).show()
            return
        }

        try {
            startActivity(Intent(Intent.ACTION_VIEW, uri))
        } catch (_: android.content.ActivityNotFoundException) {
            Toast.makeText(
                this,
                "Aucun navigateur disponible.",
                Toast.LENGTH_LONG
            ).show()
        }
    }

    private fun showPlayer(channelName: String, streamUrl: String) {
        releasePlayer()
        currentPage = "player"

        val content = createPage("Lecture TV")

        content.addView(
            makeText(channelName, 19f, gold, true)
        )
        space(content, 14)

        val videoView = PlayerView(this).apply {
            useController = true
            setBackgroundColor(Color.BLACK)
        }

        content.addView(
            videoView,
            LinearLayout.LayoutParams(-1, dp(230))
        )

        space(content, 18)

        actionButton(content, "RETOUR AU CATALOGUE") {
            releasePlayer()
            showCatalogue()
        }

        display(content)

        try {
            player = ExoPlayer.Builder(this).build()
            videoView.player = player

            player?.setMediaItem(
                MediaItem.fromUri(Uri.parse(streamUrl))
            )
            player?.prepare()
            player?.playWhenReady = true

        } catch (e: Exception) {
            releasePlayer()
            Toast.makeText(
                this,
                "Impossible de démarrer la lecture.",
                Toast.LENGTH_LONG
            ).show()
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
        if (currentPage != "player") {
            releasePlayer()
        }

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
        val content = createPage("Gestion des chaînes TV")

        content.addView(
            makeText(
                "Espace sécurisé : administration du catalogue.",
                14f, gold, true
            )
        )
        space(content, 16)

        actionButton(content, "+ AJOUTER UNE CHAÎNE") {
            showChannelForm()
        }
        space(content, 20)

        section(content, "Chaînes enregistrées")
        loadAdminChannels(content)

        space(content, 20)
        actionButton(content, "SE DÉCONNECTER") {
            FirebaseAuth.getInstance().signOut()
            showHome()
        }

        display(content)
    }

    private fun loadAdminChannels(parent: LinearLayout) {
        val status = makeText("Chargement des chaînes...", 14f, muted)
        parent.addView(status)

        FirebaseFirestore.getInstance()
            .collection("channels")
            .get()
            .addOnSuccessListener { snapshot ->
                parent.removeView(status)

                if (snapshot.isEmpty) {
                    parent.addView(
                        makeText("Aucune chaîne enregistrée.", 14f, muted)
                    )
                }

                snapshot.documents.forEach { document ->
                    val card = makeCard()
                    val name = document.getString("name") ?: "Sans nom"
                    val region = document.getString("region") ?: "Non définie"
                    val published = document.getBoolean("published") == true
                    card.addView(makeText(name, 17f, gold, true))
                    space(card, 6)
                    card.addView(
                        makeText(
                            "$region • " +
                                if (published) "PUBLIÉE" else "BROUILLON",
                            13f, muted
                        )
                    )
                    space(card, 12)

                    actionButton(card, "MODIFIER") {
                        showChannelForm(document)
                    }
                    space(card, 6)

                    actionButton(
                        card,
                        if (published) "DÉPUBLIER" else "PUBLIER"
                    ) {
                        val streamUrl =
                            document.getString("streamUrl") ?: ""
                        val officialUrl =
                            document.getString("officialUrl") ?: ""

                        val hasValidStream =
                            Uri.parse(streamUrl.trim()).let {
                                it.scheme == "https" &&
                                    !it.host.isNullOrBlank()
                            }

                        val hasValidOfficialUrl =
                            Uri.parse(officialUrl.trim()).let {
                                it.scheme == "https" &&
                                    !it.host.isNullOrBlank()
                            }

                        if (!published &&
                            !hasValidStream &&
                            !hasValidOfficialUrl
                        ) {
                            Toast.makeText(
                                this,
                                "Ajoutez un flux ou une plateforme officielle HTTPS valide.",
                                Toast.LENGTH_LONG
                            ).show()
                        } else {
                            document.reference
                                .update("published", !published)
                                .addOnSuccessListener {
                                    Toast.makeText(
                                        this,
                                        "Statut mis à jour.",
                                        Toast.LENGTH_SHORT
                                    ).show()
                                    showAdminDashboard()
                                }
                                .addOnFailureListener {
                                    Toast.makeText(
                                        this,
                                        "Modification refusée.",
                                        Toast.LENGTH_LONG
                                    ).show()
                                }
                        }
                    }
                    space(card, 6)

                    actionButton(card, "SUPPRIMER") {
                        android.app.AlertDialog.Builder(this)
                            .setTitle("Supprimer cette chaîne ?")
                            .setMessage(
                                "Cette suppression est définitive."
                            )
                            .setNegativeButton("ANNULER", null)
                            .setPositiveButton("SUPPRIMER") { _, _ ->
                                document.reference.delete()
                                    .addOnSuccessListener {
                                        Toast.makeText(
                                            this,
                                            "Chaîne supprimée.",
                                            Toast.LENGTH_SHORT
                                        ).show()
                                        showAdminDashboard()
                                    }
                                    .addOnFailureListener {
                                        Toast.makeText(
                                            this,
                                            "Suppression refusée.",
                                            Toast.LENGTH_LONG
                                        ).show()
                                    }
                            }
                            .show()
                    }

                    space(parent, 12)
                    parent.addView(card)
                }
            }
            .addOnFailureListener {
                parent.removeView(status)
                parent.addView(
                    makeText(
                        "Impossible de charger les chaînes. Vérifiez les droits Firebase.",
                        14f, muted
                    )
                )
            }
    }

    private fun showChannelForm(
        document: com.google.firebase.firestore.DocumentSnapshot? = null
    ) {
        currentPage = "admin-form"
        val editing = document != null
        val content = createPage(
            if (editing) "Modifier une chaîne" else "Ajouter une chaîne"
        )

        fun inputField(
            hintText: String,
            value: String,
            type: Int = android.text.InputType.TYPE_CLASS_TEXT
        ): EditText {
            return EditText(this).apply {
                hint = hintText
                setText(value)
                setTextColor(white)
                setHintTextColor(muted)
                inputType = type
            }
        }

        val name = inputField(
            "Nom de la chaîne",
            document?.getString("name") ?: ""
        )
        val description = inputField(
            "Description",
            document?.getString("description") ?: ""
        )
        val logo = inputField(
            "URL du logo (facultative)",
            document?.getString("logoUrl") ?: "",
            android.text.InputType.TYPE_CLASS_TEXT or
                android.text.InputType.TYPE_TEXT_VARIATION_URI
        )
        val stream = inputField(
            "URL du flux autorisé",
            document?.getString("streamUrl") ?: "",
            android.text.InputType.TYPE_CLASS_TEXT or
                android.text.InputType.TYPE_TEXT_VARIATION_URI
        )

        val official = inputField(
            "URL de la plateforme officielle (facultative)",
            document?.getString("officialUrl") ?: "",
            android.text.InputType.TYPE_CLASS_TEXT or
                android.text.InputType.TYPE_TEXT_VARIATION_URI
        )

        content.addView(name)
        space(content, 10)
        content.addView(description)
        space(content, 10)

        val regionSpinner = Spinner(this)
        val adapter = ArrayAdapter(
            this,
            android.R.layout.simple_spinner_item,
            regions
        )
        adapter.setDropDownViewResource(
            android.R.layout.simple_spinner_dropdown_item
        )
        regionSpinner.adapter = adapter

        val oldRegion = document?.getString("region")
        val selectedRegion = regions.indexOf(oldRegion)
        if (selectedRegion >= 0) {
            regionSpinner.setSelection(selectedRegion)
        }

        content.addView(
            makeText("Région", 14f, gold, true)
        )
        content.addView(regionSpinner)
        space(content, 10)
        content.addView(logo)
        space(content, 10)
        content.addView(stream)
        space(content, 10)
        content.addView(official)
        space(content, 18)

        actionButton(content, "ENREGISTRER") {
            val channelName = name.text.toString().trim()
            val channelDescription =
                description.text.toString().trim()
            val logoUrl = logo.text.toString().trim()
            val streamUrl = stream.text.toString().trim()
            val officialUrl = official.text.toString().trim()
            val region = regionSpinner.selectedItem.toString()

            if (channelName.isEmpty()) {
                Toast.makeText(
                    this,
                    "Le nom de la chaîne est obligatoire.",
                    Toast.LENGTH_LONG
                ).show()
            } else {
                val data = hashMapOf<String, Any>(
                    "name" to channelName,
                    "description" to channelDescription,
                    "region" to region,
                    "logoUrl" to logoUrl,
                    "streamUrl" to streamUrl,
                    "officialUrl" to officialUrl,
                    "published" to (
                        document?.getBoolean("published") ?: false
                    )
                )

                val onSaved = {
                    Toast.makeText(
                        this,
                        "Chaîne enregistrée.",
                        Toast.LENGTH_SHORT
                    ).show()
                    showAdminDashboard()
                }

                val onFailed = {
                    Toast.makeText(
                        this,
                        "Enregistrement refusé. Vérifiez votre connexion et vos droits.",
                        Toast.LENGTH_LONG
                    ).show()
                }

                if (document != null) {
                    document.reference.update(data)
                        .addOnSuccessListener { onSaved() }
                        .addOnFailureListener { onFailed() }
                } else {
                    FirebaseFirestore.getInstance()
                        .collection("channels")
                        .add(data)
                        .addOnSuccessListener { onSaved() }
                        .addOnFailureListener { onFailed() }
                }
            }
        }

        display(content)
    }

    private fun showHome() {
        currentPage = "home"
        val content = createPage("")

        val hero = makeCard().apply {
            gravity = Gravity.CENTER
            setPadding(dp(22), dp(28), dp(22), dp(28))
        }

        val logo = ImageView(this).apply {
            setImageResource(R.drawable.bkm_logo)
            adjustViewBounds = true
            scaleType = ImageView.ScaleType.FIT_CENTER
        }
        hero.addView(
            logo,
            LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT,
                dp(260)
            )
        )
        space(hero, 16)

        hero.addView(
            makeText(
                "Votre télévision, partout dans le monde.",
                14f,
                muted
            )
        )
        space(hero, 22)

        actionButton(hero, "DÉCOUVRIR LES CHAÎNES") {
            showCatalogue()
        }

        content.addView(hero)
        space(content, 18)

        actionButton(content, "ESPACE ADMINISTRATEUR") {
            showAdminLogin()
        }

        space(content, 26)
        section(content, "✦  EXPLORER LE MONDE")

        regions.forEach { region ->
            regionCard(content, region)
        }

        space(content, 20)
        section(content, "CHAÎNES INTERNATIONALES")
        emptyCatalogue(content)

        space(content, 28)

        val footer = makeText(
            "BKM WORLD TV © 2026 • PREMIUM EDITION",
            11f,
            gold,
            true
        )
        footer.gravity = Gravity.CENTER
        content.addView(footer)

        space(content, 12)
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

    override fun onDestroy() {
        logoExecutor.shutdownNow()
        super.onDestroy()
    }

    override fun onStop() {
        releasePlayer()
        super.onStop()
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
