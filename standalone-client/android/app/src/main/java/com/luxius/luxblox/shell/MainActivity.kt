package com.luxius.luxblox.shell

import android.app.Activity
import android.graphics.Typeface
import android.graphics.drawable.GradientDrawable
import android.os.Bundle
import android.text.InputType
import android.view.Gravity
import android.view.View
import android.widget.Button
import android.widget.EditText
import android.widget.LinearLayout
import android.widget.ScrollView
import android.widget.TextView
import java.util.concurrent.Executors

class MainActivity : Activity() {
    private val worker = Executors.newSingleThreadExecutor()
    private var busy = false
    private var usernameNow = "LuxBlox"
    private val ink = 0xFF393B3D.toInt()
    private val muted = 0xFF73777A.toInt()
    private val page = 0xFFF2F4F5.toInt()
    private val line = 0xFFD8DBDE.toInt()
    private val blue = 0xFF00A2FF.toInt()
    private val white = 0xFFFFFFFF.toInt()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        window.statusBarColor = white
        window.navigationBarColor = white
        @Suppress("DEPRECATION")
        window.decorView.systemUiVisibility = View.SYSTEM_UI_FLAG_LIGHT_STATUS_BAR or View.SYSTEM_UI_FLAG_LIGHT_NAVIGATION_BAR
        showAuth(false)
        worker.execute {
            val result = runCatching { ApiClient.authenticated() }.getOrNull()
            if (result?.ok == true) {
                usernameNow = result.username ?: "LuxBlox"
                runOnUiThread { showHome("Home") }
            }
        }
    }

    private fun dp(value: Int) = (value * resources.displayMetrics.density).toInt()

    private fun rounded(color: Int, radius: Int = 10, stroke: Int? = null): GradientDrawable =
        GradientDrawable().apply {
            setColor(color)
            cornerRadius = dp(radius).toFloat()
            if (stroke != null) setStroke(dp(1), stroke)
        }

    private fun text(value: String, size: Float, color: Int = ink, bold: Boolean = false): TextView =
        TextView(this).apply {
            text = value
            textSize = size
            setTextColor(color)
            typeface = if (bold) Typeface.create("sans-serif", Typeface.BOLD) else Typeface.create("sans-serif", Typeface.NORMAL)
        }

    private fun column(padding: Int = 20): LinearLayout = LinearLayout(this).apply {
        orientation = LinearLayout.VERTICAL
        setPadding(dp(padding), dp(padding), dp(padding), dp(padding))
        setBackgroundColor(page)
    }

    private fun showAuth(register: Boolean) {
        val content = column(22)
        val scroll = ScrollView(this).apply {
            isFillViewport = true
            addView(content)
        }
        setContentView(scroll)

        val brand = text("LuxBlox", 31f, ink, true)
        content.addView(brand, params(-1, -2))
        content.addView(text("Играй, создавай и общайся", 15f, muted), params(-1, -2).withTop(2))
        content.addView(space(28))

        val panel = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(dp(20), dp(20), dp(20), dp(20))
            background = rounded(white, 12)
        }
        content.addView(panel, params(-1, -2))

        val tabs = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            background = rounded(page, 8)
            setPadding(dp(4), dp(4), dp(4), dp(4))
        }
        val loginTab = tab("Войти", !register)
        val signupTab = tab("Регистрация", register)
        tabs.addView(loginTab, LinearLayout.LayoutParams(0, dp(42), 1f))
        tabs.addView(signupTab, LinearLayout.LayoutParams(0, dp(42), 1f))
        panel.addView(tabs, params(-1, -2))
        panel.addView(space(20))
        panel.addView(text(if (register) "Создать аккаунт" else "С возвращением!", 23f, ink, true))
        panel.addView(text(
            if (register) "Придумай имя пользователя и пароль LuxBlox."
            else "Войди, чтобы продолжить.",
            14f, muted
        ), params(-1, -2).withTop(5))

        panel.addView(space(18))
        val username = input("Имя пользователя")
        val password = input("Пароль", true)
        panel.addView(fieldLabel("ИМЯ ПОЛЬЗОВАТЕЛЯ"))
        panel.addView(username, params(-1, 50).withTop(6))
        panel.addView(space(12))
        panel.addView(fieldLabel("ПАРОЛЬ"))
        panel.addView(password, params(-1, 50).withTop(6))

        var confirm: EditText? = null
        if (register) {
            panel.addView(space(12))
            panel.addView(fieldLabel("ПОВТОРИ ПАРОЛЬ"))
            confirm = input("Повтори пароль", true)
            panel.addView(confirm, params(-1, 50).withTop(6))
        }

        val status = text(
            if (register) "Имя: 3–20 символов. Пароль: 8–128 символов."
            else "Используй пароль, созданный именно для LuxBlox.",
            13f, muted
        )
        panel.addView(status, params(-1, -2).withTop(14))

        val primary = button(if (register) "Зарегистрироваться" else "Войти")
        panel.addView(primary, params(-1, 48).withTop(16))
        val secondary = button(if (register) "Уже есть аккаунт? Войти" else "Нет аккаунта? Зарегистрироваться", false)
        panel.addView(secondary, params(-1, 44).withTop(8))

        loginTab.setOnClickListener { if (register) showAuth(false) }
        signupTab.setOnClickListener { if (!register) showAuth(true) }
        secondary.setOnClickListener { showAuth(!register) }

        primary.setOnClickListener {
            val name = username.text.toString().trim()
            val pass = password.text.toString()
            if (name.isBlank() || pass.isBlank()) {
                status.text = "Заполни оба поля."
                return@setOnClickListener
            }
            if (register && pass != confirm?.text?.toString()) {
                status.text = "Пароли не совпадают."
                return@setOnClickListener
            }
            if (register && (name.length !in 3..20 || pass.length !in 8..128)) {
                status.text = "Проверь длину имени (3–20) и пароля (8–128)."
                return@setOnClickListener
            }
            primary.isEnabled = false
            secondary.isEnabled = false
            status.text = "Подключаемся к LuxBlox…"
            worker.execute {
                val result = runCatching {
                    if (register) ApiClient.signup(name, pass) else ApiClient.login(name, pass)
                }.getOrElse { ApiResult(false, "Ошибка сети: ${it.message ?: "попробуй ещё раз"}") }
                runOnUiThread {
                    primary.isEnabled = true
                    secondary.isEnabled = true
                    status.text = result.message
                    if (result.ok) {
                        usernameNow = result.username ?: name
                        showHome("Home")
                    }
                }
            }
        }
    }

    private fun tab(label: String, selected: Boolean) = TextView(this).apply {
        text = label
        gravity = Gravity.CENTER
        textSize = 14f
        setTextColor(if (selected) ink else muted)
        typeface = if (selected) Typeface.DEFAULT_BOLD else Typeface.DEFAULT
        background = if (selected) rounded(white, 7) else rounded(page, 7)
    }

    private fun fieldLabel(label: String) = text(label, 11f, muted, true)

    private fun input(hintText: String, secret: Boolean = false) = EditText(this).apply {
        hint = hintText
        textSize = 15f
        setTextColor(ink)
        setHintTextColor(0xFF92979A.toInt())
        setSingleLine(true)
        setPadding(dp(14), 0, dp(14), 0)
        background = rounded(0xFFF7F8F9.toInt(), 8, line)
        if (secret) inputType = InputType.TYPE_CLASS_TEXT or InputType.TYPE_TEXT_VARIATION_PASSWORD
        else inputType = InputType.TYPE_CLASS_TEXT
    }

    private fun button(label: String, primary: Boolean = true) = Button(this).apply {
        text = label
        isAllCaps = false
        textSize = 15f
        typeface = Typeface.DEFAULT_BOLD
        setTextColor(if (primary) white else blue)
        background = rounded(if (primary) blue else white, 8, if (primary) null else line)
        stateListAnimator = null
    }

    private fun showHome(section: String) {
        val outer = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setBackgroundColor(page)
        }
        val top = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
            setPadding(dp(18), dp(12), dp(18), dp(12))
            setBackgroundColor(white)
        }
        top.addView(text("LuxBlox", 24f, ink, true), LinearLayout.LayoutParams(0, -2, 1f))
        val search = text("⌕", 27f, ink, true).apply { gravity = Gravity.CENTER }
        top.addView(search, params(42, 42))
        outer.addView(top, params(-1, 56))

        val scroll = ScrollView(this)
        val body = column(18)
        scroll.addView(body)
        if (section == "Home") {
            body.addView(text("Главная", 25f, ink, true))
            body.addView(text("Привет, $usernameNow!", 16f, muted), params(-1, -2).withTop(3))
            body.addView(space(18))
            val hero = card()
            hero.addView(text("ТВОЙ МИР LUXBLOX", 11f, blue, true))
            hero.addView(text("Во что сыграем сегодня?", 22f, ink, true), params(-1, -2).withTop(8))
            hero.addView(text("Исследуй игры, находи друзей и создавай собственные миры.", 14f, muted), params(-1, -2).withTop(5))
            hero.addView(button("Открыть каталог"), params(-1, 44).withTop(16))
            body.addView(hero, params(-1, -2))
            body.addView(space(18))
            body.addView(text("Популярное", 20f, ink, true))
            body.addView(text("Игры LuxBlox", 14f, muted), params(-1, -2).withTop(3))
            body.addView(space(10))
            val empty = card()
            empty.gravity = Gravity.CENTER
            empty.addView(text("Пока здесь тихо", 17f, ink, true).apply { gravity = Gravity.CENTER })
            empty.addView(text("Каталог игр появится здесь после подключения игрового API.", 13f, muted).apply {
                gravity = Gravity.CENTER
                setPadding(0, dp(6), 0, 0)
            })
            body.addView(empty, params(-1, 132))
        } else if (section == "More") {
            body.addView(text("Ещё", 25f, ink, true))
            body.addView(text("Аккаунт", 13f, muted), params(-1, -2).withTop(18))
            val account = card()
            account.addView(text(usernameNow, 18f, ink, true))
            account.addView(text("Аккаунт LuxBlox", 13f, muted), params(-1, -2).withTop(3))
            body.addView(account, params(-1, -2).withTop(8))
            body.addView(button("Выйти из аккаунта", false), params(-1, 48).withTop(20).apply {
                // Keep the action visually separated from account details.
            }.also { })
            val logout = body.getChildAt(body.childCount - 1) as Button
            logout.setOnClickListener {
                logout.isEnabled = false
                worker.execute {
                    runCatching { ApiClient.logout() }
                    runOnUiThread {
                        usernameNow = "LuxBlox"
                        showAuth(false)
                    }
                }
            }
        } else {
            body.addView(text(section, 25f, ink, true))
            body.addView(text(sectionDescription(section), 14f, muted), params(-1, -2).withTop(6))
            body.addView(space(18))
            val panel = card()
            panel.gravity = Gravity.CENTER
            panel.addView(text("Раздел готовится", 18f, ink, true).apply { gravity = Gravity.CENTER })
            panel.addView(text("Подключение данных этого раздела — следующий этап.", 13f, muted).apply {
                gravity = Gravity.CENTER
                setPadding(0, dp(6), 0, 0)
            })
            body.addView(panel, params(-1, 140))
        }
        outer.addView(scroll, LinearLayout.LayoutParams(-1, 0, 1f))
        val nav = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            setBackgroundColor(white)
            elevation = dp(8).toFloat()
        }
        val items = listOf("Home" to "⌂", "Avatar" to "◉", "Catalog" to "▦", "Friends" to "♙", "Messages" to "✉", "More" to "•••")
        items.forEach { (name, glyph) ->
            val item = LinearLayout(this).apply {
                orientation = LinearLayout.VERTICAL
                gravity = Gravity.CENTER
                setPadding(0, dp(7), 0, dp(5))
                isClickable = true
                isFocusable = true
                val color = if (section == name) blue else muted
                addView(text(glyph, 21f, color, true).apply { gravity = Gravity.CENTER })
                addView(text(name, 10f, color, section == name).apply { gravity = Gravity.CENTER })
                setOnClickListener { showHome(name) }
            }
            nav.addView(item, LinearLayout.LayoutParams(0, dp(58), 1f))
        }
        outer.addView(nav, params(-1, 58))
        setContentView(outer)
    }

    private fun sectionDescription(section: String): String = when (section) {
        "Avatar" -> "Настрой внешний вид своего персонажа."
        "Catalog" -> "Одежда, аксессуары и предметы сообщества."
        "Friends" -> "Находи друзей и следи за их активностью."
        "Messages" -> "Твои переписки и уведомления."
        else -> "Твой профиль и настройки приложения."
    }

    private fun card() = LinearLayout(this).apply {
        orientation = LinearLayout.VERTICAL
        setPadding(dp(16), dp(16), dp(16), dp(16))
        background = rounded(white, 10)
    }

    private fun space(height: Int) = View(this).apply { layoutParams = params(1, height) }

    private fun params(width: Int, height: Int) = LinearLayout.LayoutParams(
        if (width == -1) LinearLayout.LayoutParams.MATCH_PARENT else if (width == -2) LinearLayout.LayoutParams.WRAP_CONTENT else dp(width),
        if (height == -1) LinearLayout.LayoutParams.MATCH_PARENT else if (height == -2) LinearLayout.LayoutParams.WRAP_CONTENT else dp(height)
    )

    private fun LinearLayout.LayoutParams.withTop(value: Int): LinearLayout.LayoutParams = apply {
        topMargin = dp(value)
    }

    override fun onDestroy() {
        worker.shutdown()
        super.onDestroy()
    }
}
