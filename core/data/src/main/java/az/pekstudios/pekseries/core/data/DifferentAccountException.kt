package az.pekstudios.pekseries.core.data

/** Thrown when a user confirms with a Google account that is not theirs. Mapped to DataError.Auth.DifferentAccount. */
class DifferentAccountException : IllegalStateException("Not the account of the signed-in user")
