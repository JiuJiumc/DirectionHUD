package one.oth3r.directionhud;

import java.sql.*;
import java.util.UUID;
import one.oth3r.directionhud.SharedPlaces.Place;
import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;

class MoveLandingTest {
    final UUID owner=UUID.randomUUID();
    final Place old=new Place(new UUID(0,7),owner,"A","集市","鲜花","PLAYER_HEAD","world",1,70,3,true,123,90,0);
    final Place next=old.relocated(owner,"sky",-42,65,23,-75.25f,19.5f);

    @Test void ownerAndVisibility(){
        assertThrows(IllegalArgumentException.class,()->old.relocated(UUID.randomUUID(),"sky",0,1,2,0,0));
        assertThrows(IllegalArgumentException.class,()->old.edit("A","","",false).relocated(owner,"sky",0,1,2,0,0));
    }
    @Test void previewLocksBlockAndWorldButAllowsOnlyTurning(){
        assertFalse(old.sameBlock(next));
        assertFalse(next.sameBlock(next.relocated(owner,"world",-42,65,23,0,0)));
        assertFalse(next.sameBlock(next.relocated(owner,"sky",-42,66,23,0,0)));
        var turn=next.relocated(owner,"sky",-42,65,23,120,-12);
        assertTrue(next.sameBlock(turn));
        assertNotEquals(next,turn);
    }
    @Test void storage() throws SQLException {
        try(var c=DriverManager.getConnection("jdbc:h2:mem:move;MODE=MySQL");var q=c.createStatement()){
            q.execute("CREATE TABLE jiujiuwarps_players(id INT PRIMARY KEY,uuid VARCHAR UNIQUE)");
            q.execute("INSERT INTO jiujiuwarps_players VALUES(3,'" +owner+"')");
            q.execute("CREATE TABLE jiujiuwarps_worlds(id INT AUTO_INCREMENT PRIMARY KEY,world VARCHAR UNIQUE)");
            q.execute("INSERT INTO jiujiuwarps_worlds(world) VALUES('world')");
            q.execute("CREATE TABLE jiujiuwarps_warps(id INT PRIMARY KEY,owner_id INT,world_id INT,x FLOAT,y FLOAT,z FLOAT,yaw FLOAT,pitch FLOAT,name VARCHAR,description TEXT,created BIGINT,category_id INT)");
            q.execute("INSERT INTO jiujiuwarps_warps VALUES(7,3,1,1,70,3,90,0,'集市','鲜花',123,6)");
            assertThrows(IllegalArgumentException.class,()->WarpBridge.updateLanding(c,old,next.edit("B","","",true)));
            WarpBridge.updateLanding(c,old,next);
            try(var r=q.executeQuery("SELECT w.*,d.world FROM jiujiuwarps_warps w JOIN jiujiuwarps_worlds d ON w.world_id=d.id")){
                assertTrue(r.next());
                assertEquals("sky",r.getString("world"));
                assertEquals(-42,r.getInt("x"));assertEquals(65,r.getInt("y"));assertEquals(23,r.getInt("z"));
                assertEquals(-75.25f,r.getFloat("yaw"));assertEquals(19.5f,r.getFloat("pitch"));
                assertEquals(7,r.getInt("id"));assertEquals(3,r.getInt("owner_id"));assertEquals(6,r.getInt("category_id"));
                assertEquals(123,r.getLong("created"));assertEquals("集市",r.getString("name"));assertEquals("鲜花",r.getString("description"));
                assertFalse(r.next());
            }
            WarpBridge.updateLanding(c,next,next.relocated(owner,"sky",-42,65,23,0,3));
            q.execute("UPDATE jiujiuwarps_warps SET owner_id=4");
            assertThrows(SQLException.class,()->WarpBridge.updateLanding(c,next,old));
            q.execute("DELETE FROM jiujiuwarps_warps");
            assertThrows(SQLException.class,()->WarpBridge.updateLanding(c,next,old));
        }
    }
}
