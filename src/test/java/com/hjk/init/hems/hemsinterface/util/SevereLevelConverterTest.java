package com.hjk.init.hems.hemsinterface.util;

import org.junit.Test;

import static org.junit.Assert.assertEquals;

public class SevereLevelConverterTest {

    @Test
    public void shouldConvertPhysicalLevelToIntelligentLevelInReverseOrder() {
        assertEquals(6, SevereLevelConverter.physicalToIntelligent(1));
        assertEquals(5, SevereLevelConverter.physicalToIntelligent(2));
        assertEquals(4, SevereLevelConverter.physicalToIntelligent(3));
        assertEquals(3, SevereLevelConverter.physicalToIntelligent(4));
        assertEquals(2, SevereLevelConverter.physicalToIntelligent(5));
        assertEquals(1, SevereLevelConverter.physicalToIntelligent(6));
    }

    @Test(expected = IllegalArgumentException.class)
    public void shouldRejectLevelBelowRange() {
        SevereLevelConverter.physicalToIntelligent(0);
    }

    @Test(expected = IllegalArgumentException.class)
    public void shouldRejectLevelAboveRange() {
        SevereLevelConverter.physicalToIntelligent(7);
    }
}
