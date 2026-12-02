package art.pohoronochka.app;

import android.content.ContentProvider;
import android.content.ContentValues;
import android.database.Cursor;
import android.database.MatrixCursor;
import android.net.Uri;
import android.os.ParcelFileDescriptor;
import android.provider.OpenableColumns;
import java.io.*;

/** Read-only, single-asset provider; temporary URI grants expose no user data. */
public class ShareImageProvider extends ContentProvider {
 public static final Uri URI=Uri.parse("content://art.pohoronochka.app.share/share-card.jpg");
 private void check(Uri uri){if(!URI.equals(uri))throw new IllegalArgumentException("Unknown image");}
 @Override public boolean onCreate(){return true;}
 @Override public String getType(Uri uri){check(uri);return "image/jpeg";}
 @Override public Cursor query(Uri uri,String[] projection,String selection,String[] args,String order){check(uri);String[] columns=projection==null?new String[]{OpenableColumns.DISPLAY_NAME,OpenableColumns.SIZE}:projection;MatrixCursor cursor=new MatrixCursor(columns);Object[] row=new Object[columns.length];for(int i=0;i<columns.length;i++){if(OpenableColumns.DISPLAY_NAME.equals(columns[i]))row[i]="Похороночка.jpg";if(OpenableColumns.SIZE.equals(columns[i]))try(InputStream in=getContext().getAssets().open("web/share-card.jpg")){row[i]=in.available();}catch(IOException ignored){row[i]=null;}}cursor.addRow(row);return cursor;}
 @Override public ParcelFileDescriptor openFile(Uri uri,String mode)throws FileNotFoundException{check(uri);if(!"r".equals(mode))throw new FileNotFoundException("Read only");try{final ParcelFileDescriptor[] pipe=ParcelFileDescriptor.createPipe();new Thread(()->{try(InputStream in=getContext().getAssets().open("web/share-card.jpg");OutputStream out=new ParcelFileDescriptor.AutoCloseOutputStream(pipe[1])){byte[] b=new byte[8192];int n;while((n=in.read(b))!=-1)out.write(b,0,n);}catch(IOException ignored){}},"share-image").start();return pipe[0];}catch(IOException e){throw new FileNotFoundException(e.getMessage());}}
 @Override public Uri insert(Uri u,ContentValues v){throw new UnsupportedOperationException();}
 @Override public int update(Uri u,ContentValues v,String s,String[] a){throw new UnsupportedOperationException();}
 @Override public int delete(Uri u,String s,String[] a){throw new UnsupportedOperationException();}
}
