package com.rez1.dslrfusion;
/** Conservative working-bitmap budget; actual Android allocation limits still vary. */
public final class ExportPlan {
    private ExportPlan(){}
    public static int safeInputEdge(int sw,int sh,int ow,int oh,int heapMb,int maximum){
        if(sw<=0||sh<=0||ow<=0||oh<=0||maximum<=0)throw new IllegalArgumentException("Invalid dimensions");
        double budget=Math.max(4*1024*1024,Math.max(64,heapMb)*1024d*1024*.73-4d*ow*oh-15*1024*1024);
        double ratio=Math.sqrt(budget/(4d*sw*sh));
        return Math.max(1,Math.min(maximum,(int)Math.floor(Math.max(sw,sh)*Math.min(1,ratio))));
    }
    public static int nearestInputEdge(int sw,int sh,double cropWidth,double cropHeight,int outputEdge){
        double fraction=Math.max(cropWidth,cropHeight)/Math.max(sw,sh);
        return Math.max(1,Math.min(Math.max(sw,sh),(int)Math.ceil(outputEdge/Math.max(.01,fraction))));
    }
}
