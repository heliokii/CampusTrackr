package io.github.heliokii.campustrackr.navigation

import kotlinx.serialization.Serializable

sealed interface AppRoute {
    @Serializable
    data object Tabs : AppRoute

    @Serializable
    data class Browse(val building: String? = null, val floor: String? = null) : AppRoute

    @Serializable
    data object Map : AppRoute

    @Serializable
    data class Report(
        val type: String? = null,
        val name: String? = null,
        val building: String? = null,
        val floor: String? = null,
    ) : AppRoute

    @Serializable
    data object Dashboard : AppRoute

    @Serializable
    data object Chat : AppRoute

    @Serializable
    data class ItemDetail(val id: String) : AppRoute

    @Serializable
    data class ChatThread(val id: String) : AppRoute

    @Serializable
    data class Auth(val next: String? = null) : AppRoute

    @Serializable
    data object ForgotPassword : AppRoute

    @Serializable
    data object Home : AppRoute

    @Serializable
    data object Account : AppRoute

    @Serializable
    data object Desk : AppRoute

    @Serializable
    data object NotFound : AppRoute
}

data class TopTab(val route: AppRoute, val path: String, val needsAccount: Boolean)

val TOP_TABS = listOf(
    TopTab(AppRoute.Browse(), "/", needsAccount = false),
    TopTab(AppRoute.Map, "/map", needsAccount = false),
    TopTab(AppRoute.Report(), "/report", needsAccount = true),
    TopTab(AppRoute.Dashboard, "/manage-dashboard", needsAccount = true),
    TopTab(AppRoute.Chat, "/chat", needsAccount = true),
)

/** Converts an internal app path (like `/item/123` or `/report?type=lost&name=cup`) to an [AppRoute]. */
fun routeFromPath(path: String): AppRoute {
    val clean = path.substringBefore('#')
    val base = clean.substringBefore('?')
    val query = clean.substringAfter('?', "")
    val params = query.split('&')
        .filter { it.contains('=') }
        .associate {
            val k = java.net.URLDecoder.decode(it.substringBefore('='), "UTF-8")
            val v = java.net.URLDecoder.decode(it.substringAfter('='), "UTF-8")
            k to v
        }

    return when {
        base == "/" || base == "/browse" -> AppRoute.Browse(building = params["building"], floor = params["floor"])
        base == "/map" -> AppRoute.Map
        base == "/report" -> AppRoute.Report(
            type = params["type"],
            name = params["name"],
            building = params["building"],
            floor = params["floor"],
        )
        base == "/manage-dashboard" -> AppRoute.Dashboard
        base == "/chat" -> AppRoute.Chat
        base.startsWith("/chat/") && base.removePrefix("/chat/").isNotEmpty() ->
            AppRoute.ChatThread(base.removePrefix("/chat/"))
        base.startsWith("/item/") && base.removePrefix("/item/").isNotEmpty() ->
            AppRoute.ItemDetail(base.removePrefix("/item/"))
        base == "/auth" -> AppRoute.Auth(next = params["next"])
        base == "/forgot-password" -> AppRoute.ForgotPassword
        base == "/home" -> AppRoute.Home
        base == "/account" -> AppRoute.Account
        base == "/desk" -> AppRoute.Desk
        else -> AppRoute.NotFound
    }
}

fun reportPath(lost: Boolean? = null, name: String = "", building: String? = null, floor: Int? = null): String {
    val params = buildList {
        if (lost != null) add("type=${if (lost) "lost" else "found"}")
        if (name.trim().isNotEmpty()) add("name=${java.net.URLEncoder.encode(name.trim(), "UTF-8")}")
        if (building != null) add("building=${java.net.URLEncoder.encode(building, "UTF-8")}")
        if (floor != null) add("floor=$floor")
    }
    return if (params.isEmpty()) "/report" else "/report?${params.joinToString("&")}"
}

fun browsePath(building: String, floor: Int? = null): String {
    val params = buildList {
        add("building=${java.net.URLEncoder.encode(building, "UTF-8")}")
        if (floor != null) add("floor=$floor")
    }
    return "/browse?${params.joinToString("&")}"
}
