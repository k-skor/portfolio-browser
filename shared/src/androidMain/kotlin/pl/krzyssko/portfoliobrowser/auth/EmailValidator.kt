package pl.krzyssko.portfoliobrowser.auth

import android.util.Patterns

object EmailValidator : PatternValidator {
    override fun matches(value: String): Boolean {
        return Patterns.EMAIL_ADDRESS.matcher(value).matches()
    }
}
