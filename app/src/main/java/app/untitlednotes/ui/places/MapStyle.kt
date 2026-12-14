package app.untitlednotes.ui.places

import androidx.compose.material3.ColorScheme
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.graphics.toArgb

/**
 * The map drawn in the app's colors (Material You included), light or dark: a MapLibre style
 * over OpenFreeMap's vector tiles (OpenStreetMap data, free, no key, no account).
 */
internal fun mapStyle(c: ColorScheme): String {
    fun Color.hex() = "#%06X".format(toArgb() and 0xFFFFFF)
    val bg = c.surface.hex()
    val land = c.surfaceContainer.hex()
    val park = lerp(c.surfaceContainer, c.tertiaryContainer, 0.55f).hex()
    val water = lerp(c.surfaceContainer, c.primaryContainer, 0.7f).hex()
    val building = c.surfaceContainerHighest.hex()
    val road = c.surfaceBright.hex()
    val major = c.secondaryContainer.hex()
    val label = c.onSurfaceVariant.hex()
    val halo = c.surface.hex()
    val font = """["Noto Sans Regular"]"""
    fun text(id: String, layer: String, size: Int, extra: String = "") = """
        {"id":"$id","type":"symbol","source":"omt","source-layer":"$layer",$extra
         "layout":{"text-field":["get","name"],"text-font":$font,"text-size":$size},
         "paint":{"text-color":"$label","text-halo-color":"$halo","text-halo-width":1.5}}"""
    return """
    {"version":8,
     "glyphs":"https://tiles.openfreemap.org/fonts/{fontstack}/{range}.pbf",
     "sources":{"omt":{"type":"vector","url":"https://tiles.openfreemap.org/planet",
       "attribution":"<a href=\"https://openfreemap.org\">OpenFreeMap</a> © <a href=\"https://www.openstreetmap.org/copyright\">OpenStreetMap</a>"}},
     "layers":[
      {"id":"bg","type":"background","paint":{"background-color":"$bg"}},
      {"id":"landuse","type":"fill","source":"omt","source-layer":"landuse","paint":{"fill-color":"$land"}},
      {"id":"park","type":"fill","source":"omt","source-layer":"park","paint":{"fill-color":"$park"}},
      {"id":"landcover","type":"fill","source":"omt","source-layer":"landcover","filter":["in","class","grass","wood"],"paint":{"fill-color":"$park"}},
      {"id":"water","type":"fill","source":"omt","source-layer":"water","paint":{"fill-color":"$water"}},
      {"id":"building","type":"fill","source":"omt","source-layer":"building","minzoom":14,"paint":{"fill-color":"$building"}},
      {"id":"road","type":"line","source":"omt","source-layer":"transportation","filter":["in","class","minor","service","tertiary","secondary"],
       "layout":{"line-cap":"round","line-join":"round"},"paint":{"line-color":"$road","line-width":["interpolate",["linear"],["zoom"],12,1,17,8]}},
      {"id":"major","type":"line","source":"omt","source-layer":"transportation","filter":["in","class","primary","trunk","motorway"],
       "layout":{"line-cap":"round","line-join":"round"},"paint":{"line-color":"$major","line-width":["interpolate",["linear"],["zoom"],10,1.5,17,12]}},
      ${text("road-name", "transportation_name", 12, "\"minzoom\":14,").replace("\"layout\":{", "\"layout\":{\"symbol-placement\":\"line\",")},
      ${text("poi", "poi", 11, "\"minzoom\":15,\"filter\":[\"<=\",\"rank\",20],")},
      ${text("place", "place", 14)}
     ]}
    """.trimIndent()
}
