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

package net.chariskar.breakthemod.debug.commands

import com.mojang.brigadier.context.CommandContext
import net.chariskar.breakthemod.Breakthemod
import net.chariskar.breakthemod.client.api.BaseCommand
import net.chariskar.breakthemod.client.modules.Cache
import net.chariskar.breakthemod.client.utils.WaypointUtil
import net.fabricmc.fabric.api.client.command.v2.FabricClientCommandSource
import net.minecraft.network.chat.Component
import org.breakthebot.breakthelibrary.BreakTheLibrary

object Debug : BaseCommand(
    "debugInfo",
    "Debug overview of breakthemod."
) {
    override fun preRequisites(ctx: CommandContext<FabricClientCommandSource>): Pair<Boolean, String> = Pair(true, "")

    val commandNames: List<String>
        get() = Breakthemod.commands.map { it.name }

    val moduleNames: List<String>
        get() = Breakthemod.modules.map { it.name }

    override fun execute(ctx: CommandContext<FabricClientCommandSource>): Int {
        if (!Breakthemod.debug) return 0

        sendMessage(Component.literal("Version: ${Breakthemod.version}"))

        sendMessage(Component.literal("API key status: ${Breakthemod.apiKeyPresent}"))
        sendMessage(Component.literal("API key: ${BreakTheLibrary.apiKey}"))

        sendMessage("Loaded commands [${commandNames.size}]: $commandNames.")
        sendMessage("Loaded modules [${moduleNames.size}]: $moduleNames.")

        sendMessage(Component.literal("Server status: isEmc(${isEarthMc()}), enabled(${isModEnabled()})"))
        sendMessage(Component.literal("Cache status: ${Cache.enabled}"))
        sendMessage(Component.literal("Xaeros: ${if (WaypointUtil.xaeroLoaded) "Present" else "Not present"}."))
        return 0
    }
}
