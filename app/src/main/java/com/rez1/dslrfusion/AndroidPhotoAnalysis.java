package com.rez1.dslrfusion;
import android.graphics.Bitmap;
final class AndroidPhotoAnalysis {
    static PhotoAnalysis analyze(Bitmap source){
        int[] dim=PixelEngine.dimensions(source.getWidth(),source.getHeight(),Math.min(256,Math.max(source.getWidth(),source.getHeight())));
        Bitmap small=Bitmap.createScaledBitmap(source,dim[0],dim[1],true);
        try{int[] pixels=new int[dim[0]*dim[1]];small.getPixels(pixels,0,dim[0],0,0,dim[0],dim[1]);return PhotoAnalysis.analyze(pixels,dim[0],dim[1]);}
        finally{if(small!=source)small.recycle();}
    }
}
