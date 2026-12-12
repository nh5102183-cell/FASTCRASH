
package com.fastcrash.app

import android.app.Activity
import android.os.Bundle
import android.webkit.JavascriptInterface
import android.webkit.WebView
import android.webkit.WebViewClient
import com.google.firebase.auth.FirebaseAuth
import org.json.JSONObject

class MainActivity : Activity() {

    private lateinit var web: WebView
    private val auth by lazy { FirebaseAuth.getInstance() }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        web = WebView(this)
        web.settings.javaScriptEnabled = true
        web.settings.domStorageEnabled = true
        web.webViewClient = WebViewClient()

        web.addJavascriptInterface(AuthBridge(), "AndroidAuth")

        setContentView(web)
        web.loadUrl("file:///android_asset/index.html")
    }

    inner class AuthBridge {

        private fun result(
            success: Boolean,
            message: String,
            email: String = ""
        ) {
            runOnUiThread {
                val js = "window.onAuthResult(" +
                    "$success," +
                    "${JSONObject.quote(message)}," +
                    "${JSONObject.quote(email)}" +
                    ")"
                web.evaluateJavascript(js, null)
            }
        }

        @JavascriptInterface
        fun register(email: String, password: String) {
            if (email.isBlank() || password.length < 6) {
                result(false, "Email wajib diisi dan password minimal 6 karakter")
                return
            }

            auth.createUserWithEmailAndPassword(email, password)
                .addOnCompleteListener { task ->
                    if (task.isSuccessful) {
                        result(true, "Registrasi berhasil", email)
                    } else {
                        result(false, task.exception?.message ?: "Registrasi gagal")
                    }
                }
        }

        @JavascriptInterface
        fun login(email: String, password: String) {
            if (email.isBlank() || password.isBlank()) {
                result(false, "Email dan password wajib diisi")
                return
            }

            auth.signInWithEmailAndPassword(email, password)
                .addOnCompleteListener { task ->
                    if (task.isSuccessful) {
                        result(true, "Login berhasil", email)
                    } else {
                        result(false, task.exception?.message ?: "Login gagal")
                    }
                }
        }

        @JavascriptInterface
        fun checkSession() {
            val current = auth.currentUser
            if (current != null) {
                result(true, "Session aktif", current.email ?: "")
            } else {
                result(false, "Belum login")
            }
        }

        @JavascriptInterface
        fun logout() {
            auth.signOut()
            result(false, "Berhasil logout")
        }
    }

    override fun onDestroy() {
        if (::web.isInitialized) {
            web.removeJavascriptInterface("AndroidAuth")
            web.destroy()
        }
        super.onDestroy()
    }
}

