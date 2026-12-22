package com.vishwajit.cannonballtowertumble;

enum Material {
    NORMAL("", ""),
    GLASS("Glass", "One hit shatters touching panes."),
    STEEL("Steel", "Dent it, then hit it again."),
    CHARGE("Blast", "Sets off nearby blast blocks."),
    ICE("Ice", "Slips away with a light nudge."),
    SPRING("Spring", "Hit to launch blocks above it."),
    GOLD("Gold", "Hit directly for an extra ball.");

    final String title,tip;
    Material(String title,String tip){
        this.title=title;
        this.tip=tip;
    }
    int debut(){return ordinal()*5;}
}
