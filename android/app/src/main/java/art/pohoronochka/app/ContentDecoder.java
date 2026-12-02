package art.pohoronochka.app;
import java.io.*;
import java.nio.charset.StandardCharsets;
import java.util.zip.GZIPInputStream;
import org.brotli.dec.BrotliInputStream;

/** Handles CDNs which retain a .br filename after transparently decoding the response. */
public final class ContentDecoder {
 public static byte[] readBounded(InputStream in)throws IOException{
  try(ByteArrayOutputStream out=new ByteArrayOutputStream()){byte[] buffer=new byte[16384];int n;while((n=in.read(buffer))!=-1){if(out.size()+n>6500000)throw new IOException("Ответ слишком большой");out.write(buffer,0,n);}return out.toByteArray();}
 }
 public static String decode(byte[] body,String encoding,boolean brotliFile)throws IOException{
  if("gzip".equalsIgnoreCase(encoding)&&body.length>=2&&(body[0]&255)==31&&(body[1]&255)==139){try(InputStream in=new GZIPInputStream(new ByteArrayInputStream(body))){return new String(readBounded(in),StandardCharsets.UTF_8);}}
  if(brotliFile||"br".equalsIgnoreCase(encoding)){
   String text=new String(body,StandardCharsets.UTF_8);
   if(text.contains("\"w\":\"current_total\"")&&text.contains("\"w\":\"current_date\""))return text;
   try(InputStream in=new BrotliInputStream(new ByteArrayInputStream(body))){return new String(readBounded(in),StandardCharsets.UTF_8);}
  }
  return new String(body,StandardCharsets.UTF_8);
 }
}
