package com.luxius.luxblox.shell

import android.app.Activity
import android.os.Bundle
import android.view.Gravity
import android.view.View
import android.widget.Button
import android.widget.EditText
import android.widget.LinearLayout
import android.widget.TextView
import android.widget.Toast
import java.util.concurrent.Executors

class MainActivity : Activity() {
    private val worker = Executors.newSingleThreadExecutor()
    private lateinit var root: LinearLayout
    private var busy = false

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        window.statusBarColor = 0xFF202124.toInt()
        window.navigationBarColor = 0xFF111214.toInt()
        showAuth()
        worker.execute {
            val result = runCatching { ApiClient.authenticated() }.getOrNull()
            if (result?.ok == true) runOnUiThread { showHome(result.username ?: "LuxBlox user") }
        }
    }

    private fun base(title: String, subtitle: String? = null): LinearLayout {
        root = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            gravity = Gravity.CENTER_HORIZONTAL
            setPadding(dp(26), dp(36), dp(26), dp(24))
            setBackgroundColor(0xFF202124.toInt())
        }
        val heading = TextView(this).apply {
            text = title
            textSize = 32f
            setTextColor(0xFFFFFFFF.toInt())
            typeface = android.graphics.Typeface.DEFAULT_BOLD
        }
        root.addView(heading, matchWrap())
        if (subtitle != null) root.addView(TextView(this).apply {
            text = subtitle
            textSize = 15f
            setTextColor(0xFFB8B8B8.toInt())
            setPadding(0, dp(8), 0, dp(22))
        }, matchWrap())
        setContentView(root)
        return root
    }

    private fun showAuth() {
        val panel = base("LuxBlox", "Войди в аккаунт или создай новый")
        val username = field("Имя пользователя").also { panel.addView(it, fieldParams()) }
        val password = field("Пароль", true).also { panel.addView(it, fieldParams()) }
        val status = TextView(this).apply {
            text = "Используй отдельный пароль LuxBlox."
            textSize = 13f
            setTextColor(0xFFB8B8B8.toInt())
            setPadding(0, dp(4), 0, dp(12))
        }
        panel.addView(status, matchWrap())
        val login = actionButton("Войти").also { panel.addView(it, buttonParams()) }
        val signup = actionButton("Создать аккаунт").also { panel.addView(it, buttonParams()) }
        login.setOnClickListener {
            val name = username.text.toString().trim()
            val pass = password.text.toString()
            if (name.isBlank() || pass.isBlank()) { status.text = "Заполни имя пользователя и пароль."; return@setOnClickListener }
            perform(status, login, signup) { ApiClient.login(name, pass) }
        }
        signup.setOnClickListener {
            val name = username.text.toString().trim()
            val pass = password.text.toString()
            if (name.length !in 3..20 || pass.length !in 8..128) {
                status.text = "Имя: 3–20 символов. Пароль: 8–128 символов."
                return@setOnClickListener
            }
            perform(status, login, signup) { ApiClient.signup(name, pass) }
        }
    }

    private fun perform(status: TextView, first: Button, second: Button, call: () -> ApiResult) {
        if (busy) return
        busy = true
        first.isEnabled = false
        second.isEnabled = false
        status.text = "Подключаемся к серверу…"
        worker.execute {
            val result = runCatching { call() }.getOrElse {
                ApiResult(false, "Не удалось связаться с сервером: ${it.message ?: "ошибка сети"}")
            }
            runOnUiThread {
                busy = false
                first.isEnabled = true
                second.isEnabled = true
                status.text = result.message
                if (result.ok) showHome(result.username ?: "LuxBlox user")
            }
        }
    }

    private fun showHome(username: String) {
        val panel = base("Home", "Вы вошли как $username")
        panel.addView(TextView(this).apply {
            text = "LuxBlox подключён к аккаунтному API.\n\nСледующий этап — профиль, друзья и каталог."
            textSize = 17f
            setTextColor(0xFFE7E7E7.toInt())
            setPadding(0, dp(28), 0, dp(28))
        }, matchWrap())
        val logout = actionButton("Выйти")
        panel.addView(logout, buttonParams())
        logout.setOnClickListener {
            logout.isEnabled = false
            worker.execute {
                runCatching { ApiClient.logout() }
                runOnUiThread { showAuth() }
            }
        }
    }

    private fun field(hintText: String, secret: Boolean = false) = EditText(this).apply {
        hint = hintText
        textSize = 16f
        setSingleLine(true)
        setTextColor(0xFFFFFFFF.toInt())
        setHintTextColor(0xFFB0B0B0.toInt())
        setPadding(dp(14), dp(12), dp(14), dp(12))
        setBackgroundColor(0xFF34363A.toInt())
        if (secret) inputType = android.text.InputType.TYPE_CLASS_TEXT or android.text.InputType.TYPE_TEXT_VARIATION_PASSWORD
    }

    private fun actionButton(label: String) = Button(this).apply {
        text = label
        isAllCaps = false
        textSize = 16f
    }

    private fun matchWrap() = LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT)
    private fun fieldParams() = matchWrap().apply { bottomMargin = dp(12) }
    private fun buttonParams() = matchWrap().apply { topMargin = dp(8) }
    private fun dp(value: Int) = (value * resources.displayMetrics.density).toInt()

    override fun onDestroy() {
        worker.shutdown()
        super.onDestroy()
    }
}
