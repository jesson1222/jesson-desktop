package cn.vv5.shanlan;

import android.content.ContentResolver;
import android.net.Uri;
import android.graphics.*;
import android.media.ExifInterface;
import java.io.*;

/** Read only the selected photo. Bake in orientation, discard EXIF, bound pixel and storage costs. */
final class Wallpaper {
 static String read(ContentResolver cr, Uri uri) throws Exception {
  if(uri == null || !"content".equals(uri.getScheme()))throw new IOException();
  BitmapFactory.Options o = new BitmapFactory.Options();
  o.inJustDecodeBounds=true;
  try(InputStream x=cr.openInputStream(uri)){BitmapFactory.decodeStream(x,null,o);}
  if(o.outWidth<=0||o.outHeight<=0||o.outWidth>32000||o.outHeight>32000)throw new IOException();
  int rotation=0;boolean mirror=false;
  try(InputStream x=cr.openInputStream(uri)){
   int v=new ExifInterface(x).getAttributeInt(ExifInterface.TAG_ORIENTATION,1);
   rotation=v==3||v==4?180:v==6||v==5?90:v==7||v==8?270:0;
   mirror=v==2||v==4||v==5||v==7;
  }catch(Exception ignored){}
  o.inJustDecodeBounds=false;o.inSampleSize=1;
  while(((long)o.outWidth*o.outHeight)/(o.inSampleSize*o.inSampleSize)>4200000L||Math.max(o.outWidth,o.outHeight)/o.inSampleSize>4096)o.inSampleSize*=2;
  Bitmap src;
  try(InputStream x=cr.openInputStream(uri)){src=BitmapFactory.decodeStream(x,null,o);}
  if(src==null)throw new IOException();
  int w=src.getWidth(),h=src.getHeight();
  float scale=rotation%180==0?Math.max(1600f/w,800f/h):Math.max(1600f/h,800f/w);
  Bitmap dst=Bitmap.createBitmap(1600,800,Bitmap.Config.ARGB_8888);
  try{
   Canvas c=new Canvas(dst);c.drawColor(0xff142237);c.translate(800,400);
   c.scale(mirror?-scale:scale,scale);c.rotate(rotation);
   c.drawBitmap(src,-w/2f,-h/2f,new Paint(Paint.FILTER_BITMAP_FLAG));
   ByteArrayOutputStream bytes=new ByteArrayOutputStream();
   for(int quality=90;quality>=54;quality-=12){
    bytes.reset();
    if(!dst.compress(Bitmap.CompressFormat.JPEG,quality,bytes))throw new IOException();
    if(bytes.size()<=460000)break;
   }
   if(bytes.size()>550000)throw new IOException();
   return "data:image/jpeg;base64,"+android.util.Base64.encodeToString(bytes.toByteArray(),android.util.Base64.NO_WRAP);
  }finally{src.recycle();dst.recycle();}
 }
}
