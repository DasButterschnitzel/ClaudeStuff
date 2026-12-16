package dev.tmp.handback.domain.bridge

import dev.tmp.handback.domain.model.ItemKind
import dev.tmp.handback.domain.model.JobState
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.intOrNull
import kotlinx.serialization.json.jsonPrimitive

/**
 * Versioned message schema between the native app and the bundled Three.js overview.
 * Kotlin owns every decision: the page can only report readiness, faults and which token was tapped.
 */
object BridgeProtocol {
    const val VERSION = 1
    const val MAX_INBOUND_BYTES = 512
    const val MAX_TOKENS = 240
    const val MAX_ZONES = 48
    const val MAX_NAME = 40

    enum class InType(val wire: String) { READY("ready"), RENDERED("rendered"), SELECT("select"), FAULT("fault") }
    enum class Fault(val wire: String) { WEBGL2_UNAVAILABLE("webgl2_unavailable"), CONTEXT_LOST("context_lost"), FRAME_BUDGET("frame_budget"), SCRIPT_ERROR("script_error") }

    sealed class Inbound {
        abstract val rev: Int
        data class Ready(override val rev: Int) : Inbound()
        data class Rendered(override val rev: Int, val tokens: Int) : Inbound()
        data class Select(override val rev: Int, val tokenId: String) : Inbound()
        data class Faulted(override val rev: Int, val fault: Fault) : Inbound()
    }

    enum class Reject { TOO_LARGE, NOT_JSON, BAD_SHAPE, BAD_VERSION, UNKNOWN_TYPE, BAD_REV, STALE, UNKNOWN_TOKEN, RATE_LIMITED, BAD_ORIGIN }

    sealed class Parsed {
        data class Ok(val msg: Inbound) : Parsed()
        data class Rejected(val reason: Reject) : Parsed()
    }

    private val json = Json { isLenient = false }
    private val idPattern = Regex("^[0-9a-f-]{36}$")

    /** Strict parse: exact keys per type, integers only, enumerated values, size cap. */
    fun parse(raw: String): Parsed {
        if (raw.length > MAX_INBOUND_BYTES || raw.toByteArray().size > MAX_INBOUND_BYTES) return Parsed.Rejected(Reject.TOO_LARGE)
        val obj = try { json.parseToJsonElement(raw) as? JsonObject } catch (e: Exception) { null } ?: return Parsed.Rejected(Reject.NOT_JSON)
        fun int(k: String): Int? = (obj[k] as? JsonPrimitive)?.takeIf { !it.isString }?.intOrNull
        fun str(k: String): String? = (obj[k] as? JsonPrimitive)?.takeIf { it.isString }?.content
        if (int("v") != VERSION) return Parsed.Rejected(Reject.BAD_VERSION)
        val type = InType.entries.firstOrNull { it.wire == str("type") } ?: return Parsed.Rejected(Reject.UNKNOWN_TYPE)
        val rev = int("rev") ?: return Parsed.Rejected(Reject.BAD_REV)
        if (rev < 0) return Parsed.Rejected(Reject.BAD_REV)
        val allowed = when (type) {
            InType.READY -> setOf("v", "type", "rev")
            InType.RENDERED -> setOf("v", "type", "rev", "tokens")
            InType.SELECT -> setOf("v", "type", "rev", "token")
            InType.FAULT -> setOf("v", "type", "rev", "code")
        }
        if (obj.keys != allowed) return Parsed.Rejected(Reject.BAD_SHAPE)
        return when (type) {
            InType.READY -> Parsed.Ok(Inbound.Ready(rev))
            InType.RENDERED -> int("tokens")?.takeIf { it in 0..MAX_TOKENS }?.let { Parsed.Ok(Inbound.Rendered(rev, it)) } ?: Parsed.Rejected(Reject.BAD_SHAPE)
            InType.SELECT -> str("token")?.takeIf { idPattern.matches(it) }?.let { Parsed.Ok(Inbound.Select(rev, it)) } ?: Parsed.Rejected(Reject.BAD_SHAPE)
            InType.FAULT -> Fault.entries.firstOrNull { it.wire == str("code") }?.let { Parsed.Ok(Inbound.Faulted(rev, it)) } ?: Parsed.Rejected(Reject.BAD_SHAPE)
        }
    }

    @Serializable data class ZoneOut(val id: String, val name: String, val order: Int)
    @Serializable data class TokenOut(val id: String, val n: Int, val zone: String, val left: Int, val blocked: Int, val total: Int, val state: String, val task: Boolean)
    @Serializable data class Labels(val done: String, val left: String, val blocked: String)
    @Serializable data class SceneState(
        val v: Int = VERSION,
        val rev: Int,
        val dir: String,
        val reducedMotion: Boolean,
        val tier: String,
        val dark: Boolean,
        val zones: List<ZoneOut>,
        val tokens: List<TokenOut>,
        val labels: Labels,
    )

    /**
     * Builds the minimum scene state. Zones are destination places (room, or room · zone) in restore order;
     * names are user text, truncated. Nothing about photos, notes or people is sent to the page.
     */
    fun scene(s: JobState, rev: Int, rtl: Boolean, reducedMotion: Boolean, reducedTier: Boolean, dark: Boolean, labels: Labels, unplacedName: String): SceneState {
        val zones = ArrayList<ZoneOut>()
        val zoneKey = HashMap<String, String>()
        fun keyOf(room: String?, zone: String?) = "${room ?: "-"}|${zone ?: "-"}"
        var order = 0
        for (r in s.liveRooms) {
            val zs = s.zonesOf(r.id)
            val hasRoomLevel = s.liveItems.any { it.destRoomId == r.id && (it.destZoneId == null || zs.none { z -> z.id == it.destZoneId }) }
            if (hasRoomLevel || zs.isEmpty()) { zoneKey[keyOf(r.id, null)] = r.id; zones += ZoneOut(r.id, r.name.take(MAX_NAME), order++) }
            for (z in zs) { zoneKey[keyOf(r.id, z.id)] = z.id; zones += ZoneOut(z.id, (r.name + " · " + z.name).take(MAX_NAME), order++) }
        }
        val unplacedId = "00000000-0000-0000-0000-000000000000"
        val tokens = s.liveItems.mapNotNull { it ->
            val zid = zoneKey[keyOf(it.destRoomId, it.destZoneId)] ?: zoneKey[keyOf(it.destRoomId, null)] ?: run {
                if (zones.none { z -> z.id == unplacedId }) zones += ZoneOut(unplacedId, unplacedName.take(MAX_NAME), order++)
                unplacedId
            }
            val c = it.counts
            val state = when { c.pending > 0 -> "open"; c.blocked > 0 -> "blocked"; else -> "done" }
            TokenOut(it.id, it.number, zid, c.pending, c.blocked, c.required, state, it.kind == ItemKind.TASK)
        }.take(MAX_TOKENS)
        return SceneState(rev = rev, dir = if (rtl) "rtl" else "ltr", reducedMotion = reducedMotion, tier = if (reducedTier) "reduced" else "full",
            dark = dark, zones = zones.take(MAX_ZONES), tokens = tokens, labels = labels)
    }

    /** Every field is always written: the page checks for the exact key set, including the version. */
    private val out = Json { encodeDefaults = true; explicitNulls = true }

    fun encode(s: SceneState): String = out.encodeToString(SceneState.serializer(), s)

    /**
     * Session guard: fixed origin, main frame only, monotonic revisions, token allow-list and a token-bucket
     * rate limit. Anything else is rejected without side effects.
     */
    class Gate(private val origin: String, private val ratePerSec: Double = 20.0, private val burst: Double = 40.0, private val now: () -> Long = System::nanoTime) {
        private var tokensAvail = burst
        private var last = now()
        var currentRev = 0; private set
        private var knownTokens: Set<String> = emptySet()
        private var lastInboundRev = 0

        fun publish(state: SceneState) {
            require(state.rev > currentRev || (state.rev == 0 && currentRev == 0)) { "revision must increase" }
            currentRev = state.rev
            knownTokens = state.tokens.map { it.id }.toSet()
        }

        fun accept(raw: String, sourceOrigin: String, isMainFrame: Boolean): Parsed {
            if (sourceOrigin != origin || !isMainFrame) return Parsed.Rejected(Reject.BAD_ORIGIN)
            val t = now()
            tokensAvail = minOf(burst, tokensAvail + (t - last) / 1e9 * ratePerSec); last = t
            if (tokensAvail < 1.0) return Parsed.Rejected(Reject.RATE_LIMITED)
            tokensAvail -= 1.0
            val p = parse(raw)
            if (p !is Parsed.Ok) return p
            val m = p.msg
            if (m.rev > currentRev || m.rev < lastInboundRev) return Parsed.Rejected(Reject.STALE)
            if (m is Inbound.Select) {
                if (m.rev != currentRev) return Parsed.Rejected(Reject.STALE)
                if (m.tokenId !in knownTokens) return Parsed.Rejected(Reject.UNKNOWN_TOKEN)
            }
            lastInboundRev = m.rev
            return p
        }
    }
}
