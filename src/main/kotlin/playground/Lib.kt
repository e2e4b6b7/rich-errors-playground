package playground

error object NotFound
error object IndexOutOfBounds
error object Empty
error object InvalidNumberFormat

inline fun <T : Any?, E1 : KError, E2: KError> (T | E1).ifError(f: (E1) -> T | E2): T | E2 {
    if (this is KError) {
        return f(this)
    } else {
        return this
    }
}

inline fun <T> Iterable<T>.findOrError(predicate: (T) -> Boolean): T | NotFound {
    return this.find(predicate) ?: NotFound
}
