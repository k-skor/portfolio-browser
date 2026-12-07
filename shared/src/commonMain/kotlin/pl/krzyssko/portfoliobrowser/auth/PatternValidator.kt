package pl.krzyssko.portfoliobrowser.auth

interface PatternValidator {
    fun matches(value: String): Boolean
}
