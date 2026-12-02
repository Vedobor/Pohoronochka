package art.pohoronochka.app;

import android.content.ContentResolver;
import android.graphics.*;
import android.media.ExifInterface;
import android.net.Uri;
import android.os.Build;
import android.util.Base64;
import java.io.*;
import java.nio.ByteBuffer;

final class FighterPhoto {
 private static final int LIMIT=20*1024*1024;
 static String read(ContentResolver resolver,Uri uri) throws IOException {
  byte[] bytes;
  try(InputStream in=resolver.openInputStream(uri);ByteArrayOutputStream out=new ByteArrayOutputStream()){
   if(in==null)throw new IOException();byte[] buffer=new byte[8192];int n,total=0;
   while((n=in.read(buffer))!=-1){total+=n;if(total>LIMIT)throw new IOException("Фото больше 20 МБ.");out.write(buffer,0,n);}bytes=out.toByteArray();
  }
  BitmapFactory.Options bounds=new BitmapFactory.Options();bounds.inJustDecodeBounds=true;BitmapFactory.decodeByteArray(bytes,0,bytes.length,bounds);
  if(bounds.outWidth<=0||bounds.outHeight<=0||(long)bounds.outWidth*bounds.outHeight>100000000)throw new IOException("Изображение не поддерживается или слишком большое.");
  Bitmap decoded;
  if(Build.VERSION.SDK_INT>=28){
   decoded=ImageDecoder.decodeBitmap(ImageDecoder.createSource(ByteBuffer.wrap(bytes)),(decoder,info,source)->{
    int w=info.getSize().getWidth(),h=info.getSize().getHeight();float scale=Math.min(1f,1024f/Math.max(w,h));decoder.setAllocator(ImageDecoder.ALLOCATOR_SOFTWARE);decoder.setTargetSize(Math.max(1,Math.round(w*scale)),Math.max(1,Math.round(h*scale)));
   });
  }else{
   BitmapFactory.Options options=new BitmapFactory.Options();options.inSampleSize=1;while(Math.max(bounds.outWidth,bounds.outHeight)/options.inSampleSize>1024)options.inSampleSize*=2;
   decoded=BitmapFactory.decodeByteArray(bytes,0,bytes.length,options);if(decoded==null)throw new IOException();
   int orientation;try{orientation=new ExifInterface(new ByteArrayInputStream(bytes)).getAttributeInt(ExifInterface.TAG_ORIENTATION,1);}catch(IOException e){orientation=1;}
   Matrix matrix=new Matrix();switch(orientation){case 2:matrix.setScale(-1,1);break;case 3:matrix.setRotate(180);break;case 4:matrix.setScale(1,-1);break;case 5:matrix.setRotate(90);matrix.postScale(-1,1);break;case 6:matrix.setRotate(90);break;case 7:matrix.setRotate(270);matrix.postScale(-1,1);break;case 8:matrix.setRotate(270);break;}
   if(!matrix.isIdentity()){Bitmap rotated=Bitmap.createBitmap(decoded,0,0,decoded.getWidth(),decoded.getHeight(),matrix,true);if(rotated!=decoded)decoded.recycle();decoded=rotated;}
  }
  if(decoded==null)throw new IOException();
  // Keep the full frame and EXIF orientation; the WebView crop editor chooses the square.
  try{ByteArrayOutputStream out=new ByteArrayOutputStream();if(!decoded.compress(Bitmap.CompressFormat.JPEG,90,out))throw new IOException();String data="data:image/jpeg;base64,"+Base64.encodeToString(out.toByteArray(),Base64.NO_WRAP);if(data.length()>2000000)throw new IOException("Не удалось уменьшить фото.");return data;}finally{decoded.recycle();}
 }
}
