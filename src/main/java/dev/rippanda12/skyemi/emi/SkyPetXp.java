package dev.rippanda12.skyemi.emi;

/** Pet XP curve (NEU constants/pets.json). Kat keeps a pet's XP, so its level changes with rarity. */
public final class SkyPetXp {
    private SkyPetXp() {
    }

    private static final long[] LEVELS = {100,110,120,130,145,160,175,190,210,230,250,275,300,330,360,400,440,490,540,600,660,730,800,880,960,1050,1150,1260,1380,1510,1650,1800,1960,2130,2310,2500,2700,2920,3160,3420,3700,4000,4350,4750,5200,5700,6300,7000,7800,8700,9700,10800,12000,13300,14700,16200,17800,19500,21300,23200,25200,27400,29800,32400,35200,38200,41400,44800,48400,52200,56200,60400,64800,69400,74200,79200,84700,90700,97200,104200,111700,119700,128200,137200,146700,156700,167700,179700,192700,206700,221700,237700,254700,272700,291700,311700,333700,357700,383700,411700,441700,476700,516700,561700,611700,666700,726700,791700,861700,936700,1016700,1101700,1191700,1286700,1386700,1496700,1616700,1746700,1886700};
    /** pet_rarity_offset by tier index (COMMON..MYTHIC). */
    private static final int[] OFFSET = {0, 6, 11, 16, 20, 20};

    public static int tierIndex(String rarity) {
        return switch (rarity == null ? "" : rarity) {
            case "COMMON" -> 0;
            case "UNCOMMON" -> 1;
            case "RARE" -> 2;
            case "EPIC" -> 3;
            case "LEGENDARY" -> 4;
            case "MYTHIC" -> 5;
            default -> -1;
        };
    }

    private static int off(int tier) {
        return OFFSET[Math.clamp(tier, 0, OFFSET.length - 1)];
    }

    /** Total XP needed to reach a level (1..100) at a tier. */
    public static long xpFor(int tier, int level) {
        long sum = 0;
        int o = off(tier);
        for (int i = 0; i < Math.clamp(level, 1, 100) - 1; i++) sum += LEVELS[o + i];
        return sum;
    }

    /** Level (1..100) that a total XP reaches at a tier. */
    public static int levelFor(int tier, long xp) {
        int o = off(tier), lv = 1;
        long sum = 0;
        while (lv < 100 && sum + LEVELS[o + lv - 1] <= xp) {
            sum += LEVELS[o + lv - 1];
            lv++;
        }
        return lv;
    }
}
