package com.vishwajit.cannonballtowertumble;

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
    static void build(Tower tower,LevelPlan plan,int depth){
        String[] rows=DESIGNS[plan.layout-8];
        for(int row=0;row<depth;row++){
            float z=(row-(depth-1)*.5f)*1.02f;
            for(int y=0;y<rows.length;y++){
                for(int i=0;i<7;i++){
                    char cell=rows[y].charAt(i);
                    if(cell=='.' || cell=='-') continue;
                    int width=Character.isDigit(cell)?cell-'0':1;
                    int x=i-3+width/2;
                    tower.block(plan.mirror?-x:x,y,z,width,plan.level);
                }
            }
        }
    }
}
