package com.hitel.ssai

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class DeviceKeyTest {
    private val typed="sk-test-"+"0".repeat(24)
    @Test fun pastedSpacesAndLineBreaksAreRemoved(){assertEquals(typed,DeviceKey.clean("  "+typed.take(10)+"\n"+typed.drop(10)+" "))}
    @Test fun onlyAnOpenAiShapedKeyIsAccepted(){
        assertTrue(DeviceKey.valid(typed))
        assertFalse(DeviceKey.valid("hello"));assertFalse(DeviceKey.valid("sk-short"));assertFalse(DeviceKey.valid(DeviceKey.placeholder))
    }
    @Test fun thePhoneKeyWinsAndThePlaceholderCountsAsNoKey(){
        assertEquals(typed,DeviceKey.resolve(typed,"bundled"))
        assertEquals("bundled",DeviceKey.resolve("","bundled"))
        assertEquals("",DeviceKey.resolve("",DeviceKey.placeholder))
    }
}
