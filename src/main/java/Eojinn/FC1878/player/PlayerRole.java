package Eojinn.FC1878.player;

import java.util.Locale;

/** football-data 포지션("Centre-Back", "Offence" …) · API-Football 포지션("Defender", "Attacker" …) → GK / DF / MF / FW */
public final class PlayerRole {

    /** 도구 모음이라 객체를 만들 일이 없어서 생성자를 막아 둠 */
    private PlayerRole() {
    }

    /** 자세한 포지션("Centre-Back" 등)을 GK / DF / MF / FW 로 묶음 (모르면 MF) */
    public static String of(String position) {
        if (position == null) return "MF";
        String s = position.toLowerCase(Locale.ROOT);
        if (s.contains("goalkeeper")) return "GK";
        if (s.contains("back") || s.contains("defen")) return "DF";
        if (s.contains("forward") || s.contains("offence") || s.equals("attacker") || s.contains("winger") || s.contains("striker")) return "FW";
        return "MF";
    }

    /** 포지션 정렬 순서 (GK 0 → DF 1 → MF 2 → FW 3) */
    public static int order(String role) {
        return switch (role) {
            case "GK" -> 0;
            case "DF" -> 1;
            case "MF" -> 2;
            default -> 3;
        };
    }
}
