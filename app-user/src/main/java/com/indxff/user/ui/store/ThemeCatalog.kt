package com.indxff.user.ui.store

import com.indxff.core.model.FontItem
import com.indxff.core.model.ThemePreset

object ThemeCatalog {

    val colorThemes: List<ThemePreset> = listOf(
        ThemePreset("ocean", "Ocean Blue", "#0878E8", "#168BFF", "#0757B8", "#0066D9", "#19A8FF", "#F8FAFF", "#FFFFFF", "#F1F5FC", "#D9E3F2", isDark = false),
        ThemePreset("royal", "Royal Purple", "#6638E8", "#8B5CF6", "#4C1D95", "#5B21B6", "#A78BFA", "#FAF8FF", "#FFFFFF", "#F3EFFE", "#E3DAFB", isDark = false),
        ThemePreset("emerald", "Emerald Green", "#10A860", "#22C55E", "#0B7A45", "#059669", "#34D399", "#F6FEF9", "#FFFFFF", "#EAF9F0", "#CDEBDA", isDark = false),
        ThemePreset("sunset", "Sunset Orange", "#F26B1D", "#FF8A3D", "#C2410C", "#F97316", "#FBBF24", "#FFFAF5", "#FFFFFF", "#FFF1E6", "#FADDC7", isDark = false),
        ThemePreset("crimson", "Crimson Red", "#D92D3E", "#EF4455", "#A3121F", "#C81E32", "#FF6B6B", "#FFF8F8", "#FFFFFF", "#FDECEE", "#F5CDD2", isDark = false),
        ThemePreset("rose", "Rose Pink", "#E0357D", "#F25C9A", "#B01E5C", "#DB2777", "#F9A8D4", "#FFF8FB", "#FFFFFF", "#FDEBF3", "#F6CFE1", isDark = false),
        ThemePreset("teal", "Teal Lagoon", "#0E9AA7", "#14B8C6", "#0B6F79", "#0D9488", "#22D3EE", "#F5FDFD", "#FFFFFF", "#E6F7F8", "#C7E8EB", isDark = false),
        ThemePreset("amber", "Golden Amber", "#D99A06", "#F5B51B", "#A16F00", "#D97706", "#FCD34D", "#FFFCF3", "#FFFFFF", "#FFF5D9", "#F3E3B2", isDark = false),
        ThemePreset("indigo", "Indigo Wave", "#4F46E5", "#6366F1", "#3730A3", "#4338CA", "#818CF8", "#F8F8FF", "#FFFFFF", "#EEEEFE", "#D9DAF8", isDark = false),
        ThemePreset("sky", "Sky Fresh", "#0EA5E9", "#38BDF8", "#0369A1", "#0284C7", "#7DD3FC", "#F4FAFF", "#FFFFFF", "#E5F4FD", "#C9E6F8", isDark = false),
        ThemePreset("lime", "Lime Zest", "#65A30D", "#84CC16", "#3F6212", "#4D7C0F", "#A3E635", "#FAFFF2", "#FFFFFF", "#F0FADC", "#DCEBB8", isDark = false),
        ThemePreset("coral", "Coral Reef", "#F0524F", "#FF7A6B", "#C23A38", "#F4524D", "#FF9A76", "#FFF8F6", "#FFFFFF", "#FEEBE7", "#F9D0C8", isDark = false),
        ThemePreset("magenta", "Magenta Pop", "#C026D3", "#D946EF", "#86198F", "#A21CAF", "#E879F9", "#FEF8FF", "#FFFFFF", "#FAEBFD", "#F0CDF5", isDark = false),
        ThemePreset("slate", "Slate Pro", "#475569", "#64748B", "#1E293B", "#334155", "#94A3B8", "#F8FAFC", "#FFFFFF", "#EEF2F6", "#D6DEE8", isDark = false),
        ThemePreset("mocha", "Mocha Brown", "#8B5E3C", "#A9744A", "#5C3A21", "#7C4A2D", "#D2A679", "#FBF8F4", "#FFFFFF", "#F3EBE1", "#E4D5C3", isDark = false),
        ThemePreset("mint", "Mint Breeze", "#19B394", "#34D3B3", "#0F7F69", "#14B8A6", "#86EFAC", "#F5FFFC", "#FFFFFF", "#E4F8F2", "#C6EBE0", isDark = false),
        ThemePreset("lavender", "Lavender Dream", "#8B7BE8", "#A594F9", "#5E4DB2", "#7C6FE0", "#C7B9FF", "#FBFAFF", "#FFFFFF", "#F1EEFE", "#E0DAFA", isDark = false),
        ThemePreset("blossom", "Cherry Blossom", "#D9638B", "#F08DB0", "#A63D63", "#E0709A", "#FFC2D6", "#FFF9FB", "#FFFFFF", "#FDEEF3", "#F5D5E0", isDark = false),
        ThemePreset("fire", "Fire Blaze", "#E8410F", "#FF6A1A", "#B02A00", "#DC2626", "#FF9A1A", "#FFF9F5", "#FFFFFF", "#FDEDE2", "#F6D2BE", isDark = false),
        ThemePreset("aurora", "Aurora", "#5B6CF0", "#7B8BFF", "#3E4BC0", "#06B6D4", "#7C3AED", "#F8F9FF", "#FFFFFF", "#EDEFFE", "#D7DBF8", isDark = false),
        ThemePreset("candy", "Candy Pop", "#D6609F", "#F27FB8", "#A33C77", "#EC4899", "#60A5FA", "#FFF9FD", "#FFFFFF", "#FCEEF7", "#F3D4E6", isDark = false),
        ThemePreset("tropical", "Tropical", "#0FA36F", "#2CC98B", "#0A7650", "#10B981", "#FBBF24", "#F6FFFA", "#FFFFFF", "#E8F8F0", "#CDEBDB", isDark = false),
        ThemePreset("sunrise", "Sunrise", "#EE4A5F", "#FF6B7D", "#B32638", "#F43F5E", "#FBBF24", "#FFF8F7", "#FFFFFF", "#FEECE9", "#F7D2CD", isDark = false),
        ThemePreset("midnight", "Midnight Blue", "#3B9BFF", "#5CB0FF", "#1D6FD1", "#1D6FD1", "#38BDF8", "#0B1220", "#101A2C", "#0F1A2E", "#22314C", isDark = true),
        ThemePreset("midgold", "Midnight Gold", "#F5B51B", "#FFD04A", "#B8860B", "#E8A317", "#FFD84D", "#0F0D08", "#1A1610", "#17130C", "#3A2F18", isDark = true),
        ThemePreset("cyber", "Neon Cyber", "#00E5FF", "#4DF0FF", "#00A3B8", "#00C2FF", "#9B5CFF", "#07091A", "#0E1230", "#0B0F28", "#232A5C", isDark = true),
        ThemePreset("darkemerald", "Dark Emerald", "#22C55E", "#4ADE80", "#15803D", "#16A34A", "#4ADE80", "#07140E", "#0E211A", "#0B1B14", "#1C3A2B", isDark = true),
        ThemePreset("darkruby", "Dark Ruby", "#F43F5E", "#FB7185", "#BE123C", "#E11D48", "#FB7185", "#14080B", "#22101A", "#1B0B12", "#44202C", isDark = true),
        ThemePreset("darkviolet", "Dark Violet", "#A78BFA", "#C4B5FD", "#7C3AED", "#7C3AED", "#C084FC", "#0E0A1A", "#181129", "#130E22", "#2E2350", isDark = true),
        ThemePreset("carbon", "Carbon Orange", "#FB923C", "#FDBA74", "#C2410C", "#EA580C", "#FB923C", "#0C0C0E", "#17171B", "#121215", "#2A2A30", isDark = true),
    )

    val gfxThemes: List<ThemePreset> = listOf(
        ThemePreset("matrix", "Matrix Rain", "#00FF66", "#4DFF94", "#00B34A", "#00B34A", "#00FF66", "#020A05", "#031209", "#031208", "#0F4A28", isDark = true, isAnimatedGfx = true, fxType = "matrix"),
        ThemePreset("hacker", "Hacker Terminal", "#33FF33", "#7CFF7C", "#1FAF1F", "#1FAF1F", "#9BFF3C", "#010601", "#020E04", "#020D03", "#104010", isDark = true, isAnimatedGfx = true, fxType = "terminal"),
        ThemePreset("synth", "Neon Grid", "#FF2BD6", "#FF6BE6", "#B3109A", "#FF2BD6", "#00E5FF", "#0B0221", "#140632", "#12063A", "#4A1A8C", isDark = true, isAnimatedGfx = true, fxType = "synth"),
        ThemePreset("city", "Cyber City", "#FF3CAC", "#FF7BC8", "#B81E7C", "#784BA0", "#FF3CAC", "#0A0420", "#12082E", "#10062E", "#3F1C73", isDark = true, isAnimatedGfx = true, fxType = "city"),
        ThemePreset("space", "Space Warp", "#6AA8FF", "#9CC6FF", "#3A6FD1", "#3A6FD1", "#B36BFF", "#030514", "#080C26", "#070B26", "#1B2760", isDark = true, isAnimatedGfx = true, fxType = "space"),
        ThemePreset("ember", "Ember Fire", "#FF7A1A", "#FFA24D", "#C24A00", "#E8410F", "#FFB02E", "#0C0402", "#1C0A04", "#160804", "#5A2410", isDark = true, isAnimatedGfx = true, fxType = "ember"),
        ThemePreset("circuit", "Circuit Pulse", "#00E5FF", "#6BF1FF", "#00A3B8", "#00A3B8", "#00FFC6", "#02070F", "#04101C", "#04101C", "#0E3A52", isDark = true, isAnimatedGfx = true, fxType = "circuit"),
        ThemePreset("redalert", "Red Alert", "#FF2D4A", "#FF6B80", "#B3122B", "#B3122B", "#FF5A36", "#0A0204", "#1A060A", "#14040A", "#561A26", isDark = true, isAnimatedGfx = true, fxType = "hex"),
        ThemePreset("aurorag", "Aurora Night", "#4DF0C8", "#8CF7DD", "#16A085", "#16A085", "#8B5CF6", "#050912", "#081020", "#08101E", "#17394A", isDark = true, isAnimatedGfx = true, fxType = "aurora"),
        ThemePreset("binary", "Binary Storm", "#22D3EE", "#67E8F9", "#0891B2", "#0891B2", "#22D3EE", "#020816", "#040E22", "#051225", "#0B3A5C", isDark = true, isAnimatedGfx = true, fxType = "binary"),
        ThemePreset("redcode", "Red Code", "#FF2D4A", "#FF6B80", "#B3122B", "#B3122B", "#FF4D6D", "#0A0204", "#180408", "#14060A", "#5A1522", isDark = true, isAnimatedGfx = true, fxType = "redcode"),
        ThemePreset("neonrain", "Neon Rain", "#00E5FF", "#6BF1FF", "#00A3B8", "#FF2BD6", "#00E5FF", "#05030F", "#0E0822", "#0C0722", "#2E1B66", isDark = true, isAnimatedGfx = true, fxType = "rain"),
        ThemePreset("storm", "Thunder Storm", "#9C8CFF", "#BDB1FF", "#6A57E0", "#6A57E0", "#B7A9FF", "#07060F", "#0E0C20", "#0D0B1E", "#2B2660", isDark = true, isAnimatedGfx = true, fxType = "storm"),
        ThemePreset("plasma", "Plasma Core", "#B26BFF", "#D2A3FF", "#7A2DD6", "#7A2DD6", "#FF4FD8", "#08030F", "#140824", "#10061E", "#4A2278", isDark = true, isAnimatedGfx = true, fxType = "plasma"),
        ThemePreset("golddust", "Gold Dust", "#F5B51B", "#FFD04A", "#B8860B", "#C98A07", "#FFD84D", "#0A0804", "#161006", "#14100A", "#4A3A14", isDark = true, isAnimatedGfx = true, fxType = "dust"),
        ThemePreset("glitch", "RGB Glitch", "#FF3860", "#FF7A90", "#B3122B", "#FF3860", "#00E5FF", "#06060A", "#0C0C14", "#0C0C14", "#2A2A44", isDark = true, isAnimatedGfx = true, fxType = "glitch"),
        ThemePreset("galaxy", "Galaxy Dust", "#8E7BFF", "#B0A3FF", "#5B46E0", "#5B46E0", "#E076FF", "#040210", "#0C0820", "#0A0620", "#2C2266", isDark = true, isAnimatedGfx = true, fxType = "galaxy"),
        ThemePreset("sakura", "Sakura Night", "#FF7EB6", "#FFA8CE", "#D44C8A", "#E94B8B", "#FF9ACB", "#120520", "#1E0A30", "#1B0A30", "#5B2A66", isDark = true, isAnimatedGfx = true, fxType = "sakura"),
        ThemePreset("lofi", "Lo-Fi Rain Room", "#FFB347", "#FFCB7A", "#D4822A", "#E8802C", "#FFC370", "#0B0A14", "#161222", "#151222", "#3E3350", isDark = true, isAnimatedGfx = true, fxType = "lofi"),
        ThemePreset("shinobi", "Shinobi Moon", "#8FB4FF", "#B9D0FF", "#4F7FD6", "#3F6FD0", "#A9C6FF", "#060814", "#0C1022", "#0A0F24", "#24305C", isDark = true, isAnimatedGfx = true, fxType = "shinobi"),
        ThemePreset("lanterns", "Spirit Lanterns", "#FFA94D", "#FFC47A", "#D9792B", "#E8742A", "#FFC15E", "#04100F", "#081A1A", "#082020", "#1B4A47", isDark = true, isAnimatedGfx = true, fxType = "lanterns"),
        ThemePreset("wisteria", "Wisteria Dream", "#B79CFF", "#D3C2FF", "#7F5FE0", "#8E6CF0", "#E3B6FF", "#0C0718", "#180E2E", "#150C2A", "#3E2A78", isDark = true, isAnimatedGfx = true, fxType = "wisteria"),
        ThemePreset("twilight", "Twilight Sky", "#FF8E6E", "#FFB09A", "#D9573A", "#FF6F61", "#FFB36B", "#150A24", "#22102E", "#1E0F32", "#5A2A5E", isDark = true, isAnimatedGfx = true, fxType = "twilight"),
    )

    val builtInFonts: List<FontItem> = listOf(
        "Pacifico", "Lobster", "Bangers", "Orbitron", "Press Start 2P", "Righteous",
        "Permanent Marker", "Caveat", "Dancing Script", "Rajdhani", "Audiowide", "Russo One",
        "Black Ops One", "Monoton", "Creepster", "Fredoka", "Chakra Petch", "Teko", "Bungee",
        "Satisfy", "Sacramento", "Cinzel", "Exo 2", "Galada", "Baloo Da 2", "Hind Siliguri",
    ).map { name -> FontItem(id = name.lowercase().replace(" ", "_"), name = name, isCustom = false) }
}
