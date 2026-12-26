package com.vishwajit.cannonballtowertumble;

import java.util.Arrays;
import java.util.Random;

/**
 * Each row is seven cells wide, read from the deck up. A digit starts a single
 * load-bearing beam, with dashes marking the cells covered by that beam.
 */
final class Blueprint {
    private static final String[][] DESIGNS={
        // Twin pagodas
        {"###.###", "3--.3--", ".#...#.", ".#...#.", "3--.3--", "#.#.#.#", "3--.3--", ".#...#."},
        // Hourglass
        {"#######","#######",".5----.","..###..","..3--..",".5----.","7------","#.#.#.#"},
        // Split staircase
        {"#######","##3--##",".##.###",".#..###","....###","....3--",".....##","......#"},
        // Double viaduct
        {"#..#..#","#..#..#","#..#..#","7------",".#...#.",".#...#.",".5----.","..###..","...#..."},
        // Keyhole
        {"..###..","..###..","..3--..",".5----.",".#...#.",".#...#.",".5----.","..###..","...#..."},
        // Three spires
        {"#..#..#","#..#..#","#..#..#","#..#..#","7------",".#.#.#.","...#...","...#...","...#..."},
        // Suspended crown
        {".#...#.",".#...#.",".5----.","..#.#..","..#.#..","7------","#..#..#","#..#..#"},
        // Open frame
        {"##...##","##...##",".#...#.",".#...#.","7------","#######",".#...#.",".#...#."},
        // Castle with offset keep
        {"###.###","3--.3--","#.#.#.#","3--.3--","###..#.","3--....",".#.....",".#....."},
        // Lighthouse
        {"..###..","..###..","..3--..","...#...","...#...",".5----.",".#.#.#.",".5----.","...#..."},
        // Stacked gates
        {"#.#.#.#","#.#.#.#","3--.3--",".#...#.",".#...#.",".5----.","..#.#..","..3--..","...#..."},
        // Trestle
        {"#.#.#.#","#.#.#.#","7------","..#.#..","..3--..","...#...","..3--..","..###..",".5----."}
    };
    private static final String[] POSTS7={"#.#.#.#","#..#..#","##...##","##.#.##","#.###.#","###.###",
            "##.#..#","#..#.##","#.##..#","#..##.#"};
    private static final String[] POSTS5={"#...#","#.#.#","##.##"},POSTS3={"#.#","###"};

    /** A new structure in the same notation, for levels past the hand-made ones. */
    static String[] design(Random random){
        int top=7+random.nextInt(2);
        char[][] grid=new char[top][7];
        for(char[] row:grid) Arrays.fill(row,'.');
        switch(random.nextInt(5)){
            case 0: // Twin towers, not always the same height
                storeys(grid,random,0,3,0,top-random.nextInt(3));
                storeys(grid,random,4,3,0,top-random.nextInt(3));
                break;
            case 1: // Two piers under a deck
                int deck=2+random.nextInt(3);
                for(int left=0;left<7;left+=4) posts(grid,POSTS3[random.nextInt(2)],left,0,deck);
                beam(grid,0,7,deck);
                int width=3+2*random.nextInt(2);
                storeys(grid,random,random.nextInt(8-width),width,deck+1,top);
                break;
            case 2: // Open skyline
                boolean even=random.nextBoolean();
                for(int i=0;i<7;i++){
                    int height=even && i>3?0:1+random.nextInt(top-1);
                    for(int j=0;j<height;j++){
                        grid[j][i]='#';
                        if(even) grid[j][6-i]='#';
                    }
                }
                break;
            default:
                storeys(grid,random,0,7,0,top);
        }
        String[] rows=new String[top];
        for(int y=0;y<top;y++) rows[y]=new String(grid[y]);
        return rows;
    }
    // Posts always stand under both ends of a beam, so whatever sits on it is held up.
    private static void storeys(char[][] grid,Random random,int left,int width,int y,int top){
        while(width>1 && top-y>=3){
            String[] kinds=width==7?POSTS7:width==5?POSTS5:POSTS3;
            int height=1+random.nextInt(Math.min(3,top-y-2));
            posts(grid,kinds[random.nextInt(kinds.length)],left,y,height);
            beam(grid,left,width,y+height);
            y+=height+1;
            if(random.nextInt(3)>0){
                left+=random.nextInt(3);
                width-=2;
            }
        }
        crown(grid,random,left,width,y,top);
    }
    private static void posts(char[][] grid,String cells,int left,int y,int height){
        for(int i=0;i<height;i++) cells.getChars(0,cells.length(),grid[y+i],left);
    }
    private static void beam(char[][] grid,int left,int width,int y){
        Arrays.fill(grid[y],left,left+width,'-');
        grid[y][left]=(char)('0'+width);
    }
    private static void crown(char[][] grid,Random random,int left,int width,int y,int top){
        int kind=random.nextInt(5),slope=1+random.nextInt(2),middle=width/2;
        for(int i=0;i<width;i++){
            int out=Math.abs(i-middle),height=top-y;
            switch(kind){
                case 0: height-=out*slope;break;
                case 1: height-=(middle-out)*slope;break;
                case 2: height-=i;break;
                case 3: height-=i%2*2*slope;break;
                default: height-=random.nextInt(4);
            }
            for(int j=0;j<height;j++) grid[y+j][left+i]='#';
        }
    }
    static void build(Tower tower,LevelPlan plan,int depth){
        String[] rows=plan.rows!=null?plan.rows:DESIGNS[plan.layout-8];
        for(int row=0;row<depth;row++){
            float z=(row-(depth-1)*.5f)*1.02f;
            for(int y=0;y<rows.length;y++){
                for(int i=0;i<7;i++){
                    char cell=rows[y].charAt(i);
                    if(cell=='.' || cell=='-') continue;
                    int width=Character.isDigit(cell)?cell-'0':1;
                    int x=i-3+width/2;
                    tower.block(plan.mirror?-x:x,y,z,width,plan.tint(x,y,width));
                }
            }
        }
    }
}
