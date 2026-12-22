package com.vishwajit.cannonballtowertumble;

import org.junit.Test;
import static org.junit.Assert.*;

public class ShotPathTest {
    @Test public void continuousArcThroughAimAndDownToWater(){
        for(float y=110;y<745;y+=20){
            ShotPath path=new ShotPath(230,765,325,y,20,890);
            assertEquals(230,path.x(0),.001);
            assertEquals(765,path.y(0),.001);
            assertEquals(325,path.x(1),.001);
            assertEquals(y,path.y(1),.001);
            assertTrue(path.y(.5f)<(765+y)/2);
            assertTrue(path.landing>1);
            assertTrue(path.y(path.landing)>y);
            assertTrue(path.radius(path.landing)<path.radius(1));
            assertEquals(path.y(1)-path.y(.999f),path.y(1.001f)-path.y(1),.003);
        }
    }
}
