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

package net.chariskar.breakthemod.client.modules

import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import net.chariskar.breakthemod.Breakthemod
import net.chariskar.breakthemod.client.api.BaseModule
import net.chariskar.breakthemod.client.utils.Config
import net.chariskar.breakthemod.client.utils.Schedule
import net.chariskar.breakthemod.client.utils.Scheduler
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayConnectionEvents
import net.fabricmc.fabric.api.networking.v1.PacketSender
import net.minecraft.client.Minecraft
import net.minecraft.client.multiplayer.ClientPacketListener
import net.minecraft.network.chat.Component
import net.minecraft.network.chat.TextColor
import org.breakthebot.breakthelibrary.api.TownyAPI
import org.breakthebot.breakthelibrary.models.Resident
import kotlin.time.Duration.Companion.minutes

/**
 * Cache update handler for the mod.
 *
 * @property playerCache The currently online players mapped to their names.
 * @property playerNameCache A set of the name of every player.
 * @property townNameCache A set of the name of every town.
 * @property nationNameCache A set of the name of every town.
 * @property cacheLock Mutex lock for the cache update.
 *  */
object Cache : BaseModule(
    "Cache",
    "Cache handler for the mod."
) {
    val playerCache: HashMap<String, Resident> = HashMap()

    val cacheLock = Mutex()

    val playerNameCache: Set<String>
        field: MutableSet<String> = mutableSetOf()

    // keep a cache of all towns and nations for /locate, a full object cache is not needed yet.
    // spare some ram.
    val townNameCache: Set<String>
        field: MutableSet<String> = mutableSetOf()

    val nationNameCache: Set<String>
        field: MutableSet<String> = mutableSetOf()

    override fun enable() {
        if (enabled) return

        ClientPlayConnectionEvents.JOIN.register(
            ClientPlayConnectionEvents.Join { _: ClientPacketListener?, _: PacketSender?, _: Minecraft ->
                enabled = true
                Scheduler.scheduleRepeating(
                    Schedule(
                        "playerCacheUpdate",
                        {
                            logger.info { "Cache started." }
                            if (!enabled || !Breakthemod.apiKeyPresent) return@Schedule
                            runTask()
                        },
                        3.minutes
                    )
                )
            }
        )

        ClientPlayConnectionEvents.DISCONNECT.register(
            ClientPlayConnectionEvents.Disconnect { _: ClientPacketListener?, _: Minecraft? ->
                disable()
            }
        )
    }

    override fun disable() {
        if (!enabled) return

        playerNameCache.clear()
        townNameCache.clear()
        nationNameCache.clear()
        playerCache.clear()

        Scheduler.cancel("playerCacheUpdate")

        enabled = false
    }

    private suspend fun updatePlayers() {
        playerCache.clear()

        val players =
            client.connection!!
                .onlinePlayers
                .map { it.profile.id.toString() }

        val apiPlayers =
            TownyAPI
                .getPlayers(players)
                .flatMap {
                    it
                        .logError()
                        .getOrNull()
                        .orEmpty()
                }

        apiPlayers.forEach {
            playerCache[it.name] = it
        }
        logger.debug { "Finished updating players." }
    }

    /**
     * Update the name caches.
     * */
    suspend fun updateCache() {
        townNameCache.clear()
        nationNameCache.clear()

        TownyAPI
            .getAllPlayers()
            .onSuccess { playerNameCache.addAll(it.map { p -> p.name }) }
            .logError()

        TownyAPI
            .getAllTowns()
            .onSuccess { townNameCache.addAll(it.map { t -> t.name }) }
            .logError()

        TownyAPI
            .getAllNations()
            .onSuccess { nationNameCache.addAll(it.map { n -> n.name }) }
            .logError()

        logger.info { "Name cache finished." }
    }

    suspend fun runTask() = cacheLock.withLock {
        if (!isModEnabled() || !Config.features.cacheEnabled) return@withLock
        updateCache()
        updatePlayers()
    }

    fun getPlayer(
        name: String,
    ): Resident? = playerCache[name]

    fun playerExists(
        name: String,
    ): Boolean = playerNameCache.contains(name)

    fun townExists(
        name: String,
    ): Boolean = townNameCache.contains(name)

    fun nationExists(
        name: String,
    ): Boolean = nationNameCache.contains(name)
}

/** Generate the text for the player affiliation feature.*/
fun Resident.getTownyComponent(): Component {
    if (town == null) return Component.literal("Nomad").withColor(TextColor.DARK_AQUA)
    val text = Component.empty()

    if (status.isMayor) {
        val colour = if (status.isKing) TextColor.GOLD else TextColor.DARK_AQUA
        text.append(Component.literal("\uD83D\uDC51 ").withColor(colour))
    }
    text.append(Component.literal("[").withColor(TextColor.GRAY))
    if (status.hasNation) {
        text.append(Component.literal(nation?.name!!).withColor(TextColor.GOLD))
        text.append(Component.literal("|").withColor(TextColor.GRAY))
    }

    text.append(Component.literal(town?.name!!).withColor(TextColor.DARK_AQUA))
    text.append(Component.literal("]").withColor(TextColor.GRAY))
    return text
}
