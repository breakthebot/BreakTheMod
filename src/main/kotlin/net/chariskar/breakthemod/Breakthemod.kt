/*
 * This file is part of breakthemod.
 *
 * breakthemod is free software: you can redistribute it and/or modify
 * it under the terms of the GNU General Public License as published by
 * the Free Software Foundation, either version 3 of the License, or
 * (at your option) any later version.
 *
 * breakthemod is distributed in the hope that it will be useful,
 * but WITHOUT ANY WARRANTY; without even the implied warranty of
 * MERCHANTABILITY or FITNESS FOR A PARTICULAR PURPOSE. See the
 * GNU General Public License for more details.
 *
 * You should have received a copy of the GNU General Public License
 * along with breakthemod. If not, see <https://www.gnu.org/licenses/>.
 */
package net.chariskar.breakthemod

import com.mojang.brigadier.CommandDispatcher
import io.github.oshai.kotlinlogging.KotlinLogging
import kotlinx.io.files.Path
import net.chariskar.breakthemod.client.api.BaseCommand
import net.chariskar.breakthemod.client.api.BaseModule
import net.chariskar.breakthemod.client.commands.Calculate
import net.chariskar.breakthemod.client.commands.DiscordId
import net.chariskar.breakthemod.client.commands.FindPlayer
import net.chariskar.breakthemod.client.commands.GotoCommand
import net.chariskar.breakthemod.client.commands.Help
import net.chariskar.breakthemod.client.commands.LastSeen
import net.chariskar.breakthemod.client.commands.Locate
import net.chariskar.breakthemod.client.commands.OnlineStaff
import net.chariskar.breakthemod.client.commands.Townless
import net.chariskar.breakthemod.client.models.Notification
import net.chariskar.breakthemod.client.models.NotificationTypes
import net.chariskar.breakthemod.client.modules.Cache
import net.chariskar.breakthemod.client.modules.ChatTracker
import net.chariskar.breakthemod.client.modules.LoginActions
import net.chariskar.breakthemod.client.modules.NearbyEngine
import net.chariskar.breakthemod.client.modules.NotificationManager
import net.chariskar.breakthemod.client.modules.StaffCacheHandler
import net.chariskar.breakthemod.client.utils.Config
import net.fabricmc.api.ClientModInitializer
import net.fabricmc.fabric.api.client.command.v2.ClientCommandRegistrationCallback
import net.fabricmc.fabric.api.client.command.v2.FabricClientCommandSource
import net.fabricmc.loader.api.FabricLoader
import net.minecraft.client.Minecraft
import org.breakthebot.breakthelibrary.BreakTheLibrary
import java.io.File
import kotlin.jvm.optionals.getOrElse

class Breakthemod : ClientModInitializer {

    val logger = KotlinLogging.logger { }

    private fun loadCommands() {
        ClientCommandRegistrationCallback.EVENT.register(
            ClientCommandRegistrationCallback { dispatcher: CommandDispatcher<FabricClientCommandSource>, _ ->
                commands.forEach {
                    it.register(dispatcher)
                    logger.debug { "Registered command ${it.name}" }
                }
                logger.debug { "Finished registering ${commands.size} commands." }
            }
        )
    }

    private fun loadModules() = modules.map { it.register() }

    /**
     * Load debugging modules.
     * @return Returns true if debug module is loaded, false if not found.
     * */
    private fun loadDebug(): Boolean {
        try {
            val clazz = Class.forName("net.chariskar.breakthemod.debug.DebugLoader")
            val instance = clazz.getDeclaredConstructor().newInstance()
            val method = clazz.getMethod("loadDebug")
            method.invoke(instance)
            logger.info { "Loaded debugging modules successfully." }
            return true
        } catch (_: ClassNotFoundException) {
            logger.info { "Debug module not loaded." }
        }
        return false
    }

    override fun onInitializeClient() {
        val file = File(
            Minecraft.getInstance().gameDirectory,
            "config/breakthemod_config.json"
        ).apply {
            parentFile?.mkdirs()
            if (!exists()) {
                writeText("{}")
                logger.info { "Created empty config file." }
            }
        }
        Config.setFile(file)

        Config.loadConfig()

        BreakTheLibrary.setApiKey(Config.config.apiKey)

        if (BreakTheLibrary.apiKey.isBlank()) {
            NotificationManager.notifications.add(Notification("No API key", NotificationTypes.NoAPIKeyDetected))
        }

        commands.addAll(
            listOf(
                Calculate, OnlineStaff,
                Locate, GotoCommand,
                Townless, FindPlayer, LastSeen, DiscordId,
                Help
            )
        )

        modules.addAll(
            listOf(
                NotificationManager,
                ChatTracker,
                LoginActions,
                StaffCacheHandler,
                Cache,
                NearbyEngine
            )
        )

        loadModules()
        loadCommands()

        debug = loadDebug()
    }

    /**
     * Global mod registry.
     * @property debug Mod debug parameter.
     * @property version The version string.
     * @property modules All registered breakthemod modules.
     * @property commands All the registered breakthemod commands.
     * @property username The username of the player.
     * */
    companion object {
        var debug: Boolean = false
            private set

        val version: String
            get() = FabricLoader.getInstance()
                .getModContainer("breakthemod")
                .map { it.metadata.version.friendlyString + if (debug) "-DEBUG" else "" }
                .getOrElse { "unknown" }

        val modules: List<BaseModule>
            field: MutableList<BaseModule> = mutableListOf()
        val commands: List<BaseCommand>
            field: MutableList<BaseCommand> = mutableListOf()

        val username: String
            get() = Minecraft.getInstance().user.name

        val onlinePlayers: List<String>
            get() = Minecraft.getInstance()
                .connection
                ?.onlinePlayers
                ?.mapNotNull { it.profile.name.toString() }
                .orEmpty()

        val modConfig: Path
            get() = Path(Minecraft.getInstance().gameDirectory.path, "config", "breakthemod")

        val apiKeyPresent: Boolean
            get() = BreakTheLibrary.apiKey.isNotBlank()
    }
}
