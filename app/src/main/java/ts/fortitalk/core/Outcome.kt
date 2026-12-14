package ts.fortitalk.core

sealed class Outcome<out T> {
    data class Ok<T>(val value: T) : Outcome<T>()
    data class Err(val error: AppError) : Outcome<Nothing>()

    fun <R> map(transform: (T) -> R): Outcome<R> = when (this) {
        is Ok -> Ok(transform(value))
        is Err -> this
    }

    fun <R> flatMap(transform: (T) -> Outcome<R>): Outcome<R> = when (this) {
        is Ok -> transform(value)
        is Err -> this
    }

    fun getOrElse(default: @UnsafeVariance T): T = when (this) {
        is Ok -> value
        is Err -> default
    }

    fun onErr(action: (AppError) -> Unit): Outcome<T> {
        if (this is Err) action(error)
        return this
    }

    val isSuccess: Boolean get() = this is Ok
    val isFailure: Boolean get() = this is Err
}

sealed class AppError {
    data class Network(val message: String, val cause: Throwable? = null) : AppError()
    data class Auth(val message: String) : AppError()
    data class Permission(val message: String) : AppError()
    data class NotFound(val message: String) : AppError()
    data class Validation(val message: String) : AppError()
    data class Unsupported(val message: String) : AppError()
    data class Unknown(val message: String, val cause: Throwable? = null) : AppError()
}

/**
 * The sentence shown to the user for an error. Kept separate from [toString]
 * so the UI never has to print a Kotlin data-class dump.
 */
fun AppError.userMessage(): String = when (this) {
    is AppError.Network -> message.ifBlank { "Network error. Check your connection." }
    is AppError.Auth -> message.ifBlank { "The server rejected this sign-in." }
    is AppError.Permission -> message.ifBlank { "You do not have permission to do that." }
    is AppError.NotFound -> message.ifBlank { "Nothing was found there." }
    is AppError.Validation -> message.ifBlank { "That value is not valid." }
    is AppError.Unsupported -> message.ifBlank { "This is not supported yet." }
    is AppError.Unknown -> message.ifBlank { "Something went wrong." }
}
