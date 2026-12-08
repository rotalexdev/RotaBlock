package dev.rotalex.rotablock.shared

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue

/**
 * The seam between the workspace surface and a host platform's document storage.
 *
 * A host supplies [openRequest] and [saveRequest] from its own platform mechanisms — a file chooser on
 * the desktop, a document picker on Android — and reports a picked document by setting [openedText]. The
 * workspace reads the current document text from its store and never touches platform storage itself, so
 * the same surface serves every host.
 */
class DocumentHost {
    /** The text a host just opened, observed by the workspace; `null` until a document is picked. */
    var openedText: String? by mutableStateOf(null)

    /** Asks the host to let the user pick a document and report it through [openedText]. */
    var openRequest: (() -> Unit)? = null

    /** Asks the host to store the given document text where the user chooses. */
    var saveRequest: ((String) -> Unit)? = null

    /** Whether this host can open documents. */
    val canOpen: Boolean get() = openRequest != null

    /** Whether this host can save documents. */
    val canSave: Boolean get() = saveRequest != null
}
