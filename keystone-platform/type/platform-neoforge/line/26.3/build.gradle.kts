plugins {
    id("neoforge-line")
}

description = "Keystone on NeoForge servers of Minecraft 26.3, through adventure-platform-neoforge and Semantica's format for Adventure 5"

neoForgeLine(java = 25, adventure = 5, game = "v1_21_9", fixtures = "v26_3")
