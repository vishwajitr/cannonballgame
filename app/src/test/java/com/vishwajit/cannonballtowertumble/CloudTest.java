package com.vishwajit.cannonballtowertumble;

import static org.junit.Assert.*;
import org.junit.Test;

public class CloudTest {
    @Test public void badRemoteValuesAreSafe(){
        assertEquals(2,Cloud.parse(null,2,1));
        assertEquals(5,Cloud.parse(" 5 ",2,1));
        assertEquals(1,Cloud.parse("0",2,1));
        assertEquals(1,Cloud.parse("-9",2,1));
        assertEquals(2,Cloud.parse("two",2,1));
        assertEquals(2,Cloud.parse("",2,1));
        assertFalse(Cloud.parse("FALSE",true));
        assertTrue(Cloud.parse("true",false));
        assertTrue(Cloud.parse("nope",true));
        assertTrue(Cloud.parse(null,true));
    }
}
