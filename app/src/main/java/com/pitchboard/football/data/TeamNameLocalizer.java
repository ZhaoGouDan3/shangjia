package com.pitchboard.football.data;

import androidx.appcompat.app.AppCompatDelegate;
import androidx.core.os.LocaleListCompat;

import java.util.HashMap;
import java.util.Locale;
import java.util.Map;

/**
 * Localizes Top 5 European football club names into Chinese, Spanish, Portuguese, and English
 * based on the current device Locale.
 */
public final class TeamNameLocalizer {

    private static class LocalizedName {
        final String zh;
        final String es;
        final String pt;

        LocalizedName(String zh, String es, String pt) {
            this.zh = zh;
            this.es = es;
            this.pt = pt;
        }
    }

    private static final Map<String, LocalizedName> MAP = new HashMap<>();

    static {
        // === Premier League (eng.1) ===
        reg("阿森纳", "Arsenal", "Arsenal", "Arsenal");
        reg("曼城", "Manchester City", "Manchester City", "Man City", "Manchester City");
        reg("布莱顿", "Brighton", "Brighton", "Brighton", "Brighton & Hove Albion");
        reg("利物浦", "Liverpool", "Liverpool", "Liverpool");
        reg("利兹联", "Leeds", "Leeds", "Leeds", "Leeds United");
        reg("布伦特福德", "Brentford", "Brentford", "Brentford");
        reg("阿斯顿维拉", "Aston Villa", "Aston Villa", "Aston Villa");
        reg("纽卡斯尔联", "Newcastle", "Newcastle", "Newcastle", "Newcastle United");
        reg("赫尔城", "Hull City", "Hull City", "Hull", "Hull City");
        reg("切尔西", "Chelsea", "Chelsea", "Chelsea");
        reg("伯恩茅斯", "Bournemouth", "Bournemouth", "Bournemouth", "AFC Bournemouth");
        reg("热刺", "Tottenham", "Tottenham", "Spurs", "Tottenham Hotspur");
        reg("诺丁汉森林", "Nottingham Forest", "Nottingham Forest", "Nottm Forest", "Nottingham Forest");
        reg("埃弗顿", "Everton", "Everton", "Everton");
        reg("考文垂", "Coventry", "Coventry", "Coventry", "Coventry City");
        reg("桑德兰", "Sunderland", "Sunderland", "Sunderland");
        reg("富勒姆", "Fulham", "Fulham", "Fulham");
        reg("水晶宫", "Crystal Palace", "Crystal Palace", "C Palace", "Crystal Palace");
        reg("伊普斯维奇", "Ipswich", "Ipswich", "Ipswich", "Ipswich Town");
        reg("曼联", "Manchester United", "Manchester United", "Man Utd", "Manchester United");
        reg("西汉姆联", "West Ham", "West Ham", "West Ham", "West Ham United");
        reg("狼队", "Wolves", "Wolverhampton", "Wolves", "Wolverhampton Wanderers");
        reg("莱斯特城", "Leicester", "Leicester", "Leicester", "Leicester City");
        reg("南安普顿", "Southampton", "Southampton", "Southampton");
        reg("伯恩利", "Burnley", "Burnley", "Burnley");

        // === La Liga (esp.1) ===
        reg("巴塞罗那", "Barcelona", "Barcelona", "Barcelona");
        reg("皇家马德里", "Real Madrid", "Real Madrid", "Real Madrid");
        reg("马德里竞技", "Atlético de Madrid", "Atlético de Madrid", "Atlético", "Atlético Madrid", "Atletico Madrid");
        reg("皇家贝蒂斯", "Real Betis", "Real Betis", "Betis", "Real Betis");
        reg("塞维利亚", "Sevilla", "Sevilla", "Sevilla");
        reg("毕尔巴鄂竞技", "Athletic Club", "Athletic Bilbao", "Athletic", "Athletic Club", "Athletic Bilbao");
        reg("比利亚雷亚尔", "Villarreal", "Villarreal", "Villarreal");
        reg("皇家社会", "Real Sociedad", "Real Sociedad", "Real Sociedad");
        reg("阿拉维斯", "Alavés", "Alavés", "Alavés", "Alaves", "Deportivo Alavés");
        reg("西班牙人", "Espanyol", "Espanyol", "Espanyol", "RCD Espanyol");
        reg("巴列卡诺", "Rayo Vallecano", "Rayo Vallecano", "Rayo", "Rayo Vallecano");
        reg("桑坦德竞技", "Racing de Santander", "Racing Santander", "Racing", "Racing Santander");
        reg("拉科鲁尼亚", "Deportivo", "Deportivo La Coruña", "Deportivo", "Deportivo La Coruna");
        reg("奥萨苏纳", "Osasuna", "Osasuna", "Osasuna");
        reg("瓦伦西亚", "Valencia", "Valencia", "Valencia");
        reg("赫塔菲", "Getafe", "Getafe", "Getafe");
        reg("塞尔塔", "Celta de Vigo", "Celta de Vigo", "Celta Vigo", "Celta");
        reg("莱万特", "Levante", "Levante", "Levante");
        reg("埃尔切", "Elche", "Elche", "Elche");
        reg("马拉加", "Málaga", "Málaga", "Málaga", "Malaga");
        reg("赫罗纳", "Girona", "Girona", "Girona");
        reg("马略卡", "Mallorca", "Mallorca", "Mallorca");
        reg("拉斯帕尔马斯", "Las Palmas", "Las Palmas", "Las Palmas");
        reg("巴拉多利德", "Valladolid", "Valladolid", "Real Valladolid", "Valladolid");
        reg("莱加内斯", "Leganés", "Leganés", "Leganés", "Leganes");

        // === Bundesliga (ger.1) ===
        reg("勒沃库森", "Bayer Leverkusen", "Bayer Leverkusen", "Leverkusen", "Bayer Leverkusen");
        reg("弗赖堡", "Friburgo", "Freiburg", "Freiburg", "SC Freiburg");
        reg("多特蒙德", "Borussia Dortmund", "Borussia Dortmund", "Dortmund", "Borussia Dortmund");
        reg("拜仁慕尼黑", "Bayern de Múnich", "Bayern de Munique", "Bayern", "Bayern Munich");
        reg("RB莱比锡", "RB Leipzig", "RB Leipzig", "RB Leipzig", "Leipzig");
        reg("奥格斯堡", "Augsburgo", "Augsburg", "Augsburg", "FC Augsburg");
        reg("埃尔弗斯贝格", "Elversberg", "Elversberg", "Elversberg", "SV Elversberg");
        reg("法兰克福", "Eintracht Fráncfort", "Eintracht Frankfurt", "Frankfurt", "Eintracht Frankfurt");
        reg("霍芬海姆", "Hoffenheim", "Hoffenheim", "Hoffenheim", "TSG Hoffenheim");
        reg("不莱梅", "Werder Bremen", "Werder Bremen", "Bremen", "Werder Bremen");
        reg("科隆", "Colonia", "Colônia", "Cologne", "FC Cologne", "1. FC Köln");
        reg("美因茨", "Maguncia", "Mainz", "Mainz", "1. FSV Mainz 05");
        reg("斯图加特", "Stuttgart", "Stuttgart", "Stuttgart", "VfB Stuttgart");
        reg("汉堡", "Hamburgo", "Hamburgo", "Hamburg", "Hamburg SV", "Hamburger SV");
        reg("帕德博恩", "Paderborn", "Paderborn", "Paderborn", "SC Paderborn 07");
        reg("沙尔克04", "Schalke 04", "Schalke 04", "Schalke", "Schalke 04");
        reg("柏林联合", "Unión Berlín", "Union Berlin", "Union Berlin", "1. FC Union Berlin");
        reg("门兴格拉德巴赫", "B. Mönchengladbach", "B. Mönchengladbach", "Gladbach", "Borussia Mönchengladbach");
        reg("沃尔夫斯堡", "Wolfsburgo", "Wolfsburg", "Wolfsburg", "VfL Wolfsburg");
        reg("海登海姆", "Heidenheim", "Heidenheim", "Heidenheim", "1. FC Heidenheim");
        reg("波鸿", "Bochum", "Bochum", "Bochum", "VfL Bochum");
        reg("圣保利", "St. Pauli", "St. Pauli", "St. Pauli", "FC St. Pauli");

        // === Serie A (ita.1) ===
        reg("拉齐奥", "Lazio", "Lazio", "Lazio");
        reg("国际米兰", "Inter de Milán", "Inter de Milão", "Inter Milan", "Internazionale", "Inter");
        reg("AC米兰", "AC Milan", "Milan", "Milan", "AC Milan");
        reg("罗马", "AS Roma", "Roma", "AS Roma", "Roma");
        reg("科莫", "Como", "Como", "Como");
        reg("尤文图斯", "Juventus", "Juventus", "Juventus");
        reg("弗罗西诺内", "Frosinone", "Frosinone", "Frosinone");
        reg("博洛尼亚", "Bolonia", "Bologna", "Bologna");
        reg("亚特兰大", "Atalanta", "Atalanta", "Atalanta");
        reg("那不勒斯", "Nápoles", "Napoli", "Napoli");
        reg("都灵", "Torino", "Torino", "Torino");
        reg("蒙扎", "Monza", "Monza", "Monza");
        reg("卡利亚里", "Cagliari", "Cagliari", "Cagliari");
        reg("热那亚", "Génova", "Genoa", "Genoa");
        reg("萨索洛", "Sassuolo", "Sassuolo", "Sassuolo");
        reg("莱切", "Lecce", "Lecce", "Lecce");
        reg("佛罗伦萨", "Fiorentina", "Fiorentina", "Fiorentina");
        reg("乌迪内斯", "Udinese", "Udinese", "Udinese");
        reg("威尼斯", "Venecia", "Veneza", "Venezia");
        reg("帕尔马", "Parma", "Parma", "Parma");
        reg("维罗纳", "Hellas Verona", "Hellas Verona", "Verona", "Hellas Verona");
        reg("恩波利", "Empoli", "Empoli", "Empoli");

        // === Ligue 1 (fra.1) ===
        reg("巴黎圣日耳曼", "París Saint-Germain", "Paris Saint-Germain", "PSG", "Paris Saint-Germain");
        reg("马赛", "Marsella", "Olympique de Marselha", "Marseille", "Olympique Marseille");
        reg("巴黎FC", "París FC", "Paris FC", "Paris FC");
        reg("里昂", "Lyon", "Lyon", "Lyon", "Olympique Lyonnais");
        reg("摩纳哥", "Mónaco", "Mônaco", "Monaco", "AS Monaco");
        reg("雷恩", "Rennes", "Rennes", "Rennes", "Stade Rennais");
        reg("里尔", "Lille", "Lille", "Lille");
        reg("洛里昂", "Lorient", "Lorient", "Lorient");
        reg("布雷斯特", "Brest", "Brest", "Brest", "Stade Brestois");
        reg("朗斯", "Lens", "Lens", "Lens", "RC Lens");
        reg("尼斯", "Niza", "Nice", "Nice", "OGC Nice");
        reg("图卢兹", "Toulouse", "Toulouse", "Toulouse");
        reg("勒芒", "Le Mans", "Le Mans", "Le Mans");
        reg("特鲁瓦", "Troyes", "Troyes", "Troyes");
        reg("斯特拉斯堡", "Estrasburgo", "Strasbourg", "Strasbourg");
        reg("欧塞尔", "Auxerre", "Auxerre", "Auxerre", "AJ Auxerre");
        reg("昂热", "Angers", "Angers", "Angers");
        reg("勒阿弗尔", "Le Havre", "Le Havre", "Le Havre AC", "Le Havre");
        reg("南特", "Nantes", "Nantes", "Nantes", "FC Nantes");
        reg("蒙彼利埃", "Montpellier", "Montpellier", "Montpellier");
        reg("兰斯", "Reims", "Reims", "Reims", "Stade de Reims");
        reg("圣埃蒂安", "Saint-Étienne", "Saint-Étienne", "Saint-Etienne", "AS Saint-Étienne");
    }

    private TeamNameLocalizer() {
    }

    private static void reg(String zh, String es, String pt, String... keys) {
        LocalizedName ln = new LocalizedName(zh, es, pt);
        for (String k : keys) {
            if (k != null) {
                MAP.put(k.trim().toLowerCase(Locale.ROOT), ln);
            }
        }
    }

    public static Locale getActiveLocale() {
        try {
            LocaleListCompat appLocales = AppCompatDelegate.getApplicationLocales();
            if (appLocales != null && !appLocales.isEmpty()) {
                Locale first = appLocales.get(0);
                if (first != null) return first;
            }
        } catch (Throwable ignored) {
        }
        return Locale.getDefault();
    }

    public static String localize(String englishName) {
        return localize(englishName, getActiveLocale());
    }

    public static String localize(String englishName, Locale locale) {
        if (englishName == null || englishName.trim().isEmpty()) {
            return "";
        }
        String lang = locale == null ? "en" : locale.getLanguage().toLowerCase(Locale.ROOT);
        if ("en".equals(lang)) {
            return englishName;
        }
        LocalizedName entry = MAP.get(englishName.trim().toLowerCase(Locale.ROOT));
        if (entry == null) {
            return englishName;
        }
        if ("zh".equals(lang)) return entry.zh;
        if ("es".equals(lang)) return entry.es;
        if ("pt".equals(lang)) return entry.pt;
        return englishName;
    }
}
