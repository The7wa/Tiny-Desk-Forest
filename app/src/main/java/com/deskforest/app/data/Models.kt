package com.deskforest.app.data

import kotlinx.serialization.Serializable

// ==================== 树苗 & 森林 ====================

enum class Rarity { NORMAL, RARE, LIMITED, SEASON }

enum class Season { SPRING, SUMMER, AUTUMN, WINTER }

@Serializable
data class Sapling(
    val id: String,
    val name: String,
    val rarity: Rarity,
    val trunkColor: Long,
    val canopyColors: List<Long>,
    val deco: String, // FLOWER / STAR / FRUIT / NONE / SNOW
    val unlockDesc: String,
    val season: Season? = null
)

object Saplings {
    val all = listOf(
        Sapling("grass", "小草", Rarity.NORMAL, 0xFF7A5230, listOf(0xFF8BC34A, 0xFFAED581), "NONE", "初始解锁"),
        Sapling("daisy", "雏菊", Rarity.NORMAL, 0xFF7A9B4E, listOf(0xFFFFFFFF, 0xFFFFF176), "FLOWER", "初始解锁"),
        Sapling("tree", "普通绿树", Rarity.NORMAL, 0xFF8D6E63, listOf(0xFF66BB6A, 0xFF81C784), "NONE", "初始解锁"),
        Sapling("sakura", "樱花", Rarity.RARE, 0xFF6D4C41, listOf(0xFFF8BBD0, 0xFFFCE4EC), "FLOWER", "累计专注5小时解锁"),
        Sapling("maple", "枫树", Rarity.RARE, 0xFF5D4037, listOf(0xFFFF7043, 0xFFFF8A65), "NONE", "累计专注5小时解锁"),
        Sapling("peach", "桃树", Rarity.RARE, 0xFF6D4C41, listOf(0xFFFFCDD2, 0xFFF48FB1), "FRUIT", "累计专注5小时解锁"),
        Sapling("star", "星光树", Rarity.LIMITED, 0xFF455A64, listOf(0xFF5C6BC0, 0xFF7986CB), "STAR", "结伴自习1次解锁"),
        Sapling("rainbow", "彩虹树", Rarity.LIMITED, 0xFF795548, listOf(0xFFEF5350, 0xFFFFCA28, 0xFF66BB6A, 0xFF42A5F5), "NONE", "结伴自习3次解锁"),
        Sapling("nightbush", "星空灌木", Rarity.LIMITED, 0xFF4E342E, listOf(0xFF7E57C2, 0xFFB39DDB), "STAR", "结伴自习5次解锁"),
        Sapling("springtree", "飞花树", Rarity.SEASON, 0xFF8D6E63, listOf(0xFFF48FB1, 0xFFFCE4EC), "FLOWER", "春季任务兑换", Season.SPRING),
        Sapling("summertree", "蝉鸣树", Rarity.SEASON, 0xFF6D4C41, listOf(0xFF43A047, 0xFF81C784), "NONE", "夏季任务兑换", Season.SUMMER),
        Sapling("autumntree", "金叶树", Rarity.SEASON, 0xFF5D4037, listOf(0xFFFFB300, 0xFFFF8F00), "NONE", "秋季任务兑换", Season.AUTUMN),
        Sapling("wintertree", "雪绒树", Rarity.SEASON, 0xFF78909C, listOf(0xFFB0BEC5, 0xFFECEFF1), "SNOW", "冬季任务兑换", Season.WINTER)
    )

    fun byId(id: String): Sapling = all.first { it.id == id }
}

// 成长五阶段：种子→嫩芽→小苗→成树→成熟景观树
val STAGE_NAMES = listOf("种子", "嫩芽", "小苗", "成树", "成熟景观树")
val STAGE_THRESHOLDS = listOf(0, 4, 10, 18, 30)

@Serializable
data class Tree(
    val speciesId: String,
    val stage: Int = 0,           // 0..4
    val growth: Int = 0,          // 成长值
    val thirst: Int = 70,         // 0-100，低于20枯萎停长
    val lastWaterDay: String = "",
    val effectUnlocked: Boolean = false
)

@Serializable
data class Plot(
    val index: Int,
    val unlocked: Boolean = false,
    var tree: Tree? = null
)

// ==================== 道具 ====================

@Serializable
data class Inventory(
    val water: Int = 3,
    val fertilizer: Int = 2,
    val premiumFertilizer: Int = 0,
    val points: Int = 0   // 互助积分
)

// ==================== 学习 & 计时 ====================

object Categories {
    val all = listOf("刷题", "背书", "网课", "作业", "复盘", "阅读", "其他")
}

@Serializable
data class DiaryEntry(
    val date: String,
    val text: String,
    val mood: String = "😊",
    val treeCount: Int = 0
)

// ==================== 好友 ====================

@Serializable
data class BoardMessage(val from: String, val text: String, val time: String, val mine: Boolean = false)

@Serializable
data class Friend(
    val id: String,
    val name: String,
    val emoji: String,
    val color: Long,
    val bio: String = "",
    val focusMinutes: Int = 0,
    val mutualCount: Int = 0,
    val forest: List<Plot> = emptyList(),
    val board: List<BoardMessage> = emptyList(),
    val isBot: Boolean = true
)

// ==================== 班级 ====================

@Serializable
data class ClassMember(
    val id: String,
    val name: String,
    val emoji: String,
    val weekMinutes: Int = 0,
    val totalMinutes: Int = 0
)

@Serializable
data class ClassInfo(
    val id: String,
    val name: String,
    val code: String,
    val members: List<ClassMember> = emptyList(),
    val publicForest: List<Plot> = emptyList(),
    val isOwner: Boolean = false
)

// ==================== 结伴自习室 ====================

@Serializable
data class RoomParticipant(
    val name: String,
    val emoji: String,
    val color: Long,
    val focusing: Boolean = true,
    val focusMinutes: Int = 0
)

@Serializable
data class StudyRoom(
    val id: String,
    val name: String,
    val isPrivate: Boolean = false,
    val password: String = "",
    val capacity: Int = 6,
    val online: Int = 1
)

// ==================== 任务 & 勋章 ====================

enum class TaskMetric { FOCUS_SESSIONS, FOCUS_MINUTES, WATER_COUNT, HELP_COUNT, DIARY_COUNT, COMPANION_SESSIONS, PLANT_COUNT }

data class TaskDef(
    val id: String, val title: String, val metric: TaskMetric,
    val target: Int, val rewardWater: Int = 0, val rewardFert: Int = 0,
    val rewardPremium: Int = 0, val rewardPoints: Int = 0
)

object TaskDefs {
    val daily = listOf(
        TaskDef("d_focus1", "完成1次专注", TaskMetric.FOCUS_SESSIONS, 1, rewardWater = 2),
        TaskDef("d_focus30", "累计专注30分钟", TaskMetric.FOCUS_MINUTES, 30, rewardFert = 1),
        TaskDef("d_water3", "给树木浇水3次", TaskMetric.WATER_COUNT, 3, rewardWater = 2),
        TaskDef("d_help1", "好友互助1次", TaskMetric.HELP_COUNT, 1, rewardPoints = 10, rewardFert = 1),
        TaskDef("d_diary1", "写一篇森林日记", TaskMetric.DIARY_COUNT, 1, rewardWater = 2),
        TaskDef("d_plant1", "种植1棵树苗", TaskMetric.PLANT_COUNT, 1, rewardFert = 1)
    )
    val weekly = listOf(
        TaskDef("w_focus300", "本周累计专注300分钟", TaskMetric.FOCUS_MINUTES, 300, rewardPremium = 1, rewardPoints = 30),
        TaskDef("w_companion3", "结伴自习3次", TaskMetric.COMPANION_SESSIONS, 3, rewardPremium = 1),
        TaskDef("w_help5", "好友互助5次", TaskMetric.HELP_COUNT, 5, rewardPoints = 50, rewardFert = 3),
        TaskDef("w_plant5", "种植5棵树苗", TaskMetric.PLANT_COUNT, 5, rewardPremium = 2)
    )
    val season = listOf(
        TaskDef("s_focus600", "本季累计专注600分钟", TaskMetric.FOCUS_MINUTES, 600, rewardPremium = 2, rewardPoints = 100),
        TaskDef("s_plant3", "本季种植3棵当季树木", TaskMetric.PLANT_COUNT, 3, rewardPremium = 1, rewardPoints = 60),
        TaskDef("s_help10", "本季互助10次", TaskMetric.HELP_COUNT, 10, rewardPoints = 120, rewardFert = 5)
    )
}

data class BadgeDef(val id: String, val name: String, val desc: String, val emoji: String)

object BadgeDefs {
    val all = listOf(
        BadgeDef("b_new", "自律萌新", "完成第一次专注", "🌱"),
        BadgeDef("b_focus10", "小试身手", "累计专注10小时", "⏰"),
        BadgeDef("b_focus50", "学霸达人", "累计专注50小时", "📚"),
        BadgeDef("b_focus100", "专注大师", "累计专注100小时", "🏆"),
        BadgeDef("b_streak3", "三日之约", "连续打卡3天", "🔥"),
        BadgeDef("b_streak7", "自律一周", "连续打卡7天", "🔥"),
        BadgeDef("b_streak30", "月度自律王", "连续打卡30天", "👑"),
        BadgeDef("b_gardener", "森林园丁", "种植10棵树", "🌳"),
        BadgeDef("b_forest20", "森林之主", "森林拥有15棵成熟景观树", "🌲"),
        BadgeDef("b_water100", "勤劳浇灌", "累计浇水100次", "💧"),
        BadgeDef("b_friend1", "初次相遇", "添加第一位好友", "🤝"),
        BadgeDef("b_help10", "暖心好友", "好友互助10次", "💗"),
        BadgeDef("b_help50", "互助天使", "好友互助50次", "👼"),
        BadgeDef("b_companion1", "结伴同行", "完成1次结伴自习", "👥"),
        BadgeDef("b_companion10", "同桌情谊", "完成10次结伴自习", "💺"),
        BadgeDef("b_class", "班级之星", "加入或创建一个班级", "🏫"),
        BadgeDef("b_diary10", "日记达人", "累计写10篇森林日记", "📖"),
        BadgeDef("b_season1", "四季使者", "获得任意一棵季节限定树", "🌸"),
        BadgeDef("b_limited", "收藏家", "获得全部3种限定树", "✨"),
        BadgeDef("b_rare", "稀有园丁", "种下一棵稀有树苗", "🌟"),
        BadgeDef("b_night", "夜猫学者", "在夜间(22点后)完成一次专注", "🌙"),
        BadgeDef("b_marathon", "马拉松专注", "单次专注满60分钟", "🏃"),
        BadgeDef("b_points", "积分小富翁", "互助积分达到200", "🪙"),
        BadgeDef("b_all", "全能学霸", "使用过全部7种学习分类", "🎯")
    )
}

// ==================== 装扮 ====================

data class DecoDef(val id: String, val name: String, val kind: String, val unlockDesc: String, val emoji: String)

object DecoDefs {
    // kind: bg教室背景 / desk课桌 / outfit穿搭 / skin森林皮肤
    val all = listOf(
        DecoDef("bg_classic", "经典日间教室", "bg", "默认解锁", "🏫"),
        DecoDef("bg_night", "星光晚自习教室", "bg", "夜间完成1次专注解锁", "🌙"),
        DecoDef("bg_sakura", "樱花教室", "bg", "种下樱花树解锁", "🌸"),
        DecoDef("bg_winter", "冬日雪景教室", "bg", "冬季登录解锁", "❄️"),
        DecoDef("desk_wood", "原木课桌", "desk", "默认解锁", "🪵"),
        DecoDef("desk_rainbow", "彩虹课桌", "desk", "连续打卡3天解锁", "🌈"),
        DecoDef("desk_star", "星星课桌", "desk", "累计专注10小时解锁", "⭐"),
        DecoDef("outfit_blue", "蓝色校服", "outfit", "默认解锁", "🎽"),
        DecoDef("outfit_pink", "粉色卫衣", "outfit", "结伴自习1次解锁", "🧥"),
        DecoDef("outfit_green", "园丁围裙", "outfit", "种植5棵树解锁", "🧑‍🌾"),
        DecoDef("skin_grass", "清新草地", "skin", "默认解锁", "🌿"),
        DecoDef("skin_sakura", "樱花花坡", "skin", "春季登录解锁", "🌸"),
        DecoDef("skin_star", "星空原野", "skin", "累计专注30小时解锁", "🌌")
    )
}

// ==================== 全局状态 ====================

@Serializable
data class Settings(
    val eyeCare: Boolean = false,
    val forestPublic: Boolean = true,
    val chimeVolume: Float = 0.8f,
    val whiteNoise: Boolean = false
)

@Serializable
data class AppState(
    val userId: String = "",
    val nickname: String = "小小森林家",
    val createdAt: Long = 0L,
    // 统计
    val totalFocusMinutes: Int = 0,
    val todayFocusMinutes: Int = 0,
    val focusByDate: Map<String, Int> = emptyMap(),
    val focusByCategory: Map<String, Int> = emptyMap(),
    val categoriesUsed: Set<String> = emptySet(),
    val streakDays: Int = 0,
    val lastStudyDate: String = "",
    val marathonDone: Boolean = false,
    val nightFocusDone: Boolean = false,
    // 森林
    val plots: List<Plot> = emptyList(),
    val inventory: Inventory = Inventory(),
    val unlockedSaplings: Set<String> = setOf("grass", "daisy", "tree"),
    val waterCount: Int = 0,
    val plantCount: Int = 0,
    val plantCountThisSeason: Int = 0,
    val plantedSpecies: Set<String> = emptySet(),
    // 社交
    val friends: List<Friend> = emptyList(),
    val blacklist: Set<String> = emptySet(),
    val companionSessions: Int = 0,
    val helpCount: Int = 0,
    // 班级
    val classes: List<ClassInfo> = emptyList(),
    // 任务
    val dailyProgress: Map<String, Int> = emptyMap(),
    val weeklyProgress: Map<String, Int> = emptyMap(),
    val seasonProgress: Map<String, Int> = emptyMap(),
    val claimedDaily: Set<String> = emptySet(),
    val claimedWeekly: Set<String> = emptySet(),
    val claimedSeason: Set<String> = emptySet(),
    val dailyResetDate: String = "",
    val weeklyResetKey: String = "",
    val seasonResetKey: String = "",
    // 勋章 & 装扮
    val badges: Set<String> = emptySet(),
    val unlockedDecos: Set<String> = setOf("bg_classic", "desk_wood", "outfit_blue", "skin_grass"),
    val equippedBg: String = "bg_classic",
    val equippedDesk: String = "desk_wood",
    val equippedOutfit: String = "outfit_blue",
    val equippedSkin: String = "skin_grass",
    // 日记
    val diary: List<DiaryEntry> = emptyList(),
    // 设置
    val settings: Settings = Settings()
)

// ==================== 工具函数 ====================

fun currentSeason(month: Int = java.util.Calendar.getInstance().get(java.util.Calendar.MONTH) + 1): Season = when (month) {
    in 3..5 -> Season.SPRING
    in 6..8 -> Season.SUMMER
    in 9..11 -> Season.AUTUMN
    else -> Season.WINTER
}

fun seasonName(s: Season) = when (s) {
    Season.SPRING -> "春" ; Season.SUMMER -> "夏" ; Season.AUTUMN -> "秋" ; Season.WINTER -> "冬"
}

fun todayString(): String = java.text.SimpleDateFormat("yyyy-MM-dd", java.util.Locale.CHINA)
    .format(java.util.Date())

fun weekKey(): String {
    val cal = java.util.Calendar.getInstance()
    return "${cal.get(java.util.Calendar.YEAR)}-W${cal.get(java.util.Calendar.WEEK_OF_YEAR)}"
}

fun seasonKey(): String {
    val cal = java.util.Calendar.getInstance()
    return "${cal.get(java.util.Calendar.YEAR)}-S${currentSeason(cal.get(java.util.Calendar.MONTH) + 1)}"
}

fun timeString(): String = java.text.SimpleDateFormat("HH:mm", java.util.Locale.CHINA).format(java.util.Date())

fun initialPlots(): List<Plot> = (0 until 20).map { Plot(it, unlocked = it < 3) }
