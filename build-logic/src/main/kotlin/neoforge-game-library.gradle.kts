// A jar whose code uses classes of the game or of a mod: on NeoForge it must be loaded in the game's layer, where the
// game and the mods are. NeoForge, and Attache's locator, load a jar that names no type of its own in the plugin layer,
// which the mods read but which reads none of them; this jar names itself a game library, also when a mod nests it.
// Other servers ignore the attribute.
tasks.named<Jar>("jar") {
    manifest {
        attributes("FMLModType" to "GAMELIBRARY")
    }
}
