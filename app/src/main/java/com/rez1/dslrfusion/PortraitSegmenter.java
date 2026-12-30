package com.rez1.dslrfusion;
import android.graphics.Bitmap;
import com.google.android.gms.tasks.Tasks;
import com.google.mlkit.vision.common.InputImage;
import com.google.mlkit.vision.segmentation.Segmentation;
import com.google.mlkit.vision.segmentation.Segmenter;
import com.google.mlkit.vision.segmentation.SegmentationMask;
import com.google.mlkit.vision.segmentation.selfie.SelfieSegmenterOptions;
import java.nio.ByteBuffer;

/** Bundled ML Kit model. Runs only on explicit detect-person command, off UI thread. */
final class PortraitSegmenter {
    static PersonMask detect(Bitmap original) throws Exception{
        int[] d=PixelEngine.dimensions(original.getWidth(),original.getHeight(),Math.min(640,Math.max(original.getWidth(),original.getHeight())));
        Bitmap scaled=Bitmap.createScaledBitmap(original,d[0],d[1],true);
        // A private input bitmap avoids sharing lifetime with the preview during model work.
        Bitmap input=scaled.copy(Bitmap.Config.ARGB_8888,false);
        if(scaled!=original)scaled.recycle();
        Segmenter segmenter=null;
        try{
            segmenter=Segmentation.getClient(new SelfieSegmenterOptions.Builder().setDetectorMode(SelfieSegmenterOptions.SINGLE_IMAGE_MODE).enableRawSizeMask().build());
            SegmentationMask mask=Tasks.await(segmenter.process(InputImage.fromBitmap(input,0)));
            ByteBuffer buffer=mask.getBuffer();buffer.rewind();int w=mask.getWidth(),h=mask.getHeight();
            if(w<=0||h<=0||w*(long)h>2_000_000)throw new IllegalStateException("Invalid person mask");
            float[] values=new float[w*h];for(int i=0;i<values.length;i++)values[i]=buffer.getFloat();
            return new PersonMask(w,h,values);
        }finally{if(segmenter!=null)segmenter.close();/* input collected after detector releases its reference, including on cancellation. */}
    }
}
