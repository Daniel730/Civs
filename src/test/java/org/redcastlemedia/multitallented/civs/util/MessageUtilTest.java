package org.redcastlemedia.multitallented.civs.util;

import static org.junit.Assert.assertEquals;

import org.junit.Test;

public class MessageUtilTest {

    @Test
    public void expIsShownWithoutLooseDecimals() {
        assertEquals("36", MessageUtil.formatExp(36.0));
        assertEquals("8.75", MessageUtil.formatExp(8.75));
        assertEquals("50.56", MessageUtil.formatExp(50.55555555555559));
        assertEquals("1000", MessageUtil.formatExp(1000));
    }
}
