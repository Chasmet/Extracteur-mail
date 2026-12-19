package com.sync30.extracteurmail;
import android.content.ContentProvider;
import android.content.ContentValues;
import android.database.Cursor;
import android.database.MatrixCursor;
import android.net.Uri;
import android.os.ParcelFileDescriptor;
import android.provider.OpenableColumns;
import java.io.File;
import java.io.FileNotFoundException;

/** Fournit uniquement l'APK téléchargée, en lecture seule, via un grant Android ponctuel. */
public final class UpdateFileProvider extends ContentProvider {
 public static final String MIME="application/vnd.android.package-archive";
 static File apk(android.content.Context c){return new File(new File(c.getFilesDir(),"updates"),"ready.apk");}
 private File file(Uri uri){
  if(getContext()==null||!uri.equals(Uri.parse("content://"+getContext().getPackageName()+".update/ready.apk")))throw new SecurityException("URI non autorisée");
  return apk(getContext());
 }
 @Override public boolean onCreate(){return true;}
 @Override public String getType(Uri uri){file(uri);return MIME;}
 @Override public ParcelFileDescriptor openFile(Uri uri,String mode)throws FileNotFoundException{
  File target=file(uri);
  if(!"r".equals(mode)||!target.isFile())throw new FileNotFoundException("Fichier indisponible");
  return ParcelFileDescriptor.open(target,ParcelFileDescriptor.MODE_READ_ONLY);
 }
 @Override public Cursor query(Uri uri,String[] projection,String selection,String[] args,String order){
  File f=file(uri);String[] cols=projection!=null?projection:new String[]{OpenableColumns.DISPLAY_NAME,OpenableColumns.SIZE};
  MatrixCursor c=new MatrixCursor(cols);Object[] values=new Object[cols.length];
  for(int i=0;i<cols.length;i++){if(OpenableColumns.DISPLAY_NAME.equals(cols[i]))values[i]="Extracteur-Mail-update.apk";else if(OpenableColumns.SIZE.equals(cols[i]))values[i]=f.length();}
  c.addRow(values);return c;
 }
 @Override public Uri insert(Uri u,ContentValues v){throw new UnsupportedOperationException();}
 @Override public int delete(Uri u,String s,String[] a){throw new UnsupportedOperationException();}
 @Override public int update(Uri u,ContentValues v,String s,String[] a){throw new UnsupportedOperationException();}
}
