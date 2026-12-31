package com.byravim.roam.ui

import kotlin.math.PI
import kotlin.math.asin
import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.min
import kotlin.math.sin
import kotlin.math.sqrt

// The camera, the raster and the picking come from Antonio Corrales' AdventureLog-Client (MIT, see
// LICENSE-AdventureLog-Client). The engraved look and the transparent page behind it are Roam's own.

/** Beyond this the raster's pixels show as steps along the coast. */
const val MaxZoom = 8f

/** Radius of the globe at zoom 1, as a share of the view's short side. */
const val GlobeShare = 0.46f

data class Camera(val lon: Float, val lat: Float, val scale: Float) {
    fun radius(width: Float, height: Float) = min(width, height) * GlobeShare * scale

    /** The pixel of the 4096 x 2048 raster under a point given from the globe's centre, y downward. */
    fun pixel(dx: Float, dy: Float, radius: Float): Int? {
        if (radius <= 0f) return null
        val x = (dx / radius).toDouble()
        val y = (-dy / radius).toDouble()
        if (x * x + y * y > 1) return null
        val z = sqrt(1 - x * x - y * y)
        val t = lat * PI / 180
        val turn = lon / 360.0 + atan2(x, z * cos(t) - y * sin(t)) / (2 * PI)
        val up = asin((y * cos(t) + z * sin(t)).coerceIn(-1.0, 1.0))
        val col = ((2.5 + turn) * 4096).toInt() % 4096
        val row = ((0.5 - up / PI) * 2048).toInt().coerceIn(0, 2047)
        return row * 4096 + col
    }

    /** Where a place is, from the globe's centre in radii, y downward. The third value is its depth, negative behind. */
    fun project(placeLon: Float, placeLat: Float): Triple<Float, Float, Float> {
        val a = (placeLon - lon) * PI / 180
        val b = placeLat * PI / 180
        val t = lat * PI / 180
        return Triple(
            (cos(b) * sin(a)).toFloat(),
            -(sin(b) * cos(t) - cos(b) * cos(a) * sin(t)).toFloat(),
            (sin(b) * sin(t) + cos(b) * cos(a) * cos(t)).toFloat(),
        )
    }

    fun panned(dx: Float, dy: Float, radius: Float): Camera {
        if (radius <= 0f) return this
        val degrees = (180 / PI).toFloat() / radius
        return copy(lon = wrap(lon - dx * degrees), lat = (lat + dy * degrees).coerceIn(-90f, 90f))
    }

    fun lerpTo(target: Camera, fraction: Float): Camera = Camera(
        lon = wrap(lon + wrap(target.lon - lon) * fraction),
        lat = (lat + (target.lat - lat) * fraction).coerceIn(-90f, 90f),
        scale = (scale + (target.scale - scale) * fraction).coerceIn(1f, MaxZoom),
    )
}

private fun wrap(degrees: Float) = ((degrees % 360f) + 540f) % 360f - 180f

/**
 * An engraved globe: parallels in rainbow ink that thicken towards the shadow, visited countries in solid
 * ink and planned ones hatched. In the texture, red is land (half on borders), green visited, blue planned.
 */
const val GlobeFragment = """
precision highp float;
varying vec2 uv;
uniform vec2 size;
uniform vec2 middle;
uniform vec4 eye;
uniform float radius, zoom, dp;
uniform sampler2D earth;
const float PI = 3.14159265;
void main(){
    vec2 p = (uv * size * 0.5 - middle) / radius;
    float r = length(p);
    float px = 1.0 / radius;
    float disc = 1.0 - smoothstep(1.0 - px, 1.0 + px, r);
    if (disc <= 0.0) { gl_FragColor = vec4(0.0); return; }
    float z = sqrt(max(0.0001, 1.0 - r * r));
    float y = p.y * eye.z + z * eye.y;
    float lon = atan(p.x, z * eye.z - p.y * eye.y);
    float lat = asin(clamp(y, -1.0, 1.0));
    vec3 t = texture2D(earth, vec2(0.5 + eye.x + lon / (2.0 * PI), 0.5 - lat / PI)).rgb;

    float shadow = clamp(1.0 - (-0.5 * p.x + 0.55 * p.y + 0.67 * z), 0.0, 1.6);
    vec3 ink = vec3(0.137, 0.149, 0.349);
    float along = clamp(0.5 + 0.35 * (p.x - p.y), 0.0, 1.0);
    vec3 rainbow = along < 0.5 ? mix(vec3(0.184, 0.612, 0.525), vec3(0.247, 0.467, 0.706), along * 2.0)
                               : mix(vec3(0.247, 0.467, 0.706), vec3(0.478, 0.271, 0.706), along * 2.0 - 1.0);

    float gap = 3.0 * PI / 180.0 / exp2(floor(log2(zoom) + 0.01));
    vec2 slope = vec2(-p.x * eye.y / z, eye.z - p.y * eye.y / z);
    float dens = max(length(slope) / max(cos(lat), 0.02), 0.001);
    float away = abs(fract(lat / gap + 0.5) - 0.5) * gap / dens * radius;
    float half_ = dp * mix(0.2, 0.85, clamp(shadow, 0.0, 1.0));
    float line = 1.0 - smoothstep(half_ - 0.5, half_ + 0.5, away);
    vec3 sea = mix(vec3(0.933, 0.965, 0.973), rainbow, line * 0.92);

    float texel = max(radius * PI / 2048.0, 0.001);
    float w = clamp(0.45 * dp / texel, 0.02, 0.42);
    float land = smoothstep(0.5 - w, 0.5 - w * 0.5, t.r);
    float hatch = abs(fract((gl_FragCoord.x + gl_FragCoord.y) / (5.5 * dp)) - 0.5) * 5.5 * dp * 0.7071;
    vec3 stripe = mix(vec3(0.702, 0.137, 0.243), vec3(1.0), smoothstep(0.65 * dp - 0.5, 0.65 * dp + 0.5, hatch));
    vec3 paper = vec3(0.992, 0.996, 0.996);
    paper = mix(paper, stripe, smoothstep(0.35, 0.65, t.b));
    paper = mix(paper, ink, smoothstep(0.35, 0.65, t.g));
    vec3 color = mix(sea, paper, land);
    float border = land * (1.0 - smoothstep(0.5 + w * 0.5, 0.5 + w, t.r));
    vec3 borderInk = mix(vec3(0.435, 0.455, 0.639), vec3(0.62, 0.64, 0.80), smoothstep(0.35, 0.65, t.g));
    color = mix(color, borderInk, border * 0.85);

    color = mix(color, vec3(0.275, 0.216, 0.549), 0.26 * smoothstep(0.35, 1.25, shadow));
    float rim = smoothstep(1.0 - 1.8 * dp * px, 1.0 - 1.8 * dp * px + px, r);
    color = mix(color, ink, rim);
    gl_FragColor = vec4(color * disc, disc);
}
"""

const val GlobeVertex = "attribute vec2 p; varying vec2 uv; void main(){ uv = p; gl_Position = vec4(p, 0.0, 1.0); }"
