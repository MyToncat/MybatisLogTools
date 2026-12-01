package com.devtoolbox.core;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;

import java.nio.charset.Charset;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.time.Instant;
import java.time.LocalDateTime;
import java.time.ZoneId;
import java.time.format.DateTimeFormatter;
import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Deque;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.UUID;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * 各工具核心算法的纯函数实现，便于复用与单元测试。
 */
public final class Algorithms {

    public static final DateTimeFormatter TS_FMT = DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss");

    private Algorithms() {
    }

    // ---- JSON ----
    public static String jsonFormat(String text) {
        JsonElement el = JsonParser.parseString(text);
        return new GsonBuilder().setPrettyPrinting().create().toJson(el);
    }

    public static String jsonMinify(String text) {
        return JsonParser.parseString(text).toString();
    }

    public static boolean jsonValid(String text) {
        try {
            JsonParser.parseString(text);
            return true;
        } catch (Exception e) {
            return false;
        }
    }

    // ---- Base64 ----
    public static String base64Encode(String text, String charset, boolean urlSafe) {
        byte[] bytes = text.getBytes(Charset.forName(charset));
        return (urlSafe ? java.util.Base64.getUrlEncoder() : java.util.Base64.getEncoder()).encodeToString(bytes);
    }

    public static String base64Decode(String text, String charset, boolean urlSafe) {
        byte[] decoded = (urlSafe ? java.util.Base64.getUrlDecoder() : java.util.Base64.getDecoder()).decode(text.trim());
        return new String(decoded, Charset.forName(charset));
    }

    // ---- Hash ----
    public static String hash(String algo, String text, boolean upper) {
        try {
            MessageDigest md = MessageDigest.getInstance(algo.replace("-", ""));
            byte[] digest = md.digest(text.getBytes(StandardCharsets.UTF_8));
            StringBuilder sb = new StringBuilder();
            for (byte b : digest) {
                sb.append(String.format("%02x", b));
            }
            String hex = sb.toString();
            return upper ? hex.toUpperCase() : hex;
        } catch (Exception e) {
            throw new IllegalArgumentException("不支持的算法: " + algo, e);
        }
    }

    // ---- URL ----
    public static String urlEncode(String text) {
        try {
            return java.net.URLEncoder.encode(text, "UTF-8");
        } catch (Exception e) {
            throw new IllegalArgumentException(e);
        }
    }

    public static String urlDecode(String text) {
        try {
            return java.net.URLDecoder.decode(text, "UTF-8");
        } catch (Exception e) {
            throw new IllegalArgumentException(e);
        }
    }

    // ---- UUID ----
    public static List<String> uuid(int count, boolean noDash, boolean upper) {
        List<String> list = new ArrayList<>();
        for (int i = 0; i < count; i++) {
            String u = UUID.randomUUID().toString();
            if (noDash) u = u.replace("-", "");
            if (upper) u = u.toUpperCase();
            list.add(u);
        }
        return list;
    }

    // ---- Timestamp ----
    public static String tsToDate(long ts, boolean isSeconds, ZoneId zone) {
        long millis = isSeconds ? ts * 1000 : ts;
        return LocalDateTime.ofInstant(Instant.ofEpochMilli(millis), zone).format(TS_FMT);
    }

    public static long dateToTs(String date, boolean isSeconds, ZoneId zone) {
        LocalDateTime ldt = LocalDateTime.parse(date.trim(), TS_FMT);
        long millis = ldt.atZone(zone).toInstant().toEpochMilli();
        return isSeconds ? millis / 1000 : millis;
    }

    // ---- CSV -> SQL ----
    /**
     * 将 CSV 文本转换为 INSERT 语句。
     *
     * @param csv         CSV 文本（UTF-8，多行）
     * @param tableName   目标表名
     * @param delimiter   字段分隔符，默认 ','
     * @param hasHeader   首行是否为列名（作为 INSERT 列名）
     * @param quoteAll    为 true 时所有值加单引号；为 false 时仅非数字/非 null 值加引号
     * @param insertPerRow 为 true 时每行一条 INSERT；为 false 时合并为单条多值 INSERT
     */
    public static String csvToSql(String csv, String tableName, char delimiter,
                                  boolean hasHeader, boolean quoteAll, boolean insertPerRow) {
        if (csv == null || csv.trim().isEmpty()) {
            throw new IllegalArgumentException("CSV 内容为空");
        }
        if (tableName == null || tableName.trim().isEmpty()) {
            throw new IllegalArgumentException("表名不能为空");
        }
        List<String[]> rows = parseCsv(csv, delimiter);
        if (rows.isEmpty()) {
            throw new IllegalArgumentException("CSV 无有效数据行");
        }

        String[] columns;
        int start;
        if (hasHeader) {
            columns = rows.get(0);
            start = 1;
        } else {
            int n = rows.get(0).length;
            columns = new String[n];
            for (int i = 0; i < n; i++) {
                columns[i] = "col" + (i + 1);
            }
            start = 0;
        }

        StringBuilder sb = new StringBuilder();
        String colList = String.join(", ", columns);
        if (insertPerRow) {
            for (int r = start; r < rows.size(); r++) {
                String[] row = rows.get(r);
                sb.append("INSERT INTO ").append(tableName).append(" (").append(colList).append(") VALUES (")
                        .append(valuesClause(row, quoteAll)).append(");\n");
            }
        } else {
            sb.append("INSERT INTO ").append(tableName).append(" (").append(colList).append(") VALUES\n");
            List<String> tuples = new ArrayList<>();
            for (int r = start; r < rows.size(); r++) {
                tuples.add("  (" + valuesClause(rows.get(r), quoteAll) + ")");
            }
            sb.append(String.join(",\n", tuples)).append(";");
        }
        return sb.toString();
    }

    private static String valuesClause(String[] row, boolean quoteAll) {
        StringBuilder sb = new StringBuilder();
        for (int i = 0; i < row.length; i++) {
            if (i > 0) sb.append(", ");
            String v = row[i];
            if (v == null) v = "";
            if (quoteAll || !isNumericOrNull(v)) {
                sb.append("'").append(v.replace("'", "''")).append("'");
            } else {
                sb.append(v);
            }
        }
        return sb.toString();
    }

    private static boolean isNumericOrNull(String v) {
        if (v.isEmpty()) return true;
        try {
            Double.parseDouble(v);
            return true;
        } catch (NumberFormatException e) {
            return false;
        }
    }

    /** 解析一行 CSV，支持双引号包裹与字段内逗号/换行转义（"" 表示引号本身）。 */
    public static List<String[]> parseCsvForCheck(String csv, char delimiter) { return parseCsv(csv, delimiter); }

    private static List<String[]> parseCsv(String csv, char delimiter) {
        List<String[]> rows = new ArrayList<>();
        List<String> fields = new ArrayList<>();
        StringBuilder cur = new StringBuilder();
        boolean inQuotes = false;
        String text = csv.replace("\r\n", "\n");
        for (int i = 0; i < text.length(); i++) {
            char c = text.charAt(i);
            if (inQuotes) {
                if (c == '"') {
                    if (i + 1 < text.length() && text.charAt(i + 1) == '"') {
                        cur.append('"');
                        i++;
                    } else {
                        inQuotes = false;
                    }
                } else {
                    cur.append(c);
                }
            } else {
                if (c == '"') {
                    inQuotes = true;
                } else if (c == delimiter) {
                    fields.add(cur.toString());
                    cur.setLength(0);
                } else if (c == '\n') {
                    fields.add(cur.toString());
                    rows.add(fields.toArray(new String[0]));
                    fields.clear();
                    cur.setLength(0);
                } else {
                    cur.append(c);
                }
            }
        }
        // 最后一行
        fields.add(cur.toString());
        rows.add(fields.toArray(new String[0]));
        // 去掉完全空白的尾行
        rows.removeIf(r -> r.length == 1 && r[0].trim().isEmpty());
        return rows;
    }

    // ---- Color ----
    public static int[] hexToRgb(String hex) {
        String h = hex.trim().replace("#", "");
        if (h.length() == 3) {
            h = "" + h.charAt(0) + h.charAt(0) + h.charAt(1) + h.charAt(1) + h.charAt(2) + h.charAt(2);
        }
        java.awt.Color c = new java.awt.Color(Integer.parseInt(h, 16));
        return new int[]{c.getRed(), c.getGreen(), c.getBlue()};
    }

    public static String rgbToHex(int r, int g, int b) {
        return String.format("#%02X%02X%02X",
                Math.max(0, Math.min(255, r)),
                Math.max(0, Math.min(255, g)),
                Math.max(0, Math.min(255, b)));
    }

    // ---- Cron ----
    public static String cronDescribe(String expr) {
        String[] p = expr.trim().split("\\s+");
        if (p.length != 5) {
            throw new IllegalArgumentException("需 5 段");
        }
        return "每天 " + field(p[1], "时", 0, 23) + ":"
                + pad(field(p[0], "分", 0, 59)) + "，月份："
                + field(p[3], "月", 1, 12) + "，日期："
                + field(p[2], "日", 1, 31) + "，星期："
                + field(p[4], "星期", 0, 7).replace("7", "0");
    }

    private static String pad(String s) {
        return s.length() == 1 ? "0" + s : s;
    }

    private static String field(String f, String unit, int min, int max) {
        if (f.equals("*")) return "每" + unit;
        if (f.contains("/")) {
            String[] sp = f.split("/");
            return "从 " + (sp[0].equals("*") ? min : sp[0]) + " 起每 " + sp[1] + " " + unit;
        }
        if (f.contains("-")) {
            String[] sp = f.split("-");
            return sp[0] + " 至 " + sp[1] + " " + unit;
        }
        if (f.contains(",")) return f.replace(",", "、") + " " + unit;
        return f + " " + unit;
    }

    // =====================================================================
    // SQL 格式化
    // =====================================================================

    /** 需要另起一行并回到基准缩进的主子句。 */
    private static final Set<String> SQL_MAJOR = new HashSet<>(Arrays.asList(
            "SELECT", "FROM", "WHERE", "GROUP BY", "HAVING", "ORDER BY", "LIMIT", "OFFSET",
            "UNION", "UNION ALL", "INSERT INTO", "VALUES", "UPDATE", "SET", "DELETE FROM",
            "JOIN", "INNER JOIN", "LEFT JOIN", "LEFT OUTER JOIN", "RIGHT JOIN", "RIGHT OUTER JOIN",
            "FULL JOIN", "FULL OUTER JOIN", "CROSS JOIN", "STRAIGHT_JOIN", "RETURNING"));

    /** 需要换行并额外缩进一级的从属子句 / 连接条件。 */
    private static final Set<String> SQL_SOFT = new HashSet<>(Arrays.asList("ON", "AND", "OR"));

    /** 统一大写输出的关键字（不含函数名以外可能作为列名的词，避免误伤标识符）。 */
    private static final Set<String> SQL_KEYWORDS = new HashSet<>(Arrays.asList(
            "SELECT", "FROM", "WHERE", "GROUP", "ORDER", "BY", "HAVING", "LIMIT", "OFFSET",
            "UNION", "ALL", "DISTINCT", "AS", "ASC", "DESC", "INSERT", "INTO", "VALUES", "UPDATE",
            "SET", "DELETE", "JOIN", "INNER", "LEFT", "RIGHT", "FULL", "OUTER", "CROSS", "ON", "AND",
            "OR", "NOT", "NULL", "IS", "IN", "EXISTS", "BETWEEN", "LIKE", "CASE", "WHEN", "THEN",
            "ELSE", "END", "WITH", "OVER", "PARTITION", "USING", "NATURAL", "CREATE", "TABLE",
            "PRIMARY", "KEY", "INDEX", "UNIQUE", "DEFAULT", "DROP", "ALTER", "ADD", "COLUMN",
            "TRUNCATE", "BEGIN", "COMMIT", "ROLLBACK", "EXPLAIN", "SHOW", "RETURNING", "IF",
            "REPLACE", "DUPLICATE", "IGNORE", "INTERVAL", "TRUE", "FALSE", "COUNT", "SUM", "AVG",
            "MIN", "MAX", "COALESCE", "IFNULL", "NOW", "DATE_FORMAT", "CAST", "CONVERT", "CONCAT",
            "SUBSTRING", "ROUND", "ROW_NUMBER", "RANK", "DENSE_RANK"));

    /** 函数名：其后的左括号紧贴（COUNT(*)），其余词的左括号留空格（t (a, b) / IN (…)）。 */
    private static final Set<String> SQL_FUNCS = new HashSet<>(Arrays.asList(
            "COUNT", "SUM", "AVG", "MIN", "MAX", "IF", "IFNULL", "NULLIF", "COALESCE", "NOW",
            "CURDATE", "DATE_FORMAT", "STR_TO_DATE", "CAST", "CONVERT", "CONCAT", "CONCAT_WS",
            "SUBSTRING", "SUBSTR", "ROUND", "FLOOR", "CEIL", "TRUNCATE", "LENGTH", "LOWER", "UPPER",
            "TRIM", "LTRIM", "RTRIM", "REPLACE", "ROW_NUMBER", "RANK", "DENSE_RANK", "GROUP_CONCAT",
            "JSON_EXTRACT", "NVL", "DECODE", "TO_DATE", "TO_CHAR", "TO_NUMBER", "EXTRACT", "ABS"));

    /** 需要合并的多词关键字，长的优先匹配。 */
    private static final String[][] SQL_MULTI = {
            {"LEFT", "OUTER", "JOIN"}, {"RIGHT", "OUTER", "JOIN"}, {"FULL", "OUTER", "JOIN"},
            {"LEFT", "JOIN"}, {"RIGHT", "JOIN"}, {"FULL", "JOIN"}, {"INNER", "JOIN"},
            {"CROSS", "JOIN"}, {"OUTER", "JOIN"}, {"STRAIGHT_JOIN"},
            {"GROUP", "BY"}, {"ORDER", "BY"}, {"UNION", "ALL"}, {"INSERT", "INTO"}, {"DELETE", "FROM"},
    };

    private enum SqlTokType { WORD, STRING, COMMENT, OP, PUNCT }

    private static final class SqlToken {
        final SqlTokType type;
        final String text;

        SqlToken(SqlTokType type, String text) {
            this.type = type;
            this.text = text;
        }
    }

    /**
     * SQL 格式化：主关键字换行、AND/OR/ON 缩进、子查询括号内缩进、关键字统一大写。
     * 字符串字面量与注释内容原样保留。
     */
    public static String sqlFormat(String sql) {
        List<SqlToken> tokens = mergeSqlKeywords(tokenizeSql(sql));
        StringBuilder sb = new StringBuilder();
        // 括号栈：{闭合后回到的缩进, 恢复的语句基准缩进}，-1 表示普通括号（不换行）
        Deque<int[]> parenStack = new ArrayDeque<>();
        boolean atLineStart = true;
        int baseIndent = 0;   // 当前语句块基准缩进
        int curIndent = 0;    // 当前行缩进
        String lastWord = "";
        for (int i = 0; i < tokens.size(); i++) {
            SqlToken t = tokens.get(i);
            switch (t.type) {
                case COMMENT:
                    if (!atLineStart) {
                        sb.append(' ');
                    }
                    sb.append(t.text);
                    atLineStart = false;
                    if (!t.text.startsWith("/*")) {
                        newline(sb, baseIndent);
                        curIndent = baseIndent;
                        atLineStart = true;
                    }
                    break;
                case WORD: {
                    String up = t.text.toUpperCase();
                    if (SQL_MAJOR.contains(up)) {
                        breakLine(sb, baseIndent, atLineStart);
                        curIndent = baseIndent;
                        sb.append(up);
                        atLineStart = false;
                    } else if (SQL_SOFT.contains(up)) {
                        breakLine(sb, baseIndent + 1, atLineStart);
                        curIndent = baseIndent + 1;
                        sb.append(up);
                        atLineStart = false;
                    } else {
                        appendWord(sb, SQL_KEYWORDS.contains(up) ? up : t.text, atLineStart);
                        atLineStart = false;
                    }
                    lastWord = up;
                    break;
                }
                case STRING:
                    appendWord(sb, t.text, atLineStart);
                    atLineStart = false;
                    lastWord = "\"str\"";
                    break;
                case OP:
                    if (t.text.equals("::")) {
                        sb.append("::");
                    } else {
                        if (!atLineStart && sb.length() > 0 && sb.charAt(sb.length() - 1) != ' ') {
                            sb.append(' ');
                        }
                        sb.append(t.text).append(' ');
                    }
                    atLineStart = false;
                    lastWord = t.text;
                    break;
                case PUNCT:
                default: {
                    char c = t.text.charAt(0);
                    if (c == '(') {
                        boolean sub = isSubqueryStart(tokens, i + 1);
                        if (!atLineStart && !SQL_FUNCS.contains(lastWord)
                                && !"(".equals(lastWord) && !",".equals(lastWord)) {
                            sb.append(' ');
                        }
                        sb.append('(');
                        atLineStart = false;
                        if (sub) {
                            parenStack.push(new int[]{curIndent, baseIndent});
                            baseIndent = curIndent + 1;
                            newline(sb, baseIndent);
                            curIndent = baseIndent;
                            atLineStart = true;
                        } else {
                            parenStack.push(new int[]{-1, -1});
                        }
                        lastWord = "(";
                    } else if (c == ')') {
                        int[] p = parenStack.isEmpty() ? new int[]{-1, -1} : parenStack.pop();
                        if (p[0] >= 0) {
                            baseIndent = p[1];
                            newline(sb, p[0]);
                            curIndent = p[0];
                            sb.append(')');
                        } else {
                            sb.append(')');
                        }
                        atLineStart = false;
                        lastWord = ")";
                    } else if (c == ',') {
                        sb.append(',');
                        atLineStart = false;
                        lastWord = ",";
                    } else if (c == ';') {
                        sb.append(';');
                        newline(sb, 0);
                        baseIndent = 0;
                        curIndent = 0;
                        atLineStart = true;
                        lastWord = ";";
                    } else if (c == '.') {
                        sb.append('.');
                        atLineStart = false;
                        lastWord = ".";
                    } else {
                        appendWord(sb, t.text, atLineStart);
                        atLineStart = false;
                        lastWord = t.text;
                    }
                    break;
                }
            }
        }
        String out = sb.toString();
        // 清理行尾空白与多余空行
        out = out.replaceAll("[ \\t]+\\n", "\n").replaceAll("\\n{3,}", "\n\n");
        return out.trim();
    }

    /** SQL 压缩为单行，去掉多余空白与注释。 */
    public static String sqlMinify(String sql) {
        List<SqlToken> tokens = mergeSqlKeywords(tokenizeSql(sql));
        StringBuilder sb = new StringBuilder();
        String lastWord = "";
        for (SqlToken t : tokens) {
            if (t.type == SqlTokType.COMMENT) {
                continue;
            }
            String s = t.text;
            boolean tight;
            if (t.type == SqlTokType.PUNCT) {
                char c = s.charAt(0);
                if (c == '(') {
                    tight = lastWord.isEmpty() || lastWord.equals("(") || lastWord.equals(".")
                            || SQL_FUNCS.contains(lastWord);
                } else {
                    tight = c == ',' || c == ')' || c == ';' || c == '.';
                }
            } else {
                tight = lastWord.equals("(") || lastWord.equals(".");
            }
            if (!tight && sb.length() > 0) {
                sb.append(' ');
            }
            sb.append(s);
            lastWord = t.type == SqlTokType.WORD ? t.text.toUpperCase() : s;
        }
        return sb.toString();
    }

    private static void newline(StringBuilder sb, int indentLevel) {
        int end = sb.length();
        while (end > 0 && sb.charAt(end - 1) == ' ') {
            end--;
        }
        sb.setLength(end);
        sb.append('\n');
        for (int k = 0; k < indentLevel * 2; k++) {
            sb.append(' ');
        }
    }

    /** 需要换行时调用：不在行首则换行，已在行首则只补齐缩进。 */
    private static void breakLine(StringBuilder sb, int indentLevel, boolean atLineStart) {
        if (!atLineStart) {
            newline(sb, indentLevel);
            return;
        }
        int end = sb.length();
        while (end > 0 && sb.charAt(end - 1) == ' ') {
            end--;
        }
        sb.setLength(end);
        for (int k = 0; k < indentLevel * 2; k++) {
            sb.append(' ');
        }
    }

    private static void appendWord(StringBuilder sb, String s, boolean atLineStart) {
        if (!atLineStart && sb.length() > 0) {
            char last = sb.charAt(sb.length() - 1);
            if (last != ' ' && last != '\n' && last != '(' && last != '.') {
                sb.append(' ');
            }
        }
        sb.append(s);
    }

    private static boolean isSubqueryStart(List<SqlToken> tokens, int from) {
        for (int i = from; i < tokens.size(); i++) {
            SqlToken t = tokens.get(i);
            if (t.type == SqlTokType.COMMENT) {
                continue;
            }
            if (t.type != SqlTokType.WORD) {
                return false;
            }
            String up = t.text.toUpperCase();
            return up.equals("SELECT") || up.equals("WITH");
        }
        return false;
    }

    private static List<SqlToken> mergeSqlKeywords(List<SqlToken> tokens) {
        List<SqlToken> out = new ArrayList<>();
        for (int i = 0; i < tokens.size(); i++) {
            String[][] best = null;
            for (String[] m : SQL_MULTI) {
                if (i + m.length > tokens.size()) {
                    continue;
                }
                boolean ok = true;
                for (int k = 0; k < m.length; k++) {
                    SqlToken t = tokens.get(i + k);
                    if (t.type != SqlTokType.WORD || !t.text.equalsIgnoreCase(m[k])) {
                        ok = false;
                        break;
                    }
                }
                if (ok && (best == null || m.length > best.length)) {
                    best = new String[][]{m};
                }
            }
            if (best != null) {
                out.add(new SqlToken(SqlTokType.WORD, String.join(" ", best[0])));
                i += best[0].length - 1;
            } else {
                out.add(tokens.get(i));
            }
        }
        return out;
    }

    private static List<SqlToken> tokenizeSql(String sql) {
        if (sql == null || sql.trim().isEmpty()) {
            throw new IllegalArgumentException("SQL 不能为空");
        }
        List<SqlToken> list = new ArrayList<>();
        int n = sql.length();
        int i = 0;
        while (i < n) {
            char c = sql.charAt(i);
            if (Character.isWhitespace(c)) {
                i++;
                continue;
            }
            // 行注释 -- / #
            if ((c == '-' && i + 1 < n && sql.charAt(i + 1) == '-') || c == '#') {
                int j = sql.indexOf('\n', i);
                if (j < 0) {
                    j = n;
                }
                list.add(new SqlToken(SqlTokType.COMMENT, sql.substring(i, j).trim()));
                i = j;
                continue;
            }
            // 块注释
            if (c == '/' && i + 1 < n && sql.charAt(i + 1) == '*') {
                int j = sql.indexOf("*/", i + 2);
                j = j < 0 ? n : j + 2;
                list.add(new SqlToken(SqlTokType.COMMENT, sql.substring(i, j)));
                i = j;
                continue;
            }
            // 字符串 / 引号标识符
            if (c == '\'' || c == '"' || c == '`') {
                char q = c;
                StringBuilder sb = new StringBuilder();
                sb.append(q);
                i++;
                boolean closed = false;
                while (i < n) {
                    char d = sql.charAt(i);
                    if (d == '\\' && i + 1 < n) {
                        sb.append(d).append(sql.charAt(i + 1));
                        i += 2;
                        continue;
                    }
                    if (d == q) {
                        if (i + 1 < n && sql.charAt(i + 1) == q) {
                            sb.append(d).append(d);
                            i += 2;
                            continue;
                        }
                        sb.append(q);
                        i++;
                        closed = true;
                        break;
                    }
                    sb.append(d);
                    i++;
                }
                if (!closed) {
                    throw new IllegalArgumentException("SQL 中的引号未闭合");
                }
                list.add(new SqlToken(SqlTokType.STRING, sb.toString()));
                continue;
            }
            // 标识符 / 关键字
            if (Character.isLetter(c) || c == '_' || c == '@') {
                int j = i;
                while (j < n && (Character.isLetterOrDigit(sql.charAt(j))
                        || sql.charAt(j) == '_' || sql.charAt(j) == '@' || sql.charAt(j) == '$')) {
                    j++;
                }
                list.add(new SqlToken(SqlTokType.WORD, sql.substring(i, j)));
                i = j;
                continue;
            }
            // 数字（含小数、科学计数）
            if (Character.isDigit(c) || (c == '.' && i + 1 < n && Character.isDigit(sql.charAt(i + 1)))) {
                int j = i;
                while (j < n && (Character.isLetterOrDigit(sql.charAt(j)) || sql.charAt(j) == '.')) {
                    j++;
                }
                list.add(new SqlToken(SqlTokType.WORD, sql.substring(i, j)));
                i = j;
                continue;
            }
            // 双字符运算符
            if (i + 1 < n) {
                String two = sql.substring(i, i + 2);
                if (two.equals(">=") || two.equals("<=") || two.equals("<>") || two.equals("!=")
                        || two.equals("||") || two.equals("::")) {
                    list.add(new SqlToken(SqlTokType.OP, two));
                    i += 2;
                    continue;
                }
            }
            if ("=<>+-*/%!|&^~".indexOf(c) >= 0) {
                list.add(new SqlToken(SqlTokType.OP, String.valueOf(c)));
                i++;
                continue;
            }
            list.add(new SqlToken(SqlTokType.PUNCT, String.valueOf(c)));
            i++;
        }
        return list;
    }

    // =====================================================================
    // JWT 解析
    // =====================================================================

    /** JWT 解析结果。时间字段单位为秒，未在 payload 中出现时为 null。 */
    public static final class JwtResult {
        public final String header;
        public final String payload;
        public final String signature;
        public final String alg;
        public final String typ;
        public final Long exp;
        public final Long iat;
        public final Long nbf;
        public final boolean expired;
        public final boolean hasSignature;

        JwtResult(String header, String payload, String signature, String alg, String typ,
                  Long exp, Long iat, Long nbf, boolean expired, boolean hasSignature) {
            this.header = header;
            this.payload = payload;
            this.signature = signature;
            this.alg = alg;
            this.typ = typ;
            this.exp = exp;
            this.iat = iat;
            this.nbf = nbf;
            this.expired = expired;
            this.hasSignature = hasSignature;
        }
    }

    /**
     * 解析 JWT 的 header / payload（Base64URL + JSON 美化），并读取 exp / iat / nbf。
     * 仅做解码展示，不校验签名。
     */
    public static JwtResult jwtDecode(String token) {
        if (token == null || token.trim().isEmpty()) {
            throw new IllegalArgumentException("JWT 不能为空");
        }
        String t = token.trim();
        if (t.regionMatches(true, 0, "Bearer ", 0, 7)) {
            t = t.substring(7).trim();
        }
        t = t.replaceAll("\\s+", "");
        String[] parts = t.split("\\.");
        if (parts.length < 2) {
            throw new IllegalArgumentException("JWT 格式错误：应为 header.payload.signature");
        }
        String header = decodeJwtPart(parts[0], "header");
        String payload = decodeJwtPart(parts[1], "payload");
        String alg = null;
        String typ = null;
        Long exp = null;
        Long iat = null;
        Long nbf = null;
        try {
            JsonObject h = JsonParser.parseString(header).getAsJsonObject();
            alg = jwtText(h, "alg");
            typ = jwtText(h, "typ");
        } catch (Exception ignore) {
            // header 不是 JSON 对象时忽略
        }
        try {
            JsonObject obj = JsonParser.parseString(payload).getAsJsonObject();
            exp = jwtTime(obj, "exp");
            iat = jwtTime(obj, "iat");
            nbf = jwtTime(obj, "nbf");
        } catch (Exception ignore) {
            // payload 不是 JSON 对象时忽略时间字段
        }
        String sig = parts.length > 2 ? parts[2] : "";
        boolean expired = exp != null && exp * 1000L < System.currentTimeMillis();
        return new JwtResult(header, payload, sig, alg, typ, exp, iat, nbf, expired, !sig.isEmpty());
    }

    private static String jwtText(JsonObject obj, String key) {
        if (!obj.has(key) || !obj.get(key).isJsonPrimitive()) {
            return null;
        }
        try {
            return obj.get(key).getAsString();
        } catch (Exception e) {
            return null;
        }
    }

    private static Long jwtTime(JsonObject obj, String key) {
        if (!obj.has(key) || !obj.get(key).isJsonPrimitive()) {
            return null;
        }
        try {
            return obj.get(key).getAsLong();
        } catch (Exception e) {
            return null;
        }
    }

    private static String decodeJwtPart(String b64, String part) {
        try {
            String s = b64.replace('-', '+').replace('_', '/');
            int mod = s.length() % 4;
            if (mod == 2) {
                s += "==";
            } else if (mod == 3) {
                s += "=";
            } else if (mod == 1) {
                throw new IllegalArgumentException("长度非法");
            }
            byte[] bytes = java.util.Base64.getDecoder().decode(s);
            return jsonFormat(new String(bytes, StandardCharsets.UTF_8));
        } catch (Exception e) {
            throw new IllegalArgumentException("JWT " + part + " 段解析失败：" + e.getMessage());
        }
    }

    // =====================================================================
    // MyBatis 日志 -> 可执行 SQL
    // =====================================================================

    /**
     * 将 MyBatis 控制台日志中的 Preparing / Parameters 两行还原为可直接执行的 SQL。
     * 兼容 "==>  Preparing:" 前缀、参数形如 {@code 1(Integer)} / {@code 张三(String)} / {@code null}。
     */
    public static String mybatisToSql(String log) {
        if (log == null || log.trim().isEmpty()) {
            throw new IllegalArgumentException("日志内容为空");
        }
        String sqlLine = null;
        String paramLine = null;
        for (String raw : log.split("\r?\n")) {
            String line = raw.trim();
            int p = line.indexOf("Preparing:");
            if (p >= 0 && sqlLine == null) {
                sqlLine = line.substring(p + "Preparing:".length()).trim();
                continue;
            }
            int q = line.indexOf("Parameters:");
            if (q >= 0 && paramLine == null) {
                paramLine = line.substring(q + "Parameters:".length()).trim();
            }
        }
        if (sqlLine == null || sqlLine.isEmpty()) {
            throw new IllegalArgumentException("未找到 Preparing 行，请粘贴完整的 MyBatis 日志");
        }
        List<String[]> params = paramLine == null ? new ArrayList<>() : parseMybatisParams(paramLine);
        return fillSqlParams(sqlLine, params);
    }

    /**
     * 解析 "1(Integer), 张三(String), null" 形式的参数串。
     * 以「(类型) 且其后是逗号或结尾」作为参数边界，因此值里含逗号（如 张三, 先生）也不会被切错；
     * 无类型的 null 参数单独识别。
     */
    private static List<String[]> parseMybatisParams(String s) {
        List<String[]> out = new ArrayList<>();
        int len = s.length();
        int pos = 0;
        while (pos < len) {
            while (pos < len && (s.charAt(pos) == ' ' || s.charAt(pos) == ',')) {
                pos++;
            }
            if (pos >= len) {
                break;
            }
            // 无类型的 null 参数
            if (s.regionMatches(true, pos, "null", 0, 4)) {
                int after = pos + 4;
                while (after < len && s.charAt(after) == ' ') {
                    after++;
                }
                if (after >= len || s.charAt(after) == ',') {
                    out.add(new String[]{"null", null});
                    pos = after;
                    continue;
                }
            }
            // 找到类型边界
            int typeEnd = -1;
            for (int k = pos; k < len; k++) {
                if (s.charAt(k) != '(') {
                    continue;
                }
                int close = s.indexOf(')', k + 1);
                if (close < 0) {
                    continue;
                }
                int j = close + 1;
                while (j < len && s.charAt(j) == ' ') {
                    j++;
                }
                if (j >= len || s.charAt(j) == ',') {
                    typeEnd = close;
                    break;
                }
            }
            if (typeEnd < 0) {
                String rest = s.substring(pos).trim();
                if (!rest.isEmpty()) {
                    out.add(new String[]{rest, null});
                }
                break;
            }
            String chunk = s.substring(pos, typeEnd + 1).trim();
            int lp = chunk.lastIndexOf('(');
            out.add(new String[]{
                    chunk.substring(0, lp).trim(),
                    chunk.substring(lp + 1, chunk.length() - 1).trim()});
            pos = typeEnd + 1;
        }
        return out;
    }

    private static String fillSqlParams(String sql, List<String[]> params) {
        StringBuilder sb = new StringBuilder();
        int idx = 0;
        boolean inQuote = false;
        char quoteChar = 0;
        for (int i = 0; i < sql.length(); i++) {
            char c = sql.charAt(i);
            if (inQuote) {
                sb.append(c);
                if (c == quoteChar) {
                    if (i + 1 < sql.length() && sql.charAt(i + 1) == quoteChar) {
                        sb.append(quoteChar);
                        i++;
                    } else {
                        inQuote = false;
                    }
                }
                continue;
            }
            if (c == '\'' || c == '"') {
                inQuote = true;
                quoteChar = c;
                sb.append(c);
                continue;
            }
            if (c == '?') {
                if (idx >= params.size()) {
                    throw new IllegalArgumentException("SQL 占位符数量（" + countPlaceholders(sql)
                            + "）多于参数数量（" + params.size() + "）");
                }
                String[] p = params.get(idx++);
                sb.append(sqlLiteral(p[0], p[1]));
                continue;
            }
            sb.append(c);
        }
        if (idx < params.size()) {
            throw new IllegalArgumentException("参数数量（" + params.size() + "）多于 SQL 占位符数量（" + idx + "）");
        }
        return sb.toString();
    }

    private static int countPlaceholders(String sql) {
        int count = 0;
        boolean inQuote = false;
        char q = 0;
        for (int i = 0; i < sql.length(); i++) {
            char c = sql.charAt(i);
            if (inQuote) {
                if (c == q) {
                    if (i + 1 < sql.length() && sql.charAt(i + 1) == q) {
                        i++;
                    } else {
                        inQuote = false;
                    }
                }
                continue;
            }
            if (c == '\'' || c == '"') {
                inQuote = true;
                q = c;
            } else if (c == '?') {
                count++;
            }
        }
        return count;
    }

    private static String sqlLiteral(String value, String type) {
        if (value == null || value.equalsIgnoreCase("null")) {
            return "NULL";
        }
        if (type != null) {
            String t = type.toLowerCase();
            if (t.endsWith("[]") || value.startsWith("[B@")) {
                return "'<binary>'";
            }
            if (t.equals("integer") || t.equals("int") || t.equals("long") || t.equals("short")
                    || t.equals("byte") || t.equals("double") || t.equals("float")
                    || t.equals("bigdecimal") || t.equals("biginteger") || t.equals("bignumber")
                    || t.equals("number") || t.equals("atomicinteger") || t.equals("atomiclong")) {
                return value;
            }
            if (t.equals("boolean") || t.equals("atomicboolean")) {
                return value;
            }
        }
        return "'" + value.replace("'", "''") + "'";
    }

    // =====================================================================
    // 正则测试
    // =====================================================================

    /** 单条正则匹配结果。 */
    public static final class RegexMatch {
        public final String text;
        public final int start;
        public final int end;
        public final List<String> groups;

        RegexMatch(String text, int start, int end, List<String> groups) {
            this.text = text;
            this.start = start;
            this.end = end;
            this.groups = groups;
        }
    }

    /** 按正则扫描全部匹配，返回每处匹配的文本、区间与捕获分组（最多 1000 处）。 */
    public static List<RegexMatch> regexFindAll(String pattern, String input,
                                                boolean ignoreCase, boolean multiline) {
        if (pattern == null || pattern.isEmpty()) {
            throw new IllegalArgumentException("正则表达式不能为空");
        }
        int flags = 0;
        if (ignoreCase) {
            flags |= Pattern.CASE_INSENSITIVE | Pattern.UNICODE_CASE;
        }
        if (multiline) {
            flags |= Pattern.MULTILINE;
        }
        Pattern p;
        try {
            p = Pattern.compile(pattern, flags);
        } catch (Exception e) {
            throw new IllegalArgumentException("正则语法错误：" + e.getMessage());
        }
        Matcher m = p.matcher(input == null ? "" : input);
        List<RegexMatch> out = new ArrayList<>();
        while (m.find() && out.size() < 1000) {
            List<String> groups = new ArrayList<>();
            for (int g = 1; g <= m.groupCount(); g++) {
                groups.add(m.group(g));
            }
            out.add(new RegexMatch(m.group(), m.start(), m.end(), groups));
        }
        return out;
    }

    // =====================================================================
    // 文本行级对比
    // =====================================================================

    /** 文本对比结果：lines 每行以 "  "/"- "/"+ " 前缀标识未变 / 删除 / 新增。 */
    public static final class DiffResult {
        public final List<String> lines;
        public final int added;
        public final int removed;

        DiffResult(List<String> lines, int added, int removed) {
            this.lines = lines;
            this.added = added;
            this.removed = removed;
        }

        public boolean isSame() {
            return added == 0 && removed == 0;
        }
    }

    /** 基于 LCS 的按行对比，用于快速核对两段配置 / SQL / 文本的差异。 */
    public static DiffResult diffLines(String a, String b) {
        String[] x = splitLines(a);
        String[] y = splitLines(b);
        int n = x.length;
        int m = y.length;
        if ((long) (n + 1) * (m + 1) > 4_000_000L) {
            throw new IllegalArgumentException("文本过大（" + n + " / " + m + " 行），请缩小对比范围");
        }
        int[][] lcs = new int[n + 1][m + 1];
        for (int i = n - 1; i >= 0; i--) {
            for (int j = m - 1; j >= 0; j--) {
                lcs[i][j] = x[i].equals(y[j])
                        ? lcs[i + 1][j + 1] + 1
                        : Math.max(lcs[i + 1][j], lcs[i][j + 1]);
            }
        }
        List<String> out = new ArrayList<>();
        int added = 0;
        int removed = 0;
        int i = 0;
        int j = 0;
        while (i < n && j < m) {
            if (x[i].equals(y[j])) {
                out.add("  " + x[i]);
                i++;
                j++;
            } else if (lcs[i + 1][j] >= lcs[i][j + 1]) {
                out.add("- " + x[i]);
                removed++;
                i++;
            } else {
                out.add("+ " + y[j]);
                added++;
                j++;
            }
        }
        while (i < n) {
            out.add("- " + x[i++]);
            removed++;
        }
        while (j < m) {
            out.add("+ " + y[j++]);
            added++;
        }
        return new DiffResult(out, added, removed);
    }

    private static String[] splitLines(String s) {
        if (s == null || s.isEmpty()) {
            return new String[0];
        }
        return s.replace("\r\n", "\n").replace("\r", "\n").split("\n", -1);
    }

    // =====================================================================
    // 命名风格转换
    // =====================================================================

    /** 把任意命名风格拆成小写词根：user_name / userName / HTTPServer -> [user, name] / [http, server]。 */
    public static List<String> nameTokens(String s) {
        List<String> tokens = new ArrayList<>();
        if (s == null || s.trim().isEmpty()) {
            return tokens;
        }
        StringBuilder sb = new StringBuilder();
        char[] cs = s.toCharArray();
        for (int i = 0; i < cs.length; i++) {
            char c = cs[i];
            if (!Character.isLetterOrDigit(c)) {
                sb.append(' ');
                continue;
            }
            if (i > 0 && Character.isUpperCase(c)) {
                char prev = cs[i - 1];
                boolean afterLowerOrDigit = Character.isLowerCase(prev) || Character.isDigit(prev);
                boolean acronymEnd = Character.isUpperCase(prev) && i + 1 < cs.length
                        && Character.isLowerCase(cs[i + 1]);
                if (afterLowerOrDigit || acronymEnd) {
                    sb.append(' ');
                }
            }
            sb.append(c);
        }
        for (String part : sb.toString().trim().split("\\s+")) {
            if (!part.isEmpty()) {
                tokens.add(part.toLowerCase());
            }
        }
        return tokens;
    }

    public static String toLowerCamel(String s) {
        List<String> t = nameTokens(s);
        StringBuilder sb = new StringBuilder();
        for (int i = 0; i < t.size(); i++) {
            sb.append(i == 0 ? t.get(i) : capitalize(t.get(i)));
        }
        return sb.toString();
    }

    public static String toUpperCamel(String s) {
        StringBuilder sb = new StringBuilder();
        for (String part : nameTokens(s)) {
            sb.append(capitalize(part));
        }
        return sb.toString();
    }

    public static String toLowerSnake(String s) {
        return String.join("_", nameTokens(s));
    }

    public static String toUpperSnake(String s) {
        return String.join("_", nameTokens(s)).toUpperCase();
    }

    public static String toKebab(String s) {
        return String.join("-", nameTokens(s));
    }

    private static String capitalize(String s) {
        if (s.isEmpty()) {
            return s;
        }
        return Character.toUpperCase(s.charAt(0)) + s.substring(1);
    }
}
