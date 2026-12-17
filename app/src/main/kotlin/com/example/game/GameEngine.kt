package com.example.game

import com.example.audio.SfxType
import com.example.audio.SoundEngine
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.max
import kotlin.math.min
import kotlin.math.pow
import kotlin.math.roundToInt
import kotlin.math.sin
import kotlin.math.sqrt
import kotlin.random.Random

class GameEngine(private val sound: SoundEngine) {
    val lock = Any()

    // Resources & gathered totals
    var wood: Float = 140f
    var stone: Float = 50f
    var food: Float = 100f
    var gatheredWood: Float = 0f
    var gatheredStone: Float = 0f
    var gatheredFood: Float = 0f

    // World entities
    val villagers = mutableListOf<VillagerEntity>()
    val buildings = mutableListOf<BuildingEntity>()
    val nodes = mutableListOf<ResourceNode>()
    val particles = mutableListOf<Particle>()
    val floats = mutableListOf<FloatingLabel>()

    var townHall: BuildingEntity
        private set

    // Selection & placement
    val selectedVillagerIds = mutableSetOf<Int>()
    var selBuildingId: Int? = null
    var selPanelDismissed = false

    var placingType: BuildingType? = null
    var ghostX: Float = 0f
    var ghostZ: Float = 0f
    var ghostPlaced: Boolean = false
    var ghostValid: Boolean = false

    // Target ring feedback in 3D
    var targetRingX: Float = 0f
    var targetRingZ: Float = 0f
    var targetRingTimer: Float = 0f

    // Research & training
    val researched = mutableSetOf<String>()
    var researchingId: String? = null
    var researchingTime: Float = 0f
    var trainQueue: Int = 0
    var trainTimer: Float = 0f

    // Progression
    var started: Boolean = false
    var showHelpOverlay: Boolean = true
    var won: Boolean = false
    var showWinOverlay: Boolean = false
    var goalIdx: Int = 0

    // Camera state
    var camTargetX: Float = 0f
    var camTargetZ: Float = 2f
    var camDist: Float = 44f
    var camYaw: Float = 0.6f
    val camPitch: Float = 0.84f

    // UI panels & transient messages
    var buildOpen: Boolean = false
    var techOpen: Boolean = false
    var hintText: String = "Tap a villager, then a tree to chop wood"
    var toastText: String = ""
    var toastTimer: Float = 0f

    var woodBumpTick: Int = 0
    var stoneBumpTick: Int = 0
    var foodBumpTick: Int = 0
    var popBumpTick: Int = 0

    var elapsed: Float = 0f
        private set
    private var mmTimer: Float = 0f
    private var hudTimer: Float = 0f
    private var nextId: Int = 1

    private val _hudState = MutableStateFlow(HudUiState())
    val hudState: StateFlow<HudUiState> = _hudState.asStateFlow()

    private val _floatsState = MutableStateFlow<List<FloatUi>>(emptyList())
    val floatsState: StateFlow<List<FloatUi>> = _floatsState.asStateFlow()

    private val _minimapState = MutableStateFlow(MinimapSnapshot())
    val minimapState: StateFlow<MinimapSnapshot> = _minimapState.asStateFlow()

    init {
        townHall = addBuildingInternal(BuildingType.TOWN_HALL, 0f, 0f, instant = true, rotY = -0.35f, level = 1)
        scatterWorld()
        listOf(3.5f to 4.5f, -4f to 4f, 1f to 6.5f).forEach { (vx, vz) ->
            makeVillagerInternal(vx, vz)
        }
        publishHud()
        publishMinimap()
    }

    private fun rand(a: Float, b: Float): Float = a + Random.nextFloat() * (b - a)
    private fun clamp(v: Float, a: Float, b: Float): Float = max(a, min(b, v))
    private fun dist2(ax: Float, az: Float, bx: Float, bz: Float): Float {
        val dx = ax - bx
        val dz = az - bz
        return dx * dx + dz * dz
    }

    fun lakeAt(x: Float, z: Float, pad: Float = 0f): Lake? {
        for (lk in GameCatalog.LAKES) {
            val dx = (x - lk.x) / (lk.rx + pad)
            val dz = (z - lk.z) / (lk.rz + pad)
            if (dx * dx + dz * dz < 1f) return lk
        }
        return null
    }

    fun inLake(x: Float, z: Float, pad: Float = 0f): Boolean = lakeAt(x, z, pad) != null

    private fun scatterWorld() {
        fun free(x: Float, z: Float, minTown: Float = 11f): Boolean {
            val r = sqrt(x * x + z * z)
            if (r < minTown || r > GameCatalog.WORLD_R - 3f) return false
            if (inLake(x, z, 2.5f)) return false
            for (n in nodes) {
                if (dist2(x, z, n.x, n.z) < 10f) return false
            }
            return true
        }

        val clusters = listOf(
            Triple(-34f, -18f, 18f), Triple(-20f, -40f, 16f), Triple(16f, -42f, 17f),
            Triple(-46f, 12f, 14f), Triple(44f, -28f, 13f), Triple(-10f, 46f, 14f),
            Triple(-72f, -34f, 24f), Triple(-38f, -78f, 24f), Triple(34f, -84f, 25f),
            Triple(78f, -52f, 22f), Triple(-88f, 34f, 22f), Triple(92f, 18f, 22f),
            Triple(-30f, 84f, 24f), Triple(44f, 86f, 22f), Triple(-76f, 72f, 22f),
            Triple(8f, -96f, 20f), Triple(-98f, -12f, 20f), Triple(64f, -88f, 20f)
        )
        for ((cx, cz, cr) in clusters) {
            for (i in 0 until 12) {
                val x = cx + rand(-cr, cr) * 0.75f
                val z = cz + rand(-cr, cr) * 0.75f
                if (free(x, z)) makeTree(x, z)
            }
        }
        var tries = 0
        var placed = 0
        while (placed < 30 && tries++ < 900) {
            val x = rand(-114f, 114f)
            val z = rand(-114f, 114f)
            if (free(x, z)) {
                makeTree(x, z)
                placed++
            }
        }
        tries = 0
        placed = 0
        while (placed < 34 && tries++ < 1200) {
            var rx = rand(16f, 112f)
            var rz = rand(-100f, 16f)
            val roll = Random.nextFloat()
            if (roll < 0.3f) {
                rx = rand(-108f, -26f)
                rz = rand(-104f, -34f)
            } else if (roll < 0.45f) {
                rx = rand(52f, 110f)
                rz = rand(28f, 104f)
            }
            if (free(rx, rz, 13f)) {
                makeRock(rx, rz, placed < 12)
                placed++
            }
        }
        tries = 0
        placed = 0
        while (placed < 26 && tries++ < 1200) {
            var bx = rand(-96f, 96f)
            var bz = rand(14f, 110f)
            val roll2 = Random.nextFloat()
            if (roll2 < 0.3f) {
                bx = rand(-104f, -22f)
                bz = rand(-8f, 66f)
            } else if (roll2 < 0.45f) {
                bx = rand(24f, 104f)
                bz = rand(-70f, -14f)
            }
            if (free(bx, bz)) {
                makeBerries(bx, bz)
                placed++
            }
        }
        // Starter nodes close to town
        val starters = listOf(
            -13f to -6f, -15f to 2f, -11f to 8f,
            12f to -13f, 16f to -8f,
            6f to 15f, -6f to 16f
        )
        starters.forEachIndexed { i, (sx, sz) ->
            when {
                i < 3 -> makeTree(sx, sz)
                i < 5 -> makeRock(sx, sz, false)
                else -> makeBerries(sx, sz)
            }
        }
    }

    private fun makeTree(x: Float, z: Float): ResourceNode {
        val n = ResourceNode(
            id = nextId++,
            kind = ResourceKind.WOOD,
            label = "Tree",
            x = x,
            z = z,
            amount = 130f,
            max = 130f,
            radius = 1.1f,
            isPine = Random.nextFloat() < 0.62f,
            baseScale = rand(0.85f, 1.3f),
            rotY = rand(0f, (PI * 2).toFloat()),
            swayPhase = rand(0f, 6f),
            seed = Random.nextInt()
        )
        nodes.add(n)
        return n
    }

    private fun makeRock(x: Float, z: Float, big: Boolean): ResourceNode {
        val s = if (big) rand(1.5f, 2.1f) else rand(0.9f, 1.4f)
        val n = ResourceNode(
            id = nextId++,
            kind = ResourceKind.STONE,
            label = "Stone outcrop",
            x = x,
            z = z,
            amount = 190f,
            max = 190f,
            radius = 1.5f,
            baseScale = s,
            isBig = big,
            seed = Random.nextInt()
        )
        nodes.add(n)
        return n
    }

    private fun makeBerries(x: Float, z: Float): ResourceNode {
        val n = ResourceNode(
            id = nextId++,
            kind = ResourceKind.FOOD,
            label = "Berry bush",
            x = x,
            z = z,
            amount = 120f,
            max = 120f,
            radius = 1.2f,
            baseScale = 1f,
            seed = Random.nextInt()
        )
        nodes.add(n)
        return n
    }

    private fun makeVillagerInternal(x: Float, z: Float): VillagerEntity {
        val idx = villagers.size
        val v = VillagerEntity(
            id = nextId++,
            name = GameCatalog.VILLAGER_NAMES[idx % GameCatalog.VILLAGER_NAMES.size],
            x = x,
            z = z,
            tx = x,
            tz = z,
            phase = rand(0f, 6f),
            facing = rand(0f, 6.28f),
            speed = rand(3.4f, 4.1f),
            idleT = rand(2f, 7f),
            shirtColorIdx = idx % 8,
            skinColorIdx = Random.nextInt(4),
            hatStyle = Random.nextInt(3)
        )
        villagers.add(v)
        return v
    }

    private fun addBuildingInternal(
        type: BuildingType,
        x: Float,
        z: Float,
        instant: Boolean,
        rotY: Float = 0f,
        level: Int = 1
    ): BuildingEntity {
        val def = GameCatalog.bdef(type)
        val radius = if (type == BuildingType.TOWN_HALL) 4.6f else (def?.radius ?: 3f)
        val b = BuildingEntity(
            id = nextId++,
            type = type,
            x = x,
            z = z,
            rotY = rotY,
            radius = radius,
            hw = def?.hw,
            hd = def?.hd,
            done = instant,
            progress = if (instant) 1f else 0f,
            time = def?.time ?: 6f,
            level = level,
            prodTimer = rand(2f, 6f),
            smokeTimer = rand(0f, 1f),
            roofColorIdx = Random.nextInt(5),
            wallAlt = Random.nextBoolean()
        )
        buildings.add(b)
        if (!instant) spawnDust(x, z, 14)
        return b
    }

    fun hasTech(id: String): Boolean = researched.contains(id)
    fun countBuilt(type: BuildingType): Int = buildings.count { it.type == type && it.done }
    fun houseCount(): Int =
        countBuilt(BuildingType.HOUSE) + countBuilt(BuildingType.ROW_HOUSES) + countBuilt(BuildingType.STONE_HOUSE)

    fun popCap(): Int =
        5 + countBuilt(BuildingType.HOUSE) * 4 +
            countBuilt(BuildingType.ROW_HOUSES) * 12 +
            countBuilt(BuildingType.STONE_HOUSE) * 8 +
            (townHall.level - 1) * 4 +
            (if (hasTech("charter")) 10 else 0)

    fun trainCost(): Int = if (hasTech("charter")) 35 else 50

    fun canAfford(c: Cost): Boolean = wood >= c.wood && stone >= c.stone && food >= c.food
    private fun pay(c: Cost) {
        wood -= c.wood
        stone -= c.stone
        food -= c.food
    }

    fun techReqText(t: TechDef): String {
        val parts = mutableListOf<String>()
        t.reqTech?.let { id -> GameCatalog.tdef(id)?.let { parts.add("${it.name} research") } }
        t.reqBuilding?.let { bt -> GameCatalog.bdef(bt)?.let { parts.add("a ${it.name}") } }
        t.reqHall?.let { lvl -> parts.add("Town Hall Lv $lvl") }
        return if (parts.isNotEmpty()) "Needs: ${parts.joinToString(" + ")}" else ""
    }

    fun techUnlocked(t: TechDef): Boolean {
        if (t.reqTech != null && !hasTech(t.reqTech)) return false
        if (t.reqBuilding != null && countBuilt(t.reqBuilding) == 0) return false
        if (t.reqHall != null && townHall.level < t.reqHall) return false
        return true
    }

    private fun lockReason(def: BuildingDef): String? {
        if (def.needsBuilding != null && countBuilt(def.needsBuilding) == 0) {
            return "needs ${GameCatalog.bdef(def.needsBuilding)?.name ?: "building"}"
        }
        if (def.needsTech != null && !hasTech(def.needsTech)) {
            return "needs ${GameCatalog.tdef(def.needsTech)?.name ?: def.needsTech}"
        }
        return null
    }

    private fun spawnParticles(x: Float, y: Float, z: Float, colorRgb: Int, n: Int, speed: Float, up: Float, life: Float) {
        repeat(n) {
            particles.add(
                Particle(
                    x = x + rand(-0.3f, 0.3f),
                    y = y + rand(-0.2f, 0.2f),
                    z = z + rand(-0.3f, 0.3f),
                    vx = rand(-1f, 1f) * speed,
                    vy = rand(0.5f, 1f) * up,
                    vz = rand(-1f, 1f) * speed,
                    colorRgb = colorRgb,
                    life = life,
                    spin = rand(-6f, 6f)
                )
            )
        }
    }

    private fun spawnDust(x: Float, z: Float, n: Int = 10) {
        spawnParticles(x, 0.5f, z, 0xD8C49A, n, 1.6f, 1.6f, 1f)
    }

    private fun floatText(x: Float, y: Float, z: Float, text: String, colorArgb: Long) {
        floats.add(FloatingLabel(nextId++, x, y, z, text, colorArgb))
    }

    private fun toast(msg: String, sec: Float = 2.6f) {
        toastText = msg
        toastTimer = sec
    }

    private fun nearestNode(kind: ResourceKind, x: Float, z: Float): ResourceNode? {
        var best: ResourceNode? = null
        var bd = Float.MAX_VALUE
        for (n in nodes) {
            if (n.kind == kind && n.amount > 0f) {
                val d = dist2(x, z, n.x, n.z)
                if (d < bd) {
                    bd = d
                    best = n
                }
            }
        }
        return best
    }

    private fun sendToGather(v: VillagerEntity, node: ResourceNode) {
        v.nodeId = node.id
        v.state = VillagerState.TO_NODE
        val a = atan2(v.z - node.z, v.x - node.x)
        v.tx = node.x + cos(a) * (node.radius + 0.75f)
        v.tz = node.z + sin(a) * (node.radius + 0.75f)
    }

    private fun sendToMove(v: VillagerEntity, x: Float, z: Float) {
        v.nodeId = null
        v.state = VillagerState.MOVE
        v.tx = x
        v.tz = z
    }

    private fun dropOffPoint(v: VillagerEntity): Pair<Float, Float> {
        val a = atan2(v.z - townHall.z, v.x - townHall.x)
        return (townHall.x + cos(a) * 5.6f) to (townHall.z + sin(a) * 5.6f)
    }

    private fun findNode(id: Int?): ResourceNode? = if (id == null) null else nodes.firstOrNull { it.id == id }

    private fun updateVillager(v: VillagerEntity, dt: Float, t: Float) {
        val dx = v.tx - v.x
        val dz = v.tz - v.z
        val d = sqrt(dx * dx + dz * dz)

        when (v.state) {
            VillagerState.TO_NODE, VillagerState.MOVE, VillagerState.TO_DROP -> {
                if (d < 0.28f) {
                    val curNode = findNode(v.nodeId)
                    when {
                        v.state == VillagerState.TO_NODE && curNode != null && curNode.amount > 0f -> {
                            v.state = VillagerState.GATHER
                            v.gatherT = 0f
                        }
                        v.state == VillagerState.TO_NODE -> {
                            val nn = curNode?.let { nearestNode(it.kind, v.x, v.z) }
                            if (nn != null) sendToGather(v, nn) else v.state = VillagerState.IDLE
                        }
                        v.state == VillagerState.TO_DROP -> {
                            if (v.carry > 0 && v.carryKind != null) {
                                val kind = v.carryKind!!
                                when (kind) {
                                    ResourceKind.WOOD -> {
                                        wood += v.carry
                                        gatheredWood += v.carry
                                        woodBumpTick++
                                    }
                                    ResourceKind.STONE -> {
                                        stone += v.carry
                                        gatheredStone += v.carry
                                        stoneBumpTick++
                                    }
                                    ResourceKind.FOOD -> {
                                        food += v.carry
                                        gatheredFood += v.carry
                                        foodBumpTick++
                                    }
                                }
                                floatText(v.x, 2.6f, v.z, "+${v.carry} ${kind.label}", kind.floatColorArgb)
                                sound.play(SfxType.DROP)
                                checkGoals()
                                v.carry = 0
                            }
                            if (curNode != null && curNode.amount > 0f) {
                                sendToGather(v, curNode)
                            } else if (curNode != null) {
                                val n2 = nearestNode(curNode.kind, v.x, v.z)
                                if (n2 != null) sendToGather(v, n2)
                                else {
                                    v.nodeId = null
                                    v.state = VillagerState.IDLE
                                }
                            } else {
                                v.state = VillagerState.IDLE
                            }
                        }
                        else -> v.state = VillagerState.IDLE
                    }
                } else {
                    val sp = v.speed * (if (v.carry > 0) 0.92f else 1f) * (if (hasTech("boots")) 1.25f else 1f)
                    v.x += dx / d * sp * dt
                    v.z += dz / d * sp * dt
                    val targetFacing = atan2(dx, dz)
                    var diff = targetFacing - v.facing
                    while (diff > PI) diff -= (PI * 2).toFloat()
                    while (diff < -PI) diff += (PI * 2).toFloat()
                    v.facing += diff * min(1f, dt * 9f)
                }
            }
            VillagerState.GATHER -> {
                val curNode = findNode(v.nodeId)
                if (curNode == null || curNode.amount <= 0f) {
                    val n3 = curNode?.let { nearestNode(it.kind, v.x, v.z) }
                    if (v.carry > 0) {
                        v.state = VillagerState.TO_DROP
                        val dp = dropOffPoint(v)
                        v.tx = dp.first
                        v.tz = dp.second
                        if (n3 != null) v.nodeId = n3.id
                    } else if (n3 != null) {
                        sendToGather(v, n3)
                    } else {
                        v.nodeId = null
                        v.state = VillagerState.IDLE
                    }
                } else {
                    v.facing = atan2(curNode.x - v.x, curNode.z - v.z)
                    var rate = if (hasTech("tools")) 1.3f else 1f
                    if (curNode.kind == ResourceKind.WOOD) {
                        rate *= (1f + countBuilt(BuildingType.LUMBER) * 0.4f) * (if (hasTech("sawblades")) 1.6f else 1f)
                    }
                    if (curNode.kind == ResourceKind.STONE) {
                        rate *= (1f + countBuilt(BuildingType.QUARRY) * 0.4f) * (if (hasTech("deepmining")) 1.6f else 1f)
                    }
                    v.gatherT += dt * rate
                    v.chopSfx -= dt
                    if (v.chopSfx <= 0f) {
                        v.chopSfx = 0.55f
                        val pCol = when (curNode.kind) {
                            ResourceKind.WOOD -> 0xA9743C
                            ResourceKind.STONE -> 0xB6BFC7
                            ResourceKind.FOOD -> 0xC23B4E
                        }
                        spawnParticles(curNode.x, 1.1f, curNode.z, pCol, 3, 1.4f, 2f, 0.55f)
                        sound.play(
                            when (curNode.kind) {
                                ResourceKind.WOOD -> SfxType.CHOP
                                ResourceKind.STONE -> SfxType.MINE
                                ResourceKind.FOOD -> SfxType.PICK
                            }
                        )
                    }
                    if (v.gatherT >= 2.6f) {
                        val cap = if (hasTech("carts")) 16f else 10f
                        val take = min(cap, curNode.amount).toInt().coerceAtLeast(1)
                        curNode.amount = (curNode.amount - take).coerceAtLeast(0f)
                        v.carry = take
                        v.carryKind = curNode.kind
                        if (curNode.amount <= 0f) depleteNode(curNode)
                        v.state = VillagerState.TO_DROP
                        val dp = dropOffPoint(v)
                        v.tx = dp.first
                        v.tz = dp.second
                    }
                }
            }
            VillagerState.IDLE -> {
                v.idleT -= dt
                if (v.idleT <= 0f) {
                    v.idleT = rand(4f, 10f)
                    val a = rand(0f, 6.28f)
                    val dd = rand(4f, 10f)
                    sendToMove(v, clamp(cos(a) * dd, -GameCatalog.WORLD_R, GameCatalog.WORLD_R),
                        clamp(sin(a) * dd, -GameCatalog.WORLD_R, GameCatalog.WORLD_R))
                    v.state = VillagerState.WANDER
                }
            }
            VillagerState.WANDER -> {
                if (d < 0.3f) {
                    v.state = VillagerState.IDLE
                } else {
                    val sp = v.speed * 0.55f * (if (hasTech("boots")) 1.25f else 1f)
                    v.x += dx / d * sp * dt
                    v.z += dz / d * sp * dt
                    v.facing = atan2(dx, dz)
                }
            }
        }

        val lk = lakeAt(v.x, v.z, -0.5f)
        if (lk != null) {
            v.x += (v.x - lk.x) * dt * 2f
            v.z += (v.z - lk.z) * dt * 2f
        }
        v.x = clamp(v.x, -GameCatalog.WORLD_R - 4f, GameCatalog.WORLD_R + 4f)
        v.z = clamp(v.z, -GameCatalog.WORLD_R - 4f, GameCatalog.WORLD_R + 4f)
    }

    private fun depleteNode(node: ResourceNode) {
        val col = if (node.kind == ResourceKind.WOOD) 0x6B9A4A else 0x9AA3AB
        spawnParticles(node.x, 1f, node.z, col, 16, 2.4f, 3f, 1f)
        toast("${node.label} used up — find another one!")
    }

    private fun production(b: BuildingEntity, dt: Float) {
        if (!b.done) return
        b.prodTimer -= dt
        if (b.prodTimer > 0f) return
        val spec = when (b.type) {
            BuildingType.FARM -> Triple(ResourceKind.FOOD, 3f, 6f)
            BuildingType.WINDMILL -> Triple(ResourceKind.FOOD, 7f, 6f)
            BuildingType.BAKERY -> Triple(ResourceKind.FOOD, 9f, 7f)
            BuildingType.LUMBER -> Triple(ResourceKind.WOOD, 2f, 9f)
            BuildingType.QUARRY -> Triple(ResourceKind.STONE, 2f, 9f)
            else -> return
        }
        b.prodTimer = spec.third
        var mult = if (hasTech("engineering")) 1.3f else 1f
        if ((b.type == BuildingType.FARM || b.type == BuildingType.WINDMILL) && hasTech("crops")) mult *= 1.6f
        if (b.type == BuildingType.LUMBER && hasTech("sawblades")) mult *= 2f
        if (b.type == BuildingType.QUARRY && hasTech("deepmining")) mult *= 2f
        val amount = max(1, (spec.second * mult).roundToInt())
        when (spec.first) {
            ResourceKind.WOOD -> {
                wood += amount
                gatheredWood += amount
            }
            ResourceKind.STONE -> {
                stone += amount
                gatheredStone += amount
            }
            ResourceKind.FOOD -> {
                food += amount
                gatheredFood += amount
            }
        }
        floatText(b.x, 4.2f, b.z, "+$amount ${spec.first.label}", spec.first.floatColorArgb)
        checkGoals()
    }

    private fun finishResearch() {
        val id = researchingId ?: return
        val tech = GameCatalog.tdef(id) ?: return
        researched.add(id)
        researchingId = null
        researchingTime = 0f
        toast("Researched: ${tech.name}! ${tech.desc}", 4.2f)
        sound.play(SfxType.GOAL)
        spawnParticles(townHall.x, 6.5f, townHall.z, 0x7FC4EA, 26, 3f, 4f, 1.4f)
        floatText(townHall.x, 7.5f, townHall.z, "${tech.name}!", 0xFFBFE6FF)
        checkGoals()
        publishHud()
    }

    private fun currentGoalProgress(): GoalProgress {
        val total = 10
        if (goalIdx >= total) {
            return GoalProgress(
                text = "Your town is grand! Keep building whatever you like.",
                rewardText = "",
                current = 1,
                target = 1,
                completedAll = true
            )
        }
        val (text, reward, pair) = goalSpec(goalIdx)
        val cur = pair.first.coerceAtMost(pair.second)
        return GoalProgress(
            text = text,
            rewardText = "Reward: ${reward.text()}  ·  $cur / ${pair.second}",
            current = cur,
            target = pair.second,
            completedAll = false
        )
    }

    private fun goalSpec(idx: Int): Triple<String, Cost, Pair<Int, Int>> = when (idx) {
        0 -> Triple("Gather 40 wood — tap a villager, then a tree", Cost(food = 30), gatheredWood.toInt() to 40)
        1 -> Triple("Build 2 houses (Row Houses count too) so more people can move in", Cost(wood = 40), houseCount() to 2)
        2 -> Triple("Grow to 8 villagers (Build button, food each)", Cost(food = 60), villagers.size to 8)
        3 -> Triple("Build a Farm for steady food", Cost(stone = 40), countBuilt(BuildingType.FARM) to 1)
        4 -> Triple("Build a Lumber Mill and a Quarry Hut", Cost(wood = 70),
            ((if (countBuilt(BuildingType.LUMBER) >= 1) 1 else 0) + (if (countBuilt(BuildingType.QUARRY) >= 1) 1 else 0)) to 2)
        5 -> Triple("Build a Workshop", Cost(stone = 60), countBuilt(BuildingType.WORKSHOP) to 1)
        6 -> Triple("Research 2 technologies (Research button)", Cost(wood = 60, stone = 40), researched.size to 2)
        7 -> Triple("Upgrade the Town Hall to Lv 2 (tap it)", Cost(food = 100), townHall.level to 2)
        8 -> Triple("Grow to 14 villagers and 5 houses", Cost(wood = 100, stone = 60),
            (min(villagers.size, 14) + min(houseCount(), 5)) to 19)
        else -> Triple("Upgrade the Town Hall to Lv 3 — a grand town!", Cost(food = 150), townHall.level to 3)
    }

    private fun goalDone(idx: Int): Boolean = when (idx) {
        0 -> gatheredWood >= 40f
        1 -> houseCount() >= 2
        2 -> villagers.size >= 8
        3 -> countBuilt(BuildingType.FARM) >= 1
        4 -> countBuilt(BuildingType.LUMBER) >= 1 && countBuilt(BuildingType.QUARRY) >= 1
        5 -> countBuilt(BuildingType.WORKSHOP) >= 1
        6 -> researched.size >= 2
        7 -> townHall.level >= 2
        8 -> villagers.size >= 14 && houseCount() >= 5
        9 -> townHall.level >= 3
        else -> false
    }

    private fun checkGoals() {
        var changed = false
        while (goalIdx < 10 && goalDone(goalIdx)) {
            val (_, reward, _) = goalSpec(goalIdx)
            wood += reward.wood
            stone += reward.stone
            food += reward.food
            toast("Goal complete! Reward: ${reward.text()}", 3.4f)
            sound.play(SfxType.GOAL)
            spawnParticles(townHall.x, 6f, townHall.z, 0xFFD94D, 26, 3f, 4f, 1.4f)
            goalIdx++
            changed = true
            if (goalIdx >= 10 && !won) {
                won = true
                showWinOverlay = true
                sound.play(SfxType.DONE)
            }
        }
        if (changed) publishHud()
    }

    fun step(rawDt: Float) {
        var needHud = false
        var needMm = false
        synchronized(lock) {
            val dt = rawDt.coerceIn(0.001f, 0.05f)
            elapsed += dt

            if (!started) {
                camYaw += dt * 0.045f
            } else {
                for (v in villagers) updateVillager(v, dt, elapsed)
            }

            if (targetRingTimer > 0f) {
                targetRingTimer -= dt
            }

            if (toastTimer > 0f) {
                toastTimer -= dt
                if (toastTimer <= 0f) {
                    toastTimer = 0f
                    needHud = true
                }
            }

            val rId = researchingId
            if (rId != null) {
                researchingTime += dt
                val rt = GameCatalog.tdef(rId)
                if (rt != null && researchingTime >= rt.time) {
                    finishResearch()
                    needHud = true
                }
            }

            if (trainQueue > 0) {
                trainTimer += dt
                if (trainTimer >= 4f) {
                    trainTimer = 0f
                    trainQueue--
                    val a = rand(0f, 6.28f)
                    val nv = makeVillagerInternal(cos(a) * 5.5f, sin(a) * 5.5f + 2f)
                    spawnParticles(nv.x, 1.6f, nv.z, 0xFFE27A, 14, 1.6f, 2.6f, 1f)
                    floatText(nv.x, 3f, nv.z, "${nv.name} arrived!", 0xFFBFE3A8)
                    toast("${nv.name} has moved to Pine Hollow! (${villagers.size}/${popCap()} people)")
                    sound.play(SfxType.POP)
                    popBumpTick++
                    checkGoals()
                    needHud = true
                }
            }

            for (b in buildings) {
                if (!b.done) {
                    val mult = if (hasTech("engineering")) 0.7f else 1f
                    b.progress += dt / (b.time * mult)
                    if (Random.nextFloat() < dt * 7f) {
                        spawnDust(b.x + rand(-2f, 2f), b.z + rand(-2f, 2f), 2)
                    }
                    if (b.progress >= 1f) {
                        b.progress = 1f
                        b.done = true
                        spawnParticles(b.x, 3f, b.z, 0xFFD94D, 22, 2.6f, 3.4f, 1.2f)
                        val nm = if (b.type == BuildingType.TOWN_HALL) "Town Hall Lv ${b.level}" else (GameCatalog.bdef(b.type)?.name ?: "")
                        floatText(b.x, 5f, b.z, "$nm built!", 0xFFFFE27A)
                        toast("$nm is finished!")
                        sound.play(SfxType.DONE)
                        if (b.hw != null) popBumpTick++
                        checkGoals()
                        needHud = true
                    }
                }
                production(b, dt)
                if (b.done && (b.type == BuildingType.HOUSE || b.type == BuildingType.ROW_HOUSES ||
                        b.type == BuildingType.STONE_HOUSE || b.type == BuildingType.BAKERY ||
                        b.type == BuildingType.WORKSHOP || b.type == BuildingType.TOWN_HALL)) {
                    b.smokeTimer -= dt
                    if (b.smokeTimer <= 0f) {
                        b.smokeTimer = rand(0.7f, 1.4f)
                        spawnParticles(b.x + 1.2f, 4.6f, b.z - 0.6f, 0xF2F2F2, 1, 0.25f, 1.1f, 1.6f)
                    }
                }
            }

            for (i in particles.indices.reversed()) {
                val pt = particles[i]
                pt.t += dt
                pt.vy -= 5.5f * dt
                pt.x += pt.vx * dt
                pt.y += pt.vy * dt
                pt.z += pt.vz * dt
                if (pt.y < 0.08f) {
                    pt.y = 0.08f
                    pt.vy = 0f
                }
                pt.rot += pt.spin * dt
                if (pt.t >= pt.life) particles.removeAt(i)
            }

            for (i in floats.indices.reversed()) {
                val f = floats[i]
                f.t += dt
                if (f.t > 1.5f) floats.removeAt(i)
            }

            mmTimer -= dt
            if (mmTimer <= 0f) {
                mmTimer = 0.25f
                needMm = true
            }
            hudTimer -= dt
            if (hudTimer <= 0f) {
                hudTimer = 0.5f
                needHud = true
            }
        }
        if (needHud) publishHud()
        if (needMm) publishMinimap()
    }

    fun updateProjectedFloats(
        viewProjMatrix: FloatArray,
        viewportW: Int,
        viewportH: Int
    ) {
        val list: List<FloatUi>
        synchronized(lock) {
            if (floats.isEmpty()) {
                if (_floatsState.value.isNotEmpty()) _floatsState.value = emptyList()
                return
            }
            list = floats.mapNotNull { f ->
                val wy = f.worldY + f.t * 1.4f
                val vec = floatArrayOf(f.worldX, wy, f.worldZ, 1f)
                val out = FloatArray(4)
                android.opengl.Matrix.multiplyMV(out, 0, viewProjMatrix, 0, vec, 0)
                if (out[3] <= 0.01f) return@mapNotNull null
                val ndcX = out[0] / out[3]
                val ndcY = out[1] / out[3]
                val sx = (ndcX * 0.5f + 0.5f) * viewportW
                val sy = (-ndcY * 0.5f + 0.5f) * viewportH
                val alpha = (1f - (f.t / 1.5f)).coerceIn(0f, 1f)
                FloatUi(f.id, f.text, f.colorArgb, sx, sy, alpha)
            }
        }
        _floatsState.value = list
    }

    // --- Placement Logic ---
    private fun buildingHalf(b: BuildingEntity): Pair<Float, Float> {
        if (b.hw != null && b.hd != null) return b.hw to b.hd
        if (b.type == BuildingType.TOWN_HALL) return 4.6f to 3.4f
        return (b.radius * 0.85f) to (b.radius * 0.85f)
    }

    private fun snapPlacement(def: BuildingDef, rawX: Float, rawZ: Float): Pair<Float, Float> {
        if (!def.snap || def.hw == null || def.hd == null) return rawX to rawZ
        val x = (rawX / 3.6f).roundToInt() * 3.6f
        val z = (rawZ / 4f).roundToInt() * 4f
        var best: Pair<Float, Float>? = null
        var bd = 7f
        for (b in buildings) {
            if (b.hw == null || b.hd == null) continue
            val sideX = listOf(b.x - (def.hw + b.hw + 0.2f), b.x + (def.hw + b.hw + 0.2f))
            for (cx in sideX) {
                val d = dist2(x, z, cx, b.z)
                if (d < bd) {
                    bd = d
                    best = cx to b.z
                }
            }
            val frontZ = listOf(b.z - (def.hd + b.hd + 0.3f), b.z + (def.hd + b.hd + 0.3f))
            for (cz in frontZ) {
                val d = dist2(x, z, b.x, cz)
                if (d < bd) {
                    bd = d
                    best = b.x to cz
                }
            }
        }
        return best ?: (x to z)
    }

    private fun placementValid(def: BuildingDef, x: Float, z: Float): Boolean {
        if (def.hw != null && def.hd != null) {
            val corners = listOf(
                (x - def.hw) to (z - def.hd),
                (x + def.hw) to (z - def.hd),
                (x - def.hw) to (z + def.hd),
                (x + def.hw) to (z + def.hd)
            )
            for ((cx, cz) in corners) {
                if (sqrt(cx * cx + cz * cz) > GameCatalog.WORLD_R - 1f) return false
                if (inLake(cx, cz, 0.4f)) return false
            }
            for (b in buildings) {
                val bh = buildingHalf(b)
                if (abs(x - b.x) < def.hw + bh.first + 0.05f &&
                    abs(z - b.z) < def.hd + bh.second + 0.05f) return false
            }
            for (n in nodes) {
                if (n.amount <= 0f) continue
                val cx = clamp(n.x, x - def.hw, x + def.hw)
                val cz = clamp(n.z, z - def.hd, z + def.hd)
                if (dist2(n.x, n.z, cx, cz) < (n.radius * 0.75f).pow(2)) return false
            }
            return true
        }
        if (sqrt(x * x + z * z) > GameCatalog.WORLD_R - 2f) return false
        if (inLake(x, z, def.radius * 0.7f)) return false
        for (b in buildings) {
            if (b.hw != null && b.hd != null) {
                val qx = clamp(x, b.x - b.hw, b.x + b.hw)
                val qz = clamp(z, b.z - b.hd, b.z + b.hd)
                if (dist2(x, z, qx, qz) < (def.radius * 0.85f).pow(2)) return false
            } else {
                val rr = b.radius + def.radius + 0.6f
                if (dist2(x, z, b.x, b.z) < rr * rr) return false
            }
        }
        for (n in nodes) {
            if (n.amount <= 0f) continue
            val r2 = n.radius + def.radius * 0.8f
            if (dist2(x, z, n.x, n.z) < r2 * r2) return false
        }
        return true
    }

    // --- User Intents ---
    fun startGame() {
        synchronized(lock) {
            started = true
            showHelpOverlay = false
            toast("Welcome to Pine Hollow! Tap a villager, then a tree.", 3.6f)
        }
        sound.play(SfxType.DONE)
        publishHud()
    }

    fun openHelp() {
        synchronized(lock) { showHelpOverlay = true }
        sound.play(SfxType.CLICK)
        publishHud()
    }

    fun closeHelp() {
        synchronized(lock) {
            showHelpOverlay = false
            started = true
        }
        sound.play(SfxType.CLICK)
        publishHud()
    }

    fun dismissWin() {
        synchronized(lock) { showWinOverlay = false }
        sound.play(SfxType.CLICK)
        publishHud()
    }

    fun toggleSound() {
        sound.soundOn = !sound.soundOn
        if (sound.soundOn) sound.play(SfxType.CLICK)
        publishHud()
    }

    fun toggleBuildOpen() {
        synchronized(lock) {
            if (placingType != null) {
                placingType = null
                ghostPlaced = false
                hintText = ""
                buildOpen = true
            } else {
                if (!buildOpen && techOpen) techOpen = false
                buildOpen = !buildOpen
            }
        }
        sound.play(SfxType.CLICK)
        publishHud()
    }

    fun toggleTechOpen() {
        synchronized(lock) {
            if (placingType != null) {
                placingType = null
                ghostPlaced = false
                hintText = ""
                techOpen = true
            } else {
                if (!techOpen && buildOpen) buildOpen = false
                techOpen = !techOpen
            }
        }
        sound.play(SfxType.CLICK)
        publishHud()
    }

    fun closeDrawers() {
        synchronized(lock) {
            buildOpen = false
            techOpen = false
        }
        publishHud()
    }

    fun onBuildCardClick(type: BuildingType) {
        synchronized(lock) {
            if (!started) return
            if (type == BuildingType.VILLAGER) {
                trainVillagerInternal()
                publishHud()
                return
            }
            val def = GameCatalog.bdef(type) ?: return
            val locked = lockReason(def)
            if (locked != null) {
                val msg = if (def.needsTech != null) {
                    "Research ${GameCatalog.tdef(def.needsTech)?.name ?: def.needsTech} first (Research button) to unlock the ${def.name}."
                } else {
                    "Build a Workshop first to unlock the ${def.name}."
                }
                toast(msg)
                sound.play(SfxType.ERROR)
                publishHud()
                return
            }
            if (!canAfford(def.cost)) {
                toast("Not enough resources for a ${def.name} (${def.cost.text()}). Send villagers to gather!")
                sound.play(SfxType.ERROR)
                publishHud()
                return
            }
            if (placingType == type) {
                placingType = null
                ghostPlaced = false
                hintText = ""
            } else {
                buildOpen = false
                techOpen = false
                placingType = type
                selectedVillagerIds.clear()
                selBuildingId = null
                ghostPlaced = false
                ghostValid = false
                hintText = if (def.snap) {
                    "Tap the land — houses snap side by side in neat rows"
                } else {
                    "Tap a clear patch of grass for your ${def.name}"
                }
            }
        }
        sound.play(SfxType.CLICK)
        publishHud()
    }

    private fun trainVillagerInternal() {
        val cost = Cost(food = trainCost())
        if (villagers.size + trainQueue >= popCap()) {
            toast("No free beds! Build houses or Row Houses first (${villagers.size}/${popCap()} people).")
            sound.play(SfxType.ERROR)
            return
        }
        if (!canAfford(cost)) {
            toast("A new villager needs ${cost.food} food. Gather berries or build a Farm.")
            sound.play(SfxType.ERROR)
            return
        }
        pay(cost)
        trainQueue++
        sound.play(SfxType.POP)
        toast("A new villager is on their way to the Town Hall…")
    }

    fun moveGhost(rawX: Float, rawZ: Float) {
        synchronized(lock) {
            val pt = placingType ?: return
            val def = GameCatalog.bdef(pt) ?: return
            val cx = clamp(rawX, -GameCatalog.WORLD_R, GameCatalog.WORLD_R)
            val cz = clamp(rawZ, -GameCatalog.WORLD_R, GameCatalog.WORLD_R)
            val (sx, sz) = snapPlacement(def, cx, cz)
            ghostX = sx
            ghostZ = sz
            ghostPlaced = true
            ghostValid = placementValid(def, sx, sz) && canAfford(def.cost)
            sound.play(if (ghostValid) SfxType.CLICK else SfxType.ERROR)
        }
        publishHud()
    }

    fun confirmPlacing() {
        synchronized(lock) {
            val pt = placingType ?: return
            val def = GameCatalog.bdef(pt) ?: return
            if (!ghostPlaced || !ghostValid) return
            if (!canAfford(def.cost)) {
                toast("Not enough resources anymore.")
                sound.play(SfxType.ERROR)
                publishHud()
                return
            }
            pay(def.cost)
            val rotY = if (def.snap) 0f else {
                rand(-0.15f, 0.15f) + if (def.type == BuildingType.FARM) 0f else (PI.toFloat() / 2f * Random.nextInt(4) * 0.5f)
            }
            val b = addBuildingInternal(def.type, ghostX, ghostZ, instant = false, rotY = rotY)
            sound.play(SfxType.BUILD)
            spawnDust(b.x, b.z, 16)
            toast("Building a ${def.name}…")
            placingType = null
            ghostPlaced = false
            hintText = if (def.hw != null) "Going up! Place the next one right beside it to make a row." else ""
        }
        publishHud()
    }

    fun cancelPlacing(reopenBuild: Boolean = false) {
        synchronized(lock) {
            placingType = null
            ghostPlaced = false
            hintText = ""
            if (reopenBuild) buildOpen = true
        }
        sound.play(SfxType.CLICK)
        publishHud()
    }

    fun startResearch(techId: String) {
        synchronized(lock) {
            val t = GameCatalog.tdef(techId) ?: return
            if (researchingId != null) {
                val curName = GameCatalog.tdef(researchingId!!)?.name ?: ""
                toast("Already researching $curName — one at a time!")
                sound.play(SfxType.ERROR)
                publishHud()
                return
            }
            if (!techUnlocked(t)) {
                toast("${t.name} ${techReqText(t).lowercase()}.")
                sound.play(SfxType.ERROR)
                publishHud()
                return
            }
            if (!canAfford(t.cost)) {
                toast("Not enough resources for ${t.name} (${t.cost.text()}).")
                sound.play(SfxType.ERROR)
                publishHud()
                return
            }
            pay(t.cost)
            researchingId = t.id
            researchingTime = 0f
            toast("Researching ${t.name}… (${t.time.toInt()} seconds)")
            sound.play(SfxType.POP)
        }
        publishHud()
    }

    fun onSelectionAction(actionId: String) {
        synchronized(lock) {
            when (actionId) {
                "gather_wood", "gather_stone", "gather_food" -> {
                    val kind = when (actionId) {
                        "gather_wood" -> ResourceKind.WOOD
                        "gather_stone" -> ResourceKind.STONE
                        else -> ResourceKind.FOOD
                    }
                    selectedVillagerIds.forEach { vid ->
                        val sv = villagers.firstOrNull { it.id == vid } ?: return@forEach
                        val n = nearestNode(kind, sv.x, sv.z)
                        if (n != null) sendToGather(sv, n)
                    }
                    sound.play(SfxType.CLICK)
                    hintText = "Off to gather ${kind.label}! They'll carry it back to the Town Hall."
                    selPanelDismissed = true
                }
                "everyone" -> {
                    selectedVillagerIds.clear()
                    villagers.forEach { selectedVillagerIds.add(it.id) }
                    sound.play(SfxType.CLICK)
                }
                "stop" -> {
                    selectedVillagerIds.forEach { vid ->
                        val sv = villagers.firstOrNull { it.id == vid } ?: return@forEach
                        sv.nodeId = null
                        sv.state = VillagerState.IDLE
                    }
                    sound.play(SfxType.CLICK)
                }
                "dismiss_villager" -> {
                    selPanelDismissed = true
                    val cnt = selectedVillagerIds.size
                    val first = villagers.firstOrNull { it.id in selectedVillagerIds }
                    hintText = if (cnt == 1 && first != null) {
                        "${first.name} selected — tap a tree, rock or berry bush"
                    } else {
                        "$cnt villagers selected — tap a tree, rock or berry bush"
                    }
                }
                "train_villager" -> trainVillagerInternal()
                "upgrade_hall" -> upgradeTownHallInternal()
                "dismiss_building" -> selBuildingId = null
            }
        }
        publishHud()
    }

    private fun upgradeTownHallInternal() {
        if (townHall.level >= 3) return
        val cost = if (townHall.level == 1) Cost(wood = 150, stone = 100) else Cost(wood = 250, stone = 180, food = 100)
        if (townHall.level == 1 && countBuilt(BuildingType.WORKSHOP) == 0) {
            toast("Build a Workshop first to upgrade the Town Hall.")
            sound.play(SfxType.ERROR)
            return
        }
        if (!canAfford(cost)) {
            toast("Not enough resources to upgrade yet.")
            sound.play(SfxType.ERROR)
            return
        }
        pay(cost)
        val lvl = townHall.level + 1
        buildings.removeAll { it.id == townHall.id }
        townHall = addBuildingInternal(BuildingType.TOWN_HALL, 0f, 0f, instant = false, rotY = -0.35f, level = lvl)
        townHall.time = 12f
        selBuildingId = townHall.id
        toast("Upgrading the Town Hall to Lv $lvl…")
        sound.play(SfxType.BUILD)
        spawnDust(0f, 0f, 30)
    }

    // --- 3D Scene Tap Handling ---
    fun handleWorldTap(hitVillagerId: Int?, hitNodeId: Int?, hitBuildingId: Int?, groundX: Float?, groundZ: Float?) {
        synchronized(lock) {
            if (!started) return
            if (placingType != null) {
                if (groundX != null && groundZ != null) {
                    val pt = placingType!!
                    val def = GameCatalog.bdef(pt)
                    if (def != null) {
                        val cx = clamp(groundX, -GameCatalog.WORLD_R, GameCatalog.WORLD_R)
                        val cz = clamp(groundZ, -GameCatalog.WORLD_R, GameCatalog.WORLD_R)
                        val (sx, sz) = snapPlacement(def, cx, cz)
                        ghostX = sx
                        ghostZ = sz
                        ghostPlaced = true
                        ghostValid = placementValid(def, sx, sz) && canAfford(def.cost)
                        sound.play(if (ghostValid) SfxType.CLICK else SfxType.ERROR)
                    }
                }
                publishHud()
                return
            }

            if (hitVillagerId != null) {
                val v = villagers.firstOrNull { it.id == hitVillagerId }
                if (v != null) {
                    selectedVillagerIds.clear()
                    selectedVillagerIds.add(v.id)
                    selBuildingId = null
                    selPanelDismissed = false
                    sound.play(SfxType.CLICK)
                    hintText = "${v.name} selected — now tap a tree, rock or berry bush"
                    spawnParticles(v.x, 2.2f, v.z, 0x7FE07A, 6, 1f, 1.6f, 0.6f)
                    publishHud()
                    return
                }
            }

            if (hitNodeId != null) {
                val node = nodes.firstOrNull { it.id == hitNodeId && it.amount > 0f }
                if (node != null) {
                    if (selectedVillagerIds.isNotEmpty()) {
                        val selList = villagers.filter { it.id in selectedVillagerIds }
                        selList.forEachIndexed { idx, v ->
                            var targetNode = node
                            if (idx > 0 && Random.nextFloat() < 0.5f) {
                                val alt = nearestNode(node.kind, v.x + rand(-6f, 6f), v.z + rand(-6f, 6f))
                                if (alt != null) targetNode = alt
                            }
                            sendToGather(v, targetNode)
                        }
                        targetRingX = node.x
                        targetRingZ = node.z
                        targetRingTimer = 0.9f
                        sound.play(SfxType.CLICK)
                        hintText = "Off to gather ${node.kind.label}! They'll carry it back to the Town Hall."
                        selPanelDismissed = true
                    } else {
                        selBuildingId = null
                        selectedVillagerIds.clear()
                        toast("${node.label}: ${kotlin.math.ceil(node.amount).toInt()} ${node.kind.label} left. Select a villager first, then tap it.")
                    }
                    publishHud()
                    return
                }
            }

            if (hitBuildingId != null) {
                val b = buildings.firstOrNull { it.id == hitBuildingId }
                if (b != null) {
                    selBuildingId = b.id
                    selectedVillagerIds.clear()
                    selPanelDismissed = false
                    sound.play(SfxType.CLICK)
                    publishHud()
                    return
                }
            }

            if (groundX != null && groundZ != null) {
                if (selectedVillagerIds.isNotEmpty()) {
                    val selList = villagers.filter { it.id in selectedVillagerIds }
                    selList.forEachIndexed { i, v ->
                        val a = i.toFloat() / max(1, selList.size) * (PI.toFloat() * 2f)
                        val r = if (i > 0) 1.4f else 0f
                        sendToMove(
                            v,
                            clamp(groundX + cos(a) * r, -GameCatalog.WORLD_R, GameCatalog.WORLD_R),
                            clamp(groundZ + sin(a) * r, -GameCatalog.WORLD_R, GameCatalog.WORLD_R)
                        )
                    }
                    targetRingX = groundX
                    targetRingZ = groundZ
                    targetRingTimer = 0.7f
                    sound.play(SfxType.CLICK)
                    selPanelDismissed = true
                } else {
                    selBuildingId = null
                }
                publishHud()
            }
        }
    }

    // --- Camera Controls ---
    fun panBy(dx: Float, dy: Float) {
        synchronized(lock) {
            val scale = camDist / 900f
            val s = sin(camYaw)
            val c = cos(camYaw)
            camTargetX = clamp(camTargetX - (c * dx + s * dy) * scale * 1.6f, -GameCatalog.WORLD_R, GameCatalog.WORLD_R)
            camTargetZ = clamp(camTargetZ - (-s * dx + c * dy) * scale * 1.6f, -GameCatalog.WORLD_R, GameCatalog.WORLD_R)
        }
    }

    fun zoomBy(factor: Float) {
        synchronized(lock) {
            camDist = clamp(camDist * factor, 18f, 128f)
        }
    }

    fun rotateBy(deltaRad: Float) {
        synchronized(lock) {
            camYaw += deltaRad
        }
    }

    fun resetCameraHome() {
        synchronized(lock) {
            camTargetX = 0f
            camTargetZ = 2f
            camDist = 44f
        }
        sound.play(SfxType.CLICK)
        publishMinimap()
    }

    fun jumpCameraTo(nx: Float, nz: Float) {
        synchronized(lock) {
            camTargetX = clamp(nx * (GameCatalog.WORLD_R + 8f), -GameCatalog.WORLD_R, GameCatalog.WORLD_R)
            camTargetZ = clamp(nz * (GameCatalog.WORLD_R + 8f), -GameCatalog.WORLD_R, GameCatalog.WORLD_R)
        }
        sound.play(SfxType.CLICK)
        publishMinimap()
    }

    fun handleBackPress(): Boolean {
        var handled = false
        synchronized(lock) {
            when {
                showWinOverlay -> {
                    showWinOverlay = false
                    handled = true
                }
                showHelpOverlay && started -> {
                    showHelpOverlay = false
                    handled = true
                }
                placingType != null -> {
                    placingType = null
                    ghostPlaced = false
                    hintText = ""
                    handled = true
                }
                buildOpen -> {
                    buildOpen = false
                    handled = true
                }
                techOpen -> {
                    techOpen = false
                    handled = true
                }
                selectedVillagerIds.isNotEmpty() || selBuildingId != null -> {
                    selectedVillagerIds.clear()
                    selBuildingId = null
                    selPanelDismissed = false
                    handled = true
                }
            }
        }
        if (handled) publishHud()
        return handled
    }

    fun publishMinimap() {
        val snap: MinimapSnapshot
        synchronized(lock) {
            val nodeDots = nodes.mapNotNull { n ->
                if (n.amount <= 0f) null
                else MinimapDot(
                    n.x, n.z,
                    when (n.kind) {
                        ResourceKind.WOOD -> 0xFF2E6B34
                        ResourceKind.STONE -> 0xFFB6BFC7
                        ResourceKind.FOOD -> 0xFFC23B4E
                    },
                    4f
                )
            }
            val bDots = buildings.map { b ->
                MinimapDot(
                    b.x, b.z,
                    if (b.type == BuildingType.TOWN_HALL) 0xFFFFD94D else 0xFFF3E3C2,
                    if (b.type == BuildingType.TOWN_HALL) 9f else 6f
                )
            }
            val vDots = villagers.map { it.x to it.z }
            snap = MinimapSnapshot(nodeDots, bDots, vDots, camTargetX, camTargetZ, camDist)
        }
        _minimapState.value = snap
    }

    fun publishHud() {
        val ui: HudUiState
        synchronized(lock) {
            val curPopCap = popCap()
            val tCost = trainCost()
            val buildCards = GameCatalog.BUILDINGS.map { def ->
                val locked = lockReason(def)
                val effCost = if (def.type == BuildingType.VILLAGER) Cost(food = tCost) else def.cost
                val sub = when {
                    def.type == BuildingType.VILLAGER && trainQueue > 0 -> "training… ($trainQueue)"
                    locked != null -> locked
                    else -> def.sub
                }
                val popFull = def.type == BuildingType.VILLAGER && (villagers.size + trainQueue >= curPopCap)
                BuildCardUi(
                    def = def,
                    effectiveCost = effCost,
                    costText = effCost.text(),
                    subText = sub,
                    lockedReason = locked,
                    canAfford = canAfford(effCost),
                    isSelected = placingType == def.type,
                    popFull = popFull
                )
            }

            val techCards = GameCatalog.TECHS.map { t ->
                val done = hasTech(t.id)
                val active = researchingId == t.id
                val unlocked = techUnlocked(t)
                val prog = if (active) clamp(researchingTime / t.time, 0f, 1f) else 0f
                val rem = if (active) max(0, kotlin.math.ceil(t.time - researchingTime).toInt()) else 0
                TechCardUi(
                    def = t,
                    done = done,
                    active = active,
                    unlocked = unlocked,
                    canAfford = canAfford(t.cost),
                    reqText = techReqText(t),
                    progress = prog,
                    remainingSec = rem
                )
            }

            val selPanel = buildSelectionUi(curPopCap, tCost)
            val placingDef = placingType?.let { GameCatalog.bdef(it) }
            val placeMsg = when {
                placingDef == null -> ""
                !ghostPlaced -> "Place the ${placingDef.name} — tap the land"
                ghostValid -> "${placingDef.name} here? (${placingDef.cost.text()})"
                else -> "Can't build there — try clear grass"
            }

            val lvlLabel = when (townHall.level) {
                1 -> "Hamlet · Town Hall Lv 1"
                2 -> "Village · Town Hall Lv 2"
                else -> "Grand Town · Town Hall Lv ${townHall.level}"
            }

            ui = HudUiState(
                wood = wood.toInt(),
                stone = stone.toInt(),
                food = food.toInt(),
                pop = villagers.size,
                popCap = curPopCap,
                townTitle = "Pine Hollow",
                townLevelText = lvlLabel,
                woodBumpTick = woodBumpTick,
                stoneBumpTick = stoneBumpTick,
                foodBumpTick = foodBumpTick,
                popBumpTick = popBumpTick,
                goal = currentGoalProgress(),
                hint = hintText,
                toastMsg = toastText,
                toastVisible = toastTimer > 0f,
                buildOpen = buildOpen,
                techOpen = techOpen,
                researchBusy = researchingId != null,
                placingBuilding = placingDef,
                ghostPlaced = ghostPlaced,
                ghostValid = ghostValid,
                placeText = placeMsg,
                buildCards = buildCards,
                techCards = techCards,
                selection = selPanel,
                started = started,
                showHelpOverlay = showHelpOverlay,
                showWinOverlay = showWinOverlay,
                winText = "Pine Hollow is now a grand town of ${villagers.size} people, with ${buildings.size} buildings. The valley is yours — keep growing it however you like.",
                soundOn = sound.soundOn
            )
        }
        _hudState.value = ui
    }

    private fun buildSelectionUi(curPopCap: Int, tCost: Int): SelectionPanelUi {
        if (selPanelDismissed && (selectedVillagerIds.isNotEmpty() || selBuildingId != null)) {
            return SelectionPanelUi(false)
        }
        if (selectedVillagerIds.isNotEmpty()) {
            val sel = villagers.filter { it.id in selectedVillagerIds }
            if (sel.isEmpty()) return SelectionPanelUi(false)
            val title = if (sel.size == 1) sel[0].name else "${sel.size} villagers"
            val first = sel[0]
            val desc = if (sel.size == 1) {
                when {
                    first.state == VillagerState.GATHER -> {
                        val kindLabel = findNode(first.nodeId)?.kind?.label ?: ""
                        "Gathering $kindLabel…"
                    }
                    first.carry > 0 && first.carryKind != null -> "Carrying ${first.carry} ${first.carryKind!!.label} home."
                    else -> "Tap a tree, rock or berries."
                }
            } else {
                "Tap a tree, rock or berries."
            }
            val actions = mutableListOf(
                SelectionActionUi("Chop", true, "gather_wood"),
                SelectionActionUi("Mine", true, "gather_stone"),
                SelectionActionUi("Berries", true, "gather_food")
            )
            if (sel.size < villagers.size) {
                actions.add(SelectionActionUi("Everyone", true, "everyone"))
            }
            actions.add(SelectionActionUi("Stop", true, "stop"))
            actions.add(SelectionActionUi("✕", true, "dismiss_villager"))
            return SelectionPanelUi(true, title, desc, actions)
        }
        val bId = selBuildingId
        if (bId != null) {
            val b = buildings.firstOrNull { it.id == bId } ?: return SelectionPanelUi(false)
            if (b.type == BuildingType.TOWN_HALL) {
                val title = "Town Hall — Lv ${b.level}"
                val desc = when (b.level) {
                    1 -> "The heart of Pine Hollow. Villagers drop off everything here. Upgrade it to grow your town (needs a Workshop)."
                    2 -> "A fine village hall. One more upgrade makes Pine Hollow a grand town."
                    else -> "A grand town hall! Pine Hollow has flourished."
                }
                val actions = mutableListOf(
                    SelectionActionUi("Train villager · $tCost food", true, "train_villager")
                )
                if (b.level < 3) {
                    val cost = if (b.level == 1) Cost(wood = 150, stone = 100) else Cost(wood = 250, stone = 180, food = 100)
                    val needWorkshop = b.level == 1 && countBuilt(BuildingType.WORKSHOP) == 0
                    val label = "Upgrade to Lv ${b.level + 1} · ${cost.text()}" + (if (needWorkshop) " · needs Workshop" else "")
                    actions.add(SelectionActionUi(label, !needWorkshop && canAfford(cost), "upgrade_hall"))
                }
                actions.add(SelectionActionUi("✕", true, "dismiss_building"))
                return SelectionPanelUi(true, title, desc, actions)
            } else {
                val def = GameCatalog.bdef(b.type) ?: return SelectionPanelUi(false)
                val title = def.name + (if (b.done) "" else " (building…)")
                val extra = if (b.type == BuildingType.HOUSE || b.type == BuildingType.ROW_HOUSES || b.type == BuildingType.STONE_HOUSE) {
                    " Beds: ${villagers.size} / $curPopCap used."
                } else ""
                return SelectionPanelUi(
                    visible = true,
                    title = title,
                    desc = def.desc + extra,
                    actions = listOf(SelectionActionUi("✕", true, "dismiss_building"))
                )
            }
        }
        return SelectionPanelUi(false)
    }
}
