package app.repaved.launcher.map

import com.google.gson.JsonArray
import com.google.gson.JsonElement
import com.google.gson.JsonObject
import com.google.gson.JsonParser
import java.io.File

// Unit tests run from the app folder, so these paths start there.
private const val MAP_FOLDER = "src/main/assets/map"

private const val LAYERS = "layers"

private const val LAYER_ID = "id"

private const val LAYOUT = "layout"

private const val PAINT = "paint"

private const val FILTER = "filter"

private const val POLYGON = "Polygon"

/** A road as the map's tiles describe it, and a spot that it is at. */
class MapRoad(
    val details: Map<String, Any>,
    val latitude: Double,
    val longitude: Double,
)

/** Reads one of the map's files, such as "day.json". */
internal fun mapFile(name: String): File = File(MAP_FOLDER, name)

/** Reads a style file the way the app does, as plain JSON. */
internal fun readStyle(name: String): JsonObject =
    JsonParser.parseString(mapFile(name).readText()).asJsonObject

internal fun layers(style: JsonObject): List<JsonObject> =
    style.getAsJsonArray(LAYERS).map { layer -> layer.asJsonObject }

internal fun layer(
    style: JsonObject,
    id: String,
): JsonObject = layers(style).first { it.get(LAYER_ID).asString == id }

// ---- The rules of the style's own small language ------------------------

// These follow the MapLibre style specification for the few words our
// style uses. The map engine cannot run in a unit test, so this reads
// the style's rules the way the engine would, to check what they say.

private class Scope(
    val road: MapRoad,
    val names: Map<String, Any?>,
)

private fun asText(value: Any?): String {
    if (value == null) {
        return ""
    }

    if (value is Double && value % 1.0 == 0.0) {
        return value.toLong().toString()
    }

    return value.toString()
}

private fun plain(value: JsonElement): Any? {
    if (value.isJsonNull) {
        return null
    }

    val simple = value.asJsonPrimitive

    if (simple.isBoolean) {
        return simple.asBoolean
    }

    if (simple.isNumber) {
        return simple.asDouble
    }

    return simple.asString
}

private fun isInRing(
    road: MapRoad,
    ring: JsonArray,
): Boolean {
    var inside = false

    for (at in 0 until ring.size() - 1) {
        val start = ring[at].asJsonArray
        val end = ring[at + 1].asJsonArray
        val startLat = start[1].asDouble
        val endLat = end[1].asDouble

        if ((startLat > road.latitude) == (endLat > road.latitude)) {
            continue
        }

        val share = (road.latitude - startLat) / (endLat - startLat)
        val crossing =
            start[0].asDouble + share * (end[0].asDouble - start[0].asDouble)

        if (road.longitude < crossing) {
            inside = !inside
        }
    }

    return inside
}

private fun isWithin(
    road: MapRoad,
    shape: JsonObject,
): Boolean {
    val coordinates = shape.getAsJsonArray("coordinates")

    if (shape.get("type").asString == POLYGON) {
        return isInRing(road, coordinates[0].asJsonArray)
    }

    return coordinates.any { polygon ->
        isInRing(road, polygon.asJsonArray[0].asJsonArray)
    }
}

/** Whether a spot lies inside a shape, which is GeoJSON. */
internal fun isInShape(
    latitude: Double,
    longitude: Double,
    shape: JsonObject,
): Boolean = isWithin(MapRoad(emptyMap(), latitude, longitude), shape)

private fun slice(
    text: String,
    from: Int,
    to: Int?,
): String {
    val start = from.coerceIn(0, text.length)
    val end = (to ?: text.length).coerceIn(0, text.length)

    if (start >= end) {
        return ""
    }

    return text.substring(start, end)
}

private fun matches(
    label: JsonElement,
    value: Any?,
): Boolean {
    if (label.isJsonArray) {
        return label.asJsonArray.any { one -> plain(one) == value }
    }

    return plain(label) == value
}

private fun match(
    rule: JsonArray,
    scope: Scope,
): Any? {
    val value = run(rule[1], scope)

    for (at in 2 until rule.size() - 1 step 2) {
        if (matches(rule[at], value)) {
            return run(rule[at + 1], scope)
        }
    }

    return run(rule[rule.size() - 1], scope)
}

private fun case(
    rule: JsonArray,
    scope: Scope,
): Any? {
    for (at in 1 until rule.size() - 1 step 2) {
        if (run(rule[at], scope) == true) {
            return run(rule[at + 1], scope)
        }
    }

    return run(rule[rule.size() - 1], scope)
}

private fun let(
    rule: JsonArray,
    scope: Scope,
): Any? {
    val names = scope.names.toMutableMap()

    // A name is worked out before any name beside it exists, as in
    // the engine. So one "let" cannot use its own names on the way in.
    for (at in 1 until rule.size() - 1 step 2) {
        names[rule[at].asString] = run(rule[at + 1], scope)
    }

    return run(rule[rule.size() - 1], Scope(scope.road, names))
}

private fun number(value: Any?): Double = value as Double

// Text sorts by its letters, and numbers by their size. This says
// where the left one falls: below zero for before, zero for the
// same, above zero for after.
private fun order(
    left: Any?,
    right: Any?,
): Int {
    if (left is String && right is String) {
        return left.compareTo(right)
    }

    return number(left).compareTo(number(right))
}

private fun run(
    rule: JsonElement,
    scope: Scope,
): Any? {
    if (!rule.isJsonArray) {
        return plain(rule)
    }

    val parts = rule.asJsonArray
    val word = parts[0].asString
    val inputs = { parts.drop(1).map { part -> run(part, scope) } }

    return when (word) {
        "let" -> {
            let(parts, scope)
        }

        "case" -> {
            case(parts, scope)
        }

        "match" -> {
            match(parts, scope)
        }

        "within" -> {
            isWithin(scope.road, parts[1].asJsonObject)
        }

        "var" -> {
            scope.names.getValue(parts[1].asString)
        }

        "get" -> {
            scope.road.details[parts[1].asString]
        }

        "has" -> {
            scope.road.details.containsKey(parts[1].asString)
        }

        "all" -> {
            parts.drop(1).all { part -> run(part, scope) == true }
        }

        "any" -> {
            parts.drop(1).any { part -> run(part, scope) == true }
        }

        "!" -> {
            run(parts[1], scope) != true
        }

        "==" -> {
            inputs().let { (left, right) -> left == right }
        }

        "!=" -> {
            inputs().let { (left, right) -> left != right }
        }

        "<=" -> {
            inputs().let { (left, right) -> order(left, right) <= 0 }
        }

        "<" -> {
            inputs().let { (left, right) -> order(left, right) < 0 }
        }

        ">=" -> {
            inputs().let { (left, right) -> order(left, right) >= 0 }
        }

        "-" -> {
            inputs().let { (left, right) -> number(left) - number(right) }
        }

        "max" -> {
            inputs().maxOf { input -> number(input) }
        }

        "length" -> {
            asText(run(parts[1], scope)).length.toDouble()
        }

        "to-string" -> {
            asText(run(parts[1], scope))
        }

        "concat" -> {
            inputs().joinToString("") { input -> asText(input) }
        }

        "in" -> {
            inputs().let { (part, whole) -> asText(part) in asText(whole) }
        }

        "index-of" -> {
            inputs().let { (part, whole) ->
                asText(whole).indexOf(asText(part)).toDouble()
            }
        }

        "slice" -> {
            inputs().let { all ->
                val to = all.getOrNull(2)?.let { number(it).toInt() }

                slice(asText(all[0]), number(all[1]).toInt(), to)
            }
        }

        else -> {
            error("The test does not know the style word \"$word\".")
        }
    }
}

// ---- What the tests ask -------------------------------------------------

private fun numbered(details: Map<String, Any>): Map<String, Any> =
    details.mapValues { (_, value) ->
        if (value is Int) value.toDouble() else value
    }

private fun ask(
    rule: JsonElement?,
    road: MapRoad,
): Any? {
    if (rule == null) {
        return null
    }

    val plainRoad =
        MapRoad(numbered(road.details), road.latitude, road.longitude)

    return run(rule, Scope(plainRoad, emptyMap()))
}

/** Whether a layer draws this road at all. */
internal fun draws(
    layer: JsonObject,
    road: MapRoad,
): Boolean = ask(layer.get(FILTER), road) == true

/** What a layer's layout says for this road, such as its "text-field". */
internal fun layout(
    layer: JsonObject,
    setting: String,
    road: MapRoad,
): Any? = ask(layer.getAsJsonObject(LAYOUT).get(setting), road)

/** What a layer's paint says for this road, such as its "text-color". */
internal fun paint(
    layer: JsonObject,
    setting: String,
    road: MapRoad,
): Any? = ask(layer.getAsJsonObject(PAINT).get(setting), road)
