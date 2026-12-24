package az.pekstudios.pekseries.core.domain.repository

/** Where a list comes from, so a screen can show the saved one while it asks for a new one. */
enum class LoadFrom {
    /** What an earlier answer left on the phone, however old. Fails if there is none. */
    Saved,

    /** Always asks the server. */
    Server,
}
