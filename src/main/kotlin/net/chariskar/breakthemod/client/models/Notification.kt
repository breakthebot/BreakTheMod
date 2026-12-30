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

package net.chariskar.breakthemod.client.models

enum class Notification {
    UsingBeta,
    UsingAlpha,
    UsingDebug,
    UpdateAvailable,
    NoAPIKeyDetected,
}

fun Notification.getMessage() = when (this) {
    Notification.UsingBeta -> "You are using a beta version of breakthemod."
    Notification.UsingAlpha -> "You are using a alpha version of breakthemod."
    Notification.UsingDebug -> "The breakthemod debug toolkit is active."
    Notification.UpdateAvailable -> "There is a new breakthemod version available."
    Notification.NoAPIKeyDetected -> "You have not put an api key, and therefore you cannot use the API functions. Please set an API key from the settings menu."
}
