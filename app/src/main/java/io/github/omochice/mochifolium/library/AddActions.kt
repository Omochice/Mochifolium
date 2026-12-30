package io.github.omochice.mochifolium.library

/** The ways to put books on the shelf. */
class AddActions(
    val addBook: () -> Unit,
    val addFolder: () -> Unit,
    val addNetworkFolder: () -> Unit,
)
