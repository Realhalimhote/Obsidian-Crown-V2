package com.example.game.ui.components

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.example.game.model.SkillId

/**
 * Crisp 12x12 medieval pixel-art sprite renderer ensuring 100% visual consistency
 * across every skill, item, monster, boss, pet, and region.
 */
@Composable
fun PixelSprite(
  spriteKey: String,
  modifier: Modifier = Modifier,
  size: Dp = 32.dp,
  tintAccent: Color? = null,
) {
  val grid = remember(spriteKey, tintAccent) { resolvePixelGrid(spriteKey, tintAccent) }
  Canvas(modifier = modifier.size(size)) {
    val cols = grid.width
    val rows = grid.height
    val cellW = this.size.width / cols
    val cellH = this.size.height / rows
    for (r in 0 until rows) {
      val rowStr = grid.rows[r]
      for (c in 0 until cols) {
        val ch = rowStr[c]
        if (ch != '.') {
          val color = grid.palette[ch] ?: continue
          drawRect(
            color = color,
            topLeft = Offset(c * cellW, r * cellH),
            size = Size(cellW + 0.5f, cellH + 0.5f),
          )
        }
      }
    }
  }
}

@Composable
fun SkillPixelIcon(skillId: SkillId, size: Dp = 28.dp) {
  val key = when (skillId) {
    SkillId.ATTACK -> "weapon_sword"
    SkillId.STRENGTH -> "weapon_battleaxe"
    SkillId.DEFENSE -> "armor_shield"
    SkillId.RANGED -> "weapon_shortbow"
    SkillId.WOODCUTTING -> "tool_axe"
    SkillId.MINING -> "tool_pickaxe"
    SkillId.FISHING -> "tool_rod"
    SkillId.COOKING -> "skill_cooking"
    SkillId.SMITHING -> "skill_smithing"
    SkillId.CRAFTING -> "skill_crafting"
    SkillId.ALCHEMY -> "potion_healing"
    SkillId.ENCHANTING -> "gem_crystal_shard"
    SkillId.PRAYER -> "bones_bones"
    SkillId.THIEVING -> "skill_thieving"
    SkillId.HUNTING -> "mob_wolf"
  }
  PixelSprite(spriteKey = key, size = size)
}

private data class PixelGrid(
  val width: Int,
  val height: Int,
  val rows: List<String>,
  val palette: Map<Char, Color>,
)

private val defaultPixelGridCache = HashMap<String, PixelGrid>(64)

private fun resolvePixelGrid(key: String, accentOverride: Color?): PixelGrid {
  val k = key.lowercase()
  if (accentOverride == null) {
    synchronized(defaultPixelGridCache) {
      defaultPixelGridCache[k]?.let { return it }
    }
    val built = buildPixelGrid(k, null)
    synchronized(defaultPixelGridCache) {
      defaultPixelGridCache.getOrPut(k) { built }
    }
    return built
  }
  return buildPixelGrid(k, accentOverride)
}

private fun buildPixelGrid(k: String, accentOverride: Color?): PixelGrid {
  return when {
    k.contains("sword") || k.contains("dagger") || k.contains("spear") -> PixelGrid(
      12, 12,
      listOf(
        ".........MM.",
        "........MMM.",
        ".......MMm..",
        "......MMm...",
        ".....MMm....",
        "....MMm.....",
        "..GGMm......",
        "...GG.......",
        "..W.GG......",
        ".W..........",
        "G...........",
        "............",
      ),
      mapOf('M' to (accentOverride ?: Color(0xFFB5BEC9)), 'm' to Color(0xFF7B8594), 'G' to Color(0xFFC9AA65), 'W' to Color(0xFF7D5333)),
    )

    k.contains("axe") || k.contains("mace") -> PixelGrid(
      12, 12,
      listOf(
        "....MMMM....",
        "...MMMMMM...",
        "...MMMmmW...",
        "....MM..W...",
        "........W...",
        ".......W....",
        "......W.....",
        ".....W......",
        "....W.......",
        "...W........",
        "..G.........",
        "............",
      ),
      mapOf('M' to (accentOverride ?: Color(0xFFA7B1BD)), 'm' to Color(0xFF6B7482), 'W' to Color(0xFF8C5A37), 'G' to Color(0xFFC9AA65)),
    )

    k.contains("pickaxe") -> PixelGrid(
      12, 12,
      listOf(
        "..MMMMMMMM..",
        ".MMmm..mmMM.",
        ".M...WW...M.",
        ".....WW.....",
        "....WW......",
        "....WW......",
        "...WW.......",
        "...WW.......",
        "..WW........",
        "..WW........",
        ".GG.........",
        "............",
      ),
      mapOf('M' to (accentOverride ?: Color(0xFF9EB0C4)), 'm' to Color(0xFF5D6A7B), 'W' to Color(0xFF8C5A37), 'G' to Color(0xFFC9AA65)),
    )

    k.contains("rod") -> PixelGrid(
      12, 12,
      listOf(
        ".........WW.",
        "........W.S.",
        ".......W..S.",
        "......W...S.",
        ".....W....S.",
        "....W.....S.",
        "...W......S.",
        "..W......BS.",
        ".G.......BB.",
        ".G..........",
        "............",
        "............",
      ),
      mapOf('W' to Color(0xFF9C6942), 'S' to Color(0xFFC8D0DC), 'B' to Color(0xFF559DD7), 'G' to Color(0xFFC9AA65)),
    )

    k.contains("bow") -> PixelGrid(
      12, 12,
      listOf(
        "....WW......",
        "...W..S.....",
        "..W....S....",
        ".W......S...",
        ".W......S...",
        ".W......S...",
        ".W......S...",
        "..W....S....",
        "...W..S.....",
        "....WW......",
        "............",
        "............",
      ),
      mapOf('W' to (accentOverride ?: Color(0xFF9E6A3E)), 'S' to Color(0xFFD0D5DD)),
    )

    k.contains("ammo") -> PixelGrid(
      12, 12,
      listOf(
        ".........MM.",
        "........MMM.",
        ".......WMM..",
        "......W.....",
        ".....W......",
        "....W.......",
        "...W........",
        "..FW........",
        ".FF.........",
        ".F..........",
        "............",
        "............",
      ),
      mapOf('M' to Color(0xFFB5BEC9), 'W' to Color(0xFF8C5A37), 'F' to Color(0xFFE0E4EC)),
    )

    k.contains("shield") -> PixelGrid(
      12, 12,
      listOf(
        "..GGGGGGGG..",
        ".GMMMMMMMMG.",
        ".GMGGMMGGMG.",
        ".GMMGGGGMMG.",
        ".GMMGGGGMMG.",
        ".GMGGMMGGMG.",
        ".GMMMMMMMMG.",
        "..GMMMMMMG..",
        "...GMMMMG...",
        "....GMMG....",
        ".....GG.....",
        "............",
      ),
      mapOf('M' to (accentOverride ?: Color(0xFF5E6B7D)), 'G' to Color(0xFFC9AA65)),
    )

    k.contains("helmet") || k.contains("hood") -> PixelGrid(
      12, 12,
      listOf(
        "...MMMMMM...",
        "..MMMMMMMM..",
        ".MMmmmmmmMM.",
        ".MM......MM.",
        ".MM..BB..MM.",
        ".MM......MM.",
        ".MMmmmmmmMM.",
        "..MM....MM..",
        "............",
        "............",
        "............",
        "............",
      ),
      mapOf('M' to (accentOverride ?: Color(0xFF8D99A8)), 'm' to Color(0xFF545E6C), 'B' to Color(0xFF14171E)),
    )

    k.contains("chest") || k.contains("tunic") || k.contains("legs") || k.contains("chaps") || k.contains("gloves") || k.contains("boots") -> PixelGrid(
      12, 12,
      listOf(
        "..MM....MM..",
        ".MMMMMMMMMM.",
        ".MMMGGGGMMM.",
        "..MMMMMMMM..",
        "..MMMMMMMM..",
        "..MMmmmmMM..",
        "..MMmmmmMM..",
        "..MMMMMMMM..",
        "..MMM..MMM..",
        "..MM....MM..",
        "............",
        "............",
      ),
      mapOf('M' to (accentOverride ?: Color(0xFF7B8797)), 'm' to Color(0xFF4C5562), 'G' to Color(0xFFC9AA65)),
    )

    k.contains("ore_") -> {
      val oreColor = when {
        k.contains("coal") -> Color(0xFF3A3E47)
        k.contains("copper") -> Color(0xFFC87545)
        k.contains("tin") -> Color(0xFF9BA5B2)
        k.contains("iron") -> Color(0xFF7B8594)
        k.contains("silver") -> Color(0xFFD2DAE4)
        k.contains("gold") -> Color(0xFFD8B24E)
        k.contains("cobalt") -> Color(0xFF4F88D1)
        k.contains("titanium") -> Color(0xFFB8C7D9)
        else -> Color(0xFF8FA7BF)
      }
      PixelGrid(
        12, 12,
        listOf(
          "....RRRR....",
          "..RRROORRR..",
          ".RROOORROOR.",
          ".RRROOORRRR.",
          ".ROORRRROOR.",
          ".RRRRROORRR.",
          "..RRRROORR..",
          "...RRRRRR...",
          "............",
          "............",
          "............",
          "............",
        ),
        mapOf('R' to Color(0xFF515763), 'O' to oreColor),
      )
    }

    k.contains("bar_") -> {
      val barColor = when {
        k.contains("copper") -> Color(0xFFC87545)
        k.contains("bronze") -> Color(0xFFB3864E)
        k.contains("gold") -> Color(0xFFD8B24E)
        k.contains("silver") -> Color(0xFFD7DEE8)
        k.contains("cobalt") -> Color(0xFF538AD4)
        else -> Color(0xFF939FAE)
      }
      PixelGrid(
        12, 12,
        listOf(
          "............",
          "............",
          "...BBBBBB...",
          "..BHHHHHHB..",
          ".BHHHHHHHHB.",
          ".BBBBBBBBBB.",
          ".BDDDDDDDDB.",
          "..BBBBBBBB..",
          "............",
          "............",
          "............",
          "............",
        ),
        mapOf('B' to barColor, 'H' to barColor.copy(alpha = 0.85f), 'D' to Color(0xFF3E4450)),
      )
    }

    k.contains("log_") -> PixelGrid(
      12, 12,
      listOf(
        "............",
        "...WWWWWW...",
        "..WDDDDDDW..",
        ".WCCCCCCCCW.",
        ".WCCCCCCCCW.",
        ".WDDDDDDDDW.",
        ".WCCCCCCCCW.",
        "..WWWWWWWW..",
        "............",
        "............",
        "............",
        "............",
      ),
      mapOf('W' to Color(0xFF6B462B), 'D' to Color(0xFF4F321E), 'C' to Color(0xFFB5885B)),
    )

    k.contains("food_") -> {
      val isCooked = k.contains("cooked")
      PixelGrid(
        12, 12,
        listOf(
          "............",
          "....FFFF....",
          "..FFFFFFFF..",
          ".FFFHHHHFFF.",
          ".FFFFFFFFFF.",
          "..FFFFFFFF..",
          "...FF..FF...",
          "............",
          "............",
          "............",
          "............",
          "............",
        ),
        mapOf(
          'F' to if (isCooked) Color(0xFFD17E47) else Color(0xFFD99595),
          'H' to if (isCooked) Color(0xFFE6AC73) else Color(0xFFEEC4C4),
        ),
      )
    }

    k.contains("potion") -> PixelGrid(
      12, 12,
      listOf(
        "....GGGG....",
        ".....GG.....",
        "....GGGG....",
        "...G....G...",
        "..G......G..",
        ".G.LLLLLL.G.",
        ".G.LLLLLL.G.",
        ".G.LLHHLL.G.",
        "..GLLLLLLG..",
        "...GGGGGG...",
        "............",
        "............",
      ),
      mapOf('G' to Color(0xFF96A5B8), 'L' to (accentOverride ?: Color(0xFFC96161)), 'H' to Color(0xFFEAA0A0)),
    )

    k.contains("gem_") -> PixelGrid(
      12, 12,
      listOf(
        ".....GG.....",
        "....GGGG....",
        "...GGHHGG...",
        "..GGHHHHGG..",
        "..GGGGGGGG..",
        "...GGGGGG...",
        "....GGGG....",
        ".....GG.....",
        "............",
        "............",
        "............",
        "............",
      ),
      mapOf('G' to Color(0xFF559DD7), 'H' to Color(0xFF9FD2FA)),
    )

    k.contains("bones") -> PixelGrid(
      12, 12,
      listOf(
        "..BB....BB..",
        ".BBB....BBB.",
        "..BBBBBBBB..",
        "....BBBB....",
        "....BBBB....",
        "..BBBBBBBB..",
        ".BBB....BBB.",
        "..BB....BB..",
        "............",
        "............",
        "............",
        "............",
      ),
      mapOf('B' to Color(0xFFDCD8CC)),
    )

    k.contains("skill_cooking") -> PixelGrid(
      12, 12,
      listOf(
        "....O..O....",
        "...OO..OO...",
        "............",
        "..MMMMMMMM..",
        ".MMMMMMMMMM.",
        ".MMmmmmmmMM.",
        "..MMMMMMMM..",
        "...FF..FF...",
        "..FFOOOOFF..",
        "............",
        "............",
        "............",
      ),
      mapOf('M' to Color(0xFF7B8594), 'm' to Color(0xFF4F5763), 'F' to Color(0xFFC96161), 'O' to Color(0xFFD98752)),
    )

    k.contains("skill_smithing") -> PixelGrid(
      12, 12,
      listOf(
        "............",
        ".MMMMMMMMMM.",
        ".MMMMMMMMMM.",
        "..MMMMMMMM..",
        "....MMMM....",
        "....MMMM....",
        "..MMMMMMMM..",
        ".MMMMMMMMMM.",
        "............",
        "............",
        "............",
        "............",
      ),
      mapOf('M' to Color(0xFF7C8797)),
    )

    k.contains("skill_crafting") || k.contains("acc_") -> PixelGrid(
      12, 12,
      listOf(
        "....GGGG....",
        "...G....G...",
        "..G......G..",
        "..G..BB..G..",
        "..G......G..",
        "...G....G...",
        "....GGGG....",
        ".....GG.....",
        "............",
        "............",
        "............",
        "............",
      ),
      mapOf('G' to Color(0xFFC9AA65), 'B' to Color(0xFF559DD7)),
    )

    k.contains("skill_thieving") -> PixelGrid(
      12, 12,
      listOf(
        "...DDDDDD...",
        "..DDDDDDDD..",
        ".DDDDDDDDDD.",
        ".DD.EE.EE.D.",
        ".DDDDDDDDDD.",
        "..DDDDDDDD..",
        "...DDDDDD...",
        "............",
        "............",
        "............",
        "............",
        "............",
      ),
      mapOf('D' to Color(0xFF3B4252), 'E' to Color(0xFFC9AA65)),
    )

    k.contains("boss_") || k.contains("dragon") -> PixelGrid(
      12, 12,
      listOf(
        ".G........G.",
        ".GG..CC..GG.",
        "..GGGGGGGG..",
        ".CCCCCCCCCC.",
        ".CCEECCEECC.",
        ".CCCCCCCCCC.",
        ".CCWWCCWWCC.",
        "..CCCCCCCC..",
        "...CCCCCC...",
        "..CC....CC..",
        "............",
        "............",
      ),
      mapOf('C' to Color(0xFFA84242), 'G' to Color(0xFFC9AA65), 'E' to Color(0xFFF2DF9D), 'W' to Color(0xFFE7E9ED)),
    )

    k.contains("pet_") -> PixelGrid(
      12, 12,
      listOf(
        "..AA....AA..",
        "..AAA..AAA..",
        "..AAAAAAAA..",
        ".AAEEAAEEAA.",
        ".AAAAKKAAAA.",
        "..AAAAAAAA..",
        "...AAAAAA...",
        "..AA....AA..",
        "............",
        "............",
        "............",
        "............",
      ),
      mapOf('A' to Color(0xFFB58654), 'E' to Color(0xFF14171E), 'K' to Color(0xFFE7E9ED)),
    )

    else -> PixelGrid(
      12, 12,
      listOf(
        "...MMMMMM...",
        "..MMMMMMMM..",
        ".MMMEEEEMMM.",
        ".MMMMMMMMMM.",
        ".MMMKKKKMMM.",
        "..MMMMMMMM..",
        "...MM..MM...",
        "..MM....MM..",
        "............",
        "............",
        "............",
        "............",
      ),
      mapOf('M' to (accentOverride ?: Color(0xFF6B778C)), 'E' to Color(0xFFC96161), 'K' to Color(0xFFC9AA65)),
    )
  }
}
