package com.rez1.dslrfusion;
import java.util.ArrayList;

/** Bounded non-destructive undo/redo over recipes, never full bitmaps. */
public final class EditHistory {
    private final ArrayList<ProSettings> states=new ArrayList<>();private int cursor;
    public EditHistory(ProSettings initial){reset(initial);}
    public void reset(ProSettings s){states.clear();states.add(s.copy());cursor=0;}
    public void commit(ProSettings s){
        if(states.get(cursor).same(s))return;
        while(states.size()>cursor+1)states.remove(states.size()-1);
        states.add(s.copy());cursor=states.size()-1;
        if(states.size()>65){states.remove(0);cursor--;}
    }
    public boolean canUndo(){return cursor>0;}public boolean canRedo(){return cursor+1<states.size();}
    public ProSettings undo(){if(canUndo())cursor--;return states.get(cursor).copy();}
    public ProSettings redo(){if(canRedo())cursor++;return states.get(cursor).copy();}
}
