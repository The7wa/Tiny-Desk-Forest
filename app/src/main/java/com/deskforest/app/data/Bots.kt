package com.deskforest.app.data

import kotlin.random.Random

// 模拟社交数据：本应用为纯单机演示版，好友/榜单/结伴房间均由本地模拟机器人生成
object Bots {
    private val names = listOf(
        "柠檬精不酸", "熬夜冠军", "奶茶三分糖", "板栗小丸子", "风起的清晨", "一勺星星糖",
        "考研上岸中", "背单词达人", "数学小天才", "森林小鹿", "打盹的猫", "云朵邮递员",
        "晚自习骑士", "草莓布丁", "极光漫游者", "宁静致远", "向阳而生", "芝士土豆泥",
        "氢气球少女", "静水流深", "竹林听雨", "面包超人", "橘子汽水", "月色温柔"
    )
    private val emojis = listOf("🐰", "🐱", "🦊", "🐻", "🐼", "🐣", "🦉", "🐳", "🌸", "🍀", "⭐", "🌈")
    private val colors = listOf(
        0xFFFFB3BA, 0xFFFFDFBA, 0xFFFFFFBA, 0xFFBAFFC9, 0xFFBAE1FF, 0xFFE0BBE4,
        0xFFFFC4DD, 0xFFB5EAD7, 0xFFC7CEEA, 0xFFFFDAC1
    )
    private val bios = listOf(
        "一起加油，冲向目标！", "今天也要好好专注呀", "考上理想的学校！", "慢慢来，比较快",
        "专注使我快乐", "为梦想努力的普通人", "打卡 day N，坚持！", "安静学习，共同进步"
    )

    fun friendId(seed: Int): String = "DF${(10000000 + seed * 7919) % 99999999}"

    fun makeFriend(index: Int, seedBase: Int): Friend {
        val rnd = Random(seedBase + index * 1013)
        val name = names[index % names.size]
        val id = friendId(seedBase + index)
        val focus = rnd.nextInt(60, 2400)
        val forest = makeBotForest(seedBase + index * 7)
        val mutual = rnd.nextInt(0, 8)
        val board = listOf(
            BoardMessage(name, "你的森林好治愈，一起加油！", "昨天 20:15"),
            BoardMessage(name, "今天也一起专注吧 (๑•̀ㅂ•́)و", "今天 08:30")
        )
        return Friend(
            id = id, name = name, emoji = emojis[index % emojis.size],
            color = colors[index % colors.size], bio = bios[index % bios.size],
            focusMinutes = focus, mutualCount = mutual, forest = forest, board = board
        )
    }

    fun makeBotForest(seed: Int): List<Plot> {
        val rnd = Random(seed)
        val count = rnd.nextInt(3, 9)
        val species = listOf("tree", "daisy", "grass", "sakura", "maple", "peach")
        return (0 until 20).map { i ->
            if (i < count) {
                val sp = species[rnd.nextInt(species.size)]
                Plot(i, unlocked = true, tree = Tree(sp, stage = rnd.nextInt(1, 5), growth = rnd.nextInt(0, 30), thirst = rnd.nextInt(30, 100)))
            } else Plot(i, unlocked = i < 6)
        }
    }

    fun defaultFriends(seedBase: Int = 20260906): List<Friend> = (0 until 6).map { makeFriend(it, seedBase) }

    fun recommendedFriends(seedBase: Int = 20260906, exclude: Set<String>): List<Friend> =
        (6 until 14).map { makeFriend(it, seedBase) }.filter { it.id !in exclude }

    fun defaultRooms(): List<StudyRoom> = listOf(
        StudyRoom("r1", "高三冲刺·静音房", online = 5),
        StudyRoom("r2", "考研上岸小屋", online = 4),
        StudyRoom("r3", "期末周自救小组", online = 6),
        StudyRoom("r4", "清晨早起自习室", online = 3),
        StudyRoom("r5", "深夜安静书房", isPrivate = true, password = "1122", online = 2)
    )

    fun roomParticipants(roomId: String, roomName: String, online: Int): List<RoomParticipant> {
        val rnd = Random(roomId.hashCode())
        return (1 until online.coerceIn(2, 6)).map { i ->
            val n = names[(roomId.hashCode() + i * 31).mod(names.size)]
            RoomParticipant(
                name = n, emoji = emojis[(i + roomId.length) % emojis.size],
                color = colors[(i * 3 + roomId.length) % colors.size],
                focusing = rnd.nextFloat() > 0.25f,
                focusMinutes = rnd.nextInt(10, 180)
            )
        }
    }

    fun classMembers(code: String, className: String): List<ClassMember> {
        val rnd = Random(code.hashCode() + className.hashCode())
        return names.shuffled(rnd).take(rnd.nextInt(5, 9)).mapIndexed { i, n ->
            ClassMember(
                id = "cm$i", name = n, emoji = emojis[i % emojis.size],
                weekMinutes = rnd.nextInt(60, 1200), totalMinutes = rnd.nextInt(600, 12000)
            )
        }
    }

    fun classForest(code: String): List<Plot> {
        val rnd = Random(code.hashCode())
        val species = listOf("tree", "sakura", "maple", "star", "rainbow")
        return (0 until 20).map { i ->
            if (i < 8) {
                Plot(i, unlocked = true, tree = Tree(species[rnd.nextInt(species.size)], stage = rnd.nextInt(2, 5), growth = 20, thirst = 80))
            } else Plot(i, unlocked = i < 12)
        }
    }
}
