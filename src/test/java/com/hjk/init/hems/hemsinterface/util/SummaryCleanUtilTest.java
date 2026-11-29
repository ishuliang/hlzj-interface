package com.hjk.init.hems.hemsinterface.util;

import org.junit.Test;
import static org.junit.Assert.assertEquals;

public class SummaryCleanUtilTest {

    @Test
    public void testClean() {
        // 测试正常数据
        assertEquals("正常文本。", SummaryCleanUtil.clean("正常文本。"));
        
        // 测试句号开头
        assertEquals("无。吸烟史。豹纹状眼底，视盘色淡，眼底相模糊。与健康的71岁男性相比稍硬；本次检查结果在正常范围内。-1.0 > T-score > -2.5 骨量减少，请注意预防。", 
                SummaryCleanUtil.clean("。无。吸烟史。豹纹状眼底，视盘色淡，眼底相模糊。与健康的71岁男性相比稍硬；本次检查结果在正常范围内。-1.0 > T-score > -2.5 骨量减少，请注意预防。"));
        
        // 测试连续多个首部句号
        assertEquals("测试。", SummaryCleanUtil.clean("。。。测试。"));
        
        // 测试中间连续句号
        assertEquals("-1.0 > T-score > -2.5 骨量减少，请注意预防。与健康的62岁男性相比稍硬", 
                SummaryCleanUtil.clean("-1.0 > T-score > -2.5 骨量减少，请注意预防。。与健康的62岁男性相比稍硬"));
                
        assertEquals("T-score >= -1.0 骨量正常，请继续保持。与健康的41岁男性相比标准范围内", 
                SummaryCleanUtil.clean("T-score >= -1.0 骨量正常，请继续保持。。与健康的41岁男性相比标准范围内"));
        
        // 测试结尾为分号
        assertEquals("左室驰张功能减退。", SummaryCleanUtil.clean("左室驰张功能减退;"));
        assertEquals("静息状态下超声心动图未见明显异常。", SummaryCleanUtil.clean("静息状态下超声心动图未见明显异常；"));
        
        // 测试综合：句号开头 + 中间连续句号 + 结尾分号
        assertEquals("高血压。肾术后。眼底未见明显异常。-1.0 > T-score > -2.5 骨量减少，请注意预防。与健康的60岁男性相比稍硬。", 
                SummaryCleanUtil.clean("。高血压。肾术后。眼底未见明显异常。-1.0 > T-score > -2.5 骨量减少，请注意预防。。与健康的60岁男性相比稍硬；"));
                
        // 测试空或null
        assertEquals("", SummaryCleanUtil.clean(""));
        assertEquals(null, SummaryCleanUtil.clean(null));
    }
}
