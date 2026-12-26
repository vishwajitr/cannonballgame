package com.vishwajit.cannonballtowertumble;

/** Top-to-bottom portraits. Each letter is one rigid cube. A digit and
 * its following dashes are one load-bearing beam in the animal's colour.
 * S steel, I glass, X blast, F ice, J spring, $ extra shot. */
enum Animal {
    GIRAFFE('Y',11,
            ".h.h...",
            "5----..",
            ".eYe...",
            ".CsC...",
            ".3--...",
            ".bY....",
            ".YS....",
            ".bY...B",
            ".YbY3--",
            ".5----.",
            ".SY.YS.",
            ".BB.BB."),
    CAT('O',11,
            ".O...O.",
            ".PO.OP.",
            ".OBOBO.",
            ".OaOaO.",
            ".<CmC>.",
            ".5----.",
            "..OCO.X",
            ".OOCOOB",
            ".OOCCOO",
            ".pOSOpF"),
    PENGUIN('N',11,
            "..NNN..",
            ".NNWNN.",
            ".NWWWN.",
            ".NwWwN.",
            ".NWvWN.",
            "NNWWWNN",
            "NNW$WNN",
            "7------",
            ".NOWON.",
            ".OOFOO."),
    RABBIT('W',11,
            ".WW.WW.",
            ".WP.PW.",
            ".WP.PW.",
            ".WW.WW.",
            ".WWWWW.",
            ".WwWwW.",
            ".PWmWP.",
            ".5----.",
            "..WCW..",
            ".WWJWW.",
            ".pWFWp."),
    FROG('G',11,
            ".GG.GG.",
            ".gG.Gg.",
            "GGGGGGG",
            "GPWfWPG",
            "7------",
            ".GGCGG.",
            "GGCCCGG",
            "GJ3--SG",
            "GG.I.GG"),
    PANDA('W',11,
            "NN...NN",
            "NNWWWNN",
            "7------",
            "WNdWdNW",
            "WNNWNNW",
            "WPCuCPW",
            "7------",
            ".NNNNN.",
            ".NWWWN.",
            ".NW$WN.",
            ".pSISp."),
    OWL('V',10,
            "V.....V",
            "VV...VV",
            "VVVLVVV",
            "VLoVoLV",
            "VVVqVVV",
            "7------",
            "XLLCLLV",
            "VLCLCLV",
            "7------",
            ".YYLYY."),
    ELEPHANT('A',10,
            "AA...AA",
            "APAAAPA",
            "APiAiPA",
            "APAtAPA",
            "7------",
            ".AAtAA.",
            ".AAtAX.",
            ".AAtAA.",
            ".AJtAA.",
            ".WIASW."),
    TIGER('O',10,
            ".O...O.",
            ".POOOP.",
            ".ONNNO.",
            "NOONOON",
            "NOaOaON",
            "O<CuC>O",
            "7------",
            ".NOCOX.",
            ".ONCNO.",
            ".O$CCO.",
            ".pSISp."),
    LION('R',10,
            "...Y...",
            ".Y.Y.Y.",
            ".YYjYY.",
            "RROOORR",
            "ROYYYOR",
            "RYeYeYR",
            "RYCuCYR",
            "7------",
            ".OY$YO.",
            ".YYCYY.",
            ".pSISp.");

    final char beam;
    final int shots;
    final String[] rows;
    Animal(char beam,int shots,String... rows){
        this.beam=beam;
        this.shots=shots;
        this.rows=rows;
    }

    static Animal at(int level){
        return level%10==0?values()[(level/10-1)%values().length]:null;
    }

    static final int DEPTH=2;
    static final float ROW_Z=.51f;

    void build(Tower tower,int level){
        buildRow(tower,level,-ROW_Z);
        buildRow(tower,level,ROW_Z);
    }

    /** The same ten animals return every hundred levels, each time in another coat. */
    private static final String COATS="PAVGRLOYWBN",EYES="wiogwwaewwd";
    private char coat(char tile,int level){
        int round=(level-1)/100;
        if(round==0) return tile;
        String used=String.join("",rows),free="";
        for(char c:COATS.toCharArray()) if(used.indexOf(c)<0) free+=c;
        char fresh=free.charAt((round-1+ordinal())%free.length());
        if(tile==beam) return fresh;
        int own=COATS.indexOf(beam);
        return tile==EYES.charAt(own)?EYES.charAt(COATS.indexOf(fresh)):tile;
    }

    private void buildRow(Tower tower,int level,float z){
        for(int i=rows.length-1;i>=0;i--){
            String row=rows[i];
            for(int x=0;x<row.length();x++){
                char tile=row.charAt(x);
                if(tile=='.' || tile=='-') continue;
                int width=Character.isDigit(tile)?tile-'0':1;
                Tower.Block block=tower.block(x-3+width/2,rows.length-1-i,z,width,level);
                // Keep the special blocks visible on the front. Duplicating them
                // behind one another would chain explosives and double rewards.
                if(z>0 && "SIXFJ$".indexOf(tile)>=0) tile=this==GIRAFFE?'b':beam;
                switch(tile){
                    case 'S': block.setMaterial(Material.STEEL);break;
                    case 'I': block.setMaterial(Material.GLASS);break;
                    case 'X': block.setMaterial(Material.CHARGE);break;
                    case 'F': block.setMaterial(Material.ICE);break;
                    case 'J': block.setMaterial(Material.SPRING);break;
                    case '$': block.setMaterial(Material.GOLD);break;
                    default:
                        block.tile=coat(width>1?beam:tile,level);
                        if(this==GIRAFFE && i==1) block.tile='r';
                        if(this==ELEPHANT && width==7) block.tile='k';
                }
            }
        }
    }
}
