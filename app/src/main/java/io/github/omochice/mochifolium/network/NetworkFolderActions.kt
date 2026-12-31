package io.github.omochice.mochifolium.network

/** What can be done on the screen that adds a network folder. */
class NetworkFolderActions(
    val connect: (address: String, user: String, password: String) -> Unit,
    val open: (String) -> Unit,
    val add: () -> Unit,
    val goBack: () -> Unit,
)
