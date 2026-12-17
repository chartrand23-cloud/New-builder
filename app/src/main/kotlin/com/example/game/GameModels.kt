package com.example.game

enum class ResourceKind(val label: String, val floatColorArgb: Long) {
    WOOD("wood", 0xFFFFCF8A),
    STONE("stone", 0xFFD5DDE5),
    FOOD("food", 0xFFFFE27A)
}

data class Cost(
    val wood: Int = 0,
    val stone: Int = 0,
    val food: Int = 0
) {
    fun text(): String {
        val parts = mutableListOf<String>()
        if (wood > 0) parts.add("$wood wood")
        if (stone > 0) parts.add("$stone stone")
        if (food > 0) parts.add("$food food")
        return parts.joinToString(" · ")
    }
}

enum class BuildingType(val id: String) {
    TOWN_HALL("townhall"),
    VILLAGER("villager"),
    HOUSE("house"),
    ROW_HOUSES("rowhouses"),
    STONE_HOUSE("stonehouse"),
    BAKERY("bakery"),
    FARM("farm"),
    LUMBER("lumber"),
    QUARRY("quarry"),
    WORKSHOP("workshop"),
    WINDMILL("windmill"),
    PARK("park")
}

data class BuildingDef(
    val type: BuildingType,
    val name: String,
    val cost: Cost,
    val sub: String,
    val desc: String,
    val radius: Float = 3f,
    val time: Float = 6f,
    val hw: Float? = null,
    val hd: Float? = null,
    val snap: Boolean = false,
    val needsBuilding: BuildingType? = null,
    val needsTech: String? = null
)

data class TechDef(
    val id: String,
    val tier: Int,
    val name: String,
    val cost: Cost,
    val time: Float,
    val desc: String,
    val reqTech: String? = null,
    val reqBuilding: BuildingType? = null,
    val reqHall: Int? = null
)

data class Lake(
    val x: Float,
    val z: Float,
    val rx: Float,
    val rz: Float
)

data class ResourceNode(
    val id: Int,
    val kind: ResourceKind,
    val label: String,
    val x: Float,
    val z: Float,
    var amount: Float,
    val max: Float,
    val radius: Float,
    val isPine: Boolean = false,
    val baseScale: Float = 1f,
    val rotY: Float = 0f,
    val swayPhase: Float = 0f,
    val isBig: Boolean = false,
    val seed: Int = 0
)

data class BuildingEntity(
    val id: Int,
    val type: BuildingType,
    val x: Float,
    val z: Float,
    val rotY: Float,
    val radius: Float,
    val hw: Float?,
    val hd: Float?,
    var done: Boolean,
    var progress: Float,
    var time: Float,
    var level: Int = 1,
    var prodTimer: Float = 4f,
    var smokeTimer: Float = 0.5f,
    val roofColorIdx: Int = 0,
    val wallAlt: Boolean = false
)

enum class VillagerState {
    IDLE, WANDER, TO_NODE, GATHER, TO_DROP, MOVE
}

data class VillagerEntity(
    val id: Int,
    val name: String,
    var x: Float,
    var z: Float,
    var tx: Float,
    var tz: Float,
    var state: VillagerState = VillagerState.IDLE,
    var nodeId: Int? = null,
    var carry: Int = 0,
    var carryKind: ResourceKind? = null,
    var gatherT: Float = 0f,
    val phase: Float,
    var facing: Float,
    val speed: Float,
    var idleT: Float,
    var chopSfx: Float = 0f,
    val shirtColorIdx: Int,
    val skinColorIdx: Int,
    val hatStyle: Int
)

data class Particle(
    var x: Float,
    var y: Float,
    var z: Float,
    var vx: Float,
    var vy: Float,
    var vz: Float,
    val colorRgb: Int,
    val life: Float,
    var t: Float = 0f,
    val spin: Float = 0f,
    var rot: Float = 0f
)

data class FloatingLabel(
    val id: Int,
    val worldX: Float,
    val worldY: Float,
    val worldZ: Float,
    val text: String,
    val colorArgb: Long,
    var t: Float = 0f,
    var screenX: Float = -1000f,
    var screenY: Float = -1000f,
    var onScreen: Boolean = false
)

data class GoalProgress(
    val text: String,
    val rewardText: String,
    val current: Int,
    val target: Int,
    val completedAll: Boolean
)

data class TechCardUi(
    val def: TechDef,
    val done: Boolean,
    val active: Boolean,
    val unlocked: Boolean,
    val canAfford: Boolean,
    val reqText: String,
    val progress: Float,
    val remainingSec: Int
)

data class BuildCardUi(
    val def: BuildingDef,
    val effectiveCost: Cost,
    val costText: String,
    val subText: String,
    val lockedReason: String?,
    val canAfford: Boolean,
    val isSelected: Boolean,
    val popFull: Boolean
)

data class SelectionActionUi(
    val label: String,
    val enabled: Boolean = true,
    val actionId: String
)

data class SelectionPanelUi(
    val visible: Boolean,
    val title: String = "",
    val desc: String = "",
    val actions: List<SelectionActionUi> = emptyList()
)

data class FloatUi(
    val id: Int,
    val text: String,
    val colorArgb: Long,
    val xPx: Float,
    val yPx: Float,
    val alpha: Float
)

data class MinimapDot(
    val x: Float,
    val z: Float,
    val colorArgb: Long,
    val sizeDp: Float
)

data class MinimapSnapshot(
    val nodes: List<MinimapDot> = emptyList(),
    val buildings: List<MinimapDot> = emptyList(),
    val villagers: List<Pair<Float, Float>> = emptyList(),
    val camTargetX: Float = 0f,
    val camTargetZ: Float = 2f,
    val camDist: Float = 44f
)

data class HudUiState(
    val wood: Int = 140,
    val stone: Int = 50,
    val food: Int = 100,
    val pop: Int = 3,
    val popCap: Int = 5,
    val townTitle: String = "Pine Hollow",
    val townLevelText: String = "Hamlet · Town Hall Lv 1",
    val woodBumpTick: Int = 0,
    val stoneBumpTick: Int = 0,
    val foodBumpTick: Int = 0,
    val popBumpTick: Int = 0,
    val goal: GoalProgress = GoalProgress("Gather 40 wood — tap a villager, then a tree", "", 0, 40, false),
    val hint: String = "Tap a villager, then a tree to chop wood",
    val toastMsg: String = "",
    val toastVisible: Boolean = false,
    val buildOpen: Boolean = false,
    val techOpen: Boolean = false,
    val researchBusy: Boolean = false,
    val placingBuilding: BuildingDef? = null,
    val ghostPlaced: Boolean = false,
    val ghostValid: Boolean = false,
    val placeText: String = "Tap the land to place it",
    val buildCards: List<BuildCardUi> = emptyList(),
    val techCards: List<TechCardUi> = emptyList(),
    val selection: SelectionPanelUi = SelectionPanelUi(false),
    val started: Boolean = false,
    val showHelpOverlay: Boolean = true,
    val showWinOverlay: Boolean = false,
    val winText: String = "",
    val soundOn: Boolean = true
)

object GameCatalog {
    const val WORLD_R = 118f

    val LAKES = listOf(
        Lake(30f, 22f, 15f, 10f),
        Lake(-74f, -60f, 14f, 9.5f),
        Lake(82f, 66f, 16f, 11f)
    )

    val BUILDINGS = listOf(
        BuildingDef(
            type = BuildingType.VILLAGER,
            name = "Villager",
            cost = Cost(food = 50),
            sub = "+1 worker",
            desc = "A new worker joins your town. Needs a free bed (build houses)."
        ),
        BuildingDef(
            type = BuildingType.HOUSE,
            name = "House",
            cost = Cost(wood = 30),
            sub = "+4 beds",
            radius = 2.6f,
            time = 5f,
            hw = 1.7f,
            hd = 1.85f,
            snap = true,
            desc = "A cosy home for 4 people. Houses snap side by side in neat rows to save space."
        ),
        BuildingDef(
            type = BuildingType.ROW_HOUSES,
            name = "Row Houses",
            cost = Cost(wood = 80),
            sub = "+12 beds, saves space",
            radius = 5.4f,
            time = 9f,
            hw = 5.3f,
            hd = 1.85f,
            snap = true,
            desc = "Three homes joined in a row — 12 beds in the space of a street. Snaps neatly beside other houses."
        ),
        BuildingDef(
            type = BuildingType.STONE_HOUSE,
            name = "Stone House",
            cost = Cost(wood = 40, stone = 60),
            sub = "+8 beds, same space",
            radius = 2.6f,
            time = 8f,
            hw = 1.7f,
            hd = 1.85f,
            snap = true,
            needsTech = "masonry",
            desc = "Two storeys of stone: 8 beds in the footprint of one house. Snaps into rows too. Needs Masonry research."
        ),
        BuildingDef(
            type = BuildingType.BAKERY,
            name = "Bakery",
            cost = Cost(wood = 70, stone = 50),
            sub = "lots of food",
            radius = 3.2f,
            time = 9f,
            needsTech = "ovens",
            desc = "Fresh bread every day — brings in plenty of food. Needs Baking Ovens research."
        ),
        BuildingDef(
            type = BuildingType.FARM,
            name = "Farm",
            cost = Cost(wood = 40),
            sub = "+food",
            radius = 3.6f,
            time = 6f,
            desc = "Wheat fields that steadily bring in food."
        ),
        BuildingDef(
            type = BuildingType.LUMBER,
            name = "Lumber Mill",
            cost = Cost(wood = 70, stone = 20),
            sub = "faster chopping",
            radius = 3.2f,
            time = 8f,
            desc = "Villagers chop wood 40% faster, plus a little wood trickles in."
        ),
        BuildingDef(
            type = BuildingType.QUARRY,
            name = "Quarry Hut",
            cost = Cost(wood = 60, stone = 30),
            sub = "faster mining",
            radius = 3.2f,
            time = 8f,
            desc = "Villagers mine stone 40% faster, plus a little stone trickles in."
        ),
        BuildingDef(
            type = BuildingType.WORKSHOP,
            name = "Workshop",
            cost = Cost(wood = 90, stone = 50),
            sub = "unlocks more",
            radius = 3.4f,
            time = 10f,
            desc = "Unlocks the Windmill and lets you upgrade the Town Hall."
        ),
        BuildingDef(
            type = BuildingType.WINDMILL,
            name = "Windmill",
            cost = Cost(wood = 80, stone = 40),
            sub = "lots of food",
            radius = 3f,
            time = 10f,
            needsBuilding = BuildingType.WORKSHOP,
            desc = "Grinds grain all day — brings in plenty of food. Needs a Workshop."
        ),
        BuildingDef(
            type = BuildingType.PARK,
            name = "Town Park",
            cost = Cost(wood = 40, stone = 20),
            sub = "fountain & flowers",
            radius = 3.6f,
            time = 6f,
            desc = "A fountain, benches and flower beds for everyone to enjoy."
        )
    )

    val TECHS = listOf(
        TechDef("tools", 1, "Better Tools", Cost(wood = 50, stone = 20), 15f,
            "Sharper axes and picks — all gathering is 30% faster."),
        TechDef("boots", 1, "Sturdy Boots", Cost(wood = 20, food = 40), 15f,
            "Villagers walk 25% faster everywhere."),
        TechDef("crops", 1, "Crop Rotation", Cost(wood = 40, food = 50), 20f,
            "Farms and windmills bring in 60% more food.", reqBuilding = BuildingType.FARM),
        TechDef("carts", 2, "Wheelbarrows", Cost(wood = 80, stone = 30), 25f,
            "Villagers carry 16 at a time instead of 10.", reqTech = "tools"),
        TechDef("sawblades", 2, "Sawmill Blades", Cost(wood = 60, stone = 60), 25f,
            "Chopping is 60% faster and the Lumber Mill trickles in double wood.",
            reqTech = "tools", reqBuilding = BuildingType.LUMBER),
        TechDef("deepmining", 2, "Deep Mining", Cost(wood = 60, stone = 60), 25f,
            "Mining is 60% faster and the Quarry Hut trickles in double stone.",
            reqBuilding = BuildingType.QUARRY),
        TechDef("masonry", 2, "Masonry", Cost(wood = 60, stone = 100), 30f,
            "Unlocks the Stone House — 8 beds in the space of one house.",
            reqBuilding = BuildingType.WORKSHOP),
        TechDef("ovens", 3, "Baking Ovens", Cost(wood = 80, stone = 60, food = 60), 35f,
            "Unlocks the Bakery, for lots of steady food.",
            reqTech = "crops", reqBuilding = BuildingType.WORKSHOP),
        TechDef("charter", 3, "Town Charter", Cost(wood = 100, stone = 80), 35f,
            "+10 beds for the town, and new villagers cost only 35 food.",
            reqHall = 2),
        TechDef("engineering", 3, "Grand Engineering", Cost(wood = 150, stone = 150), 45f,
            "All building production +30%, and new buildings go up 30% faster.",
            reqTech = "masonry", reqHall = 2)
    )

    val VILLAGER_NAMES = listOf(
        "Ada", "Ben", "Cora", "Dan", "Elsie", "Finn", "Greta", "Hugo", "Ivy", "Jonas",
        "Kira", "Liam", "Mabel", "Nils", "Opal", "Piotr", "Rosa", "Silas", "Tessa", "Ulf"
    )

    fun bdef(type: BuildingType): BuildingDef? = BUILDINGS.firstOrNull { it.type == type }
    fun tdef(id: String): TechDef? = TECHS.firstOrNull { it.id == id }
}
