import art.pohoronochka.app.ContentDecoder;
import art.pohoronochka.app.SourceParser;
import java.nio.file.*;
public class DecoderTest {
 public static void main(String[] args)throws Exception{
  byte[] plain=Files.readAllBytes(Paths.get("tests/fixtures/zona.js.txt"));
  byte[] compressed=Files.readAllBytes(Paths.get("tests/fixtures/zona.br"));
  if(SourceParser.zona(ContentDecoder.decode(plain,"br",true)).value!=285881)throw new AssertionError("Already decoded .br response");
  if(SourceParser.zona(ContentDecoder.decode(compressed,"br",true)).value!=285881)throw new AssertionError("Compressed .br response");
  System.out.println("Decoder: compressed and transparently decoded Brotli responses both passed.");
 }
}
