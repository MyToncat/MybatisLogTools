package com.devtoolbox.core;

import org.junit.jupiter.api.Test;

import java.nio.charset.StandardCharsets;
import java.time.ZoneId;
import java.util.Base64;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

/**
 * 核心算法单元测试：覆盖所有工具的关键转换逻辑。
 */
class AlgorithmsTest {

    @Test
    void jsonFormatAndValidate() {
        String src = "{\"a\":1,\"b\":[1,2,3]}";
        String pretty = Algorithms.jsonFormat(src);
        assertTrue(pretty.contains("\n"));
        assertTrue(Algorithms.jsonValid(src));
        assertFalse(Algorithms.jsonValid("{bad"));
        assertEquals(src, Algorithms.jsonMinify(src));
    }

    @Test
    void base64RoundTrip() {
        String text = "Hello, 世界!";
        String enc = Algorithms.base64Encode(text, "UTF-8", false);
        assertEquals(text, Algorithms.base64Decode(enc, "UTF-8", false));
        String url = Algorithms.base64Encode("a/b+c=", "UTF-8", true);
        assertTrue(url.contains("-") || url.contains("_") || !url.contains("/"));
        assertEquals("a/b+c=", Algorithms.base64Decode(url, "UTF-8", true));
    }

    @Test
    void hashKnownVectors() {
        assertEquals("e10adc3949ba59abbe56e057f20f883e", Algorithms.hash("MD5", "123456", false));
        assertEquals("5e884898da28047151d0e56f8dc6292773603d0d6aabbdd62a11ef721d1542d8",
                Algorithms.hash("SHA-256", "password", false));
        assertEquals("5E884898DA28047151D0E56F8DC6292773603D0D6AABBDD62A11EF721D1542D8",
                Algorithms.hash("SHA-256", "password", true));
    }

    @Test
    void urlEncodeDecode() {
        String text = "a b&c=d";
        String enc = Algorithms.urlEncode(text);
        assertEquals(text, Algorithms.urlDecode(enc));
        assertTrue(enc.contains("+"));
    }

    @Test
    void uuidGeneration() {
        List<String> list = Algorithms.uuid(5, false, false);
        assertEquals(5, list.size());
        assertEquals(36, list.get(0).length());
        String noDash = Algorithms.uuid(1, true, false).get(0);
        assertEquals(32, noDash.length());
        assertEquals(noDash, noDash.toLowerCase());
    }

    @Test
    void timestampConversion() {
        // 2024-01-01 00:00:00 UTC = 1704067200 s
        long sec = Algorithms.dateToTs("2024-01-01 00:00:00", true, ZoneId.of("UTC"));
        assertEquals(1704067200L, sec);
        String date = Algorithms.tsToDate(1704067200L, true, ZoneId.of("UTC"));
        assertEquals("2024-01-01 00:00:00", date);
    }

    @Test
    void colorConversion() {
        int[] rgb = Algorithms.hexToRgb("#FF0000");
        assertArrayEquals(new int[]{255, 0, 0}, rgb);
        int[] rgb3 = Algorithms.hexToRgb("#f00");
        assertArrayEquals(new int[]{255, 0, 0}, rgb3);
        assertEquals("#00FF00", Algorithms.rgbToHex(0, 255, 0));
        assertEquals("#FF00FF", Algorithms.rgbToHex(300, -5, 255));
    }

    @Test
    void cronDescribe() {
        String desc = Algorithms.cronDescribe("0 9 * * 1-5");
        assertTrue(desc.contains("9") && desc.contains("分"));
        assertTrue(desc.contains("1 至 5") || desc.contains("星期"));
    }

    @Test
    void csvToSqlPerRow() {
        String csv = "id,name,age\n1,张三,28\n2,李四,31";
        String sql = Algorithms.csvToSql(csv, "users", ',', true, false, true);
        assertTrue(sql.contains("INSERT INTO users (id, name, age) VALUES (1, '张三', 28);"));
        assertTrue(sql.contains("(2, '李四', 31);"));
    }

    @Test
    void csvToSqlMerged() {
        String csv = "id,name\n1,张三\n2,李四";
        String sql = Algorithms.csvToSql(csv, "users", ',', true, false, false);
        // 合并为单条多值
        assertTrue(sql.startsWith("INSERT INTO users (id, name) VALUES"));
        assertTrue(sql.contains(",\n  ("));
        assertTrue(sql.trim().endsWith(");"));
        assertTrue(sql.chars().filter(c -> c == ';').count() == 1);
    }

    @Test
    void csvToSqlQuotedFieldAndDelimiter() {
        // 字段内含逗号且用双引号包裹
        String csv = "name,note\n\"张三, 先生\",\"age,28\"";
        String sql = Algorithms.csvToSql(csv, "t", ',', true, false, true);
        assertTrue(sql.contains("'张三, 先生'"));
        assertTrue(sql.contains("'age,28'"));
    }

    // ---------------- SQL 格式化 ----------------

    @Test
    void sqlFormatBasic() {
        String out = Algorithms.sqlFormat(
                "select id,name from user where id=1 and name='张三' order by id desc limit 10");
        assertEquals("SELECT id, name\n"
                + "FROM user\n"
                + "WHERE id = 1\n"
                + "  AND name = '张三'\n"
                + "ORDER BY id DESC\n"
                + "LIMIT 10", out);
    }

    @Test
    void sqlFormatSubqueryIndent() {
        String out = Algorithms.sqlFormat("select * from a where id in (select id from b where x=1)");
        assertTrue(out.startsWith("SELECT *\nFROM a\nWHERE id IN ("));
        assertTrue(out.contains("(\n  SELECT id\n  FROM b\n  WHERE x = 1\n)"));
    }

    @Test
    void sqlFormatKeepsStringLiteralAndComment() {
        String out = Algorithms.sqlFormat("select * from t where name = 'a, b from c' -- 备注：说明\nand x=1");
        // 字符串里的 from / 逗号不能被拆行
        assertTrue(out.contains("'a, b from c'"));
        assertTrue(out.contains("-- 备注：说明"));
        assertTrue(out.contains("\n  AND x = 1"));
    }

    @Test
    void sqlFormatInsertValues() {
        String out = Algorithms.sqlFormat("insert into t(a,b) values(1,'x')");
        assertTrue(out.contains("INSERT INTO t (a, b)"));
        assertTrue(out.contains("\nVALUES (1, 'x')"));
    }

    @Test
    void sqlMinify() {
        String out = Algorithms.sqlMinify("SELECT a, b\nFROM t -- 注释\nWHERE a = 1");
        assertEquals("SELECT a, b FROM t WHERE a = 1", out);
    }

    @Test
    void sqlFormatRejectsUnclosedQuote() {
        assertThrows(IllegalArgumentException.class, () -> Algorithms.sqlFormat("select 'abc from t"));
        assertThrows(IllegalArgumentException.class, () -> Algorithms.sqlFormat("   "));
    }

    // ---------------- JWT ----------------

    private static String b64url(String json) {
        return Base64.getUrlEncoder().withoutPadding()
                .encodeToString(json.getBytes(StandardCharsets.UTF_8));
    }

    @Test
    void jwtDecodeHeaderAndPayload() {
        String header = b64url("{\"alg\":\"HS256\",\"typ\":\"JWT\"}");
        String payload = b64url("{\"sub\":\"1001\",\"name\":\"张三\",\"exp\":4102444800}");
        Algorithms.JwtResult r = Algorithms.jwtDecode("Bearer " + header + "." + payload + ".sig-part");
        assertTrue(r.header.contains("\"alg\": \"HS256\""));
        assertEquals("HS256", r.alg);
        assertEquals("JWT", r.typ);
        assertTrue(r.payload.contains("张三"));
        assertEquals(Long.valueOf(4102444800L), r.exp);
        assertFalse(r.expired);
        assertTrue(r.hasSignature);
        assertEquals("sig-part", r.signature);
    }

    @Test
    void jwtExpiredFlag() {
        String token = b64url("{\"alg\":\"none\"}") + "."
                + b64url("{\"sub\":\"1\",\"exp\":1704067200}") + ".sig";
        Algorithms.JwtResult r = Algorithms.jwtDecode(token);
        assertTrue(r.expired);
        assertEquals(Long.valueOf(1704067200L), r.exp);
        assertNull(r.iat);
    }

    @Test
    void jwtRejectsMalformed() {
        assertThrows(IllegalArgumentException.class, () -> Algorithms.jwtDecode("not-a-jwt"));
        assertThrows(IllegalArgumentException.class, () -> Algorithms.jwtDecode(" "));
    }

    // ---------------- MyBatis 日志 ----------------

    @Test
    void mybatisToSqlBasic() {
        String log = "2026-12-01 10:00:00 [main] DEBUG c.d.UserMapper.selectById - "
                + "==>  Preparing: SELECT * FROM users WHERE id = ? AND name = ?\n"
                + "2026-12-01 10:00:00 [main] DEBUG c.d.UserMapper.selectById - "
                + "==> Parameters: 1(Integer), 张三(String)\n"
                + "<==      Total: 1";
        assertEquals("SELECT * FROM users WHERE id = 1 AND name = '张三'",
                Algorithms.mybatisToSql(log));
    }

    @Test
    void mybatisToSqlNullTimestampAndCommaValue() {
        String log = "==> Preparing: INSERT INTO t (a, b, c) VALUES (?, ?, ?)\n"
                + "==> Parameters: null, 2024-01-01 00:00:00.0(Timestamp), 张三, 先生(String)";
        assertEquals("INSERT INTO t (a, b, c) VALUES (NULL, '2024-01-01 00:00:00.0', '张三, 先生')",
                Algorithms.mybatisToSql(log));
    }

    @Test
    void mybatisToSqlEscapesSingleQuote() {
        String log = "==> Preparing: select * from t where name = ?\n"
                + "==> Parameters: O'Neil(String)";
        assertEquals("select * from t where name = 'O''Neil'", Algorithms.mybatisToSql(log));
    }

    @Test
    void mybatisToSqlRejectsParamCountMismatch() {
        String log = "==> Preparing: select * from t where a = ? and b = ?\n"
                + "==> Parameters: 1(Integer)";
        assertThrows(IllegalArgumentException.class, () -> Algorithms.mybatisToSql(log));
        assertThrows(IllegalArgumentException.class, () -> Algorithms.mybatisToSql("no preparing here"));
    }

    // ---------------- 正则 ----------------

    @Test
    void regexFindAllWithGroups() {
        List<Algorithms.RegexMatch> list = Algorithms.regexFindAll(
                "(\\w+)@(\\w+)\\.com", "a@x.com b@y.com", false, false);
        assertEquals(2, list.size());
        assertEquals("a@x.com", list.get(0).text);
        assertEquals(0, list.get(0).start);
        assertEquals(7, list.get(0).end);
        assertEquals("a", list.get(0).groups.get(0));
        assertEquals("x", list.get(0).groups.get(1));
    }

    @Test
    void regexIgnoreCaseFlag() {
        assertEquals(2, Algorithms.regexFindAll("abc", "ABC abc", true, false).size());
        assertEquals(1, Algorithms.regexFindAll("abc", "ABC abc", false, false).size());
    }

    @Test
    void regexRejectsInvalidPattern() {
        assertThrows(IllegalArgumentException.class, () -> Algorithms.regexFindAll("([a-z", "abc", false, false));
    }

    // ---------------- 文本对比 ----------------

    @Test
    void diffLinesDetectsChanges() {
        Algorithms.DiffResult r = Algorithms.diffLines("a\nb\nc", "a\nx\nc");
        assertEquals(1, r.added);
        assertEquals(1, r.removed);
        assertEquals(4, r.lines.size());
        assertTrue(r.lines.contains("- b"));
        assertTrue(r.lines.contains("+ x"));
        assertTrue(r.lines.contains("  a"));
        assertFalse(r.isSame());
    }

    @Test
    void diffLinesIdenticalAndEmpty() {
        assertTrue(Algorithms.diffLines("a\nb", "a\nb").isSame());
        assertTrue(Algorithms.diffLines("", "").isSame());
        Algorithms.DiffResult addOnly = Algorithms.diffLines("", "x\ny");
        assertEquals(2, addOnly.added);
        assertEquals(0, addOnly.removed);
    }

    // ---------------- 命名风格 ----------------

    @Test
    void namingTokens() {
        assertEquals("[user, name]", Algorithms.nameTokens("user_name").toString());
        assertEquals("[user, name]", Algorithms.nameTokens("userName").toString());
        assertEquals("[http, server]", Algorithms.nameTokens("HTTPServer").toString());
        assertEquals("[user, id, 2]", Algorithms.nameTokens("user-id 2").toString());
    }

    @Test
    void namingConversions() {
        assertEquals("userName", Algorithms.toLowerCamel("user_name"));
        assertEquals("UserName", Algorithms.toUpperCamel("user-name"));
        assertEquals("user_name", Algorithms.toLowerSnake("UserName"));
        assertEquals("USER_NAME", Algorithms.toUpperSnake("userName"));
        assertEquals("user-name", Algorithms.toKebab("UserName"));
        assertEquals("getHttpResponseCode", Algorithms.toLowerCamel("getHTTPResponseCode"));
        assertEquals("", Algorithms.toLowerCamel(""));
    }
}
