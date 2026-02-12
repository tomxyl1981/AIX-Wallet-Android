package com.aixwallet.utils;

import com.aixwallet.network.SkycoinApiService;

import org.json.JSONObject;
import org.junit.Test;
import static org.junit.Assert.*;

public class UxOutParsingTest {

    @Test
    public void testUxOutParsingWithCorrectFields() throws Exception {
        // 模拟API返回的真实数据
        String jsonResponse = "{\n" +
                "  \"hash\": \"b09b6e3452c22d4bee5b70aa1624ac0d7bad5802d322c5f1a438c6eb4ee605ac\",\n" +
                "  \"time\": 1769504724,\n" +
                "  \"block_seq\": 1099,\n" +
                "  \"src_tx\": \"1f167fd0f4ff55e90afc52c03491fef8649947304a63183475ee4ec816e9304d\",\n" +
                "  \"address\": \"cdBPnQfzebgWQyzrgpNfxt9jPxum7QsfV2\",\n" +
                "  \"coins\": \"300000.000000\",\n" +
                "  \"hours\": 1,\n" +
                "  \"calculated_hours\": 115510001\n" +
                "}";
        
        JSONObject json = new JSONObject(jsonResponse);
        SkycoinApiService.UxOut uxOut = SkycoinApiService.UxOut.fromJson(json);
        
        // 验证关键字段正确解析
        assertEquals("b09b6e3452c22d4bee5b70aa1624ac0d7bad5802d322c5f1a438c6eb4ee605ac", uxOut.hash);
        assertEquals("cdBPnQfzebgWQyzrgpNfxt9jPxum7QsfV2", uxOut.address);
        assertEquals(300000000000L, uxOut.coins); // 300000 AIX = 300000000000 droplets
        assertEquals(115510001L, uxOut.hours);
        assertEquals("1f167fd0f4ff55e90afc52c03491fef8649947304a63183475ee4ec816e9304d", uxOut.srcTransaction);
    }
    
    @Test
    public void testUxOutParsingHandlesMissingFields() throws Exception {
        // 测试缺失字段的情况
        String jsonResponse = "{\n" +
                "  \"address\": \"test_address\",\n" +
                "  \"coins\": \"100.000000\"\n" +
                "}";
        
        JSONObject json = new JSONObject(jsonResponse);
        SkycoinApiService.UxOut uxOut = SkycoinApiService.UxOut.fromJson(json);
        
        // 应该有默认值而不是null
        assertNotNull(uxOut.hash);
        assertEquals("", uxOut.hash);
        assertEquals("test_address", uxOut.address);
        assertEquals(100000000L, uxOut.coins);
        assertEquals(0L, uxOut.hours);
        assertEquals("", uxOut.srcTransaction);
    }
}